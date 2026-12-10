import java.io.*;

public class SaveFile {

	PrintWriter PW;
	Player[] numPlayers;
	Player winner;
	int pts;
	
	SaveFile(int p, Player[] numPlayers, Player player){
		pts = p;
		this.numPlayers = numPlayers;
		winner = player;
	}
	 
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
	    	
	    	PW.println("_________________________");
	    	
	    }
	    PW.close(); 
	}
	
}
