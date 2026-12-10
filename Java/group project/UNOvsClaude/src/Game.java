// Made by Connor
import java.util.Scanner;
import java.io.*;

public class Game {
	static boolean g_reverse = false;
	static boolean g_isOver = false;
	static boolean g_firstTurn = true;
	static int g_playerIndex = 0;
	public static void main(String[] args) {
		Scanner input = new Scanner(System.in);
		Player currentPlayer;
		Card currentCard = new Card(true);
		int num;
		do {
			System.out.println("How many players?");
			num = input.nextInt();
			input.nextLine();
			if(num > 4 || num < 2) {
				System.err.println("Error not a valid number");
			}
		}while(num > 4 || num < 2);
		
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
		// CLAUDE-MOD: if a player is named Claude, start the MCP server and wait for Claude to connect
		ClaudeBridge.startIfNeeded(numPlayers);
		// set to the first player
		currentPlayer = numPlayers[g_playerIndex];
		// call deal cards
		dealCard(numPlayers, currentPlayer);
		
		playTurn(numPlayers, currentPlayer, input, currentCard);
	}
	
	public static void dealCard(Player[] numPlayers, Player currentPlayer) {
		for(int i = 0; i < 7; i++) {
			for(int r = 0; r < numPlayers.length; r++) {
				currentPlayer = numPlayers[r];
				currentPlayer.drawCard(true);
				//currentPlayer.displayHand();
			}
		}
	}
	
	public static void playTurn(Player[] numPlayers, Player currentPlayer, Scanner input, Card currentCard) {
		int curCard;
		int num;
		do {
			// apply the card effect
			if(g_firstTurn) { // if first turn then do check for the card being 0-9
				switch(currentCard.getType()) {
				case PLUSTWO -> currentPlayer = plusTwo(numPlayers,currentPlayer);
				case SKIP -> currentPlayer = skipTurn(numPlayers,currentPlayer);
				case REVERSE -> currentPlayer = reverse(numPlayers,currentPlayer);
				case WILD -> currentPlayer = wild(numPlayers, currentPlayer, currentCard, input);
				case WILDFOUR -> currentPlayer = wildFour(numPlayers, currentPlayer, currentCard, input);
				}
				g_firstTurn = false;
			} else { // if not first turn then do
				switch(currentCard.getType()) {
				case ZERO,ONE,TWO,THREE,FOUR,FIVE,SIX,SEVEN,EIGHT,NINE -> currentPlayer = nextPlayer(numPlayers, currentPlayer);
				case PLUSTWO -> currentPlayer = plusTwo(numPlayers,currentPlayer);
				case SKIP -> currentPlayer = skipTurn(numPlayers,currentPlayer);
				case REVERSE -> currentPlayer = reverse(numPlayers,currentPlayer);
				case WILD -> currentPlayer = wild(numPlayers, currentPlayer, currentCard, input);
				case WILDFOUR -> currentPlayer = wildFour(numPlayers, currentPlayer, currentCard, input);
				}
			}
			
			// ask the current player what they want to do
			do {
				ClaudeBridge.update(numPlayers, currentPlayer, currentCard, g_reverse); // CLAUDE-MOD
				System.out.println("Current Player: " + currentPlayer.getName());
				System.out.println("Color is: " + currentCard.getColor());
				System.out.println("Last played card is: " + currentCard.getType());
				if(!ClaudeBridge.isClaude(currentPlayer)) // CLAUDE-MOD: don't show Claude's hand on the shared screen
					currentPlayer.displayHand();
				do {
					do {
						if(!ClaudeBridge.isClaude(currentPlayer)) // CLAUDE-MOD
							System.out.println("Pick a card to be played 1-" + currentPlayer.getHand().size() + " or 0 to draw a card");
						num = ClaudeBridge.readInt(numPlayers, currentPlayer, currentCard, g_reverse, input, "card"); // CLAUDE-MOD (was input.nextInt())
						if(num == 0) {
							currentPlayer.drawCard(true);
							ClaudeBridge.log(currentPlayer.getName() + " drew a card"); // CLAUDE-MOD
						}
						
					}while (num == 0);
				}while(num < 1 || num > currentPlayer.getHand().size());
				curCard = num-1;
			}while(!validCard(numPlayers,currentPlayer,currentCard,curCard));
			
			if(validCard(numPlayers,currentPlayer,currentCard,curCard)) {
				currentCard = currentPlayer.getHand().get(curCard);
				ClaudeBridge.log(currentPlayer.getName() + " played " + currentCard.getColor() + " " + currentCard.getType()); // CLAUDE-MOD
				currentPlayer.getHand().remove(curCard);
			}
			isUno(numPlayers,currentPlayer,currentCard);
			gameOver(numPlayers, currentPlayer, currentCard);
		}while(!g_isOver);
		
		
	}
	
