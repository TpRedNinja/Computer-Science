// made by Harris
import java.util.ArrayList;
import static java.lang.System.out;
import java.util.Collection;
import java.util.Collections;

public class Player {
	private String name;
	private ArrayList<Card> hand = new ArrayList<Card>();
	private int pts = 0;
	private int matchPoints = 0; // points in the current match (the target is checked against this); pts is the saved total
	private int wins = 0;
	private int losses = 0;
	private int gamesPlayed = 0;
	private boolean calledUno = false;
	private int team = 0;
	private PlayerType playerType = PlayerType.human;
	
	// constructors
	public Player() {
		name = "";
	}
	
	public Player(String name) {
		this.name = name;
	}
	
	public Player(String name, PlayerType PlayerType) {
		this.name = name;
		playerType = PlayerType;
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
	
	public ArrayList<Card> getPlayableCards(Card top) {
		ArrayList<Card> playable = new ArrayList<Card>();
		for (int i = 0; i < hand.size(); i++) {
			if(hand.get(i).canPlayOn(top))
				playable.add(hand.get(i));
		}
		return playable;
	}
	
	public void sortHand(Card top) {
		ArrayList<Card> playable = new ArrayList<Card>();
		ArrayList<Card> notPlayable = new ArrayList<Card>();
		for(int i = 0; i < hand.size(); i++) {
			if(hand.get(i).canPlayOn(top))
				playable.add(hand.get(i));
			else
				notPlayable.add(hand.get(i));
		}
		Collections.sort(playable);
		Collections.sort(notPlayable);
		hand.clear();
		hand.addAll(playable);
		hand.addAll(notPlayable);
	}
	
	
	public void clearHand() {
		hand.clear();
		calledUno = false;
	}
	
	public void addPoints(int pts) {
		this.pts += pts;
	}
	
	public void addWins() {
		wins++;
	}
	
	public void addLosses() {
		losses++;
	}
	
	public void addMatchPoints(int points) {
		matchPoints += points;
	}
	
	public void addGamesPlayed() {
		gamesPlayed++;
	}
	
	// getters & setters
	public String getName() {
		return name;
	}
	
	public int getPoints() {
		return pts;
	}
	
	public int getWins() {
		return wins;
	}
	
	public int getLosses() {
		return losses;
	}
	
	public int getMatchPoints() {
		return matchPoints;
	}
	
	public int getGamesPlayed() {
		return gamesPlayed;
	}
	
	public int getTeam() {
		return team;
	}
	
	public boolean getcalledUno() {
		return calledUno;
	}
	
	public PlayerType getPlayerType() {
		return playerType;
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
	
	public void setWins(int wins) {
		this.wins = wins;
	}
	
	public void setLosses(int losses) {
		this.losses = losses;
	}
	
	public void setMatchPoints(int matchPoints) {
		this.matchPoints = matchPoints;
	}
	
	public void setGamesPlayed(int gamesPlayed) {
		this.gamesPlayed = gamesPlayed;
	}
	
	public void setTeam(int team) {
		this.team = team;
	}
	
	public void setCalledUno(boolean uno) {
		calledUno = uno;
	}
	
	public void setPlayerType(PlayerType PlayerType) {
		playerType = PlayerType;
	}
	
}
