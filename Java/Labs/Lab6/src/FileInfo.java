public class FileInfo {
	double price;
	int week;
	String month;
	FileInfo(double p, int w){
		price = p;
		week = w;
		month = getMonth(w);
	}
	
	public String getMonth(int w) {
		month = switch (w) {
		case 1,2,3,4,5 -> "January";
		case 6,7,8,9 -> "Febuary";
		case 10,11,12,13 -> "March";
		case 14,15,16,17,18 -> "April";
		case 19,20,21,22 -> "May";
		case 23,24,25,26 -> "June";
		case 27,28,29,30,31 -> "July";
		case 32,33,34,35 -> "August";
		case 36,37,38,39 -> "September";
		case 40,41,42,43,44 -> "October";
		case 45,46,47,48 -> "Novemeber";
		case 49,50,51,52 -> "December";
		default -> "";
		};
		
		return month;
	}
}
