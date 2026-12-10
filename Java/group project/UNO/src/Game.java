// Made by Connor
import java.util.Scanner;
import java.io.*;

public class Game {
	static boolean g_reverse = true;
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
			numPlayers[i] = new Player(name);
		}
		// set to the first player
		currentPlayer = numPlayers[0];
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
		for(int i = 0; i < numPlayers.length; i++) {
				currentPlayer = numPlayers[i];
				do {
					System.out.println("Color is: " + currentCard.getColor());
					System.out.println("Last played card is: " + currentCard.getType());
					currentPlayer.displayHand();
					do {
						System.out.println("Pick a card to be played 1-" + currentPlayer.getHand().size());
						num = input.nextInt();
					}while(num < 1 || num > currentPlayer.getHand().size());
					curCard = num-1;
				}while(!validCard(numPlayers,currentPlayer,currentCard,input,curCard));
				if(validCard(numPlayers,currentPlayer,currentCard,input,curCard)) {
					currentCard = currentPlayer.getHand().get(curCard);
					
				}
				currentPlayer.getHand().remove(curCard);
				isUno(numPlayers,currentPlayer,currentCard);
				gameOver(numPlayers, currentPlayer, currentCard);
				
			}
	}
	
	public static void nextPlayer(Player[] numPlayers, Player currentPlayer) {
		for(int i = 0; i < numPlayers.length; i++) {
			if(numPlayers[i].getName() == currentPlayer.getName()) {
				currentPlayer = numPlayers[i+1];
			}
		}
	}
	
	public static boolean validCard(Player[] numPlayers, Player currentPlayer, Card currentCard,Scanner input, int selectedCard) {
		if(currentPlayer.getHand().get(selectedCard).getColor() == currentCard.getColor() 
			&& (currentPlayer.getHand().get(selectedCard).getType() != CardType.WILD || currentPlayer.getHand().get(selectedCard).getType() != CardType.WILDFOUR)) {
			switch(currentPlayer.getHand().get(selectedCard).getType()) {
			case ZERO, ONE,TWO,THREE,FOUR,FIVE,SIX,SEVEN,EIGHT,NINE -> currentCard = currentPlayer.getHand().get(selectedCard);
			case PLUSTWO -> plusTwo(numPlayers,currentPlayer,currentCard);
			case SKIP -> skipTurn(numPlayers,currentPlayer,currentCard);
			case REVERSE -> reverse(numPlayers,currentPlayer,currentCard,g_reverse);
			}
		} else if(currentPlayer.getHand().get(selectedCard).getType() == CardType.WILD || currentPlayer.getHand().get(selectedCard).getType() == CardType.WILDFOUR) {
			if(currentPlayer.getHand().get(selectedCard).getType() == CardType.WILD)
				wild(numPlayers,currentPlayer,currentCard,input, selectedCard);
			else if ( currentPlayer.getHand().get(selectedCard).getType() == CardType.WILDFOUR)
				wildFour(numPlayers,currentPlayer,currentCard, input,selectedCard);
		} else if(currentPlayer.getHand().get(selectedCard).getType() == currentCard.getType()) {
			switch(currentPlayer.getHand().get(selectedCard).getType()) {
			case ZERO, ONE,TWO,THREE,FOUR,FIVE,SIX,SEVEN,EIGHT,NINE -> currentCard = currentPlayer.getHand().get(selectedCard);
			case PLUSTWO -> plusTwo(numPlayers,currentPlayer,currentCard);
			case SKIP -> skipTurn(numPlayers,currentPlayer,currentCard);
			case REVERSE -> reverse(numPlayers,currentPlayer,currentCard, g_reverse);
			}
		} else {
			return false;
		}
		return true;
	}
	
	public static void plusTwo(Player[] numPlayers, Player currentPlayer, Card currentCard) {
		skipTurn(numPlayers,currentPlayer, currentCard);
		currentPlayer.drawCard(true);
		currentPlayer.drawCard(true);
	}
	
	
	public static void skipTurn(Player[] numPlayers, Player currentPlayer, Card currentCard) {
		nextPlayer(numPlayers,currentPlayer);
	}
	
	public static void reverse(Player[] numPlayers, Player currentPlayer, Card currentCard, boolean reverse) {
		if(reverse) {
			g_reverse = false;
			for(int i = 0; i < numPlayers.length; i++) {
				if(numPlayers[i].getName() == currentPlayer.getName()) {
					currentPlayer = numPlayers[i-1];
				}
			}
		} else {
			g_reverse = true;
			nextPlayer(numPlayers,currentPlayer);
		}
		
	}
	
	public static void wild(Player[] numPlayers, Player currentPlayer, Card currentCard, Scanner input, int selectedCard) {
		currentCard = currentPlayer.getHand().get(selectedCard);
		int wildColor = 0; 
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
		
	}
	
	public static void wildFour(Player[] numPlayers, Player currentPlayer, Card currentCard,Scanner input, int selectedCard) {
		currentCard = currentPlayer.getHand().get(selectedCard);
		int wildColor = 0; 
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
		nextPlayer(numPlayers, currentPlayer);
		currentPlayer.drawCard(true);
		currentPlayer.drawCard(true);
		currentPlayer.drawCard(true);
		currentPlayer.drawCard(true);
		skipTurn(numPlayers, currentPlayer, currentCard);
	}
	
	public static void isUno(Player[] numPlayers, Player currentPlayer, Card currentCard) {
		if(currentPlayer.hasUno())
			System.out.println("Player: " + currentPlayer.getName() + "has UNO!");
	}
	
	public static void gameOver(Player[] numPlayers, Player currentPlayer, Card currentCard) {
		if(currentPlayer.getHand().size() == 0) {
			System.out.println("GAME OVER!");
			System.out.println("Player: " + currentPlayer.getName() + "WON!");
		}
	}
	
	public static void gameResult(Player[] numPlayers, Player currentPlayer, Card currentCard) {
		
	}
}
