// CLAUDE-MOD (new file): connects the console game to Claude over MCP.
//
// The game thread (Game.playTurn) normally reads the console. When the player whose turn it is is named
// "Claude" (any capitalisation), the game thread blocks inside readInt() instead, and the MCP tools below
// (called by Claude over HTTP on other threads) deliver the answer.
import java.util.ArrayList;
import java.util.ConcurrentModificationException;
import java.util.LinkedHashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Scanner;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

public class ClaudeBridge {
	private static final Object lock = new Object();
	private static final BlockingQueue<Integer> answers = new LinkedBlockingQueue<>();
	private static final LinkedList<String> events = new LinkedList<>();
	private static final CountDownLatch connectedLatch = new CountDownLatch(1);
	private static final String[] COLOR_BY_NUMBER = { "", "RED", "BLUE", "GREEN", "YELLOW" }; // same numbers the game's colour menu uses

	private static boolean active = false;
	private static McpServer server;
	private static Player claude;
	private static Player[] players;
	private static Player acting;
	private static Card topCard;
	private static boolean reversed;
	private static String waitingFor = null; // "card", "color" or null
	private static boolean gameOver = false;
	private static String winner = null;
	private static long version = 0; // bumped every time the game moves on, so tools know when to answer

	// ------------------------------------------------------------------ used by Game.java

	public static boolean isClaudeName(String name) {
		return name != null && name.trim().equalsIgnoreCase("claude");
	}

	public static boolean hasClaude(Player[] all) {
		for (Player p : all)
			if (p != null && isClaudeName(p.getName())) return true;
		return false;
	}

	public static String colorName(int number) {
		return number >= 1 && number <= 4 ? COLOR_BY_NUMBER[number] : "?";
	}

	public static boolean isClaude(Player p) {
		return p != null && p == claude;
	}

	// Starts the MCP server and waits for Claude to connect, if one of the players is named Claude.
	public static void startIfNeeded(Player[] all) {
		for (Player p : all)
			if (isClaudeName(p.getName())) claude = p;
		if (claude == null) return;
		players = all;

		int basePort = Integer.getInteger("uno.port", 8765);
		for (int port = basePort; port < basePort + 10 && server == null; port++) {
			try {
				server = new McpServer(port);
			} catch (java.io.IOException e) {
				// port busy, try the next one
			}
		}
		if (server == null) {
			System.err.println("Could not start the MCP server (ports " + basePort + "-" + (basePort + 9) + " are busy).");
			System.err.println("Claude will be treated as a normal console player.");
			claude = null;
			return;
		}
		active = true;

		System.out.println();
		System.out.println("=== Claude is playing! ===");
		System.out.println("MCP server is running at:  http://127.0.0.1:" + server.port + "/mcp");
		System.out.println("Add that URL as an MCP server in Claude, then ask Claude to play UNO.");
		System.out.println("Waiting for Claude to connect...");
		try {
			int waited = 0;
			while (!connectedLatch.await(15, TimeUnit.SECONDS)) {
				waited += 15;
				System.out.println("Still waiting for Claude to connect (" + waited + "s)...");
			}
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();
		}
		System.out.println("Claude connected! Starting the game.");
		System.out.println();
	}

	// Called every time a turn starts, so Claude can see whose turn it is and what the top card is.
	public static void update() {
		if (!active) return;
		synchronized (lock) {
			players = Game.state.getNumPlayers();
			acting = Game.state.getCurrentPlayer();
			topCard = Game.state.getCurrentCard();
			reversed = Game.state.getReverse();
			version++;
			lock.notifyAll();
		}
	}

	public static void log(String event) {
		if (Game.ui != null) Game.ui.event(event); // the GUI shows the recent events too
		if (!active) return;
		synchronized (lock) {
			events.add(event);
			while (events.size() > 20) events.removeFirst();
		}
	}

	public static void gameOver(String winnerName) {
		if (!active) return;
		synchronized (lock) {
			gameOver = true;
			winner = winnerName;
			waitingFor = null;
			version++;
			lock.notifyAll();
		}
		// keep the server up for a few seconds so Claude can read the final state, then let the program exit
		new Thread(() -> {
			try { Thread.sleep(10000); } catch (InterruptedException e) { }
			server.stop();
		}, "mcp-shutdown").start();
	}

