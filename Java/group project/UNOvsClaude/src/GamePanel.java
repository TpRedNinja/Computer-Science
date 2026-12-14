import java.awt.BasicStroke;
import java.awt.Cursor;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;

// the game table. The game logic runs on its own thread and calls askInt(), which waits here for a mouse click.
public class GamePanel extends JPanel implements GameView {
	
	private final Player[] players;
	private final Runnable backToMenu;
	private final int humanCount;
	private final BlockingQueue<Integer> answers = new LinkedBlockingQueue<Integer>();
	
	private volatile String prompt = null;      // null, "card" or "color"
	private String statusText = "";
	private String notice = "";                 // short message like "that card can't be played"
	private final ArrayList<String> events = new ArrayList<String>();
	private Player viewer;                      // whose hand is shown at the bottom
	private boolean covered;                    // "pass the device" screen (only when more than one human plays)
	private Player winner = null;               // winner of the whole match (set when it is over)
	private Player roundWinner = null;          // winner of the round that just ended (match goes on)
	private int roundGained = 0;
	private final BlockingQueue<Integer> continueQueue = new LinkedBlockingQueue<Integer>();
	private int hover = -1;
	
	// where things were drawn last time, so clicks know what they hit
	private final ArrayList<Rectangle> cardRects = new ArrayList<Rectangle>();
	private ArrayList<Card> shownHand = new ArrayList<Card>();
	private Rectangle drawRect = new Rectangle();
	private Rectangle coverButton = new Rectangle();
	private Rectangle quitButton = new Rectangle();
	private Rectangle backButton = new Rectangle();
	private Rectangle nextButton = new Rectangle();
	private final Rectangle[] colourRects = new Rectangle[] {new Rectangle(), new Rectangle(), new Rectangle(), new Rectangle()};
	
	GamePanel(Player[] players, Runnable backToMenu) {
		this.players = players;
		this.backToMenu = backToMenu;
		int humans = 0;
		Player firstHuman = players[0];
		for(int i = players.length - 1; i >= 0; i--) {
			if(players[i].getPlayerType() == PlayerType.human) {
				humans++;
				firstHuman = players[i];
			}
		}
		humanCount = humans;
		viewer = firstHuman;
		covered = humans > 1;
		
		MouseAdapter mouse = new MouseAdapter() {
			public void mouseMoved(MouseEvent e) {
				updateHover(e.getPoint());
			}
			public void mousePressed(MouseEvent e) {
				click(e.getPoint());
			}
		};
		addMouseListener(mouse);
		addMouseMotionListener(mouse);
	}
	
	// ------------------------------------------------------------------ GameView (called from the game thread)
	
	public void refresh() {
		SwingUtilities.invokeLater(() -> repaint());
	}
	
	public int askInt(String kind) {
		if(kind.equals("card")) { // playable cards first, like the sort in Player
			Player current = Game.state.getCurrentPlayer();
			current.sortHand(Game.state.getCurrentCard());
		}
		SwingUtilities.invokeLater(() -> beginPrompt(kind));
		while(true) {
			try {
				return answers.take();
			} catch (InterruptedException e) {
				// keep waiting
			}
		}
	}
	
	public void event(String text) {
		SwingUtilities.invokeLater(() -> {
			events.add(text.replace("NONE ", "")); // "NONE WILDFOUR" reads better as "WILDFOUR"
			while(events.size() > 6)
				events.remove(0);
			repaint();
		});
	}
	
	public void status(String text) {
		SwingUtilities.invokeLater(() -> {
			statusText = text;
			repaint();
		});
	}
	
	public void roundOver(Player w, int gained) {
		SwingUtilities.invokeLater(() -> {
			roundWinner = w;
			roundGained = gained;
			prompt = null;
			repaint();
		});
		while(true) { // wait for "Next round"
			try {
				continueQueue.take();
				return;
			} catch (InterruptedException e) {
				// keep waiting
			}
		}
	}
	
	public void gameOver(Player w) {
		SwingUtilities.invokeLater(() -> {
			winner = w;
			prompt = null;
			repaint();
		});
	}
	
