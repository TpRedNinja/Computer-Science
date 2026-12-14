import java.awt.BasicStroke;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RadialGradientPaint;
import java.awt.geom.AffineTransform;
import java.awt.geom.Arc2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;

// draws UNO cards and the table background with Java2D (no image files needed)
public class CardPainter {
	
	public static final java.awt.Color RED = new java.awt.Color(0xD72600);
	public static final java.awt.Color GREEN = new java.awt.Color(0x2E9E2E);
	public static final java.awt.Color BLUE = new java.awt.Color(0x0956BF);
	public static final java.awt.Color YELLOW = new java.awt.Color(0xECD407);
	public static final java.awt.Color DARK = new java.awt.Color(0x222222);
	
	// the real colour for our Color enum
	public static java.awt.Color awt(Color c) {
		return switch(c) {
		case RED -> RED;
		case GREEN -> GREEN;
		case BLUE -> BLUE;
		case YELLOW -> YELLOW;
		default -> DARK;
		};
	}
	
	// the green table
	public static void paintFelt(Graphics2D g, int w, int h) {
		g.setColor(new java.awt.Color(0x14502B));
		g.fillRect(0, 0, w, h);
		float radius = Math.max(w, h) * 0.75f;
		g.setPaint(new RadialGradientPaint(w / 2f, h / 2f, radius, new float[] {0f, 1f},
				new java.awt.Color[] {new java.awt.Color(0x2A8A4B), new java.awt.Color(0x0E3A20)}));
		g.fillRect(0, 0, w, h);
	}
	
	// a face up card; x, y is the top left corner
	public static void drawCard(Graphics2D g, Card c, int x, int y, int w, int h) {
		int arc = (int) (w * 0.16);
		// white edge, then the colour
		g.setColor(new java.awt.Color(0, 0, 0, 70));
		g.fillRoundRect(x + 2, y + 3, w, h, arc, arc);
		g.setColor(java.awt.Color.WHITE);
		g.fillRoundRect(x, y, w, h, arc, arc);
		int inset = Math.max(3, (int) (w * 0.07));
		g.setColor(awt(c.getColor()));
		g.fillRoundRect(x + inset, y + inset, w - 2 * inset, h - 2 * inset, arc - 4, arc - 4);
		
		boolean wild = c.isWild();
		double cx = x + w / 2.0, cy = y + h / 2.0;
		
		// the tilted oval in the middle
		AffineTransform old = g.getTransform();
		g.rotate(Math.toRadians(-25), cx, cy);
		double ow = w * 0.80, oh = h * 0.58;
		Ellipse2D oval = new Ellipse2D.Double(cx - ow / 2, cy - oh / 2, ow, oh);
		if(wild) {
			// four colours inside the oval
			java.awt.Color[] four = {RED, BLUE, GREEN, YELLOW};
			for(int i = 0; i < 4; i++) {
				g.setColor(four[i]);
				g.fill(new Arc2D.Double(cx - ow / 2, cy - oh / 2, ow, oh, 90 - i * 90, -90, Arc2D.PIE));
			}
		} else {
			g.setColor(java.awt.Color.WHITE);
			g.fill(oval);
		}
		g.setTransform(old);
		
		// symbol in the middle
		int size = (int) (h * 0.30);
		if(c.getType() == CardType.WILDFOUR) {
			drawText(g, "+4", cx, cy, (int) (h * 0.30), java.awt.Color.WHITE, true);
		} else if(!wild) {
			drawSymbol(g, c.getType(), cx, cy, size, awt(c.getColor()), true);
		}
		
		// small label in two corners
		int small = (int) (h * 0.13);
		java.awt.Color corner = java.awt.Color.WHITE;
		drawCorner(g, c, x + w * 0.20, y + h * 0.13, small, corner);
		AffineTransform t = g.getTransform();
		g.rotate(Math.PI, cx, cy);
		drawCorner(g, c, x + w * 0.20, y + h * 0.13, small, corner);
		g.setTransform(t);
	}
	
	private static void drawCorner(Graphics2D g, Card c, double cx, double cy, int size, java.awt.Color col) {
		if(c.getType() == CardType.WILD)
			drawText(g, "W", cx, cy, size, col, false);
		else if(c.getType() == CardType.WILDFOUR)
			drawText(g, "+4", cx, cy, size, col, false);
		else
			drawSymbol(g, c.getType(), cx, cy, size, col, false);
	}
	
	// a card lying face down
	public static void drawBack(Graphics2D g, int x, int y, int w, int h) {
		int arc = (int) (w * 0.16);
		g.setColor(new java.awt.Color(0, 0, 0, 70));
		g.fillRoundRect(x + 2, y + 3, w, h, arc, arc);
		g.setColor(java.awt.Color.WHITE);
		g.fillRoundRect(x, y, w, h, arc, arc);
		int inset = Math.max(3, (int) (w * 0.07));
		g.setColor(new java.awt.Color(0x1B1B1B));
		g.fillRoundRect(x + inset, y + inset, w - 2 * inset, h - 2 * inset, arc - 4, arc - 4);
		double cx = x + w / 2.0, cy = y + h / 2.0;
		AffineTransform old = g.getTransform();
		g.rotate(Math.toRadians(-25), cx, cy);
		g.setColor(RED);
		g.fill(new Ellipse2D.Double(cx - w * 0.40, cy - h * 0.29, w * 0.80, h * 0.58));
		g.setTransform(old);
		drawText(g, "UNO", cx, cy, (int) (h * 0.2), YELLOW, true);
	}
	
