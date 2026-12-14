// what the game needs from a screen, so Game.java works with the console or the GUI
public interface GameView {
	void refresh();               // redraw everything from Game.state
	int askInt(String kind);      // "card" (0 = draw, 1-n = card) or "color" (1 red, 2 blue, 3 green, 4 yellow)
	void event(String text);      // something happened, e.g. "Harris drew a card"
	void status(String text);     // message for the middle of the table, "" clears it
	void roundOver(Player winner, int gained); // a round ended but the match goes on; waits until the players continue
	void gameOver(Player winner); // the match just ended, winner is the match winner
}
