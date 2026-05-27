import javax.swing.*;
import javax.swing.event.ChangeEvent;
import javax.swing.event.ChangeListener;
import java.awt.*;
import java.awt.event.*;
import java.util.Random;
// audios
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.Clip;
import javax.sound.sampled.FloatControl;
import java.io.File;

// backgrounds panel
class BackgroundPanel extends JPanel {
    private Image backgroundImage;

    public BackgroundPanel(String fileName) {
        setBackgroundImage(fileName);
    }

    public void setBackgroundImage(String fileName) {
        if (fileName == null) {
            this.backgroundImage = null;
        } else {
            try {
                this.backgroundImage = new ImageIcon(fileName).getImage();
            } catch (Exception e) {
                System.err.println("Could not find background file: " + fileName);
                this.backgroundImage = null; 
            }
        }
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        if (backgroundImage != null) {
            g.drawImage(backgroundImage, 0, 0, getWidth(), getHeight(), this);
        }
    }
}

public class DragonBattleArena extends JFrame implements ActionListener {

    // game variables
    int playerHP = 100;
    int enemyHP = 100;

    // dragon selection variable
    String playerDragonType = "fire";
    String enemyDragonType = "fire";

    // difficulty settings 
    int enemyMinDamage = 5;
    int enemyMaxDamage = 15;

    // audio settings
    boolean isSoundOn = true; 
    private Clip menuMusicClip;   
    private Clip battleMusicClip; 
    private String currentTrack = "menu"; 
    private int currentVolumeLevel = 75; 

    Random random = new Random();

    // cooldowns
    int fireCooldown = 0;
    int iceCooldown = 0;
    int ultimateCooldown = 0;

    // glow effect variable
    boolean showHealGlow = false;
    int glowAlpha = 0; 

    // panels
    BackgroundPanel menuPanel;
    BackgroundPanel gamePanel;
    JPanel overlayPanel; 

    // labels
    JLabel playerLabel;
    JLabel enemyLabel;
    JLabel messageLabel;
    JLabel countdownLabel; 
    JLabel playerDragon; 
    JLabel enemyDragon;  
    JLabel resultLabel; 
    JLabel damageSummaryLabel; 

    // hp bars
    JProgressBar playerBar;
    JProgressBar enemyBar;

    // game buttons
    JButton fireButton;
    JButton iceButton;
    JButton healButton;
    JButton ultimateButton;
    JButton restartButton;
    JButton menuButton;
    JButton optionsButtonGame; 
    JButton overlayRestartButton; 

    // menu buttons
    JButton startButton;
    JButton optionsButton;
    JButton exitButton;

    // countdown variable
    private int countdownSeconds = 3;

    private ImageIcon createIcon(String fileName, int width, int height) {
        try {
            ImageIcon icon = new ImageIcon(fileName);
            Image img = icon.getImage().getScaledInstance(width, height, Image.SCALE_SMOOTH);
            return new ImageIcon(img);
        } catch (Exception e) {
            System.err.println("Could not find asset file: " + fileName);
            return new ImageIcon();
        }
    }