	public static Player nextPlayer(Player[] numPlayers, Player currentPlayer) {
		if(!g_reverse) {
			g_playerIndex = (g_playerIndex+1)%numPlayers.length;
		} else {
			g_playerIndex = (g_playerIndex-1+numPlayers.length)%numPlayers.length;
		}
		
		currentPlayer = numPlayers[g_playerIndex];
		return currentPlayer;
	}
	
	public static boolean validCard(Player[] numPlayers, Player currentPlayer, Card currentCard,int selectedCard) {
		if(currentPlayer.getHand().get(selectedCard).getColor() == currentCard.getColor() 
			&& (currentPlayer.getHand().get(selectedCard).getType() != CardType.WILD || 
			currentPlayer.getHand().get(selectedCard).getType() != CardType.WILDFOUR)) {
			return true;
		} else if(currentPlayer.getHand().get(selectedCard).getType() == CardType.WILD || currentPlayer.getHand().get(selectedCard).getType() == CardType.WILDFOUR) {
			return true;
		} else if(currentPlayer.getHand().get(selectedCard).getType() == currentCard.getType()) {
			return true;
		} else {
			return false;
		}
	}
	
	public static Player plusTwo(Player[] numPlayers, Player currentPlayer) {
		if(!g_firstTurn)
			currentPlayer = nextPlayer(numPlayers, currentPlayer);
		currentPlayer.drawCard(true);
		currentPlayer.drawCard(true);
		ClaudeBridge.log(currentPlayer.getName() + " drew 2 cards and loses their turn"); // CLAUDE-MOD
		currentPlayer = nextPlayer(numPlayers,currentPlayer);
		return currentPlayer;
	}
	
	
	public static Player skipTurn(Player[] numPlayers, Player currentPlayer) {
		currentPlayer = nextPlayer(numPlayers,currentPlayer); // set to the skipped person
		ClaudeBridge.log(currentPlayer.getName() + " was skipped"); // CLAUDE-MOD
		if(!g_firstTurn)
			currentPlayer = nextPlayer(numPlayers,currentPlayer); // set to the person after the skipped person
		return currentPlayer;
	}
	
	public static Player reverse(Player[] numPlayers, Player currentPlayer) {
		ClaudeBridge.log("Direction reversed"); // CLAUDE-MOD
		if(g_reverse) {
			g_reverse = false;
			currentPlayer = nextPlayer(numPlayers,currentPlayer);
		} else {
			g_reverse = true;
			currentPlayer = nextPlayer(numPlayers,currentPlayer);
		}
		
		return currentPlayer;
		
	}
	
	public static Player wild(Player[] numPlayers, Player currentPlayer, Card currentCard, Scanner input) {
		int wildColor = 0; 
		do {
			if(g_firstTurn) {
				System.out.println("Current Player: " + currentPlayer.getName());
				System.out.println("Color is: " + currentCard.getColor());
				System.out.println("Last played card is: " + currentCard.getType());
			}
			System.out.println("What color do you want to set the table?");
			System.out.println("Choices:\n "
					+ "1 for RED \n "
					+ "2 for BLUE\n "
					+ "3 for GREEN\n "
					+ "4 for YELLOW");
			wildColor = ClaudeBridge.readInt(numPlayers, currentPlayer, currentCard, g_reverse, input, "color"); // CLAUDE-MOD (was input.nextInt())
			if(wildColor < 1 || wildColor > 4) {
				System.err.println("Error: Invalid input");
			}
		}while(wildColor < 1 || wildColor > 4);
		ClaudeBridge.log(currentPlayer.getName() + " chose " + ClaudeBridge.colorName(wildColor)); // CLAUDE-MOD
		switch(wildColor) {
		case 1:
			currentCard.setColor(Color.RED);
			break;
		case 2:
			currentCard.setColor(Color.BLUE);
			break;
		case 3:
			currentCard.setColor(Color.GREEN);
			break;
		case 4:
			currentCard.setColor(Color.YELLOW);
			break;
		}
		if(g_firstTurn)
			return currentPlayer;
		else
			return currentPlayer = nextPlayer(numPlayers,currentPlayer);
		
	}
	
