import java.awt.*;
import java.awt.event.*;
import java.io.*;
import java.util.ArrayList;
import java.util.Random;
import javax.sound.sampled.*;
import javax.swing.*;
 
public class SpaceInvaders extends JPanel implements ActionListener, KeyListener {
 
    // ─── Constants ────────────────────────────────────────────────────────────
    static final int WIDTH          = 600;
    static final int HEIGHT         = 600;
    static final int FINAL_LEVEL    = 10;
    static final int SHIELD_COST    = 15;
    static final int SHIELD_DURATION  = 15_000; // ms
    static final int SHIELD_COOLDOWN  = 20_000; // ms
    static final int HIT_COOLDOWN     = 500;    // ms — prevent multi-hit per bullet
    static final int SHOOT_COOLDOWN   = 250;    // ms — prevent bullet spam
    static final double MAX_ALIEN_SPEED = 2.8;
    static final String SAVE_FILE   = "highscore.dat";
 
    // ─── Game State ───────────────────────────────────────────────────────────
    // 0=menu, 1=playing, 2=game over, 3=story screen, 4=win
    int gameState = 0;
 
    // ─── Player ───────────────────────────────────────────────────────────────
    int   playerX      = 250;
    int   playerY      = 500;
    int   playerHealth = 3;
    int   playerPower  = 1;
    String playerName  = "";
 
    // ─── Shield ───────────────────────────────────────────────────────────────
    boolean shieldActive   = false;
    long    shieldEndTime  = 0;
    long    shieldCooldownEnd = 0;
    //____God Mode________________________________________________
    boolean godMode=false;
 
    // ─── Scoring ──────────────────────────────────────────────────────────────
    int    score      = 0;
    int    highScore  = 0;
    int    totalScore = 0;
    String highScorePlayer = "None";
 
    // ─── Level / Difficulty ───────────────────────────────────────────────────
    int    level          = 1;
    int    enemyCount     = 5;
    int    enemyShootRate = 30;
    double alienSpeed     = 1.5;
    int    alienDirection = 2;
 
    // ─── Timing ───────────────────────────────────────────────────────────────
    long lastHitTime  = 0;
    long lastShotTime = 0;
    int  shake        = 0;
 
    // ─── Story Screen ─────────────────────────────────────────────────────────
    String storyText      = "";
    long   storyStartTime = 0;
    int    storyDuration  = 3000;
 
    // ─── Entity Lists ─────────────────────────────────────────────────────────
    ArrayList<Rectangle> bullets      = new ArrayList<>();
    ArrayList<Rectangle> enemyBullets = new ArrayList<>();
    ArrayList<Enemy>     aliens       = new ArrayList<>();
    ArrayList<Particle>  particles    = new ArrayList<>();
    ArrayList<Point>     stars        = new ArrayList<>();
 
    // ─── Assets ───────────────────────────────────────────────────────────────
    Image shipImg, alienImg, bgImg,bg1;
    Image bgMoon, bgMars, bgSpace, bgFinal;
 
    Random rand  = new Random();
    Timer  timer;
 
    // ══════════════════════════════════════════════════════════════════════════
    // Inner Classes
    // ══════════════════════════════════════════════════════════════════════════
 
    class Enemy {
        Rectangle rect;
        int   health;
        Color color;
        boolean isChaser;
 
        Enemy(Rectangle r, int h, Color c, boolean chaser) {
            rect     = r;
            health   = h;
            color    = c;
            isChaser = chaser;
        }
    }
 
    class Particle {
        int x, y, dx, dy, life;
 
        Particle(int x, int y) {
            this.x = x;
            this.y = y;
            dx   = rand.nextInt(7) - 3;
            dy   = rand.nextInt(7) - 3;
            life = 20;
        }
    }
 
    // ══════════════════════════════════════════════════════════════════════════
    // Constructor
    // ══════════════════════════════════════════════════════════════════════════
 
