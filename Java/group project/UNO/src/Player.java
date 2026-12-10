// made by Harris
import java.util.ArrayList;
import static java.lang.System.out;

public class Player {
	private String name;
	private ArrayList<Card> hand = new ArrayList<Card>();
	private int pts = 0;
	
	// constructors
	public Player() {
		name = "";
	}
	
	public Player(String name) {
		this.name = name;
	}
	
	// regular methods
	public void drawCard(boolean pfp) { // for drawing a card
		Card card = new Card(pfp);
		addCard(card);
	}
	
	public void addCard(Card card) { // add the drew card to the hand
		hand.add(card);
	}
	
	public void removeCard(int index) { // remove the card the player played
		hand.remove(index);
	}
	
	public boolean hasUno() { // check if player has UNO
		return hand.size() == 1;
	}
	
	public void displayHand() {
		for(int i = 0; i < hand.size(); i++) {
			out.println(hand.get(i).getColor() + " " + hand.get(i).getType());
		}
	}
	
	// getters & setters
	public String getName() {
		return name;
	}
	
	public int getPoints() {
		return pts;
	}
	
	public ArrayList <Card> getHand() {
		return hand;
	}
	
	public void setName(String name) {
		this.name = name;
	}
	
	public void setPoints(int pts) {
		this.pts = pts;
	}
	
}