	// darkens a card that can't be played
	public static void dim(Graphics2D g, int x, int y, int w, int h) {
		int arc = (int) (w * 0.16);
		g.setColor(new java.awt.Color(0, 0, 0, 120));
		g.fillRoundRect(x, y, w, h, arc, arc);
	}
	
	// glowing outline around a card that can be played
	public static void glow(Graphics2D g, int x, int y, int w, int h, java.awt.Color col) {
		int arc = (int) (w * 0.16);
		for(int i = 5; i >= 1; i--) {
			g.setColor(new java.awt.Color(col.getRed(), col.getGreen(), col.getBlue(), 40 + (6 - i) * 25));
			g.setStroke(new BasicStroke(i * 2f));
			g.drawRoundRect(x - 1, y - 1, w + 2, h + 2, arc, arc);
		}
		g.setStroke(new BasicStroke(1f));
	}
	
	// number, +2, skip or reverse drawn centered on cx, cy
	private static void drawSymbol(Graphics2D g, CardType type, double cx, double cy, int size, java.awt.Color col, boolean outline) {
		switch(type) {
		case ZERO -> drawText(g, "0", cx, cy, size, col, outline);
		case ONE -> drawText(g, "1", cx, cy, size, col, outline);
		case TWO -> drawText(g, "2", cx, cy, size, col, outline);
		case THREE -> drawText(g, "3", cx, cy, size, col, outline);
		case FOUR -> drawText(g, "4", cx, cy, size, col, outline);
		case FIVE -> drawText(g, "5", cx, cy, size, col, outline);
		case SIX -> drawText(g, "6", cx, cy, size, col, outline);
		case SEVEN -> drawText(g, "7", cx, cy, size, col, outline);
		case EIGHT -> drawText(g, "8", cx, cy, size, col, outline);
		case NINE -> drawText(g, "9", cx, cy, size, col, outline);
		case PLUSTWO -> drawText(g, "+2", cx, cy, size, col, outline);
		case SKIP -> {
			double r = size * 0.55;
			g.setColor(col);
			g.setStroke(new BasicStroke(Math.max(2f, size * 0.17f)));
			g.draw(new Ellipse2D.Double(cx - r, cy - r, r * 2, r * 2));
			g.drawLine((int) (cx - r * 0.7), (int) (cy + r * 0.7), (int) (cx + r * 0.7), (int) (cy - r * 0.7));
			g.setStroke(new BasicStroke(1f));
		}
		case REVERSE -> {
			double s = size * 0.55;
			g.setColor(col);
			arrow(g, cx - s * 0.35, cy + s * 0.55, cx - s * 0.35, cy - s * 0.35, size);
			arrow(g, cx + s * 0.35, cy - s * 0.55, cx + s * 0.35, cy + s * 0.35, size);
		}
		default -> { }
		}
	}
	
	// a thick line with an arrow head at (x2, y2)
	private static void arrow(Graphics2D g, double x1, double y1, double x2, double y2, int size) {
		float stroke = Math.max(2f, size * 0.14f);
		g.setStroke(new BasicStroke(stroke));
		double dx = x2 - x1, dy = y2 - y1;
		double len = Math.sqrt(dx * dx + dy * dy);
		double ux = dx / len, uy = dy / len;
		double head = size * 0.34;
		g.drawLine((int) x1, (int) y1, (int) (x2 - ux * head * 0.6), (int) (y2 - uy * head * 0.6));
		Path2D tri = new Path2D.Double();
		tri.moveTo(x2 + ux * head * 0.5, y2 + uy * head * 0.5);
		tri.lineTo(x2 - ux * head * 0.5 - uy * head * 0.7, y2 - uy * head * 0.5 + ux * head * 0.7);
		tri.lineTo(x2 - ux * head * 0.5 + uy * head * 0.7, y2 - uy * head * 0.5 - ux * head * 0.7);
		tri.closePath();
		g.fill(tri);
		g.setStroke(new BasicStroke(1f));
	}
	
	// text centered on cx, cy; outline gives a dark edge so it reads on any colour
	public static void drawText(Graphics2D g, String text, double cx, double cy, int size, java.awt.Color col, boolean outline) {
		g.setFont(new Font("SansSerif", Font.BOLD, Math.max(8, size)));
		FontMetrics fm = g.getFontMetrics();
		int tx = (int) (cx - fm.stringWidth(text) / 2.0);
		int ty = (int) (cy + (fm.getAscent() - fm.getDescent()) / 2.0);
		if(outline) {
			g.setColor(new java.awt.Color(0, 0, 0, 110));
			g.drawString(text, tx + 2, ty + 2);
		}
		g.setColor(col);
		g.drawString(text, tx, ty);
	}
}