    public SpaceInvaders() {
        setPreferredSize(new Dimension(WIDTH, HEIGHT));
        setBackground(Color.BLACK);
        setFocusable(true);
        setFocusTraversalKeysEnabled(false);
        addKeyListener(this);
 
        // Starfield
        for (int i = 0; i < 100; i++) {
            stars.add(new Point(rand.nextInt(WIDTH), rand.nextInt(HEIGHT)));
        }
 
        // Load images using relative paths
        shipImg  = new ImageIcon(getClass().getResource("/assets/ship.png")).getImage();
        alienImg = new ImageIcon(getClass().getResource("/assets/alien.png")).getImage();
        bgImg    = new ImageIcon(getClass().getResource("/assets/background.jpg")).getImage();
        bg1 = new ImageIcon(getClass().getResource("/assets/bg1.jpg")).getImage();
        bgMoon = new ImageIcon(getClass().getResource("/assets/bgMoon.jpg")).getImage();
        bgFinal = new ImageIcon(getClass().getResource("/assets/bgFinal.jpg")).getImage();
        bgSpace = new ImageIcon(getClass().getResource("/assets/bgSpace.jpg")).getImage();
        bgMars = new ImageIcon(getClass().getResource("/assets/bgMars.jpg")).getImage();
        // Load persistent high score
        loadHighScore();
 
        spawnAliens();
 
        timer = new Timer(16, this);
        timer.start();
    }
 
    // ══════════════════════════════════════════════════════════════════════════
    // High Score Persistence
    // ══════════════════════════════════════════════════════════════════════════
 
    void saveHighScore() {
        try (PrintWriter pw = new PrintWriter(new FileWriter(SAVE_FILE))) {
            pw.println(highScore);
            pw.println(highScorePlayer);
        } catch (IOException e) {
            System.err.println("Could not save high score: " + e.getMessage());
        }
    }
 
    void loadHighScore() {
        File f = new File(SAVE_FILE);
        if (!f.exists()) return;
        try (BufferedReader br = new BufferedReader(new FileReader(f))) {
            String line1 = br.readLine();
            String line2 = br.readLine();
            if (line1 != null) highScore       = Integer.parseInt(line1.trim());
            if (line2 != null) highScorePlayer = line2.trim();
        } catch (Exception e) {
            System.err.println("Could not load high score: " + e.getMessage());
        }
    }
 
    // ══════════════════════════════════════════════════════════════════════════
    // Sound
    // ══════════════════════════════════════════════════════════════════════════

void playSound(String fileName) {
    try {
        AudioInputStream audio = AudioSystem.getAudioInputStream(
            getClass().getResource("/assets/" + fileName)
        );
        Clip clip = AudioSystem.getClip();
        clip.open(audio);
        clip.start();
    } catch (Exception e) {
        System.out.println("Error loading sound: " + fileName);
        e.printStackTrace();
    }
}
 
