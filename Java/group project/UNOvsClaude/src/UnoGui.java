import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.io.IOException;
import java.util.ArrayList;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;

// the window: main menu, settings, game setup and the game table. Run this class to play with the GUI.
public class UnoGui extends JFrame {
	
	private final CardLayout screens = new CardLayout();
	private final JPanel root = new JPanel(screens);
	private final SettingsScreen settings = new SettingsScreen();
	private GamePanel gamePanel;
	
	public static void main(String[] args) {
		SwingUtilities.invokeLater(() -> new UnoGui().setVisible(true));
	}
	
	UnoGui() {
		super("UNO");
		setDefaultCloseOperation(EXIT_ON_CLOSE);
		root.add(new MenuScreen(), "menu");
		root.add(settings, "settings");
		root.add(new SetupScreen(), "setup");
		setContentPane(root);
		setSize(1100, 760);
		setMinimumSize(new Dimension(900, 650));
		setLocationRelativeTo(null);
	}
	
	void showScreen(String name) {
		if(name.equals("settings"))
			settings.load();
		screens.show(root, name);
	}
	
	// starts a game with these players: the game logic gets its own thread, the window only draws and waits for clicks
	void startGame(Player[] players, int pointsTarget, int roundsLimit) {
		if(gamePanel != null)
			root.remove(gamePanel);
		gamePanel = new GamePanel(players, () -> showScreen("menu"));
		root.add(gamePanel, "game");
		screens.show(root, "game");
		Game.ui = gamePanel;
		Thread gameThread = new Thread(() -> {
			try {
				Game.startGame(players, null, pointsTarget, roundsLimit);
			} catch (IOException e) {
				e.printStackTrace();
			}
		}, "uno-game");
		gameThread.setDaemon(true);
		gameThread.start();
	}
	
	// ------------------------------------------------------------------ small helpers
	
	// a panel with the green table background
	static class FeltPanel extends JPanel {
		FeltPanel() {
			setLayout(new GridBagLayout());
		}
		protected void paintComponent(Graphics g0) {
			super.paintComponent(g0);
			Graphics2D g = (Graphics2D) g0.create();
			CardPainter.paintFelt(g, getWidth(), getHeight());
			g.dispose();
		}
	}
	
	// a rounded button that looks the same on every system
	static class RoundButton extends JButton {
		private boolean main;
		RoundButton(String text, boolean main) {
			super(text);
			this.main = main;
			setContentAreaFilled(false);
			setBorderPainted(false);
			setFocusPainted(false);
			setOpaque(false);
			setFont(new Font("SansSerif", Font.BOLD, 18));
			setForeground(main ? new java.awt.Color(0x222222) : java.awt.Color.WHITE);
			setPreferredSize(new Dimension(260, 52));
			setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
		}
		protected void paintComponent(Graphics g0) {
			Graphics2D g = (Graphics2D) g0.create();
			g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
			java.awt.Color base = main ? new java.awt.Color(0xFFE066) : new java.awt.Color(0, 0, 0, 120);
			if(!isEnabled())
				base = new java.awt.Color(120, 120, 120, 150);
			else if(getModel().isPressed())
				base = base.darker();
			else if(getModel().isRollover())
				base = main ? new java.awt.Color(0xFFEE99) : new java.awt.Color(0, 0, 0, 170);
			g.setColor(base);
			g.fillRoundRect(0, 0, getWidth(), getHeight(), 18, 18);
			g.dispose();
			super.paintComponent(g0);
		}
	}
	
	static JLabel label(String text, int size, boolean bold) {
		JLabel l = new JLabel(text);
		l.setForeground(java.awt.Color.WHITE);
		l.setFont(new Font("SansSerif", bold ? Font.BOLD : Font.PLAIN, size));
		return l;
	}
	
	// ------------------------------------------------------------------ main menu
	
	class MenuScreen extends FeltPanel {
		MenuScreen() {
			GridBagConstraints c = new GridBagConstraints();
			c.gridx = 0;
			c.insets = new Insets(8, 0, 8, 0);
			JPanel title = new JPanel() {
				protected void paintComponent(Graphics g0) {
					Graphics2D g = (Graphics2D) g0.create();
					g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
					g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
					java.awt.Color[] cols = {CardPainter.RED, CardPainter.YELLOW, CardPainter.GREEN};
					String letters = "UNO";
					g.setFont(new Font("SansSerif", Font.BOLD, 110));
					int x = getWidth() / 2 - 150;
					for(int i = 0; i < 3; i++) {
						g.setColor(new java.awt.Color(0, 0, 0, 90));
						g.drawString("" + letters.charAt(i), x + 4, 124);
						g.setColor(cols[i]);
						g.drawString("" + letters.charAt(i), x, 120);
						x += g.getFontMetrics().charWidth(letters.charAt(i)) + 10;
					}
					g.dispose();
				}
			};
			title.setOpaque(false);
			title.setPreferredSize(new Dimension(500, 150));
			c.gridy = 0;
			add(title, c);
			RoundButton play = new RoundButton("Play", true);
			RoundButton set = new RoundButton("Settings", false);
			RoundButton quit = new RoundButton("Quit", false);
			play.addActionListener(e -> showScreen("setup"));
			set.addActionListener(e -> showScreen("settings"));
			quit.addActionListener(e -> System.exit(0));
			c.gridy = 1;
			add(play, c);
			c.gridy = 2;
			add(set, c);
			c.gridy = 3;
			add(quit, c);
		}
	}
	
