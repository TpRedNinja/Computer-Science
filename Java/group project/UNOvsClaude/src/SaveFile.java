// made by Alecia
import java.io.*;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Scanner;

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
	
	// save the name, points, wins, losses and games played of every player; a name already in the file gets its entry replaced, a new name is added at the end
	public void saveToFile() throws IOException{
		// first load everything that is already saved (name -> points, wins, losses and games played)
		Map<String, int[]> saved = new LinkedHashMap<String, int[]>();
		File f = new File("savefile.txt");
		if(f.exists()) {
			Scanner s = new Scanner(f);
			String name = "";
			while(s.hasNextLine()) {
				String line = s.nextLine();
				if(line.startsWith("name: ")) {
					name = line.substring(6);
					saved.put(name, new int[4]);
				} else if(line.startsWith("points: ") && saved.containsKey(name)) {
					saved.get(name)[0] = Integer.parseInt(line.substring(8).trim());
				} else if(line.startsWith("wins: ") && saved.containsKey(name)) {
					saved.get(name)[1] = Integer.parseInt(line.substring(6).trim());
				} else if(line.startsWith("losses: ") && saved.containsKey(name)) {
					saved.get(name)[2] = Integer.parseInt(line.substring(8).trim());
				} else if(line.startsWith("games: ") && saved.containsKey(name)) {
					saved.get(name)[3] = Integer.parseInt(line.substring(7).trim());
				}
			}
			s.close();
		}
		
		// put the players from this game in (replaces an existing name, adds a new name at the end)
		for(int i = 0; i < numPlayers.length; i++) {
			saved.put(numPlayers[i].getName(), new int[] {numPlayers[i].getPoints(), numPlayers[i].getWins(), numPlayers[i].getLosses(), numPlayers[i].getGamesPlayed()});
		}
		
		// write the whole file again
		PW = new PrintWriter(new FileWriter("savefile.txt"));
		PW.println("RESULTS");
		for(Map.Entry<String, int[]> entry : saved.entrySet()) {
			PW.println("name: " + entry.getKey());
			PW.println("points: " + entry.getValue()[0]);
			PW.println("wins: " + entry.getValue()[1]);
			PW.println("losses: " + entry.getValue()[2]);
			PW.println("games: " + entry.getValue()[3]);
			// space line
			PW.println("_________________________");
		}
		PW.close();
	}
	
	public void readFromFile() throws IOException {
		File f = new File("savefile.txt");
		if(!f.exists())
			return;
		
		Scanner s = new Scanner(f);
		String name = "";
		while(s.hasNextLine()) {
			String line = s.nextLine();
			if(line.startsWith("name: ")) {
				name = line.substring(6);
			} else if(line.startsWith("points: ")) {
				int pts = Integer.parseInt(line.substring(8).trim());
				for(int i = 0; i < numPlayers.length; i++) {
					if(numPlayers[i].getName().equals(name))
						numPlayers[i].setPoints(pts);
				}
			} else if(line.startsWith("wins: ")) {
				int wins = Integer.parseInt(line.substring(6).trim());
				for(int i = 0; i < numPlayers.length; i++) {
					if(numPlayers[i].getName().equals(name))
						numPlayers[i].setWins(wins);
				}
			} else if(line.startsWith("losses: ")) {
				int losses = Integer.parseInt(line.substring(8).trim());
				for(int i = 0; i < numPlayers.length; i++) {
					if(numPlayers[i].getName().equals(name))
						numPlayers[i].setLosses(losses);
				}
			} else if(line.startsWith("games: ")) {
				int games = Integer.parseInt(line.substring(7).trim());
				for(int i = 0; i < numPlayers.length; i++) {
					if(numPlayers[i].getName().equals(name))
						numPlayers[i].setGamesPlayed(games);
				}
			}
		}
		s.close();
	}
	
	// saves the rules settings to rulesfile.txt, one "setting: value" line each
	public static void saveRules(Rules rules) throws IOException {
		PrintWriter out = new PrintWriter(new FileWriter("rulesfile.txt"));
		out.println("RULES");
		out.println("stacking: " + rules.getStacking());
		out.println("jumpIn: " + rules.getJumpIn());
		out.println("zeroSeven: " + rules.getZeroSeven());
		out.println("callUno: " + rules.getCallUno());
		out.println("drawThenPlay: " + rules.getDrawThenPlay());
		out.println("forcedPlay: " + rules.getForcedPlay());
		out.println("challengeWildFour: " + rules.getChallengeWildFour());
		out.println("cardOdds: " + rules.getCardOdds());
		out.close();
	}
	
	// loads the rules settings from rulesfile.txt; if there is no file the rules keep their defaults
	public static void loadRules(Rules rules) throws IOException {
		File f = new File("rulesfile.txt");
		if(!f.exists())
			return;
		
		Scanner s = new Scanner(f);
		while(s.hasNextLine()) {
			String line = s.nextLine();
			if(line.startsWith("stacking: ")) {
				rules.setStacking(Boolean.parseBoolean(line.substring(10).trim()));
			} else if(line.startsWith("jumpIn: ")) {
				rules.setJumpIn(Boolean.parseBoolean(line.substring(8).trim()));
			} else if(line.startsWith("zeroSeven: ")) {
				rules.setZeroSeven(Boolean.parseBoolean(line.substring(11).trim()));
			} else if(line.startsWith("callUno: ")) {
				rules.setCallUno(Boolean.parseBoolean(line.substring(9).trim()));
			} else if(line.startsWith("drawThenPlay: ")) {
				rules.setDrawThenPlay(Boolean.parseBoolean(line.substring(14).trim()));
			} else if(line.startsWith("forcedPlay: ")) {
				rules.setForcedPlay(Boolean.parseBoolean(line.substring(12).trim()));
			} else if(line.startsWith("challengeWildFour: ")) {
				rules.setChallengeWildFour(Boolean.parseBoolean(line.substring(19).trim()));
			} else if(line.startsWith("cardOdds: ")) {
				rules.setCardOdds(CardOdds.valueOf(line.substring(10).trim()));
			}
		}
		s.close();
	}
	
}
