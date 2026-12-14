// Made by Connor
import java.io.IOException;
import java.util.Scanner;

public class Game {
	// global variable
	static GameState state;
	// the GUI window, or null when playing in the console
	static GameView ui;
	
	// main function to start the program
	public static void main(String[] args) throws IOException{
		// variables
		Scanner input = new Scanner(System.in);
		int num;
		
		// input validation
		do {
			System.out.println("How many players?");
			num = input.nextInt();
			input.nextLine();
			if(num > 4 || num < 2) {
				System.err.println("Error not a valid number");
			}
		}while(num > 4 || num < 2);
		
		// make player array
		Player[] numPlayers = new Player[num];
		String name = "";
		for(int i = 0; i < num; i++) {
			System.out.println("What is player " + (i+1) + "'s Name?");
			name = input.nextLine();
			// CLAUDE-MOD: only one player may be named Claude
			if(ClaudeBridge.isClaudeName(name) && ClaudeBridge.hasClaude(numPlayers)) {
				System.err.println("Only one player can be Claude.");
				i--;
				continue;
			}
			numPlayers[i] = new Player(name);
		}
		startGame(numPlayers, input);
	}
	
	// one round only (the console version)
	public static void startGame(Player[] numPlayers, Scanner input) throws IOException {
		startGame(numPlayers, input, 0, 0);
	}
	
	// sets up the game for these players and plays it; used by the console main and by the GUI
	// pointsTarget: first player to this many points wins the match; roundsLimit: play this many rounds, most points wins
	// when both are 0 the match is one round
	public static void startGame(Player[] numPlayers, Scanner input, int pointsTarget, int roundsLimit) throws IOException {
		state = new GameState(numPlayers, new Card(true));
		state.setPointsTarget(pointsTarget);
		state.setRoundsLimit(roundsLimit);
		// load the saved points and wins for players whose names are already in the save file
		new SaveFile(0, numPlayers, null).readFromFile();
		// load the saved rules settings (if there is no rules file the defaults stay)
		SaveFile.loadRules(state.getRules());
		
		// CLAUDE-MOD: if a player is named Claude, start the MCP server and wait for Claude to connect
		if(ui != null && ClaudeBridge.hasClaude(numPlayers))
			ui.status("Waiting for Claude to connect (http://127.0.0.1:8765/mcp)...");
		ClaudeBridge.startIfNeeded(numPlayers);
		if(ui != null)
			ui.status("");
		int starter = 0;
		do { // one round per loop until the match is over
			// call deal cards
			dealCard();
			// start the round
			playTurn(input);
			if(!state.getMatchOver()) { // empty the hands, the next player in order goes first
				for(int i = 0; i < numPlayers.length; i++)
					numPlayers[i].clearHand();
				starter = (starter + 1) % numPlayers.length;
				state.newRound(new Card(true), starter);
			}
		}while(!state.getMatchOver());
	}
	
	// asks a human for a number: from the GUI if there is one, otherwise from the console
	public static int readHuman(Scanner input, String kind) {
		if(ui != null)
			return ui.askInt(kind);
		return input.nextInt();
	}
	
	// adds 7 cards to all players
	public static void dealCard() {
		for(int i = 0; i < 7; i++) {
			for(int r = 0; r < state.getNumPlayers().length; r++) {
				Player currentPlayer = state.getNumPlayers()[r];
				currentPlayer.drawCard(true);
				//currentPlayer.displayHand();
			}
		}
	}
	