	// ------------------------------------------------------------------ input (EDT)
	
	private void beginPrompt(String kind) {
		Player current = Game.state.getCurrentPlayer();
		if(current.getPlayerType() == PlayerType.human) {
			if(humanCount > 1 && current != viewer)
				covered = true;
			viewer = current;
		}
		notice = "";
		hover = -1;
		prompt = kind;
		repaint();
	}
	
	private void submit(int value) {
		prompt = null;
		hover = -1;
		notice = "";
		answers.offer(value);
		repaint();
	}
	
	private boolean canClickCards() {
		return prompt != null && prompt.equals("card") && !covered && winner == null && roundWinner == null && Game.state != null && Game.state.getCurrentPlayer() == viewer;
	}
	
	private void updateHover(Point p) {
		int found = -1;
		if(canClickCards()) {
			for(int i = cardRects.size() - 1; i >= 0; i--) {
				if(cardRects.get(i).contains(p)) {
					found = i;
					break;
				}
			}
		}
		boolean overButton = canClickCards() && drawRect.contains(p) || quitButton.contains(p) || (covered && coverButton.contains(p))
				|| (winner != null && backButton.contains(p)) || (roundWinner != null && nextButton.contains(p)) || (prompt != null && prompt.equals("color") && overColour(p) >= 0);
		setCursor(Cursor.getPredefinedCursor(found >= 0 || overButton ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR));
		int colour = prompt != null && prompt.equals("color") ? overColour(p) : -1;
		if(found != hover || colour != hoverColour) {
			hover = found;
			hoverColour = colour;
			repaint();
		}
	}
	
	private int overColour(Point p) {
		for(int i = 0; i < 4; i++)
			if(colourRects[i].contains(p))
				return i;
		return -1;
	}
	
	private void click(Point p) {
		if(winner != null) {
			if(backButton.contains(p))
				backToMenu.run();
			return;
		}
		if(roundWinner != null) {
			if(nextButton.contains(p)) {
				roundWinner = null;
				continueQueue.offer(1);
				repaint();
			}
			return;
		}
		if(quitButton.contains(p)) {
			int answer = JOptionPane.showConfirmDialog(this, "Leave this game? Nothing is saved for an unfinished game.", "Quit game", JOptionPane.YES_NO_OPTION);
			if(answer == JOptionPane.YES_OPTION)
				backToMenu.run();
			return;
		}
		if(covered) {
			if(coverButton.contains(p)) {
				covered = false;
				repaint();
			}
			return;
		}
		if(prompt == null || Game.state == null)
			return;
		if(prompt.equals("color")) {
			int c = overColour(p);
			if(c >= 0)
				submit(c + 1);
		} else if(canClickCards()) {
			for(int i = cardRects.size() - 1; i >= 0; i--) {
				if(cardRects.get(i).contains(p)) {
					if(shownHand.get(i).canPlayOn(Game.state.getCurrentCard()))
						submit(i + 1);
					else {
						notice = "That card can't be played on this one.";
						repaint();
					}
					return;
				}
			}
			if(drawRect.contains(p))
				submit(0);
		}
	}
	
	// ------------------------------------------------------------------ painting
	
	protected void paintComponent(Graphics g0) {
		super.paintComponent(g0);
		Graphics2D g = (Graphics2D) g0.create();
		g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
		int w = getWidth(), h = getHeight();
		CardPainter.paintFelt(g, w, h);
		try {
			GameState st = Game.state;
			if(st == null || st.getNumPlayers() != players) {
				CardPainter.drawText(g, statusText.isEmpty() ? "Starting game..." : statusText, w / 2.0, h / 2.0, 26, java.awt.Color.WHITE, false);
			} else {
				paintGame(g, st, w, h);
			}
		} catch (RuntimeException e) {
			// the game thread changed something while we were drawing; just draw again
			javax.swing.Timer t = new javax.swing.Timer(30, ev -> repaint());
			t.setRepeats(false);
			t.start();
		}
		g.dispose();
	}
	