    // ══════════════════════════════════════════════════════════════════════════
    // Game Loop
    // ══════════════════════════════════════════════════════════════════════════
 void spawnAliens() {
    aliens.clear();

    // 🔹 LEVEL 1
    if (level == 1) {
        for (int i = 0; i < 5; i++) {
            aliens.add(new Enemy(new Rectangle(50 + i * 60, 50, 40, 40), 1, Color.WHITE, false));
        }
    }

    // 🔹 LEVEL 2
    else if (level == 2) {
        for (int i = 0; i < 8; i++) {
            aliens.add(new Enemy(new Rectangle(40 + i * 50, 60, 40, 40), 1, Color.WHITE, false));
        }
    }

    // 🔹 LEVEL 3
    else if (level == 3) {
        for (int r = 0; r < 3; r++) {
            for (int c = 0; c < 5; c++) {
                aliens.add(new Enemy(new Rectangle(80 + c * 60, 50 + r * 50, 40, 40), 2, Color.GREEN, false));
            }
        }
    }

  

    else if (level == 4) {

    aliens.clear();

    // 🔹 normal enemies (top rows)
    for (int c = 0; c < 5; c++) {
        aliens.add(new Enemy(
            new Rectangle(80 + c * 80, 50, 40, 40),
            2,
            Color.GREEN,
            false
        ));
    }

    // 🔹 pink enemies (separate row, spaced properly)
    aliens.add(new Enemy(new Rectangle(150, 130, 40, 40), 3, Color.MAGENTA, true));
    aliens.add(new Enemy(new Rectangle(350, 130, 40, 40), 3, Color.MAGENTA, true));
}


else if (level == 5) {

    aliens.clear();

    // normal enemies
    for (int i = 0; i < 5; i++) {
        aliens.add(new Enemy(
            new Rectangle(80 + i * 80, 50, 40, 40),
            2,
            Color.GREEN,
            false
        ));
    }
        for (int i = 0; i < 5; i++) {
        int x = 80 + i * 80;
        int y = 130;

        aliens.add(new Enemy(
            new Rectangle(x, y, 40, 40),
            3,
            Color.MAGENTA,
            false
        ));
    }
}

    
else if (level == 6) {

    aliens.clear();

    // grid normal enemies
    for (int c = 0; c < 6; c++) {
        aliens.add(new Enemy(
            new Rectangle(60 + c * 70, 50, 40, 40),
            2,
            Color.GREEN,
            false
        ));
    }

    // pink enemies below
    for (int i = 0; i < 3; i++) {
        aliens.add(new Enemy(
            new Rectangle(120 + i * 120, 130, 40, 40),
            3,
            Color.MAGENTA,
            true
        ));
    }
}
  
    else if (level < 10) {

    aliens.clear();

    // normal enemies grid
    for (int r = 0; r < 2; r++) {
        for (int c = 0; c < 5; c++) {
            aliens.add(new Enemy(
                new Rectangle(80 + c * 70, 50 + r * 60, 40, 40),
                2 + level / 3,
                Color.GREEN,
                false
            ));
        }
    }

    // few chasers only (not too many!)
    aliens.add(new Enemy(new Rectangle(200, 150, 40, 40), 3, Color.MAGENTA, true));
    aliens.add(new Enemy(new Rectangle(350, 150, 40, 40), 3, Color.MAGENTA, true));
}

    // 👑 LEVEL 10 → BOSS FIGHT
    else if (level == 10) {
        // Big boss (high health)
        aliens.add(new Enemy(
            new Rectangle(200, 50, 200, 100),
            20,                 // HIGH HEALTH
            Color.MAGENTA,
            false
        ));

        // small support enemies
        for (int i = 0; i < 5; i++) {
            aliens.add(new Enemy(
                new Rectangle(50 + i * 100, 200, 40, 40),
                3,
                Color.RED,
                true
            ));
        }
    }
      // ── Chaser Enemies (balanced: starts at level 3, capped at 5) ────────
        int chaserCount = Math.min(5, Math.max(0, level - 2));
        for (int i = 0; i < chaserCount; i++) {
            aliens.add(new Enemy(
                new Rectangle(rand.nextInt(WIDTH - 50), rand.nextInt(150), 40, 40),
                2 + level / 3,
                new Color(255, 100, 255),
                true));
        }
}
    @Override
    public void actionPerformed(ActionEvent e) {
 
        // Shield timer
        if (shieldActive && System.currentTimeMillis() > shieldEndTime) {
            shieldActive = false;
        }
 
        // Story screen — wait then resume
        if (gameState == 3) {
            if (System.currentTimeMillis() - storyStartTime > storyDuration) {
                gameState = 1;
            }
            repaint();
            return;
        }
 
        if (gameState != 1) return;
 
        // Scroll stars
        for (Point s : stars) {
            s.y += 2;
            if (s.y > HEIGHT) { s.y = 0; s.x = rand.nextInt(WIDTH); }
        }
 
        // Move player bullets upward & remove off-screen
        for (int i = bullets.size() - 1; i >= 0; i--) {
            bullets.get(i).y -= 5;
            if (bullets.get(i).y < 0) bullets.remove(i);
        }
 
        // Move aliens
        boolean hitEdge = false;

        for (Enemy en : aliens) {
             // 👑 BOSS MOVEMENT (ADD THIS BLOCK)
    if (en.rect.width > 100) {
        // smooth left-right movement
        en.rect.x += (int)(Math.sin(System.currentTimeMillis() * 0.003) * 4);

        // boss shooting faster
        if (rand.nextInt(10) == 0) {
            enemyBullets.add(new Rectangle(
                en.rect.x + en.rect.width / 2,
                en.rect.y + en.rect.height,
                8, 15
            ));
        }
    }

 else {

    // 🔥 pink enemies move slightly faster
    if (en.color == Color.MAGENTA) {
        en.rect.x += (int)(alienDirection * (alienSpeed + 0.5));
    } else {
        en.rect.x += (int)(alienDirection * alienSpeed);
    }

    // edge detection
    if (en.rect.x <= 0 || en.rect.x >= WIDTH - 40) {
        hitEdge = true;
    }
 }}
        if (hitEdge) {
            alienDirection *= -1;
            for (Enemy en : aliens) {
                if (!en.isChaser) en.rect.y += 20;
            }
        }
 
       Rectangle playerRect = new Rectangle(playerX, playerY, 40, 40);

for (Enemy en : aliens) {
    if (en.rect.intersects(playerRect)) {

        if (!godMode) playerHealth--;

        
        checkGameOver();

        break;
    }
}
 for (Enemy en : aliens) {
    if (en.rect.y >= HEIGHT) {

         en.rect.y = -en.rect.height;   // come from top smoothly
    }
}
        // Enemy shooting
        if (rand.nextInt(enemyShootRate) == 0 && !aliens.isEmpty()) {
            Enemy shooter = aliens.get(rand.nextInt(aliens.size()));
            enemyBullets.add(new Rectangle(shooter.rect.x + 15, shooter.rect.y + 40, 5, 10));
        }
 
        // Move enemy bullets downward & remove off-screen
        for (int i = enemyBullets.size() - 1; i >= 0; i--) {
            enemyBullets.get(i).y += 4;
            if (enemyBullets.get(i).y > HEIGHT) enemyBullets.remove(i);
        }
 
        // Update particles
        for (int i = particles.size() - 1; i >= 0; i--) {
            Particle p = particles.get(i);
            p.x += p.dx; p.y += p.dy; p.life--;
            if (p.life <= 0) particles.remove(i);
        }
 
        // Collision: player bullets vs aliens
        outerLoop:
        for (int i = bullets.size() - 1; i >= 0; i--) {
            Rectangle b = bullets.get(i);
            for (int j = aliens.size() - 1; j >= 0; j--) {
                Enemy en = aliens.get(j);
                if (b.intersects(en.rect)) {
                    bullets.remove(i);
                    en.health--;
                    if (en.health <= 0) {
                        spawnParticles(en.rect.x + 20, en.rect.y + 20);
                        playSound("explosion.wav");
                        aliens.remove(j);
                        score += 10;
                    }
                    continue outerLoop;
                }
            }
        }
 
        // Collision: enemy bullets vs player
        Rectangle player = new Rectangle(playerX, playerY, 40, 40);
        long now = System.currentTimeMillis();
        for (int i = enemyBullets.size() - 1; i >= 0; i--) {
            Rectangle b = enemyBullets.get(i);
            if (b.intersects(player) && now - lastHitTime > HIT_COOLDOWN) {
                enemyBullets.remove(i);
                if (!shieldActive && !godMode) playerHealth--;
                lastHitTime = now;
                shake = 8;
                checkGameOver();
                break;
            }
        }
 
        // Level cleared
        if (aliens.isEmpty()) advanceLevel();
 
        repaint();
    }
 