	// main core logic of the entire game
	public static void playTurn(Scanner input)throws IOException {
		int curCard;
		int num;
		boolean passed;
		boolean lastTurnPassed = false;
		do { // to keep the game going until its over
			// apply the card effect
			passed = false;
			state.setDrawnThisTurn(false);
			if(!lastTurnPassed) { // if the turn wasn't passed then apply everything
				if(state.getFirstTurn()) { // if first turn then do check for the card being 0-9
					switch(state.getCurrentCard().getType()) {
					case PLUSTWO -> plusTwo();
					case SKIP -> skipTurn();
					case REVERSE -> reverse();
					case WILD -> wild(input);
					case WILDFOUR -> wildFour(input);
					}
					state.setFirstTurn(false);
				} else { // if not first turn then do
					switch(state.getCurrentCard().getType()) {
					case ZERO,ONE,TWO,THREE,FOUR,FIVE,SIX,SEVEN,EIGHT,NINE -> state.nextPlayer();
					case PLUSTWO -> plusTwo();
					case SKIP -> skipTurn();
					case REVERSE -> reverse();
					case WILD -> wild(input);
					case WILDFOUR -> wildFour(input);
					}
				}
			} else {
				lastTurnPassed = false;
			}

			Player currentPlayer = state.getCurrentPlayer();
			
			// ask the current player what they want to do
			do { // more input validation
				ClaudeBridge.update(); // CLAUDE-MOD
				if(ui != null)
					ui.refresh();
				System.out.println("Current Player: " + currentPlayer.getName());
				do { // input validation
					do { // do this again if num 0 which is to draw a card
						System.out.println("Color is: " + state.getCurrentCard().getColor());
						System.out.println("Last played card is: " + state.getCurrentCard().getType());
						if(!ClaudeBridge.isClaude(currentPlayer)) // CLAUDE-MOD: don't show Claude's hand on the shared screen
							currentPlayer.displayHand();
						if(!ClaudeBridge.isClaude(currentPlayer)) // CLAUDE-MOD
							System.out.println("Pick a card to be played 1-" + currentPlayer.getHand().size() + " or 0 to draw a card");
						num = ClaudeBridge.readInt(input, "card"); // CLAUDE-MOD (was input.nextInt())
						if(num == 0) {
							if(state.getRules().getDrawThenPlay()) {
								if(state.getDrawnThisTurn()) {
									passed = true;
								} else {
									state.setDrawnThisTurn(true);
									currentPlayer.drawCard(true);
									ClaudeBridge.log(currentPlayer.getName() + " drew a card"); // CLAUDE-MOD
									if(state.getRules().getForcedPlay() && currentPlayer.getHand().get(currentPlayer.getHand().size()-1).canPlayOn(state.getCurrentCard())) {
										num = currentPlayer.getHand().size();
										if(!ClaudeBridge.isClaude(currentPlayer))
											System.out.println("You got a matching card playing it now");
									} else if(currentPlayer.getPlayableCards(state.getCurrentCard()).size() == 0) {
										passed = true;
									}
								}
								
							} else {
								state.setDrawnThisTurn(true);
								currentPlayer.drawCard(true);
								ClaudeBridge.log(currentPlayer.getName() + " drew a card"); // CLAUDE-MOD
							}
						} 
					}while (num == 0 && !passed);
				}while((num < 1 || num > currentPlayer.getHand().size()) && !passed);
				curCard = num-1;
			}while(!passed && !validCard(curCard));
			
			// if the user passed skip
			if(passed) {
				state.nextPlayer();
				lastTurnPassed = true;
				continue;
			}

			// redundant but whatever
			if(validCard(curCard)) {
				state.setCurrentCard(currentPlayer.getHand().get(curCard)); // set current card to what the user selected
				ClaudeBridge.log(currentPlayer.getName() + " played " + state.getCurrentCard().getColor() + " " + state.getCurrentCard().getType()); // CLAUDE-MOD
				currentPlayer.getHand().remove(curCard); // remove selected card
			}
			// check if player has uno and if they won
			isUno();
			gameOver();
		}while(!state.getIsOver());
		
		
	}
	
	// checks if the card the user choose can be played
	public static boolean validCard(int selectedCard) {
		return state.getCurrentPlayer().getHand().get(selectedCard).canPlayOn(state.getCurrentCard());
	}
	
	// adds two cards to the next player
	public static void plusTwo() {
		if(!state.getFirstTurn()) {// don't do this on first turn since we want player 1 to be affected by the plus 2 card
			state.nextPlayer();

		}
			
		state.getCurrentPlayer().drawCard(true);
		state.getCurrentPlayer().drawCard(true);
		ClaudeBridge.log(state.getCurrentPlayer().getName() + " drew 2 cards and loses their turn"); // CLAUDE-MOD
		state.nextPlayer(); // swap to the next player
	}
	
	// skips the next players turn
	public static void skipTurn() {
		state.nextPlayer(); // set to the skipped person
		ClaudeBridge.log(state.getCurrentPlayer().getName() + " was skipped"); // CLAUDE-MOD
		if(!state.getFirstTurn()) {// set to the person after the skipped person if its not first turn
			state.nextPlayer();
		}
			
	}
	
	// reverses the order we choose next player
	public static void reverse() {
		ClaudeBridge.log("Direction reversed"); // CLAUDE-MOD
		if(state.getReverse()) {
			state.setReverse(false);
			state.nextPlayer();
			
		} else {
			state.setReverse(true);
			state.nextPlayer();
		}
		if(state.getNumPlayers().length == 2 && !state.getFirstTurn()) { // 2 players: reverse acts like a skip
			state.nextPlayer();
		}
		
		
	}
	