	private void paintGame(Graphics2D g, GameState st, int w, int h) {
		Player cur = st.getCurrentPlayer();
		Card top = st.getCurrentCard();
		
		// size of cards depends on the window height
		int cardH = Math.max(100, Math.min(170, (int) (h * 0.24)));
		int cardW = (int) (cardH * 0.70);
		
		paintPlayerChips(g, st, w, cur);
		
		// quit button
		quitButton = new Rectangle(w - 118, h - 40, 104, 28);
		paintButton(g, quitButton, "Quit game", false);
		
		// middle of the table
		int chipsBottom = 100;
		int handTop = h - cardH - 84;
		int cy = (chipsBottom + handTop) / 2 - 10;
		int cx = w / 2;
		int pileX = cx - cardW - 36, topX = cx + 36, cardY = cy - cardH / 2;
		
		drawRect = new Rectangle(pileX, cardY, cardW, cardH);
		CardPainter.drawBack(g, pileX, cardY, cardW, cardH);
		boolean myTurn = canClickCards();
		if(myTurn)
			CardPainter.glow(g, pileX, cardY, cardW, cardH, new java.awt.Color(0xFFE066));
		boolean canPass = Game.state.getRules().getDrawThenPlay() && Game.state.getDrawnThisTurn();
		CardPainter.drawText(g, canPass ? "PASS" : "DRAW", pileX + cardW / 2.0, cardY + cardH + 16, 14, java.awt.Color.WHITE, false);
		
		// the colour ring around the top card shows the current colour (also after a wild)
		java.awt.Color ring = CardPainter.awt(top.getColor());
		if(top.getColor() != Color.NONE) {
			g.setColor(ring);
			g.setStroke(new BasicStroke(8f));
			g.drawRoundRect(topX - 9, cardY - 9, cardW + 18, cardH + 18, 26, 26);
			g.setStroke(new BasicStroke(1f));
		}
		CardPainter.drawCard(g, top, topX, cardY, cardW, cardH);
		String colourText = top.getColor() == Color.NONE ? "Colour: any" : "Colour: " + top.getColor();
		CardPainter.drawText(g, colourText, topX + cardW / 2.0, cardY + cardH + 22, 14, java.awt.Color.WHITE, false);
		
		// direction and message
		g.setFont(new Font("SansSerif", Font.PLAIN, 14));
		g.setColor(new java.awt.Color(255, 255, 255, 200));
		String dir = "Direction: " + (st.getReverse() ? "reversed" : "forward");
		g.drawString(dir, w - 20 - g.getFontMetrics().stringWidth(dir), 124);
		if((st.getPointsTarget() > 0 || st.getRoundsLimit() > 0) && !st.getMatchOver()) {
			String round = "Round " + (st.getRoundsPlayed() + 1) + (st.getRoundsLimit() > 0 ? " of " + st.getRoundsLimit() : "");
			if(st.getRoundsLimit() > 0 && st.getRoundsPlayed() >= st.getRoundsLimit())
				round = "Tiebreaker round";
			g.drawString(round, w - 20 - g.getFontMetrics().stringWidth(round), 144);
		}
		
		String message = statusText;
		if(winner != null)
			message = "";
		else if(prompt != null && prompt.equals("color"))
			message = "";
		else if(myTurn)
			message = cur.getName() + ", your turn: click a highlighted card, or the pile to " + (canPass ? "pass" : "draw");
		else if(cur.getPlayerType() == PlayerType.Claude)
			message = "Waiting for Claude...";
		if(!notice.isEmpty())
			message = notice;
		CardPainter.drawText(g, message, cx, cardY + cardH + 52, 18, java.awt.Color.WHITE, false);
		
		// recent events on the left
		g.setFont(new Font("SansSerif", Font.PLAIN, 13));
		int ey = 124;
		for(int i = 0; i < events.size(); i++) {
			g.setColor(new java.awt.Color(255, 255, 255, 110 + 20 * i));
			g.drawString(events.get(i), 20, ey + i * 18);
		}
		
		paintHand(g, st, top, w, h, cardW, cardH, myTurn);
		
		if(prompt != null && prompt.equals("color") && !covered && winner == null)
			paintColourPicker(g, w, h);
		if(covered && winner == null)
			paintCover(g, w, h, cur);
		if(roundWinner != null && winner == null)
			paintRoundOver(g, st, w, h);
		if(winner != null)
			paintWinner(g, w, h);
	}
	