    void spawnParticles(int x, int y) {
        for (int i = 0; i < 10; i++) particles.add(new Particle(x, y));
    }
 
    void checkGameOver() {
        if (playerHealth <= 0 && !godMode) {
            playerHealth = 0;
            playSound("gameover.wav");
            totalScore += score;
            if (score > highScore) {
                highScore = score;
                highScorePlayer = playerName;
                saveHighScore(); // ← persist to disk
            }
            gameState = 2;
        }
    }
 
    void advanceLevel() {
        level++;
        if (level > 2) playerPower = 2;
 
        // Story at key levels
        String story = null;
       if      (level == 2)          story = "Moon Base Fallen 🌑";
        else if (level == 4)          story = "Mars Under Attack 🔴";
        else if (level == 7)          story = "Entering Deep Space 🌌";
        else if (level == FINAL_LEVEL) story = "⚠ FINAL BATTLE: Alien Mothership ⚠";
 
        if (story != null) {
            storyText      = story;
            gameState      = 3;
            storyStartTime = System.currentTimeMillis();
        }
 
        if (level > FINAL_LEVEL) {
            gameState = 4;
            return;
        }
        alienSpeed = Math.min(2.0, 1.2 + level * 0.10);
enemyShootRate = Math.max(12, 30 - level);
enemyCount =Math.min(12,5+level);
 
        spawnAliens();
    }
 