    public DragonBattleArena() {

        // window settings
        setTitle("Dragon Battle Arena");
        setSize(900, 600);
        setLayout(null);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        setResizable(false);

        // load musics on boot
        loadAudioClips();
        
        // push initial mix volumes to hardware lines
        syncGlobalVolumeSettings();
        switchMusicTrack("menu");

        // =========================
        // MAIN MENU PANEL
        // =========================
        menuPanel = new BackgroundPanel("dragonmenu.png");
        menuPanel.setLayout(null);
        menuPanel.setBounds(0, 0, 900, 600);

        JLabel menuTitle = new JLabel("DRAGON BATTLE ARENA", SwingConstants.CENTER);
        menuTitle.setBounds(150, 50, 600, 60);
        menuTitle.setFont(new Font("Arial", Font.BOLD, 40));
        menuTitle.setForeground(Color.WHITE);
        menuPanel.add(menuTitle);

        startButton = new JButton("START GAME");
        startButton.setBounds(320, 330, 250, 50);
        startButton.setFont(new Font("Arial", Font.BOLD, 20));
        startButton.addActionListener(this);
        menuPanel.add(startButton);

        optionsButton = new JButton("OPTIONS");
        optionsButton.setBounds(320, 400, 250, 50);
        optionsButton.setFont(new Font("Arial", Font.BOLD, 20));
        optionsButton.addActionListener(this);
        menuPanel.add(optionsButton);

        exitButton = new JButton("EXIT");
        exitButton.setBounds(320, 470, 250, 50);
        exitButton.setFont(new Font("Arial", Font.BOLD, 20));
        exitButton.addActionListener(this);
        menuPanel.add(exitButton);

        add(menuPanel);

        // =========================
        // GAME PANEL
        // =========================
        gamePanel = new BackgroundPanel("background.jpg");
        gamePanel.setLayout(null);
        gamePanel.setBounds(0, 0, 900, 600);
        gamePanel.setVisible(false);

        // =========================
        // END GAME OVERLAY PANEL
        // =========================
        overlayPanel = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2d = (Graphics2D) g.create();
                g2d.setColor(new Color(0, 0, 0, 200));
                g2d.fillRect(0, 0, getWidth(), getHeight());
                g2d.dispose();
                super.paintComponent(g);
            }
        };
        overlayPanel.setOpaque(false);
        overlayPanel.setLayout(null);
        overlayPanel.setBounds(0, 0, 900, 600);
        overlayPanel.setVisible(false);

        resultLabel = new JLabel("", SwingConstants.CENTER);
        resultLabel.setBounds(150, 130, 600, 80);
        resultLabel.setFont(new Font("Impact", Font.PLAIN, 75));
        overlayPanel.add(resultLabel);

        damageSummaryLabel = new JLabel("", SwingConstants.CENTER);
        damageSummaryLabel.setBounds(100, 230, 700, 40);
        damageSummaryLabel.setFont(new Font("Arial", Font.ITALIC, 18));
        damageSummaryLabel.setForeground(Color.LIGHT_GRAY);
        overlayPanel.add(damageSummaryLabel);

        overlayRestartButton = new JButton("RESTART MATCH");
        overlayRestartButton.setBounds(350, 320, 200, 50);
        overlayRestartButton.setFont(new Font("Arial", Font.BOLD, 18));
        overlayRestartButton.addActionListener(this);
        overlayPanel.add(overlayRestartButton);

        gamePanel.add(overlayPanel);

        menuButton = new JButton("Menu");
        menuButton.setBounds(10, 10, 100, 35);
        menuButton.setFont(new Font("Arial", Font.BOLD, 14));
        menuButton.addActionListener(this);
        gamePanel.add(menuButton);

        optionsButtonGame = new JButton("🎵 Music");
        optionsButtonGame.setBounds(120, 10, 120, 35);
        optionsButtonGame.setFont(new Font("Arial", Font.BOLD, 14));
        optionsButtonGame.addActionListener(this);
        gamePanel.add(optionsButtonGame);

        countdownLabel = new JLabel("", SwingConstants.CENTER);
        countdownLabel.setBounds(200, 40, 500, 50);
        countdownLabel.setFont(new Font("Arial", Font.BOLD, 36));
        countdownLabel.setForeground(Color.BLACK); 
        gamePanel.add(countdownLabel);

        playerLabel = new JLabel("Your Dragon HP: 100");
        playerLabel.setBounds(70, 350, 250, 30);
        playerLabel.setFont(new Font("Arial", Font.BOLD, 18));
        playerLabel.setForeground(Color.WHITE);
        gamePanel.add(playerLabel);

        enemyLabel = new JLabel("Enemy Dragon HP: 100");
        enemyLabel.setBounds(560, 100, 250, 30);
        enemyLabel.setFont(new Font("Arial", Font.BOLD, 18));
        enemyLabel.setForeground(Color.WHITE);
        gamePanel.add(enemyLabel);

        playerBar = new JProgressBar(0, 100);
        playerBar.setValue(100);
        playerBar.setBounds(50, 390, 250, 30);
        playerBar.setStringPainted(true);
        playerBar.setForeground(Color.GREEN);
        gamePanel.add(playerBar);

        enemyBar = new JProgressBar(0, 100);
        enemyBar.setValue(100);
        enemyBar.setBounds(530, 140, 250, 30);
        enemyBar.setStringPainted(true);
        enemyBar.setForeground(Color.RED);
        gamePanel.add(enemyBar);

        // PLAYER DRAGON IMAGE
        ImageIcon playerIcon = createIcon(playerDragonType + "_player.png", 250, 250);
        playerDragon = new JLabel(playerIcon) {
            @Override
            protected void paintComponent(Graphics g) {
                if (showHealGlow) {
                    Graphics2D g2d = (Graphics2D) g.create();
                    g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    
                    Color glowColor = new Color(0, 255, 100, glowAlpha);
                    g2d.setColor(glowColor);
                    g2d.fillOval(10, 10, getWidth() - 20, getHeight() - 20);
                    
                    g2d.dispose();
                }
                super.paintComponent(g); 
            }
        };
        playerDragon.setBounds(60, 120, 250, 250);
        gamePanel.add(playerDragon);

        // ENEMY DRAGON IMAGE
        ImageIcon enemyIcon = createIcon(enemyDragonType + "_enemy.png", 250, 250);
        enemyDragon = new JLabel(enemyIcon);
        enemyDragon.setBounds(520, 170, 250, 250);
        gamePanel.add(enemyDragon);

        messageLabel = new JLabel("Battle Start!", SwingConstants.CENTER);
        messageLabel.setBounds(100, 430, 700, 40);
        messageLabel.setFont(new Font("Arial", Font.BOLD, 20));
        messageLabel.setForeground(Color.BLACK); 
        gamePanel.add(messageLabel);

        fireButton = new JButton("Attack 1");
        fireButton.setBounds(50, 500, 150, 40);
        fireButton.addActionListener(this);
        gamePanel.add(fireButton);

        iceButton = new JButton("Attack 2");
        iceButton.setBounds(220, 500, 150, 40);
        iceButton.addActionListener(this);
        gamePanel.add(iceButton);

        healButton = new JButton("Heal");
        healButton.setBounds(390, 500, 150, 40);
        healButton.addActionListener(this);
        gamePanel.add(healButton);

        generateGlowSystem(); 

        ultimateButton = new JButton("Ultimate");
        ultimateButton.setBounds(560, 500, 150, 40);
        ultimateButton.addActionListener(this);
        gamePanel.add(ultimateButton);

        restartButton = new JButton("Restart");
        restartButton.setBounds(730, 500, 120, 40);
        restartButton.addActionListener(this);
        gamePanel.add(restartButton);

        add(gamePanel);
        setVisible(true);
    }

    private void loadAudioClips() {
        try {
            File menuFile = new File("menumusic.wav");
            if (menuFile.exists()) {
                AudioInputStream audioInput = AudioSystem.getAudioInputStream(menuFile);
                menuMusicClip = AudioSystem.getClip();
                menuMusicClip.open(audioInput);
            } else {
                System.err.println("Could not find file: menumusic.wav");
            }

            File battleFile = new File("battlemusic.wav");
            if (battleFile.exists()) {
                AudioInputStream audioInput = AudioSystem.getAudioInputStream(battleFile);
                battleMusicClip = AudioSystem.getClip();
                battleMusicClip.open(audioInput);
            } else {
                System.err.println("Could not find file: battlemusic.wav");
            }
        } catch (Exception e) {
            System.err.println("Error reading audio data components: " + e.getMessage());
        }
    }

    private void playSFX(String fileName) {
        if (!isSoundOn) return; 
        
        new Thread(() -> {
            try {
                File soundFile = new File(fileName);
                if (soundFile.exists()) {
                    AudioInputStream audioInput = AudioSystem.getAudioInputStream(soundFile);
                    Clip sfxClip = AudioSystem.getClip();
                    sfxClip.open(audioInput);
                    
                    sfxClip.addLineListener(event -> {
                        if (event.getType() == javax.sound.sampled.LineEvent.Type.STOP) {
                            event.getLine().close();
                        }
                    });
                    
                    setClipVolume(sfxClip, currentVolumeLevel);
                    sfxClip.setFramePosition(0); 
                    sfxClip.start(); 
                } else {
                    System.err.println("Could not find file: " + fileName);
                }
            } catch (Exception e) {
                System.err.println("Error playing sound effect: " + e.getMessage());
            }
        }).start();
    }

    private void setClipVolume(Clip clip, int volumePercent) {
        if (clip == null || !clip.isOpen()) return;
        try {
            if (clip.isControlSupported(FloatControl.Type.MASTER_GAIN)) {
                FloatControl gainControl = (FloatControl) clip.getControl(FloatControl.Type.MASTER_GAIN);
                
                if (volumePercent <= 0) {
                    gainControl.setValue(gainControl.getMinimum()); 
                } else {
                    float volume = volumePercent / 100.0f;
                    float dB = (float) (Math.log(volume) / Math.log(10.0) * 20.0);
                    
                    if (dB < gainControl.getMinimum()) dB = gainControl.getMinimum();
                    if (dB > gainControl.getMaximum()) dB = gainControl.getMaximum();
                    
                    gainControl.setValue(dB);
                }
            }
        } catch (Exception e) {
            System.err.println("Failed to update track mixer gain control line data: " + e.getMessage());
        }
    }

    private void syncGlobalVolumeSettings() {
        if (!isSoundOn) {
            setClipVolume(menuMusicClip, 0);
            setClipVolume(battleMusicClip, 0);
        } else {
            setClipVolume(menuMusicClip, currentVolumeLevel);
            setClipVolume(battleMusicClip, currentVolumeLevel);
        }
    }

    private void switchMusicTrack(String trackType) {
        currentTrack = trackType;

        if (menuMusicClip != null) menuMusicClip.stop();
        if (battleMusicClip != null) battleMusicClip.stop();

        if (!isSoundOn) return;

        if (trackType.equalsIgnoreCase("menu") && menuMusicClip != null) {
            menuMusicClip.setFramePosition(0); 
            menuMusicClip.start();
            menuMusicClip.loop(Clip.LOOP_CONTINUOUSLY);
        } else if (trackType.equalsIgnoreCase("battle") && battleMusicClip != null) {
            battleMusicClip.setFramePosition(0); 
            battleMusicClip.start();
            battleMusicClip.loop(Clip.LOOP_CONTINUOUSLY);
        }
    }

    private void syncAudioState() {
        if (isSoundOn) {
            switchMusicTrack(currentTrack); 
        } else {
            if (menuMusicClip != null) menuMusicClip.stop();
            if (battleMusicClip != null) battleMusicClip.stop();
        }
    }

    private void openAudioSettingsDialog() {
        JDialog audioDialog = new JDialog(this, "Audio Settings", true);
        audioDialog.setSize(350, 200);
        audioDialog.setLayout(new GridLayout(4, 1, 10, 10));
        audioDialog.setLocationRelativeTo(this);

        JCheckBox muteCheck = new JCheckBox("Mute All Sounds", !isSoundOn);
        muteCheck.setFont(new Font("Arial", Font.BOLD, 14));
        muteCheck.setHorizontalAlignment(SwingConstants.CENTER);

        JLabel sliderLabel = new JLabel("Master Volume: " + currentVolumeLevel + "%", SwingConstants.CENTER);
        sliderLabel.setFont(new Font("Arial", Font.BOLD, 14));

        JSlider volumeSlider = new JSlider(JSlider.HORIZONTAL, 0, 100, currentVolumeLevel);
        volumeSlider.setEnabled(isSoundOn); 

        volumeSlider.addChangeListener(new ChangeListener() {
            @Override
            public void stateChanged(ChangeEvent e) {
                currentVolumeLevel = volumeSlider.getValue();
                sliderLabel.setText("Master Volume: " + currentVolumeLevel + "%");
                syncGlobalVolumeSettings(); 
            }
        });

        muteCheck.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                isSoundOn = !muteCheck.isSelected();
                volumeSlider.setEnabled(isSoundOn);
                syncAudioState();
                syncGlobalVolumeSettings();
            }
        });

        JButton closeBtn = new JButton("Save & Close");
        closeBtn.addActionListener(ae -> audioDialog.dispose());

        audioDialog.add(muteCheck);
        audioDialog.add(sliderLabel);
        audioDialog.add(volumeSlider);
        audioDialog.add(closeBtn);
        audioDialog.setVisible(true);
    }

    private Timer glowFadeTimer;
    private void generateGlowSystem() {
        glowFadeTimer = new Timer(30, new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                if (showHealGlow) {
                    glowAlpha -= 8; 
                    if (glowAlpha <= 0) {
                        glowAlpha = 0;
                        showHealGlow = false;
                        glowFadeTimer.stop();
                    }
                    playerDragon.repaint();
                }
            }
        });
    }

    private void startMatchCountdown() {
        disableButtons();
        restartButton.setEnabled(false); 
        countdownSeconds = 3;
        countdownLabel.setText("" + countdownSeconds);
        messageLabel.setText("Get Ready...");
        
        if (isSoundOn) {
            Toolkit.getDefaultToolkit().beep();
        }

        Timer countdownTimer = new Timer(1000, new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                countdownSeconds--;
                if (countdownSeconds > 0) {
                    countdownLabel.setText("" + countdownSeconds);
                    if (isSoundOn) {
                        Toolkit.getDefaultToolkit().beep();
                    }
                } else if (countdownSeconds == 0) {
                    countdownLabel.setText("FIGHT!");
                    if (isSoundOn) {
                        Toolkit.getDefaultToolkit().beep();
                    }
                } else {
                    countdownLabel.setText(""); 
                    messageLabel.setText("Your turn! Choose an attack.");
                    enableButtons();
                    restartButton.setEnabled(true);
                    ((Timer)e.getSource()).stop();
                }
            }
        });
        countdownTimer.start();
    }

    public void triggerHealGlowEffect() {
        glowAlpha = 180; 
        showHealGlow = true;
        glowFadeTimer.start();
    }

    public void vibratePlayerDragon() {
        new Thread(() -> {
            int originalX = 60;
            int originalY = 120;
            int shakeIntensity = 8;

            for (int i = 0; i < 15; i++) {
                int offsetX = random.nextInt(shakeIntensity * 2) - shakeIntensity;
                int offsetY = random.nextInt(shakeIntensity * 2) - shakeIntensity;
                
                SwingUtilities.invokeLater(() -> 
                    playerDragon.setBounds(originalX + offsetX, originalY + offsetY, 250, 250)
                );

                try { Thread.sleep(20); } catch (InterruptedException ex) { ex.printStackTrace(); }
            }

            SwingUtilities.invokeLater(() -> playerDragon.setBounds(originalX, originalY, 250, 250));
        }).start();
    }

    public void vibrateEnemyDragon() {
        new Thread(() -> {
            int originalX = 520;
            int originalY = 170;
            int shakeIntensity = 8;

            for (int i = 0; i < 15; i++) {
                int offsetX = random.nextInt(shakeIntensity * 2) - shakeIntensity;
                int offsetY = random.nextInt(shakeIntensity * 2) - shakeIntensity;
                
                SwingUtilities.invokeLater(() -> 
                    enemyDragon.setBounds(originalX + offsetX, originalY + offsetY, 250, 250)
                );

                try { Thread.sleep(20); } catch (InterruptedException ex) { ex.printStackTrace(); }
            }

            SwingUtilities.invokeLater(() -> enemyDragon.setBounds(originalX, originalY, 250, 250));
        }).start();
    }

    private void triggerGameOverSequence(boolean isPlayerVictory, String finalCombatDetails) {
        disableButtons();
        restartButton.setEnabled(false);
        if (battleMusicClip != null) battleMusicClip.stop(); 

        Timer endScreenTimer = new Timer(1000, new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                damageSummaryLabel.setText(finalCombatDetails); 
                if (isPlayerVictory) {
                    resultLabel.setText("VICTORY");
                    resultLabel.setForeground(new Color(50, 255, 100)); 
                    playSFX("victory.wav");
                } else {
                    resultLabel.setText("DEFEAT");
                    resultLabel.setForeground(new Color(255, 50, 50)); 
                    playSFX("defeat.wav");
                }
                overlayPanel.setVisible(true);
                ((Timer)e.getSource()).stop();
            }
        });
        endScreenTimer.setRepeats(false);
        endScreenTimer.start();
    }

    @Override
    public void actionPerformed(ActionEvent e) {
        if (e.getSource() != fireButton && e.getSource() != iceButton && 
            e.getSource() != healButton && e.getSource() != ultimateButton && e.getSource() != overlayRestartButton) {
            playSFX("click.wav");
        }

        if (e.getSource() == startButton) {
            String[] dragons = {"Fire", "Water", "Gold", "Dading"};
            
            // Player Selection Screen
            int pChoice = JOptionPane.showOptionDialog(this, "Choose Your Dragon:", "Character Selection",
                    JOptionPane.DEFAULT_OPTION, JOptionPane.QUESTION_MESSAGE, null, dragons, dragons[0]);
            if (pChoice == -1) return; 
            
            // Enemy Selection Screen
            String[] enemyDragonsOptions = {"Fire", "Water", "Gold", "Dading", "Random"};
            int eChoice = JOptionPane.showOptionDialog(this, "Choose Enemy Dragon:", "Opponent Selection",
                    JOptionPane.DEFAULT_OPTION, JOptionPane.QUESTION_MESSAGE, null, enemyDragonsOptions, enemyDragonsOptions[0]);
            if (eChoice == -1) return; 

            // Set Dragon Types
            playerDragonType = dragons[pChoice].toLowerCase();
            if (eChoice == 4) {
                enemyDragonType = dragons[random.nextInt(4)].toLowerCase();
            } else {
                enemyDragonType = dragons[eChoice].toLowerCase();
            }

            // Apply Chosen Skin Variations
            playerDragon.setIcon(createIcon(playerDragonType + "_player.png", 250, 250));
            enemyDragon.setIcon(createIcon(enemyDragonType + "_enemy.png", 250, 250));

            menuPanel.setVisible(false);
            gamePanel.setVisible(true);
            switchMusicTrack("battle"); 
            updateButtonText(); 
            startMatchCountdown(); 
        }

        if (e.getSource() == optionsButtonGame) {
            openAudioSettingsDialog();
        }

        if (e.getSource() == optionsButton) {
            String[] options = {"Change Theme", "Difficulty Mode", "Audio Settings", "Cancel"};
            int choice = JOptionPane.showOptionDialog(null, "Choose an option:", "Options",
                    JOptionPane.DEFAULT_OPTION, JOptionPane.INFORMATION_MESSAGE, null, options, options[0]);

            if (choice == 0) {
                String[] themes = {"Default Image", "Dark Solid", "Blue Solid", "Red Solid"};
                int themeChoice = JOptionPane.showOptionDialog(null, "Select Theme:", "Theme Settings",
                        JOptionPane.DEFAULT_OPTION, JOptionPane.INFORMATION_MESSAGE, null, themes, themes[0]);

                if (themeChoice == 0) {
                    gamePanel.setBackgroundImage("background.jpg");
                } else {
                    gamePanel.setBackgroundImage(null); 
                    if (themeChoice == 1) gamePanel.setBackground(new Color(20, 20, 40));
                    if (themeChoice == 2) gamePanel.setBackground(new Color(30, 60, 120));
                    if (themeChoice == 3) gamePanel.setBackground(new Color(120, 30, 30));
                }
            }

            if (choice == 1) {
                String[] diff = {"Easy", "Normal", "RAGE MODE (Hard)"};
                int diffChoice = JOptionPane.showOptionDialog(null, "Select Difficulty:", "Difficulty Settings",
                        JOptionPane.DEFAULT_OPTION, JOptionPane.INFORMATION_MESSAGE, null, diff, diff[0]);

                if (diffChoice == 0) { 
                    enemyMinDamage = 3; 
                    enemyMaxDamage = 10; 
                    JOptionPane.showMessageDialog(null, "Easy Mode activated."); 
                }
                else if (diffChoice == 1) { 
                    enemyMinDamage = 5; 
                    enemyMaxDamage = 15; 
                    JOptionPane.showMessageDialog(null, "Normal Mode activated."); 
                }
                else if (diffChoice == 2) { 
                    // BRUTAL HARD MODE PARAMETERS
                    enemyMinDamage = 18; 
                    enemyMaxDamage = 32; 
                    JOptionPane.showMessageDialog(null, "⚠️ RAGE HARD MODE ENGAGED!\nEnemy has higher damage, 35% Crit Rate, and 30% Lifesteal!"); 
                }
            }

            if (choice == 2) {
                openAudioSettingsDialog(); 
            }
        }

        if (e.getSource() == exitButton) {
            System.exit(0);
        }

        if (e.getSource() == menuButton) {
            int choice = JOptionPane.showConfirmDialog(null, "Return to Main Menu?", "Menu", JOptionPane.YES_NO_OPTION);
            if (choice == JOptionPane.YES_OPTION) {
                gamePanel.setVisible(false);
                menuPanel.setVisible(true);
                switchMusicTrack("menu"); 
                restartGame();
            }
        }

        if (e.getSource() == fireButton) {
            if (fireCooldown > 0) { messageLabel.setText("Attack 1 is on cooldown!"); return; }
            executeTurn(10, 20, "Fire Blast");
            fireCooldown = 2; 
            updateButtonText();
        }

        if (e.getSource() == iceButton) {
            if (iceCooldown > 0) { messageLabel.setText("Attack 2 is on cooldown!"); return; }
            executeTurn(8, 18, "Ice Spike");
            iceCooldown = 3;
            updateButtonText();
        }

        if (e.getSource() == healButton) {
            executeHealTurn();
        }

        if (e.getSource() == ultimateButton) {
            if (ultimateCooldown > 0) { messageLabel.setText("Ultimate is on cooldown!"); return; }
            executeTurn(20, 35, "ULTIMATE ATTACK");
            ultimateCooldown = 4;
            updateButtonText();
        }

        if (e.getSource() == restartButton || e.getSource() == overlayRestartButton) {
            restartGame();
            switchMusicTrack("battle"); 
            startMatchCountdown(); 
        }
    }

    public void executeTurn(int minDamage, int maxDamage, String baseAttackName) {
        if (playerHP <= 0 || enemyHP <= 0) return;

        disableButtons();

        // 1. DETERMINE PLAYER'S UNIQUE MOVE NAMES AND DAMAGE MODIFIERS
        String actualAttackName = baseAttackName;
        int finalMinDmg = minDamage;
        int finalMaxDmg = maxDamage;

        if (baseAttackName.equals("Fire Blast")) {
            switch (playerDragonType) {
                case "fire":   actualAttackName = "Inferno Singe"; finalMinDmg = 15; finalMaxDmg = 25; break;
                case "water":  actualAttackName = "Aqua Jet";      finalMinDmg = 8;  finalMaxDmg = 15; break;
                case "gold":   actualAttackName = "Midas Touch";   finalMinDmg = 12; finalMaxDmg = 18; break;
                case "dading": actualAttackName = "Dading Slap";   finalMinDmg = 5;  finalMaxDmg = 30; break;
            }
        } else if (baseAttackName.equals("Ice Spike")) {
            switch (playerDragonType) {
                case "fire":   actualAttackName = "Magma Burst";   finalMinDmg = 10; finalMaxDmg = 18; break;
                case "water":  actualAttackName = "Tsunami Wave";  finalMinDmg = 12; finalMaxDmg = 20; break;
                case "gold":   actualAttackName = "Solid Strike";  finalMinDmg = 10; finalMaxDmg = 16; break;
                case "dading": actualAttackName = "Echo Rhythm";   finalMinDmg = 14; finalMaxDmg = 22; break;
            }
        } else if (baseAttackName.equals("ULTIMATE ATTACK")) {
            switch (playerDragonType) {
                case "fire":   actualAttackName = "SUPERNOVA";           finalMinDmg = 30; finalMaxDmg = 45; break;
                case "water":  actualAttackName = "HYDRO VORTEX";         finalMinDmg = 25; finalMaxDmg = 35; break;
                case "gold":   actualAttackName = "AURUM CRUSH";          finalMinDmg = 28; finalMaxDmg = 40; break;
                case "dading": actualAttackName = "LEGENDARY CRESCENDO";  finalMinDmg = 35; finalMaxDmg = 50; break;
            }
        }

        // 2. AUDIO PLAYBACK
        if (baseAttackName.equals("ULTIMATE ATTACK")) {
            if (playerDragonType.equals("dading")) {
                playSFX("dading_ultimate.wav");
            } else {
                playSFX("ultimate.wav");
            }
        } else {
            if (playerDragonType.equals("dading")) {
                playSFX("dading_attack.wav");
            } else {
                playSFX("attack.wav");
            }
        }

        // 3. CALCULATE DAMAGE WITH ACCURATE SCALERS
        int pDamage = random.nextInt(finalMaxDmg - finalMinDmg + 1) + finalMinDmg;
        boolean critical = random.nextInt(100) < 20;
        if (critical) pDamage *= 2;

        enemyHP = Math.max(0, enemyHP - pDamage);
        updateBars();
        vibrateEnemyDragon(); 

        final String playerTurnSummary = (critical ? "CRITICAL! " : "") + actualAttackName + " dealt " + pDamage + " dmg. ";

        if (enemyHP <= 0) {
            playSFX("dead.wav"); 
            enemyDragon.setIcon(createIcon(enemyDragonType + "_enemy_dead.png", 250, 250));
            messageLabel.setText(playerTurnSummary + "YOU WIN!");
            triggerGameOverSequence(true, playerTurnSummary.trim()); 
            return;
        }

        playSFX("hurt.wav");
        messageLabel.setText(playerTurnSummary + "Enemy is preparing to strike...");

        // 4. ENEMY ATTACK STEP (WITH BOSS MODE CRIT/LIFESTEAL MECHANICS)
        Timer enemyDelayTimer = new Timer(1000, new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent ae) {
                if (playerHP <= 0 || enemyHP <= 0) return;

                if (enemyDragonType.equals("dading")) {
                    playSFX("dading_attack.wav");
                } else {
                    playSFX("attack.wav");
                }

                String enemyMove = "Strike";
                switch (enemyDragonType) {
                    case "fire":   enemyMove = (random.nextBoolean() ? "Inferno Singe" : "Magma Burst"); break;
                    case "water":  enemyMove = (random.nextBoolean() ? "Aqua Jet" : "Tsunami Wave"); break;
                    case "gold":   enemyMove = (random.nextBoolean() ? "Midas Touch" : "Solid Strike"); break;
                    case "dading": enemyMove = (random.nextBoolean() ? "Dading Slap" : "Echo Rhythm"); break;
                }

                int eDamage = random.nextInt(enemyMaxDamage - enemyMinDamage + 1) + enemyMinDamage;
                
                // Hard mode dynamic calculations
                boolean enemyCrit = false;
                String modText = "";
                if (enemyMaxDamage == 32) { 
                    enemyCrit = random.nextInt(100) < 35; // Enhanced 35% crit logic
                    if (enemyCrit) eDamage *= 2;
                    
                    int lifeStolen = (int)(eDamage * 0.3); // 30% life siphon calculation
                    enemyHP = Math.min(100, enemyHP + lifeStolen);
                    modText = (enemyCrit ? "[CRIT " : "[") + "LIFESTEAL +" + lifeStolen + " HP] ";
                }

                playerHP = Math.max(0, playerHP - eDamage);
                updateBars();
                vibratePlayerDragon(); 

                String completeTurnOutcome = playerTurnSummary + "Enemy used " + modText + enemyMove + " for " + eDamage + " dmg!";
                messageLabel.setText(completeTurnOutcome);

                if (playerHP <= 0) {
                    playSFX("dead.wav"); 
                    playerDragon.setIcon(createIcon(playerDragonType + "_player_dead.png", 250, 250));
                    messageLabel.setText(completeTurnOutcome + " YOU LOST!");
                    triggerGameOverSequence(false, "The enemy dealt a final " + eDamage + " damage to down your dragon.");
                } else {
                    playSFX("hurt.wav");
                    enableButtons();
                }

                reduceCooldowns();
                updateButtonText();
            }
        });
        
        enemyDelayTimer.setRepeats(false); 
        enemyDelayTimer.start();
    }

    public void executeHealTurn() {
        if (playerHP <= 0 || enemyHP <= 0) return;

        disableButtons();
        triggerHealGlowEffect();
        
        playSFX("heal.wav");

        int heal = random.nextInt(15) + 10;
        playerHP = Math.min(100, playerHP + heal);
        updateBars();
        messageLabel.setText("Healed for " + heal + " HP! Enemy is charging an attack...");

        Timer enemyHealDelayTimer = new Timer(1000, new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent ae) {
                if (playerHP <= 0 || enemyHP <= 0) return;

                if (enemyDragonType.equals("dading")) {
                    playSFX("dading_attack.wav");
                } else {
                    playSFX("attack.wav");
                }

                String enemyMove = "Strike";
                switch (enemyDragonType) {
                    case "fire":   enemyMove = (random.nextBoolean() ? "Inferno Singe" : "Magma Burst"); break;
                    case "water":  enemyMove = (random.nextBoolean() ? "Aqua Jet" : "Tsunami Wave"); break;
                    case "gold":   enemyMove = (random.nextBoolean() ? "Midas Touch" : "Solid Strike"); break;
                    case "dading": enemyMove = (random.nextBoolean() ? "Dading Slap" : "Echo Rhythm"); break;
                }

                int eDamage = random.nextInt(enemyMaxDamage - enemyMinDamage + 1) + enemyMinDamage;
                
                // Hard mode dynamic calculations on heal punish
                boolean enemyCrit = false;
                String modText = "";
                if (enemyMaxDamage == 32) {
                    enemyCrit = random.nextInt(100) < 35;
                    if (enemyCrit) eDamage *= 2;
                    
                    int lifeStolen = (int)(eDamage * 0.3);
                    enemyHP = Math.min(100, enemyHP + lifeStolen);
                    modText = (enemyCrit ? "[CRIT " : "[") + "LIFESTEAL +" + lifeStolen + " HP] ";
                }

                playerHP = Math.max(0, playerHP - eDamage);
                updateBars();
                vibratePlayerDragon();

                if (playerHP <= 0) {
                    playSFX("dead.wav"); 
                    playerDragon.setIcon(createIcon(playerDragonType + "_player_dead.png", 250, 250));
                    messageLabel.setText("The enemy struck a fatal blow while you healed! YOU LOST!");
                    triggerGameOverSequence(false, "The enemy counter-hit you for " + eDamage + " damage while you tried to heal.");
                } else {
                    playSFX("hurt.wav");
                    messageLabel.setText("Healed for " + heal + " HP. Enemy used " + modText + enemyMove + " for " + eDamage + " dmg!");
                    enableButtons();
                }

                reduceCooldowns();
                updateButtonText();
            }
        });

        enemyHealDelayTimer.setRepeats(false);
        enemyHealDelayTimer.start();
    }

    public void reduceCooldowns() {
        if (fireCooldown > 0) fireCooldown--;
        if (iceCooldown > 0) iceCooldown--;
        if (ultimateCooldown > 0) ultimateCooldown--;
    }

    public void updateButtonText() {
        String name1 = "Attack 1";
        String name2 = "Attack 2";
        String nameUlt = "Ultimate";

        switch (playerDragonType) {
            case "fire":   name1 = "Inferno Singe"; name2 = "Magma Burst";  nameUlt = "SUPERNOVA"; break;
            case "water":  name1 = "Aqua Jet";      name2 = "Tsunami Wave"; nameUlt = "HYDRO VORTEX"; break;
            case "gold":   name1 = "Midas Touch";   name2 = "Solid Strike"; nameUlt = "AURUM CRUSH"; break;
            case "dading": name1 = "Dading Slap";   name2 = "Echo Rhythm";  nameUlt = "LEGENDARY CRESCENDO"; break;
        }

        fireButton.setText(fireCooldown > 0 ? name1 + " (" + fireCooldown + ")" : name1);
        iceButton.setText(iceCooldown > 0 ? name2 + " (" + iceCooldown + ")" : name2);
        ultimateButton.setText(ultimateCooldown > 0 ? nameUlt + " (" + ultimateCooldown + ")" : nameUlt);
    }

    public void updateBars() {
        playerBar.setValue(playerHP);
        enemyBar.setValue(enemyHP);
        playerLabel.setText("Your Dragon HP: " + playerHP);
        enemyLabel.setText("Enemy Dragon HP: " + enemyHP);
    }

    public void disableButtons() {
        fireButton.setEnabled(false);
        iceButton.setEnabled(false);
        healButton.setEnabled(false);
        ultimateButton.setEnabled(false);
    }

    public void enableButtons() {
        fireButton.setEnabled(true);
        iceButton.setEnabled(true);
        healButton.setEnabled(true);
        ultimateButton.setEnabled(true);
    }

    public void restartGame() {
        playerHP = 100;
        enemyHP = 100;
        fireCooldown = 0;
        iceCooldown = 0;
        ultimateCooldown = 0;
        showHealGlow = false;
        glowAlpha = 0;

        playerDragon.setIcon(createIcon(playerDragonType + "_player.png", 250, 250));
        enemyDragon.setIcon(createIcon(enemyDragonType + "_enemy.png", 250, 250));
        countdownLabel.setText(""); 
        overlayPanel.setVisible(false); 

        updateBars();
        updateButtonText();
        messageLabel.setText("Battle Restarted!");
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new DragonBattleArena());
    }
}