	// Replaces input.nextInt(). Humans type in the console; Claude answers through the MCP tools.
	// kind is "card" (pick a card number, 0 = draw) or "color" (1-4, same as the console menu).
	public static int readInt(Scanner input, String kind) {
		Player actor = Game.state.getCurrentPlayer();
		if (!isClaude(actor)) return Game.readHuman(input, kind);

		synchronized (lock) {
			players = Game.state.getNumPlayers();
			acting = actor;
			topCard = Game.state.getCurrentCard();
			reversed = Game.state.getReverse();
			waitingFor = kind;
			version++;
			lock.notifyAll();
		}
		System.out.println(kind.equals("card") ? "Waiting for Claude to move..." : "Waiting for Claude to pick a colour...");

		int value;
		while (true) {
			try {
				value = answers.take();
				break;
			} catch (InterruptedException e) {
				// keep waiting
			}
		}

		// show everybody at the table what Claude did
		if (kind.equals("card")) {
			List<Card> hand = actor.getHand();
			if (value == 0) System.out.println("Claude draws a card.");
			else if (value >= 1 && value <= hand.size())
				System.out.println("Claude plays " + hand.get(value - 1).getColor() + " " + hand.get(value - 1).getType() + ".");
		} else if (value >= 1 && value <= 4) {
			System.out.println("Claude picks " + COLOR_BY_NUMBER[value] + ".");
		}
		return value;
	}

	// ------------------------------------------------------------------ used by McpServer.java

	public static void markConnected() {
		if (connectedLatch.getCount() > 0) connectedLatch.countDown();
	}

	public static String toolGetState() {
		synchronized (lock) {
			return stateText();
		}
	}

	public static String toolWait(int seconds) {
		long deadline = System.currentTimeMillis() + seconds * 1000L;
		synchronized (lock) {
			while (waitingFor == null && !gameOver) {
				long left = deadline - System.currentTimeMillis();
				if (left <= 0) break;
				try { lock.wait(left); } catch (InterruptedException e) { break; }
			}
			return stateText();
		}
	}

	public static String toolPlayCard(int number) {
		long before;
		String played;
		synchronized (lock) {
			requireWaiting("card");
			List<Card> hand = snapshotHand(claude);
			if (number < 1 || number > hand.size())
				throw new IllegalArgumentException("card_number must be between 1 and " + hand.size() + ".");
			Card c = hand.get(number - 1);
			if (!Game.validCard(number - 1))
				throw new IllegalArgumentException("Card " + number + " (" + c.getColor() + " " + c.getType() + ") can't be played on "
						+ topCard.getColor() + " " + topCard.getType() + ". Pick a playable card or call draw_card.");
			played = c.getColor() + " " + c.getType();
			before = version;
			waitingFor = null;
			answers.add(number);
		}
		return afterSubmit(before, "You played " + played + ".");
	}

	public static String toolDrawCard() {
		long before;
		boolean drawOne = Game.state.getRules().getDrawThenPlay();
		boolean passing;
		synchronized (lock) {
			requireWaiting("card");
			passing = drawOne && Game.state.getDrawnThisTurn();
			before = version;
			waitingFor = null;
			answers.add(0);
		}
		if (passing) return afterSubmit(before, "You passed your turn.");
		if (drawOne) return afterSubmit(before, "You drew one card. If you can play something you may play it (or call draw_card again to pass), "
				+ "unless the game already played it for you or passed for you. See the state below.");
		return afterSubmit(before, "You drew a card. (You can still play any playable card, or draw again.)");
	}

	public static String toolChooseColor(String color) {
		int number = -1;
		for (int i = 1; i < COLOR_BY_NUMBER.length; i++)
			if (COLOR_BY_NUMBER[i].equalsIgnoreCase(color == null ? "" : color.trim())) number = i;
		if (number < 0) throw new IllegalArgumentException("color must be RED, BLUE, GREEN or YELLOW.");
		long before;
		synchronized (lock) {
			requireWaiting("color");
			before = version;
			waitingFor = null;
			answers.add(number);
		}
		return afterSubmit(before, "You chose " + COLOR_BY_NUMBER[number] + ".");
	}