	// ------------------------------------------------------------------ settings
	
	class SettingsScreen extends FeltPanel {
		private final JCheckBox stacking = box("Stacking: +2 on +2 passes the penalty on");
		private final JCheckBox jumpIn = box("Jump-in: play the exact same card out of turn");
		private final JCheckBox zeroSeven = box("0-7: a 0 passes every hand around, a 7 swaps hands");
		private final JCheckBox callUno = box("Call UNO on your last card (penalty if you forget)");
		private final JCheckBox drawThenPlay = box("Draw one card, then play it or pass");
		private final JCheckBox forcedPlay = box("Forced play: a drawn card you can play is played for you");
		private final JCheckBox challenge = box("Challenge a Wild Draw Four");
		private final JComboBox<String> odds = new JComboBox<String>(new String[] {"Equal: every card type equally likely", "Classic: real UNO deck odds"});
		
		SettingsScreen() {
			GridBagConstraints c = new GridBagConstraints();
			c.gridx = 0;
			c.anchor = GridBagConstraints.WEST;
			c.insets = new Insets(5, 0, 5, 0);
			c.gridy = 0;
			c.anchor = GridBagConstraints.CENTER;
			add(label("Settings", 40, true), c);
			c.anchor = GridBagConstraints.WEST;
			JCheckBox[] boxes = {stacking, jumpIn, zeroSeven, callUno, drawThenPlay, forcedPlay, challenge};
			for(int i = 0; i < boxes.length; i++) {
				c.gridy = 1 + i;
				add(boxes[i], c);
			}
			c.gridy = 8;
			add(label("Card odds", 18, true), c);
			c.gridy = 9;
			odds.setFont(new Font("SansSerif", Font.PLAIN, 16));
			add(odds, c);
			c.gridy = 10;
			c.anchor = GridBagConstraints.CENTER;
			add(label("Heads up: card odds, draw one card and forced play work now; the other rules don't do anything yet.", 14, false), c);
			JPanel buttons = new JPanel();
			buttons.setOpaque(false);
			RoundButton save = new RoundButton("Save", true);
			RoundButton back = new RoundButton("Back", false);
			save.addActionListener(e -> {
				save();
				showScreen("menu");
			});
			back.addActionListener(e -> showScreen("menu"));
			buttons.add(save);
			buttons.add(back);
			c.gridy = 11;
			c.insets = new Insets(18, 0, 0, 0);
			add(buttons, c);
		}
		
		private JCheckBox box(String text) {
			JCheckBox b = new JCheckBox(text);
			b.setOpaque(false);
			b.setForeground(java.awt.Color.WHITE);
			b.setFont(new Font("SansSerif", Font.PLAIN, 18));
			b.setFocusPainted(false);
			return b;
		}
		
		// show what is in the rules file (or the defaults)
		void load() {
			Rules r = new Rules();
			try {
				SaveFile.loadRules(r);
			} catch (IOException e) {
				e.printStackTrace();
			}
			stacking.setSelected(r.getStacking());
			jumpIn.setSelected(r.getJumpIn());
			zeroSeven.setSelected(r.getZeroSeven());
			callUno.setSelected(r.getCallUno());
			drawThenPlay.setSelected(r.getDrawThenPlay());
			forcedPlay.setSelected(r.getForcedPlay());
			challenge.setSelected(r.getChallengeWildFour());
			odds.setSelectedIndex(r.getCardOdds() == CardOdds.CLASSIC ? 1 : 0);
		}
		
		void save() {
			Rules r = new Rules();
			r.setStacking(stacking.isSelected());
			r.setJumpIn(jumpIn.isSelected());
			r.setZeroSeven(zeroSeven.isSelected());
			r.setCallUno(callUno.isSelected());
			r.setDrawThenPlay(drawThenPlay.isSelected());
			r.setForcedPlay(forcedPlay.isSelected());
			r.setChallengeWildFour(challenge.isSelected());
			r.setCardOdds(odds.getSelectedIndex() == 1 ? CardOdds.CLASSIC : CardOdds.EQUAL);
			try {
				SaveFile.saveRules(r);
			} catch (IOException e) {
				e.printStackTrace();
			}
		}
	}
	
	// ------------------------------------------------------------------ game setup
	
	class SetupScreen extends FeltPanel {
		private int count = 2;
		private final JTextField[] names = new JTextField[4];
		private final JComboBox<String>[] seats = new JComboBox[4];
		private final JLabel[] rowLabels = new JLabel[4];
		private final RoundButton[] countButtons = new RoundButton[3];
		private final JComboBox<String> matchType = new JComboBox<String>(new String[] {"One round", "First to a score", "Set number of rounds"});
		private final JTextField matchNumber = new JTextField("100", 6);
		private final JLabel message = label(" ", 15, false);
		