	// simply prompts the player to choose a color
	public static void wild(Scanner input) {
		int wildColor = 0; 
		do { // input validation
			if(state.getFirstTurn()) { // if its the first turn then we need to display this so they know its their turn
				System.out.println("Current Player: " + state.getCurrentPlayer().getName());
				System.out.println("Color is: " + state.getCurrentCard().getColor());
				System.out.println("Last played card is: " + state.getCurrentCard().getType());
			}
			System.out.println("What color do you want to set the table?");
			System.out.println("Choices:\n"
					+ "1 for RED \n"
					+ "2 for BLUE\n"
					+ "3 for GREEN\n"
					+ "4 for YELLOW");
			wildColor = ClaudeBridge.readInt(input, "color"); // CLAUDE-MOD (was input.nextInt())
			if(wildColor < 1 || wildColor > 4) {
				System.err.println("Error: Invalid input");
			}
		}while(wildColor < 1 || wildColor > 4);
		ClaudeBridge.log(state.getCurrentPlayer().getName() + " chose " + ClaudeBridge.colorName(wildColor)); // CLAUDE-MOD
		
		switch(wildColor) { // set the color base off of user input
		case 1:
			state.getCurrentCard().setColor(Color.RED);
			break;
		case 2:
			state.getCurrentCard().setColor(Color.BLUE);
			break;
		case 3:
			state.getCurrentCard().setColor(Color.GREEN);
			break;
		case 4:
			state.getCurrentCard().setColor(Color.YELLOW);
			break;
		}
		if(!state.getFirstTurn()) // change who the current player is when not the first turn
			state.nextPlayer();
		
	}
	
	// similar to wild function but we add four to the current player if its the first turn otherwise we ask the color then add 4 cards to the next player
	public static void wildFour(Scanner input) {
		int wildColor = 0; 
		if(state.getFirstTurn())  { // if first turn add 4 cards to player 1 and go to player 2 to choose the color
			System.out.println("Current Player: " + state.getCurrentPlayer().getName());
			System.out.println("Color is: " + state.getCurrentCard().getColor());
			System.out.println("Last played card is: " + state.getCurrentCard().getType());
			state.getCurrentPlayer().drawCard(true);
			state.getCurrentPlayer().drawCard(true);
			state.getCurrentPlayer().drawCard(true);
			state.getCurrentPlayer().drawCard(true);
			System.out.println(state.getCurrentPlayer().getName() + " You drew 4 cards skipping your turn");
			ClaudeBridge.log(state.getCurrentPlayer().getName() + " drew 4 cards and loses their turn"); // CLAUDE-MOD
			state.nextPlayer();
			do {
				
				System.out.println("What color do you want to set the table?");
				System.out.println("Choices:\n"
						+ "1 for RED \n "
						+ "2 for BLUE\n "
						+ "3 for GREEN\n "
						+ "4 for YELLOW");
				wildColor = ClaudeBridge.readInt(input, "color"); // CLAUDE-MOD (was input.nextInt())
				if(wildColor < 1 || wildColor > 4) {
					System.err.println("Error: Invalid input");
				}
			}while(wildColor < 1 || wildColor > 4);
			ClaudeBridge.log(state.getCurrentPlayer().getName() + " chose " + ClaudeBridge.colorName(wildColor)); // CLAUDE-MOD
			
			switch(wildColor) {
			case 1:
				state.getCurrentCard().setColor(Color.RED);
				break;
			case 2:
				state.getCurrentCard().setColor(Color.BLUE);
				break;
			case 3:
				state.getCurrentCard().setColor(Color.GREEN);
				break;
			case 4:
				state.getCurrentCard().setColor(Color.YELLOW);
				break;
			}
		} else { // if not first turn then ask for the color then add for to the next player
			do {
				System.out.println("What color do you want to set the table?");
				System.out.println("Choices:\n"
						+ "1 for RED \n "
						+ "2 for BLUE\n "
						+ "3 for GREEN\n "
						+ "4 for YELLOW");
				wildColor = ClaudeBridge.readInt(input, "color"); // CLAUDE-MOD (was input.nextInt())
				if(wildColor < 1 || wildColor > 4) {
					System.err.println("Error: Invalid input");
				}
			}while(wildColor < 1 || wildColor > 4);
			ClaudeBridge.log(state.getCurrentPlayer().getName() + " chose " + ClaudeBridge.colorName(wildColor)); // CLAUDE-MOD
			
			switch(wildColor) {
			case 1:
				state.getCurrentCard().setColor(Color.RED);
				break;
			case 2:
				state.getCurrentCard().setColor(Color.BLUE);
				break;
			case 3:
				state.getCurrentCard().setColor(Color.GREEN);
				break;
			case 4:
				state.getCurrentCard().setColor(Color.YELLOW);
				break;
			}
			state.nextPlayer();
			state.getCurrentPlayer().drawCard(true);
			state.getCurrentPlayer().drawCard(true);
			state.getCurrentPlayer().drawCard(true);
			state.getCurrentPlayer().drawCard(true);
			System.out.println(state.getCurrentPlayer().getName() + " You drew 4 cards skipping your turn");
			ClaudeBridge.log(state.getCurrentPlayer().getName() + " drew 4 cards and loses their turn"); // CLAUDE-MOD
			state.nextPlayer();
		}
		
	}
	