	private void paintPlayerChips(Graphics2D g, GameState st, int w, Player cur) {
		int n = players.length;
		int chipW = Math.min(240, (w - 60) / n - 10);
		int total = n * chipW + (n - 1) * 10;
		int x = (w - total) / 2;
		for(int i = 0; i < n; i++) {
			Player p = players[i];
			boolean active = p == cur && winner == null;
			g.setColor(new java.awt.Color(0, 0, 0, active ? 150 : 95));
			g.fillRoundRect(x, 14, chipW, 70, 18, 18);
			if(active) {
				g.setColor(new java.awt.Color(0xFFE066));
				g.setStroke(new BasicStroke(3f));
				g.drawRoundRect(x, 14, chipW, 70, 18, 18);
				g.setStroke(new BasicStroke(1f));
			}
			g.setColor(java.awt.Color.WHITE);
			g.setFont(new Font("SansSerif", Font.BOLD, 17));
			String name = p.getName() + (p.getPlayerType() == PlayerType.Claude ? " (AI)" : "");
			g.drawString(clip(g, name, chipW - 20), x + 12, 38);
			g.setFont(new Font("SansSerif", Font.PLAIN, 13));
			int cards = p.getHand().size();
			String stats;
			if(st.getPointsTarget() > 0)
				stats = "Score " + p.getMatchPoints() + " / " + st.getPointsTarget();
			else if(st.getRoundsLimit() > 0)
				stats = "Score " + p.getMatchPoints();
			else
				stats = "Wins " + p.getWins() + "   Pts " + p.getPoints();
			g.drawString(cards + (cards == 1 ? " card" : " cards") + "   " + stats, x + 12, 60);
			if(cards == 1) {
				g.setFont(new Font("SansSerif", Font.BOLD, 14));
				g.setColor(new java.awt.Color(0xFF5A4D));
				String uno = "UNO!";
				g.drawString(uno, x + chipW - 12 - g.getFontMetrics().stringWidth(uno), 38);
			}
			x += chipW + 10;
		}
	}
	
	private void paintHand(Graphics2D g, GameState st, Card top, int w, int h, int cardW, int cardH, boolean myTurn) {
		cardRects.clear();
		shownHand = new ArrayList<Card>();
		if(covered || viewer == null)
			return;
		shownHand = new ArrayList<Card>(viewer.getHand());
		int n = shownHand.size();
		if(n == 0)
			return;
		int avail = w - 120;
		int step = n == 1 ? 0 : Math.min(cardW + 12, (avail - cardW) / (n - 1));
		int startX = (w - (step * (n - 1) + cardW)) / 2;
		int baseY = h - cardH - 52;
		for(int i = 0; i < n; i++)
			cardRects.add(new Rectangle(startX + i * step, baseY - 24, i == n - 1 ? cardW : Math.max(step, 8), cardH + 24));
		// the last card is fully clickable, the others only where they aren't covered by the next one
		CardPainter.drawText(g, viewer.getName() + "'s hand", w / 2.0, baseY - 34, 15, new java.awt.Color(255, 255, 255, 190), false);
		for(int i = 0; i < n; i++) {
			if(!(myTurn && i == hover))
				paintHandCard(g, i, startX + i * step, baseY, cardW, cardH, top, myTurn);
		}
		if(myTurn && hover >= 0 && hover < n) // the hovered card is drawn last so it sits on top
			paintHandCard(g, hover, startX + hover * step, baseY, cardW, cardH, top, myTurn);
	}
	