	public static Player wildFour(Player[] numPlayers, Player currentPlayer, Card currentCard,Scanner input) {
		int wildColor = 0; 
		if(g_firstTurn) {
			System.out.println("Current Player: " + currentPlayer.getName());
			System.out.println("Color is: " + currentCard.getColor());
			System.out.println("Last played card is: " + currentCard.getType());
			currentPlayer.drawCard(true);
			currentPlayer.drawCard(true);
			currentPlayer.drawCard(true);
			currentPlayer.drawCard(true);
			System.out.println(currentPlayer.getName() + "You drew 4 cards skipping your turn");
			ClaudeBridge.log(currentPlayer.getName() + " drew 4 cards and loses their turn"); // CLAUDE-MOD
			currentPlayer = nextPlayer(numPlayers, currentPlayer);
			do {
				
				System.out.println("What color do you want to set the table?");
				System.out.println("Choices:\n"
						+ "1 for RED \n "
						+ "2 for BLUE\n "
						+ "3 for GREEN\n "
						+ "4 for YELLOW");
				wildColor = ClaudeBridge.readInt(numPlayers, currentPlayer, currentCard, g_reverse, input, "color"); // CLAUDE-MOD (was input.nextInt())
				if(wildColor < 1 || wildColor > 4) {
					System.err.println("Error: Invalid input");
				}
			}while(wildColor < 1 || wildColor > 4);
			ClaudeBridge.log(currentPlayer.getName() + " chose " + ClaudeBridge.colorName(wildColor)); // CLAUDE-MOD
			switch(wildColor) {
			case 1:
				currentCard.setColor(Color.RED);
				break;
			case 2:
				currentCard.setColor(Color.BLUE);
				break;
			case 3:
				currentCard.setColor(Color.GREEN);
				break;
			case 4:
				currentCard.setColor(Color.YELLOW);
				break;
			}
		} else {
			do {
				
				System.out.println("What color do you want to set the table?");
				System.out.println("Choices:\n"
						+ "1 for RED \n "
						+ "2 for BLUE\n "
						+ "3 for GREEN\n "
						+ "4 for YELLOW");
				wildColor = ClaudeBridge.readInt(numPlayers, currentPlayer, currentCard, g_reverse, input, "color"); // CLAUDE-MOD (was input.nextInt())
				if(wildColor < 1 || wildColor > 4) {
					System.err.println("Error: Invalid input");
				}
			}while(wildColor < 1 || wildColor > 4);
			ClaudeBridge.log(currentPlayer.getName() + " chose " + ClaudeBridge.colorName(wildColor)); // CLAUDE-MOD
			switch(wildColor) {
			case 1:
				currentCard.setColor(Color.RED);
				break;
			case 2:
				currentCard.setColor(Color.BLUE);
				break;
			case 3:
				currentCard.setColor(Color.GREEN);
				break;
			case 4:
				currentCard.setColor(Color.YELLOW);
				break;
			}
			currentPlayer = nextPlayer(numPlayers, currentPlayer);
			currentPlayer.drawCard(true);
			currentPlayer.drawCard(true);
			currentPlayer.drawCard(true);
			currentPlayer.drawCard(true);
			System.out.println(currentPlayer.getName() + " You drew 4 cards skipping your turn");
			ClaudeBridge.log(currentPlayer.getName() + " drew 4 cards and loses their turn"); // CLAUDE-MOD
			currentPlayer = nextPlayer(numPlayers, currentPlayer);
		}
		
		return currentPlayer;
	}
	
	public static void isUno(Player[] numPlayers, Player currentPlayer, Card currentCard) {
		if(currentPlayer.hasUno())
			System.out.println("Player: " + currentPlayer.getName() + " has UNO!");
	}
	
	public static void gameOver(Player[] numPlayers, Player currentPlayer, Card currentCard) {
		if(currentPlayer.getHand().size() == 0) {
			System.out.println("GAME OVER!");
			System.out.println("Player: " + currentPlayer.getName() + " WON!");
			g_isOver = true;
			ClaudeBridge.gameOver(currentPlayer.getName()); // CLAUDE-MOD
		}
	}
	
	public static void gameResult(Player[] numPlayers, Player currentPlayer, Card currentCard) {
		
	}
}