    // ══════════════════════════════════════════════════════════════════════════
    // Rendering
    // ══════════════════════════════════════════════════════════════════════════
 
    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g;
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
 
        // Screen shake
        if (shake > 0) {
            g2.translate(rand.nextInt(shake) - shake / 2, rand.nextInt(shake) - shake / 2);
            shake--;
        }
 
        switch (gameState) {
            case 0 -> drawMenu(g);
            case 1 -> drawGame(g);
            case 2 -> drawGameOver(g);
            case 3 -> drawStory(g);
            case 4 -> drawWin(g);
        }
    }
 
    void drawMenu(Graphics g) {
        g.drawImage(bgImg, 0, 0, WIDTH, HEIGHT, null);
 
        FontMetrics fm;
 
        // Title
        g.setFont(new Font("Arial", Font.BOLD, 40));
        String title = "WaRs_iN_SpAcE";
        fm = g.getFontMetrics();
        g.setColor(Color.WHITE);
        g.drawString(title, (WIDTH - fm.stringWidth(title)) / 2, 170);
        // Glow
        g.setColor(new Color(255, 255, 255, 60));
        g.drawString(title, (WIDTH - fm.stringWidth(title)) / 2 + 2, 172);
 
        // Stats panel (left)
        g.setFont(new Font("Arial", Font.BOLD, 15));
        g.setColor(Color.RED);    g.drawString("Player: "     + playerName,     20, 60);
        g.setColor(Color.CYAN);   g.drawString("High Score: " + highScore,       20, 82);
        g.setColor(Color.CYAN);   g.drawString("Top Player: " + highScorePlayer, 20, 104);
        g.setColor(Color.YELLOW); g.drawString("Total Score: "+ totalScore,      20, 126);
      //  g.setColor(Color.GREEN);  g.drawString("Power: "      + playerPower,     20, 148);
 
        // Controls panel (right)
        g.setFont(new Font("Arial", Font.BOLD, 13));
        g.setColor(new Color(180, 180, 180));
        String[] controls = {
            "← → : Move",
            "SPACE : Shoot",
            "S : Shield (-15pts)",
            "R : Restart"
        };
        int cx = WIDTH - 160;
        int cy = 50;
        for (String line : controls) {
            g.drawString(line, cx, cy);
            cy += 22;
        }
 
        // Prompt: enter name
        g.setFont(new Font("Arial", Font.BOLD, 18));
        g.setColor(Color.WHITE);
        int boxW = 280, boxH = 45;
        int boxX = (WIDTH - boxW) / 2, boxY = 340;
        g.drawString("Enter Name:", boxX, boxY - 10);
        g.drawRoundRect(boxX, boxY, boxW, boxH, 15, 15);
        String cursor = (System.currentTimeMillis() / 500 % 2 == 0) ? "_" : "";
        g.setColor(Color.RED);
        g.drawString(playerName + cursor, boxX + 10, boxY + 28);
 
        // Start / level info
        g.setFont(new Font("Arial", Font.PLAIN, 18));
        g.setColor(Color.WHITE);
        String startMsg = playerName.isEmpty() ? "Type your name above" : "Press ENTER to Start";
        fm = g.getFontMetrics();
        g.drawString(startMsg, (WIDTH - fm.stringWidth(startMsg)) / 2, 430);
 
        g.setFont(new Font("Arial", Font.BOLD, 18));
        g.setColor(Color.YELLOW);
        String lvlTxt = "Level: " + level;
        fm = g.getFontMetrics();
        g.drawString(lvlTxt, (WIDTH - fm.stringWidth(lvlTxt)) / 2, 460);
    }
 
    void drawGame(Graphics g) {
        // Background
       // g.drawImage(bgImg, 0, 0, WIDTH, HEIGHT, null);
 g.setColor(Color.BLACK);
g.fillRect(0, 0, WIDTH, HEIGHT);
        // Stars
        g.setColor(Color.WHITE);
        for (Point s : stars) g.fillOval(s.x, s.y, 3, 3);
 
        // Enemies
        for (Enemy en : aliens) {
            g.drawImage(alienImg, en.rect.x, en.rect.y, 40, 40, null);
 
            // Health bar
            int maxHP = (level == FINAL_LEVEL) ? 5 : (level <= 2) ? 1 : (level <= 4) ? 2 : 3;
            int barW  = Math.min(40,(int)(40.0 * en.health / maxHP));
            g.setColor(en.health > maxHP / 2 ? Color.GREEN : Color.ORANGE);
            g.fillRect(en.rect.x, en.rect.y - 6, barW, 4);
            g.setColor(Color.DARK_GRAY);
            g.drawRect(en.rect.x, en.rect.y - 6, 40, 4);
 
            // Color outline
            g.setColor(en.color);
            g.drawRect(en.rect.x, en.rect.y, 40, 40);
        }
 
        // Particles
        for (Particle p : particles) {
            g.setColor(new Color(rand.nextInt(255), rand.nextInt(150), 0));
            g.fillOval(p.x, p.y, 4, 4);
        }
 
        // Player ship
        g.drawImage(shipImg, playerX, playerY, 40, 40, null);
 
        // Engine glow
        g.setColor(Color.ORANGE);
        g.fillOval(playerX + 10, playerY + 40, 20, 10);
 
        // Shield visual
        if (shieldActive) {
            g.setColor(new Color(255, 215, 0, 80));
            g.fillOval(playerX - 8, playerY - 8, 56, 56);
            int glow = (int)(Math.sin(System.currentTimeMillis() * 0.01) * 5);
            g.setColor(new Color(255, 223, 0));
            g.drawOval(playerX - 8 - glow, playerY - 8 - glow, 56 + glow * 2, 56 + glow * 2);
            for (int i = 0; i < 5; i++) {
                g.setColor(new Color(255, 255, 150));
                g.fillOval(playerX + rand.nextInt(50), playerY + rand.nextInt(50), 3, 3);
            }
        }
 
        // Player bullets
        for (Rectangle b : bullets) {
            g.setColor(new Color(255, 255, 0, 100));
            g.fillRect(b.x, b.y + 5, 5, 10);
            g.setColor(Color.YELLOW);
            g.fillRect(b.x, b.y, b.width, b.height);
        }
 
        // Enemy bullets
        g.setColor(Color.RED);
        for (Rectangle b : enemyBullets) g.fillRect(b.x, b.y, b.width, b.height);
 
        // HUD
        drawHUD(g);
    }
 
    void drawHUD(Graphics g) {
        g.setFont(new Font("Arial", Font.BOLD, 15));
 
        // Score / level
        g.setColor(Color.CYAN);
        g.drawString("Score: "  + score,     20, 28);
        g.drawString("Level: "  + level,     20, 50);
        g.drawString("High: "   + highScore, 20, 72);
 
        // Heart icons for health
        for (int i = 0; i < 3; i++) {
            g.setColor(i < playerHealth ? Color.RED : new Color(80, 0, 0));
            drawHeart(g, 20 + i * 22, 85);
        }
 
        // Shield status
        if (shieldActive) {
            long timeLeft = (shieldEndTime - System.currentTimeMillis()) / 1000;
            g.setColor(Color.CYAN);
            g.drawString("Shield: " + timeLeft + "s", 20, 118);
        } else {
            long coolRemain = shieldCooldownEnd - System.currentTimeMillis();
            if (coolRemain > 0) {
                g.setColor(Color.GRAY);
                g.drawString("Shield CD: " + (coolRemain / 1000) + "s", 20, 118);
            } else {
                g.setColor(new Color(150, 150, 150));
                g.drawString("S = Shield", 20, 118);
            }
        }
 
        // Player name (top right)
        g.setColor(Color.RED);
        g.drawString("Player: " + playerName, WIDTH - 160, 22);
    }
 
    /** Draw a simple pixel-art heart at (x, y) size ~18px */
    void drawHeart(Graphics g, int x, int y) {
        int[][] heart = {
            {0,1,1,0,1,1,0},
            {1,1,1,1,1,1,1},
            {1,1,1,1,1,1,1},
            {0,1,1,1,1,1,0},
            {0,0,1,1,1,0,0},
            {0,0,0,1,0,0,0},
        };
        for (int row = 0; row < heart.length; row++) {
            for (int col = 0; col < heart[row].length; col++) {
                if (heart[row][col] == 1) {
                    g.fillRect(x + col * 2, y + row * 2, 2, 2);
                }
            }
        }
    }
 
    void drawGameOver(Graphics g) {
        g.setColor(Color.BLACK);
        g.fillRect(0, 0, WIDTH, HEIGHT);
 
        FontMetrics fm;
 
        g.setFont(new Font("Arial", Font.BOLD, 48));
        String over = "GAME OVER";
        fm = g.getFontMetrics();
        g.setColor(Color.RED);
        g.drawString(over, (WIDTH - fm.stringWidth(over)) / 2, 220);
 
        g.setFont(new Font("Arial", Font.PLAIN, 20));
        String[] lines = {
            "Score: " + score,
            "Total Score: " + totalScore,
            "High Score: " + highScore + " (" + highScorePlayer + ")",
            "",
            "Press R to Restart"
        };
        int y = 280;
        for (String line : lines) {
            fm = g.getFontMetrics();
            g.setColor(line.startsWith("Press") ? Color.WHITE : Color.YELLOW);
            g.drawString(line, (WIDTH - fm.stringWidth(line)) / 2, y);
            y += 32;
        }
    }

    void drawStory(Graphics g) {
    Image currentBg;
    
if (level == 1) currentBg = bg1;
else if (level == 2) currentBg = bgMoon;
else if (level == 4) currentBg = bgMars;
else if (level == 7) currentBg = bgSpace;
else if (level == 10) currentBg = bgFinal;
else currentBg = bg1;
    // ⭐ draw background
    g.drawImage(currentBg, 0, 0, WIDTH, HEIGHT, null);

    // ⭐ dark overlay (important for text visibility)
    g.setColor(new Color(0, 0, 0, 150));
    g.fillRect(0, 0, WIDTH, HEIGHT);

    // ⭐ fade effect
    long elapsed = System.currentTimeMillis() - storyStartTime;
    int alpha = (int) Math.min(255, elapsed / 2);

    g.setFont(new Font("Arial", Font.BOLD, 28));
    g.setColor(new Color(255, 255, 0, alpha));

    String[] lines = storyText.split("\n");

    int y = HEIGHT / 2 - lines.length * 20;

    for (String line : lines) {
        FontMetrics fm = g.getFontMetrics();
        int x = (WIDTH - fm.stringWidth(line)) / 2;
        g.drawString(line, x, y);
        y += 40;
    }
}
 
    // void drawWin(Graphics g) {
    //     g.setColor(Color.BLACK);
    //     g.fillRect(0, 0, WIDTH, HEIGHT);
 
    //     g.setColor(Color.YELLOW);
    //     g.setFont(new Font("Arial", Font.BOLD, 32));
    //     g.drawString("MISSION COMPLETE!", 130, 220);
 
    //     g.setFont(new Font("Arial", Font.PLAIN, 20));
    //     g.setColor(Color.WHITE);
    //     g.drawString("You destroyed the Alien Mothership!", 90, 270);
    //     g.drawString("Earth is saved!", 210, 305);
 
    //     g.setColor(Color.CYAN);
    //     g.drawString("Final Score: " + score, 220, 350);
    //     g.setColor(Color.YELLOW);
    //     g.drawString("High Score:  " + highScore + " (" + highScorePlayer + ")", 165, 380);
 
    //     g.setColor(Color.WHITE);
    //     g.drawString("Press R to Play Again", 185, 430);