	// one card of the hand: highlighted if it can be played, dimmed if not, lifted when the mouse is over it
	private void paintHandCard(Graphics2D g, int i, int x, int baseY, int cardW, int cardH, Card top, boolean myTurn) {
		Card c = shownHand.get(i);
		boolean playable = c.canPlayOn(top);
		int y = baseY;
		if(myTurn && playable)
			y -= 14;
		if(myTurn && i == hover)
			y -= 14;
		CardPainter.drawCard(g, c, x, y, cardW, cardH);
		if(myTurn && playable)
			CardPainter.glow(g, x, y, cardW, cardH, new java.awt.Color(0xFFE066));
		if(myTurn && !playable)
			CardPainter.dim(g, x, y, cardW, cardH);
		if(myTurn && i == hover) {
			g.setColor(java.awt.Color.WHITE);
			g.setStroke(new BasicStroke(3f));
			g.drawRoundRect(x, y, cardW, cardH, (int) (cardW * 0.16), (int) (cardW * 0.16));
			g.setStroke(new BasicStroke(1f));
		}
	}
	
	private void paintColourPicker(Graphics2D g, int w, int h) {
		g.setColor(new java.awt.Color(5, 20, 10, 235));
		g.fillRect(0, 0, w, h);
		CardPainter.drawText(g, "Choose the colour", w / 2.0, h / 2.0 - 110, 28, java.awt.Color.WHITE, true);
		java.awt.Color[] cols = {CardPainter.RED, CardPainter.BLUE, CardPainter.GREEN, CardPainter.YELLOW};
		String[] names = {"Red", "Blue", "Green", "Yellow"};
		int size = 110, gap = 24;
		int startX = (w - (4 * size + 3 * gap)) / 2;
		for(int i = 0; i < 4; i++) {
			int x = startX + i * (size + gap), y = h / 2 - 70;
			colourRects[i] = new Rectangle(x, y, size, size);
			g.setColor(java.awt.Color.WHITE);
			g.fillRoundRect(x - 4, y - 4, size + 8, size + 8, 28, 28);
			g.setColor(cols[i]);
			g.fillRoundRect(x, y, size, size, 24, 24);
			if(i == hoverColour)
				CardPainter.glow(g, x, y, size, size, java.awt.Color.WHITE);
			CardPainter.drawText(g, names[i], x + size / 2.0, y + size + 24, 16, java.awt.Color.WHITE, false);
		}
	}
	private int hoverColour = -1;
	
	private void paintCover(Graphics2D g, int w, int h, Player cur) {
		g.setColor(new java.awt.Color(8, 24, 14, 245));
		g.fillRect(0, 0, w, h);
		Player next = cur.getPlayerType() == PlayerType.human ? cur : viewer;
		CardPainter.drawText(g, "Pass the device to " + next.getName(), w / 2.0, h / 2.0 - 40, 32, java.awt.Color.WHITE, true);
		CardPainter.drawText(g, "Other players look away - your cards are shown next.", w / 2.0, h / 2.0 + 4, 16, new java.awt.Color(255, 255, 255, 190), false);
		coverButton = new Rectangle(w / 2 - 130, h / 2 + 40, 260, 48);
		paintButton(g, coverButton, "I'm " + next.getName() + " - show my cards", true);
	}
	
	private void paintRoundOver(Graphics2D g, GameState st, int w, int h) {
		g.setColor(new java.awt.Color(5, 20, 10, 238));
		g.fillRect(0, 0, w, h);
		CardPainter.drawText(g, roundWinner.getName() + " wins the round!", w / 2.0, h / 2.0 - 170, 40, new java.awt.Color(0xFFE066), true);
		CardPainter.drawText(g, "+" + roundGained + " points", w / 2.0, h / 2.0 - 125, 22, java.awt.Color.WHITE, false);
		String info = "Round " + st.getRoundsPlayed() + (st.getRoundsLimit() > 0 ? " of " + st.getRoundsLimit() : "") + " finished";
		if(st.getRoundsLimit() > 0 && st.getRoundsPlayed() >= st.getRoundsLimit())
			info = "Tied for the lead: one more round decides it";
		CardPainter.drawText(g, info, w / 2.0, h / 2.0 - 95, 16, new java.awt.Color(255, 255, 255, 190), false);
		int tableW = Math.min(420, w - 80);
		int x = (w - tableW) / 2, y = h / 2 - 50;
		g.setFont(new Font("SansSerif", Font.BOLD, 15));
		g.setColor(new java.awt.Color(255, 255, 255, 210));
		g.drawString("Player", x, y);
		String scoreHead = st.getPointsTarget() > 0 ? "Score (target " + st.getPointsTarget() + ")" : "Score";
		g.drawString(scoreHead, x + tableW - g.getFontMetrics().stringWidth(scoreHead), y);
		g.setFont(new Font("SansSerif", Font.PLAIN, 16));
		for(int i = 0; i < players.length; i++) {
			Player p = players[i];
			int ry = y + 32 + i * 30;
			g.setColor(p == roundWinner ? new java.awt.Color(0xFFE066) : java.awt.Color.WHITE);
			g.drawString(clip(g, p.getName(), tableW - 140), x, ry);
			String sc = "" + p.getMatchPoints();
			g.drawString(sc, x + tableW - g.getFontMetrics().stringWidth(sc), ry);
		}
		nextButton = new Rectangle(w / 2 - 110, y + 55 + players.length * 30, 220, 48);
		paintButton(g, nextButton, "Next round", true);
	}
	