	// ------------------------------------------------------------------ helpers (call with lock held)

	private static void requireWaiting(String kind) {
		if (gameOver) throw new IllegalArgumentException("The game is over. Call get_game_state to see the result.");
		if (waitingFor == null)
			throw new IllegalArgumentException("It isn't your turn to act right now. Call wait_for_my_turn.");
		if (!waitingFor.equals(kind))
			throw new IllegalArgumentException(waitingFor.equals("color")
					? "You played a wild card: call choose_color (RED, BLUE, GREEN or YELLOW)."
					: "The game is waiting for you to play or draw a card: call play_card or draw_card.");
	}

	// After sending an answer, wait until the game has moved on (next prompt, next player or game over).
	private static String afterSubmit(long before, String summary) {
		long deadline = System.currentTimeMillis() + 10000;
		synchronized (lock) {
			while (version == before && !gameOver) {
				long left = deadline - System.currentTimeMillis();
				if (left <= 0) break;
				try { lock.wait(left); } catch (InterruptedException e) { break; }
			}
			return summary + "\n\n" + stateText();
		}
	}

	private static List<Card> snapshotHand(Player p) {
		for (int attempt = 0; attempt < 5; attempt++) {
			try {
				return new ArrayList<>(p.getHand());
			} catch (ConcurrentModificationException | IndexOutOfBoundsException e) {
				// the game thread was changing the hand; try again
			}
		}
		return new ArrayList<>();
	}

	private static String stateText() {
		Map<String, Object> m = new LinkedHashMap<>();
		if (claude == null || topCard == null) {
			m.put("status", "The game hasn't started yet. Call wait_for_my_turn.");
			return Json.write(m);
		}
		m.put("game_over", gameOver);
		if (gameOver) m.put("winner", winner);
		m.put("your_name", claude.getName());

		String status;
		if (gameOver) status = "Game over. " + winner + " won.";
		else if ("card".equals(waitingFor)) status = "YOUR TURN: call play_card (card_number from your_hand) or draw_card.";
		else if ("color".equals(waitingFor)) status = "YOUR TURN: you played a wild card. Call choose_color.";
		else status = "Waiting for " + (acting == null ? "another player" : acting.getName()) + " to move. Call wait_for_my_turn.";
		m.put("status", status);
		m.put("waiting_for_you", waitingFor);
		if ("card".equals(waitingFor) && Game.state.getRules().getDrawThenPlay())
			m.put("can_pass", Game.state.getDrawnThisTurn()); // true: you already drew, so draw_card now passes your turn

		Map<String, Object> top = new LinkedHashMap<>();
		top.put("color", String.valueOf(topCard.getColor()));
		top.put("type", String.valueOf(topCard.getType()));
		m.put("top_card", top);
		m.put("play_direction", reversed ? "backward (toward earlier players in the list)" : "forward (down the player list)");
		m.put("current_player", acting == null ? null : acting.getName());

		List<Object> others = new ArrayList<>();
		for (Player p : players) {
			Map<String, Object> pm = new LinkedHashMap<>();
			pm.put("name", p.getName());
			pm.put("cards", snapshotHand(p).size());
			others.add(pm);
		}
		m.put("players_in_order", others);

		List<Object> hand = new ArrayList<>();
		List<Card> cards = snapshotHand(claude);
		for (int i = 0; i < cards.size(); i++) {
			Card c = cards.get(i);
			Map<String, Object> cm = new LinkedHashMap<>();
			cm.put("card_number", i + 1);
			cm.put("color", String.valueOf(c.getColor()));
			cm.put("type", String.valueOf(c.getType()));
			if ("card".equals(waitingFor)) cm.put("playable", Game.validCard(i));
			hand.add(cm);
		}
		m.put("your_hand", hand);
		m.put("recent_events", new ArrayList<>(events));
		return Json.write(m);
	}
}