//}
 
void drawWin(Graphics g) {

    g.setColor(Color.BLACK);
    g.fillRect(0, 0, WIDTH, HEIGHT);

    String[] lines = {
        "MISSION COMPLETE!",
        "",
        "You destroyed the last One!",
        "Earth is saved!",
        "",
        "Final Score: " + score,
        "",
        "Press R to Play Again",
        "",
        "nExt LeVel ComMinG SooN"
    };

    int y = 180;

    g.setFont(new Font("Arial", Font.BOLD, 28));
    FontMetrics fm = g.getFontMetrics();

    // ⭐ find longest line width
    int maxWidth = 0;
    for (String line : lines) {
        maxWidth = Math.max(maxWidth, fm.stringWidth(line));
    }

    // ⭐ center all lines based on same width
    int baseX = (WIDTH - maxWidth) / 2;

    for (String line : lines) {

        int lineWidth = fm.stringWidth(line);
        int x = baseX + (maxWidth - lineWidth) / 2;

        // color styling
        if (line.contains("MISSION")) g.setColor(Color.YELLOW);
        else if (line.contains("Score")) g.setColor(Color.CYAN);
        else if (line.contains("Press")) g.setColor(Color.WHITE);
        else g.setColor(Color.LIGHT_GRAY);

        g.drawString(line, x, y);
        y += 35;
    }
}
    // ══════════════════════════════════════════════════════════════════════════
    // Input
    // ══════════════════════════════════════════════════════════════════════════
 
    @Override
    public void keyPressed(KeyEvent e) {
        int key = e.getKeyCode();
 
        // Start game from menu
        if (gameState == 0 && key == KeyEvent.VK_ENTER && !playerName.isEmpty()) {
            storyText      = "Earth is under attack...\nAll defenses have failed.\n\nYou are the last pilot, " + playerName + ".\nProtect Earth at Any Cost.";
            gameState      = 3;
            storyStartTime = System.currentTimeMillis();
            return;
        }
 
        // Restart from game over or win
        if ((gameState == 2 || gameState == 4) && (key == KeyEvent.VK_R || key == KeyEvent.VK_ENTER)) {
            score          = 0;
            playerHealth   = 3;
            level          = 1;
            playerPower    = 1;
            alienSpeed     = 1.5;
            enemyShootRate = 30;
            enemyCount     = 5;
            bullets.clear();
            enemyBullets.clear();
            particles.clear();
            spawnAliens();
            gameState = 1;
            return;
        }
 
        if (gameState != 1) return;
 
        // Movement
        if (key == KeyEvent.VK_LEFT)  { playerX -= 15; playerX = Math.max(0, playerX); }
        if (key == KeyEvent.VK_RIGHT) { playerX += 15; playerX = Math.min(WIDTH - 40, playerX); }
 
        // Shoot (with cooldown to prevent spam)
        if (key == KeyEvent.VK_SPACE) {
            long now = System.currentTimeMillis();
            if (now - lastShotTime >= SHOOT_COOLDOWN) {
                lastShotTime = now;
                if (playerPower == 1) {
                    bullets.add(new Rectangle(playerX + 15, playerY, 5, 10));
                } else if (playerPower == 2) {
                    bullets.add(new Rectangle(playerX + 8,  playerY, 5, 10));
                    bullets.add(new Rectangle(playerX + 22, playerY, 5, 10));
                } else {
                    bullets.add(new Rectangle(playerX + 5,  playerY, 5, 10));
                    bullets.add(new Rectangle(playerX + 15, playerY, 5, 10));
                    bullets.add(new Rectangle(playerX + 25, playerY, 5, 10));
                }
                playSound("shoot.wav");
            }
        }
 
        // Shield
        if (key == KeyEvent.VK_S) {
            long now = System.currentTimeMillis();
            if (!shieldActive && now > shieldCooldownEnd && score >= SHIELD_COST) {
                shieldActive      = true;
                shieldEndTime     = now + SHIELD_DURATION;
                shieldCooldownEnd = now + SHIELD_COOLDOWN;
                score -= SHIELD_COST;
            }
        }
     if (e.getKeyCode() == KeyEvent.VK_G 
    && e.isControlDown() 
    && e.isShiftDown()) {

    godMode = !godMode;
    System.out.println("God Mode: " + godMode);
} }
 
    @Override public void keyReleased(KeyEvent e) {}
 
    @Override
    public void keyTyped(KeyEvent e) {
        if (gameState != 0) return;
        char c = e.getKeyChar();
        if (c == '\b' && !playerName.isEmpty()) {
            playerName = playerName.substring(0, playerName.length() - 1);
        } else if ((Character.isLetterOrDigit(c) || c == ' ') && playerName.length() < 16) {
            playerName += c;
        }
        repaint();
    }

    // ══════════════════════════════════════════════════════════════════════════
    // Entry Point
    // ══════════════════════════════════════════════════════════════════════════
 
    public static void main(String[] args) {
        JFrame frame = new JFrame("Space Invaders");
        SpaceInvaders game = new SpaceInvaders();
        frame.add(game);
        frame.pack();
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setLocationRelativeTo(null);
        frame.setVisible(true);
        SwingUtilities.invokeLater(game::requestFocus);
    }
}


