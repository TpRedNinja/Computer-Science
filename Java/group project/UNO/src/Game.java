// Made by Connor
import java.io.FileNotFoundException;
import java.util.Scanner;

public class Game {
	// global variables
	static boolean g_reverse = false;
	static boolean g_isOver = false;
	static boolean g_firstTurn = true;
	static int g_playerIndex = 0;
	
	// main function to start the program
	public static void main(String[] args) throws FileNotFoundException{
		// variables
		Scanner input = new Scanner(System.in);
		Player currentPlayer;
		Card currentCard = new Card(true);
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
			numPlayers[i] = new Player(name);
		}
		
		// set to the first player
		currentPlayer = numPlayers[g_playerIndex];
		// call deal cards
		dealCard(numPlayers, currentPlayer);
		// start the game
		playTurn(numPlayers, currentPlayer, input, currentCard);
	}
	
	// adds 7 cards to all players
	public static void dealCard(Player[] numPlayers, Player currentPlayer) {
		for(int i = 0; i < 7; i++) {
			for(int r = 0; r < numPlayers.length; r++) {
				currentPlayer = numPlayers[r];
				currentPlayer.drawCard(true);
				//currentPlayer.displayHand();
			}
		}
	}
	
	// main core logic of the entire game
	public static void playTurn(Player[] numPlayers, Player currentPlayer, Scanner input, Card currentCard)throws FileNotFoundException {
		int curCard;
		int num;
		do { // to keep the game going until its over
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
			do { // more input validation
				System.out.println("Current Player: " + currentPlayer.getName());
				do { // input validation
					do { // do this again if num 0 which is to draw a card
						System.out.println("Color is: " + currentCard.getColor());
						System.out.println("Last played card is: " + currentCard.getType());
						currentPlayer.displayHand();
						System.out.println("Pick a card to be played 1-" + currentPlayer.getHand().size() + " or 0 to draw a card");
						num = input.nextInt();
						if(num == 0)
							currentPlayer.drawCard(true);
					}while (num == 0);
				}while(num < 1 || num > currentPlayer.getHand().size());
				curCard = num-1;
			}while(!validCard(numPlayers,currentPlayer,currentCard,curCard));
			
			// redundant but whatever
			if(validCard(numPlayers,currentPlayer,currentCard,curCard)) {
				currentCard = currentPlayer.getHand().get(curCard); // set current card to what the user selected
				currentPlayer.getHand().remove(curCard); // remove selected card
			}
			// check if player has uno and if they won
			isUno(numPlayers,currentPlayer,currentCard);
			gameOver(numPlayers, currentPlayer, currentCard);
		}while(!g_isOver);
		
		
	}
	
	// changes who the current player is
	public static Player nextPlayer(Player[] numPlayers, Player currentPlayer) {
		if(!g_reverse) { // if the order isn't reversed go forward
			g_playerIndex = (g_playerIndex+1)%numPlayers.length;
		} else { // go backwards if order is reversed
			if(numPlayers.length == 2) // special case for 2 players reverse counts as skips
				g_playerIndex = (g_playerIndex-1+numPlayers.length)%numPlayers.length;
			else
				g_playerIndex = (g_playerIndex-1+numPlayers.length)%numPlayers.length;
		}
		
		currentPlayer = numPlayers[g_playerIndex];
		return currentPlayer;
	}
	
	// checks if the card the user choose can be played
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
	
	// adds two cards to the next player
	public static Player plusTwo(Player[] numPlayers, Player currentPlayer) {
		if(!g_firstTurn) 
			currentPlayer = nextPlayer(numPlayers, currentPlayer);// don't do this on first turn since we want player 1 to be affected by the plus 2 card
		currentPlayer.drawCard(true);
		currentPlayer.drawCard(true);
		currentPlayer = nextPlayer(numPlayers,currentPlayer); // swap to the next player
		return currentPlayer;
	}
	
	// skips the next players turn
	public static Player skipTurn(Player[] numPlayers, Player currentPlayer) {
		currentPlayer = nextPlayer(numPlayers,currentPlayer); // set to the skipped person
		if(!g_firstTurn)
			currentPlayer = nextPlayer(numPlayers,currentPlayer); // set to the person after the skipped person if its not first turn
		return currentPlayer;
	}
	
	// reverses the order we choose next player
	public static Player reverse(Player[] numPlayers, Player currentPlayer) {
		if(g_reverse) {
			g_reverse = false;
			currentPlayer = nextPlayer(numPlayers,currentPlayer);
			
		} else {
			g_reverse = true;
			currentPlayer = nextPlayer(numPlayers,currentPlayer);
		}
		
		return currentPlayer;
		
	}
	
	// simply prompts the player to choose a color
	public static Player wild(Player[] numPlayers, Player currentPlayer, Card currentCard, Scanner input) {
		int wildColor = 0; 
		do { // input validation
			if(g_firstTurn) { // if its the first turn then we need to display this so they know its their turn
				System.out.println("Current Player: " + currentPlayer.getName());
				System.out.println("Color is: " + currentCard.getColor());
				System.out.println("Last played card is: " + currentCard.getType());
			}
			System.out.println("What color do you want to set the table?");
			System.out.println("Choices:\n"
					+ "1 for RED \n"
					+ "2 for BLUE\n"
					+ "3 for GREEN\n"
					+ "4 for YELLOW");
			wildColor = input.nextInt();
			if(wildColor < 1 || wildColor > 4) {
				System.err.println("Error: Invalid input");
			}
		}while(wildColor < 1 || wildColor > 4);
		
		switch(wildColor) { // set the color base off of user input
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
		if(g_firstTurn) // don't change who the current player is if first turn 
			return currentPlayer;
		else
			return currentPlayer = nextPlayer(numPlayers,currentPlayer);
		
	}
	
	// similar to wild function but we add four to the current player if its the first turn otherwise we ask the color then add 4 cards to the next player
	public static Player wildFour(Player[] numPlayers, Player currentPlayer, Card currentCard,Scanner input) {
		int wildColor = 0; 
		if(g_firstTurn) { // if first turn add 4 cards to player 1 and go to player 2 to choose the color
			System.out.println("Current Player: " + currentPlayer.getName());
			System.out.println("Color is: " + currentCard.getColor());
			System.out.println("Last played card is: " + currentCard.getType());
			currentPlayer.drawCard(true);
			currentPlayer.drawCard(true);
			currentPlayer.drawCard(true);
			currentPlayer.drawCard(true);
			System.out.println(currentPlayer.getName() + " You drew 4 cards skipping your turn");
			currentPlayer = nextPlayer(numPlayers, currentPlayer);
			do {
				
				System.out.println("What color do you want to set the table?");
				System.out.println("Choices:\n"
						+ "1 for RED \n "
						+ "2 for BLUE\n "
						+ "3 for GREEN\n "
						+ "4 for YELLOW");
				wildColor = input.nextInt();
				if(wildColor < 1 || wildColor > 4) {
					System.err.println("Error: Invalid input");
				}
			}while(wildColor < 1 || wildColor > 4);
			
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
		} else { // if not first turn then ask for the color then add for to the next player
			do {
				System.out.println("What color do you want to set the table?");
				System.out.println("Choices:\n"
						+ "1 for RED \n "
						+ "2 for BLUE\n "
						+ "3 for GREEN\n "
						+ "4 for YELLOW");
				wildColor = input.nextInt();
				if(wildColor < 1 || wildColor > 4) {
					System.err.println("Error: Invalid input");
				}
			}while(wildColor < 1 || wildColor > 4);
			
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
			currentPlayer = nextPlayer(numPlayers, currentPlayer);
		}
		
		return currentPlayer;
	}
	
	// checks if the player has uno and notifies everyone
	public static void isUno(Player[] numPlayers, Player currentPlayer, Card currentCard) {
		if(currentPlayer.hasUno())
			System.out.println("Player: " + currentPlayer.getName() + " has UNO!");
	}
	
	// ends the game
	public static void gameOver(Player[] numPlayers, Player currentPlayer, Card currentCard) throws FileNotFoundException{
		SaveFile file;
		
		if(currentPlayer.getHand().size() == 0) {
			currentPlayer.setPoints(gameResult(numPlayers,currentPlayer,currentCard));
			file = new SaveFile(currentPlayer.getPoints(), numPlayers, currentPlayer);
			file.saveToFile();
			System.out.println("GAME OVER!");
			System.out.println("Player: " + currentPlayer.getName() + " WON!");
			g_isOver = true;
		}
	}
	
	// gets the points from all the other players who have cards
	public static int gameResult(Player[] numPlayers, Player currentPlayer, Card currentCard) {
		int pts = 0;
		for (int i = 0; i< numPlayers.length; i++) {
			if(currentPlayer.getName() == numPlayers[i].getName())
				continue;
			else {
				for(int j = 0;  j < numPlayers[i].getHand().size(); j++) {
					pts += numPlayers[i].getHand().get(j).getpts();
				}
			}
				
		}
		return pts;
	}
}
