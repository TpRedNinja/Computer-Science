
public class Rules {
	// game rules
	private boolean stacking = false;
	private boolean jumpIn = false;
	private boolean zeroSeven = false;
	private boolean callUno = false;
	private boolean drawThenPlay = false;
	private boolean forcedPlay = false;
	private boolean challengeWildFour = false;
	
	//card settings
	private CardOdds cardOdds = CardOdds.EQUAL;
	
	// constructor
	Rules(){
		
	}
	
	//getters and setters
	public boolean getStacking() {
		return stacking;
	}
	
	public boolean getJumpIn() {
		return jumpIn;
	}
	
	public boolean getZeroSeven() {
		return zeroSeven;
	}
	
	public boolean getCallUno() {
		return callUno;
	}
	
	public boolean getDrawThenPlay() {
		return drawThenPlay;
	}
	
	public boolean getForcedPlay() {
		return forcedPlay;
	}
	
	public boolean getChallengeWildFour() {
		return challengeWildFour;
	}
	
	public CardOdds getCardOdds() {
		return cardOdds;
	}
	
	public void setStacking(boolean s) {
		stacking = s;
	}
	
	public void setJumpIn(boolean ji) {
		jumpIn = ji;
	}
	
	public void setZeroSeven(boolean zs) {
		zeroSeven = zs;
	}
	
	public void setCallUno(boolean cu) {
		callUno = cu;
	}
	
	public void setDrawThenPlay(boolean dtp) {
		drawThenPlay = dtp;
	}
	
	public void setForcedPlay(boolean fp) {
		forcedPlay = fp;
	}
	
	public void setChallengeWildFour(boolean cwf) {
		challengeWildFour = cwf;
	}
	
	public void setCardOdds(CardOdds co) {
		cardOdds = co;
	}
}
