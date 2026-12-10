// made by Harris
import java.util.Random;

public class Card {
	// properties
	Color color;
	CardType type;
	int pts;
	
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
	
	// methods needed for stuff
	private void setRanType() { // set a random card type
		Random rand = new Random();
		int ran = rand.nextInt(CardType.values().length);
		type = CardType.values()[ran];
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
