// made by Alecia
import java.io.*;

public class SaveFile {
	
	// variables
	PrintWriter PW;
	Player[] numPlayers;
	Player winner;
	int pts;
	
	// constructor with int, player array, and player
	SaveFile(int p, Player[] numPlayers, Player player){
		pts = p;
		this.numPlayers = numPlayers;
		winner = player;
	}
	
	// save the name and points of a player and if they won
	public void saveToFile() throws FileNotFoundException{
	    PW = new PrintWriter("savefile.txt"); 
	    PW.println("RESULTS"); 
	    for(int i = 0; i < numPlayers.length; i++) 
	    {
		    	PW.println("name: " + numPlayers[i].getName());
		    	PW.println("points: " + numPlayers[i].getPoints());
		    	
		    	if(numPlayers[i].getPoints()== 0) {
		        PW.println("won"); 
		    	}
		    	// space line
		    	PW.println("_________________________");
	    }
	    PW.close(); 
	}
	
}