	private void paintWinner(Graphics2D g, int w, int h) {
		boolean match = Game.state != null && (Game.state.getPointsTarget() > 0 || Game.state.getRoundsLimit() > 0);
		g.setColor(new java.awt.Color(5, 20, 10, 238));
		g.fillRect(0, 0, w, h);
		CardPainter.drawText(g, winner.getName() + (match ? " wins the match!" : " wins!"), w / 2.0, h / 2.0 - 150, 44, new java.awt.Color(0xFFE066), true);
		int tableW = Math.min(620, w - 80);
		int x = (w - tableW) / 2, y = h / 2 - 105;
		String[] heads = match ? new String[] {"Player", "Match", "Points", "Wins", "Losses", "Games"} : new String[] {"Player", "Points", "Wins", "Losses", "Games"};
		int n = heads.length;
		int[] cols = new int[n];
		for(int i = 1; i < n; i++)
			cols[i] = tableW - 75 - 85 * (n - 1 - i);
		g.setFont(new Font("SansSerif", Font.BOLD, 15));
		g.setColor(new java.awt.Color(255, 255, 255, 210));
		for(int i = 0; i < n; i++)
			g.drawString(heads[i], x + cols[i], y);
		g.setFont(new Font("SansSerif", Font.PLAIN, 16));
		for(int i = 0; i < players.length; i++) {
			Player p = players[i];
			int ry = y + 34 + i * 32;
			g.setColor(p == winner ? new java.awt.Color(0xFFE066) : java.awt.Color.WHITE);
			String[] values = match ? new String[] {p.getName(), "" + p.getMatchPoints(), "" + p.getPoints(), "" + p.getWins(), "" + p.getLosses(), "" + p.getGamesPlayed()}
					: new String[] {p.getName(), "" + p.getPoints(), "" + p.getWins(), "" + p.getLosses(), "" + p.getGamesPlayed()};
			g.drawString(clip(g, values[0], cols[1] - 20), x, ry);
			for(int c = 1; c < n; c++)
				g.drawString(values[c], x + cols[c], ry);
		}
		backButton = new Rectangle(w / 2 - 110, y + 60 + players.length * 32, 220, 48);
		paintButton(g, backButton, "Back to menu", true);
	}
	
	private void paintButton(Graphics2D g, Rectangle r, String text, boolean big) {
		g.setColor(big ? new java.awt.Color(0xFFE066) : new java.awt.Color(0, 0, 0, 120));
		g.fillRoundRect(r.x, r.y, r.width, r.height, 16, 16);
		CardPainter.drawText(g, text, r.x + r.width / 2.0, r.y + r.height / 2.0, big ? 17 : 14,
				big ? new java.awt.Color(0x222222) : java.awt.Color.WHITE, false);
	}
	
	// cuts a long text so it fits in the width
	private String clip(Graphics2D g, String text, int width) {
		FontMetrics fm = g.getFontMetrics();
		if(fm.stringWidth(text) <= width)
			return text;
		while(text.length() > 1 && fm.stringWidth(text + "...") > width)
			text = text.substring(0, text.length() - 1);
		return text + "...";
	}
}