	// checks if the player has uno and notifies everyone
	public static void isUno() {
		if(state.getCurrentPlayer().hasUno())
			System.out.println("Player: " + state.getCurrentPlayer().getName() + " has UNO!");
	}
	
	// ends the round, and the match too if the match is finished (one round, points target reached, or all rounds played)
	public static void gameOver() throws IOException{
		SaveFile file;
		Player winner = state.getCurrentPlayer(); // the winner of this round
		if(winner.getHand().size() == 0) {
			int gained = gameResult();
			winner.addPoints(gained);
			winner.addMatchPoints(gained);
			state.setIsOver(true);
			state.setRoundsPlayed(state.getRoundsPlayed() + 1);
			
			// who won the match, null if it goes on
			Player matchWinner = null;
			if(state.getPointsTarget() <= 0 && state.getRoundsLimit() <= 0) // one round only
				matchWinner = winner;
			else if(state.getPointsTarget() > 0) { // first to the target
				if(winner.getMatchPoints() >= state.getPointsTarget())
					matchWinner = winner;
			} else if(state.getRoundsPlayed() >= state.getRoundsLimit()) // all rounds played, most points wins (null if tied, then another round decides)
				matchWinner = matchLeader();
			
			if(matchWinner != null) {
				matchWinner.addWins();
				for(int i = 0; i < state.getNumPlayers().length; i++) { // everyone played a match, everyone but the winner lost it
					state.getNumPlayers()[i].addGamesPlayed();
					if(state.getNumPlayers()[i] != matchWinner)
						state.getNumPlayers()[i].addLosses();
				}
				state.setMatchOver(true);
			}
			file = new SaveFile(winner.getPoints(), state.getNumPlayers(), winner);
			file.saveToFile();
			if(matchWinner != null) {
				System.out.println("GAME OVER!");
				System.out.println("Player: " + matchWinner.getName() + " WON!");
				if(ui != null)
					ui.gameOver(matchWinner);
				ClaudeBridge.gameOver(matchWinner.getName()); // CLAUDE-MOD
			} else {
				System.out.println("ROUND OVER! Player: " + winner.getName() + " won the round and got " + gained + " points");
				ClaudeBridge.log(winner.getName() + " won the round (+" + gained + " points)"); // CLAUDE-MOD
				if(ui != null)
					ui.roundOver(winner, gained);
			}
		}
	}
	
	// the player with the most points in this match, or null if two or more players are tied for the most
	public static Player matchLeader() {
		Player best = null;
		boolean tie = false;
		for(int i = 0; i < state.getNumPlayers().length; i++) {
			Player p = state.getNumPlayers()[i];
			if(best == null || p.getMatchPoints() > best.getMatchPoints()) {
				best = p;
				tie = false;
			} else if(p.getMatchPoints() == best.getMatchPoints()) {
				tie = true;
			}
		}
		if(tie)
			return null;
		return best;
	}
	
	// gets the points from all the other players who have cards
	public static int gameResult() {
		int pts = 0;
		for (int i = 0; i< state.getNumPlayers().length; i++) {
			if(state.getCurrentPlayer().getName() == state.getNumPlayers()[i].getName())
				continue;
			else {
				for(int j = 0;  j < state.getNumPlayers()[i].getHand().size(); j++) {
					pts += state.getNumPlayers()[i].getHand().get(j).getpts();
				}
			}
				
		}
		return pts;
	}
}
