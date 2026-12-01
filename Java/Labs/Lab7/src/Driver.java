import static java.lang.System.out;
import static java.lang.System.err;
import java.util.Scanner;

public class Driver {
	public static void chooseLabMenu() {
		out.println("===== Please select a menu option from bellow =====\r\n"
				+ "1. Lab part 1\r\n"
				+ "2. Lab part 2\r\n"
				+ "3. Exit Program\r");
	}
	public static boolean isValidInput(int thing, int numinputs) {
		int[] validInputs = new int[numinputs];
		//populate list with valid inputs
		for (int i = 0; i < validInputs.length; i++) {
			validInputs[i] = i+1;
		}
		
		// check list against user input
		for (int i = 0; i < validInputs.length; i++) {
			if(thing == validInputs[i])
				return true;
				
		}
		return false;
	}
	public static boolean isValidString(String s) {
		boolean okay = true;
		int let = 0, dash = 0;
		
		//check to make sure its expected length
		if(s.length() != 12){
			err.println("Error: string not 12 characters");
			okay = false;
		}
		
		// if string contains a space invalid
		if(s.contains(" ")){
			err.println("Error: contains spaces");
			okay = false;
		}
		
		// loop through string
		for(int i = 0; i < s.length(); i++) {
			char ch = s.charAt(i);
			if(Character.isLetter(ch)) {
				let ++;
			} else if(ch == '-') {
				dash++;
			}
			
		}
		// check if it has a letter
		if(let == 0) {
			err.println("Error: No letters to convert to numbers");
			okay = false;
		}
		// check if it has 2 dashes
		if (dash != 2) {
			if(dash > 2) {
				err.println("Error: too many dashes");
			} else if (dash == 1) {
				err.println("Error: not enough dashes");
			} else {
				err.println("Error: No dashes");
			}
		}
		
		return okay;
	}
	public static void main(String[] args) {
		int choice;
		Scanner s = new Scanner(System.in);
		do {
			chooseLabMenu();
			choice = s.nextInt();
			if (!isValidInput(choice,3)) {
				err.println("Error: Please enter a valid input");
			}
			
		}while(!isValidInput(choice,3));
		switch(choice) {
			case 1:
				labPartOne(s);
				break;
			case 2:
				labPartTwo(s);
				break;
			case 3:
				out.println("Goodbye");
				break;
			
		}
	}
	
	// lab part 1
	public static void labPartOne(Scanner s) {
		String number;
		out.println("This will convert a phone number with letters in it to just nummbers");
		out.println("Please enter a telephone number with letters");
		out.println("Example: 443-bob-great");
		s.nextLine();
		number = s.nextLine();
		if(isValidString(number)){
			out.println("Converted number is " + convertNumber(number));
		}
		else
			err.println("Error '" + number + "' is not valid");
		main(null);
	}
	
	public static String convertNumber(String s) {
		String convert = "";
		s = s.toLowerCase();
		for (int i = 0; i < s.length(); i++) {
			char ch = s.charAt(i);
			if(Character.isLetter(ch)) {
				switch(ch) {
				case 'a','b','c' -> convert += '2';
				case 'd','e','f' -> convert += '3';
				case 'g','h','i' -> convert += '4';
				case 'j','k','l' -> convert += '5';
				case 'm','n','o','p' -> convert += '6';
				case 'q','r','s' -> convert += '7';
				case 't','u','v' -> convert += '8';
				case 'w','x','y','z' -> convert += '9';
				}
			} else {
				convert += ch;
			}
		}
		
		return convert;
	}
	
	// lab part 2
	public static void labPartTwo(Scanner s) {
		String sen;
		out.println("This will convert any sentence into pig latin");
		out.println("Example 'I SLEPT MOST OF THE NIGHT' in pig latin is: "
				+ "\n'IAY LEPTSAY OSTMAY FOAY HETAY IGHTNAY' ");
		out.println("Please enter a setence: ");
		s.nextLine();
		sen = s.nextLine();
		out.println("Your sentence in pig latin is: " + pigLatin(sen));
		main(null);
	}
	
	public static String pigLatin(String s) {
		String pigLatin = "";
		String [] test;
		test = s.split(" ");
		for (int i = 0; i < test.length; i++) {
			//out.println("Substring " + (i+1) + ": " + test[i]);
			if(test[i].length() == 1) {
				pigLatin += test[i] + "AY ";
			} else{
				pigLatin += test[i].substring(1) + test[i].charAt(0) + "AY ";
			}
		}
		
		return pigLatin;
	}

}
