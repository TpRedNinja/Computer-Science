
public class GameState {
	private Player[] numPlayers;
	private Card currentCard;
	private int playerIndex;
	private boolean reverse = false;
	private boolean firstTurn = true;
	private boolean isOver = false;
	private Rules rules = new Rules();
	private int pointsTarget = 0; // points needed to win the match, 0 means the match is one round
	private int roundsLimit = 0; // number of rounds to play (most points wins), 0 means not used
	private int roundsPlayed = 0;
	private boolean matchOver = false;
	private boolean drawnThisTurn = false;

	// constructor
	GameState(Player[] np, Card card){
		numPlayers = np;
		currentCard = card;
	}
	
	// changes who the current player is
	public void nextPlayer() {
		if(!reverse) { // if the order isn't reversed go forward
			playerIndex = ((playerIndex+1+numPlayers.length)%numPlayers.length);
		} else { // go backwards if order is reversed
			playerIndex = ((playerIndex-1+numPlayers.length)%numPlayers.length);
		}
	}
	
	// gets everything ready for the next round of the same match; starter is the index of the player who goes first
	public void newRound(Card card, int starter) {
		currentCard = card;
		playerIndex = starter;
		reverse = false;
		firstTurn = true;
		isOver = false;
	}
	
	//getters and setters
	public Player getCurrentPlayer() {
		return numPlayers[playerIndex];
	}
	
	public Player[] getNumPlayers() {
		return numPlayers;
	}
	
	public Card getCurrentCard() {
		return currentCard;
	}
	
	public int getPlayerIndex() {
		return playerIndex;
	}
	
	public boolean getReverse() {
		return reverse;
	}
	
	public boolean getFirstTurn() {
		return firstTurn;
	}
	
	public boolean getIsOver() {
		return isOver;
	}
	
	public int getPointsTarget() {
		return pointsTarget;
	}
	
	public int getRoundsLimit() {
		return roundsLimit;
	}
	
	public int getRoundsPlayed() {
		return roundsPlayed;
	}
	
	public boolean getMatchOver() {
		return matchOver;
	}
	
	public Rules getRules() {
		return rules;
	}
	
	public boolean getDrawnThisTurn() {
		return drawnThisTurn;
	}
	
	public void setNumPlayers(Player[] np) {
		numPlayers = np;
	}
	
	public void setCurrentCard(Card c) {
		currentCard = c;
	}
	
	public void setPlayerIndex(int pi) {
		playerIndex = pi;
	}
	
	public void setReverse(boolean r) {
		reverse = r;
	}
	
	public void setFirstTurn(boolean ft) {
		firstTurn = ft;
	}
	
	public void setIsOver(boolean io) {
		isOver = io;
	}
	
	public void setPointsTarget(int pt) {
		pointsTarget = pt;
	}
	
	public void setRoundsLimit(int rl) {
		roundsLimit = rl;
	}
	
	public void setRoundsPlayed(int rp) {
		roundsPlayed = rp;
	}
	
	public void setMatchOver(boolean mo) {
		matchOver = mo;
	}
	
	public void setRules(Rules r) {
		rules = r;
	}
	
	public void setDrawnThisTurn(boolean dtt) {
		drawnThisTurn = dtt;
	}
}
