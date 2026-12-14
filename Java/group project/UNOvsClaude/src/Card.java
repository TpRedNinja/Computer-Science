// made by Harris
import java.util.Random;

public class Card implements Comparable<Card>{
	// properties
	private Color color;
	private CardType type;
	private int pts;
	
	// constructors
	public Card(){
		setRanType();
		setRanColor();
		pts = 0;
	}
	
	public Card(boolean pfp){
		setRanType();
		setRanColor();
		if (pfp) // if we are playing for points then we set points
			setPts(type);
		
	}
	//copy constructor
	public Card(Card card) {
		this.color = card.color;
		this.type = card.type;
		this.pts = card.pts;
	}
	
	// private helper methods
	private void setRanType() { // set a random card type
		CardOdds cardOdds = CardOdds.EQUAL;
		Random rand = new Random();
		
		// make sure game has been made
		if(Game.state != null)
			cardOdds = Game.state.getRules().getCardOdds();
		
		// if its equal normal logic
		if(cardOdds == CardOdds.EQUAL) {
			int ran = rand.nextInt(CardType.values().length);
			type = CardType.values()[ran];
		} else {
			int ran = rand.nextInt(108);
			for(CardType types: CardType.values()) {
				ran -= weight(types);
				if(ran < 0) {
					type = types;
					return;
				}
			}
		}

	}
	
	private void setRanColor() { // set a random color wild/wild plus four is none for now
		Random rand = new Random();
		if(type == CardType.WILD || type == CardType.WILDFOUR)
			color = Color.NONE;
		else {
			int ran = rand.nextInt(Color.values().length-1);
			color = Color.values()[ran];
		}
	}
	
	private void setPts(CardType type){
		pts = switch(type) {
		case ZERO -> 0;
		case ONE -> 1;
		case TWO -> 2;
		case THREE -> 3;
		case FOUR ->  4;
		case FIVE -> 5;
		case SIX -> 6;
		case SEVEN -> 7;
		case EIGHT -> 8;
		case NINE -> 9;
		case PLUSTWO, SKIP, REVERSE -> 20;
		case WILD,WILDFOUR -> 50;
		};
	}
	
	private int weight(CardType ct) {
		return switch(ct) {
		case ZERO -> 4;
		case ONE,TWO,THREE,FOUR,FIVE,SIX,SEVEN,EIGHT,NINE,PLUSTWO,SKIP,REVERSE -> 8;
		case WILD,WILDFOUR -> 4;
		};
	}
	
	// public helper methods
	public boolean isWild() {
		return switch(type) {
		case WILD, WILDFOUR -> true;
		default -> false;
		};
	}
	
	public boolean isActionCard() {
		return switch(type) {
		case WILD, WILDFOUR, SKIP,PLUSTWO,REVERSE -> true;
		default -> false;
		};
	}
	
	public boolean canPlayOn(Card top) {
		if(isWild()) {
			return true;
		} else if(top.getType() == type) {
			return true;
		} else if (top.getColor() == color) {
			return true;
		}
		return false;
	}
	
	//override methods
	@Override
	public String toString() {
		return getColor() + " " + getType();
	}
	@Override
	public int compareTo(Card other) {
		int color = this.color.compareTo(other.getColor());
		int type = this.type.compareTo(other.getType());
		if(color != 0)
			return color;
		else
			return type;
	}
	
	// getters and setters
	public void setColor(Color color) {
		this.color = color;
	}
	public void setType(CardType type) {
		this.type = type;
	}
	
	public Color getColor() {
		return color;
	}
	public CardType getType() {
		return type;
	}
	public int getpts() {
		return pts;
	}
	
}