		SetupScreen() {
			GridBagConstraints c = new GridBagConstraints();
			c.gridx = 0;
			c.gridwidth = 3;
			c.insets = new Insets(6, 6, 6, 6);
			c.gridy = 0;
			add(label("New game", 40, true), c);
			
			JPanel counts = new JPanel();
			counts.setOpaque(false);
			counts.add(label("Players:  ", 18, true));
			for(int i = 0; i < 3; i++) {
				final int n = i + 2;
				countButtons[i] = new RoundButton("" + n, n == count);
				countButtons[i].setPreferredSize(new Dimension(60, 44));
				countButtons[i].addActionListener(e -> setCount(n));
				counts.add(countButtons[i]);
			}
			c.gridy = 1;
			add(counts, c);
			
			c.gridwidth = 1;
			for(int i = 0; i < 4; i++) {
				rowLabels[i] = label("Player " + (i + 1), 18, true);
				names[i] = new JTextField("Player " + (i + 1), 14);
				names[i].setFont(new Font("SansSerif", Font.PLAIN, 18));
				seats[i] = new JComboBox<String>(new String[] {"Human", "Claude (AI)"});
				seats[i].setFont(new Font("SansSerif", Font.PLAIN, 16));
				final int row = i;
				seats[i].addActionListener(e -> seatChanged(row));
				c.gridy = 2 + i;
				c.gridx = 0;
				add(rowLabels[i], c);
				c.gridx = 1;
				add(names[i], c);
				c.gridx = 2;
				add(seats[i], c);
			}
			// how the match is played: one round, first to a score, or a set number of rounds (most points wins)
			matchType.setFont(new Font("SansSerif", Font.PLAIN, 16));
			matchNumber.setFont(new Font("SansSerif", Font.PLAIN, 18));
			matchNumber.setEnabled(false);
			matchType.addActionListener(e -> matchNumber.setEnabled(matchType.getSelectedIndex() != 0));
			c.gridwidth = 1;
			c.gridy = 6;
			c.gridx = 0;
			add(label("Match", 18, true), c);
			c.gridx = 1;
			add(matchType, c);
			c.gridx = 2;
			add(matchNumber, c);
			c.gridx = 0;
			c.gridwidth = 3;
			c.gridy = 7;
			add(message, c);
			JPanel buttons = new JPanel();
			buttons.setOpaque(false);
			RoundButton start = new RoundButton("Start", true);
			RoundButton back = new RoundButton("Back", false);
			start.addActionListener(e -> start());
			back.addActionListener(e -> showScreen("menu"));
			buttons.add(start);
			buttons.add(back);
			c.gridy = 8;
			add(buttons, c);
			setCount(2);
		}
		
		private void setCount(int n) {
			count = n;
			for(int i = 0; i < 3; i++) {
				countButtons[i].main = (i + 2) == n;
				countButtons[i].setForeground((i + 2) == n ? new java.awt.Color(0x222222) : java.awt.Color.WHITE);
				countButtons[i].repaint();
			}
			for(int i = 0; i < 4; i++) {
				boolean on = i < n;
				rowLabels[i].setVisible(on);
				names[i].setVisible(on);
				seats[i].setVisible(on);
			}
		}
		
		// a Claude seat is always called Claude, that is how the game finds it
		private void seatChanged(int row) {
			boolean claude = seats[row].getSelectedIndex() == 1;
			if(claude) {
				names[row].setText("Claude");
				names[row].setEnabled(false);
			} else {
				names[row].setText("Player " + (row + 1));
				names[row].setEnabled(true);
			}
		}
		
		private void start() {
			ArrayList<Player> list = new ArrayList<Player>();
			int claudes = 0;
			for(int i = 0; i < count; i++) {
				String name = names[i].getText().trim();
				boolean claude = seats[i].getSelectedIndex() == 1;
				if(claude)
					claudes++;
				if(name.isEmpty()) {
					message.setText("Every player needs a name.");
					return;
				}
				if(!claude && ClaudeBridge.isClaudeName(name)) {
					message.setText("The name Claude is only for the Claude seat.");
					return;
				}
				for(Player p : list) {
					if(p.getName().equalsIgnoreCase(name)) {
						message.setText("Two players can't have the same name.");
						return;
					}
				}
				list.add(new Player(name, claude ? PlayerType.Claude : PlayerType.human));
			}
			if(claudes > 1) {
				message.setText("Only one player can be Claude.");
				return;
			}
			int pointsTarget = 0, roundsLimit = 0;
			if(matchType.getSelectedIndex() != 0) {
				int number;
				try {
					number = Integer.parseInt(matchNumber.getText().trim());
				} catch (NumberFormatException e) {
					message.setText("Type a whole number for the score or the rounds.");
					return;
				}
				if(number < 1) {
					message.setText("The number has to be at least 1.");
					return;
				}
				if(matchType.getSelectedIndex() == 1)
					pointsTarget = number;
				else
					roundsLimit = number;
			}
			message.setText(" ");
			startGame(list.toArray(new Player[0]), pointsTarget, roundsLimit);
		}
	}
}
