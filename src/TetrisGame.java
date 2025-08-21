import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.KeyEvent;
import java.awt.event.KeyListener;
import java.util.Arrays;
import java.util.Random;

public class TetrisGame extends JFrame implements KeyListener, ActionListener {
    private static final int BOARD_WIDTH = 10;
    private static final int BOARD_HEIGHT = 20;
    private static final int CELL_SIZE = 30;
    private static final int BOARD_PIXEL_WIDTH = BOARD_WIDTH * CELL_SIZE;
    private static final int BOARD_PIXEL_HEIGHT = BOARD_HEIGHT * CELL_SIZE;

    private char[][] board;
    private int score;
    private int level;
    private int linesCleared;
    private boolean gameOver;
    private boolean gamePaused;

    // Current piece
    private Piece currentPiece;
    private int currentX, currentY;

    // Next piece
    private Piece nextPiece;

    // GUI components
    private GamePanel gamePanel;
    private JLabel scoreLabel;
    private JLabel levelLabel;
    private JLabel linesLabel;
    private JLabel nextPieceLabel;
    private JButton pauseButton;
    private JButton restartButton;
    private Timer gameTimer;
    private NextPiecePanel nextPiecePanel;

    // Colors for different pieces
    private static final Color[] PIECE_COLORS = {
            Color.CYAN,    // I
            Color.YELLOW,  // O
            Color.MAGENTA, // T
            Color.GREEN,   // S
            Color.RED,     // Z
            Color.BLUE,    // J
            Color.ORANGE   // L
    };

    // Tetris pieces
    private static final char[][][] PIECES = {
            // I piece
            {
                    {'I', 'I', 'I', 'I'}
            },
            // O piece
            {
                    {'O', 'O'},
                    {'O', 'O'}
            },
            // T piece
            {
                    {' ', 'T', ' '},
                    {'T', 'T', 'T'}
            },
            // S piece
            {
                    {' ', 'S', 'S'},
                    {'S', 'S', ' '}
            },
            // Z piece
            {
                    {'Z', 'Z', ' '},
                    {' ', 'Z', 'Z'}
            },
            // J piece
            {
                    {'J', ' ', ' '},
                    {'J', 'J', 'J'}
            },
            // L piece
            {
                    {' ', ' ', 'L'},
                    {'L', 'L', 'L'}
            }
    };

    private static class Piece {
        char[][] shape;
        char symbol;
        int type;

        Piece(char[][] shape, int type) {
            this.shape = new char[shape.length][shape[0].length];
            for (int i = 0; i < shape.length; i++) {
                System.arraycopy(shape[i], 0, this.shape[i], 0, shape[i].length);
            }
            this.symbol = shape[0][0] != ' ' ? shape[0][0] : shape[1][0];
            this.type = type;
        }

        Piece rotate() {
            int rows = shape.length;
            int cols = shape[0].length;
            char[][] rotated = new char[cols][rows];

            for (int i = 0; i < rows; i++) {
                for (int j = 0; j < cols; j++) {
                    rotated[j][rows - 1 - i] = shape[i][j];
                }
            }

            return new Piece(rotated, type);
        }
    }

    private class GamePanel extends JPanel {
        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);

            // Draw background
            g.setColor(Color.BLACK);
            g.fillRect(0, 0, BOARD_PIXEL_WIDTH, BOARD_PIXEL_HEIGHT);

            // Draw grid
            g.setColor(Color.DARK_GRAY);
            for (int i = 0; i <= BOARD_WIDTH; i++) {
                g.drawLine(i * CELL_SIZE, 0, i * CELL_SIZE, BOARD_PIXEL_HEIGHT);
            }
            for (int i = 0; i <= BOARD_HEIGHT; i++) {
                g.drawLine(0, i * CELL_SIZE, BOARD_PIXEL_WIDTH, i * CELL_SIZE);
            }

            // Draw placed pieces
            for (int i = 0; i < BOARD_HEIGHT; i++) {
                for (int j = 0; j < BOARD_WIDTH; j++) {
                    if (board[i][j] != ' ') {
                        drawCell(g, j, i, getPieceColor(board[i][j]));
                    }
                }
            }

            // Draw current piece
            if (currentPiece != null && !gameOver) {
                Color pieceColor = PIECE_COLORS[currentPiece.type];
                for (int i = 0; i < currentPiece.shape.length; i++) {
                    for (int j = 0; j < currentPiece.shape[i].length; j++) {
                        if (currentPiece.shape[i][j] != ' ') {
                            int x = currentX + j;
                            int y = currentY + i;
                            if (y >= 0 && y < BOARD_HEIGHT && x >= 0 && x < BOARD_WIDTH) {
                                drawCell(g, x, y, pieceColor);
                            }
                        }
                    }
                }
            }

            // Draw game over message
            if (gameOver) {
                g.setColor(Color.RED);
                g.setFont(new Font("Arial", Font.BOLD, 24));
                FontMetrics fm = g.getFontMetrics();
                String gameOverText = "GAME OVER";
                int x = (BOARD_PIXEL_WIDTH - fm.stringWidth(gameOverText)) / 2;
                int y = BOARD_PIXEL_HEIGHT / 2;
                g.drawString(gameOverText, x, y);
            }

            // Draw pause message
            if (gamePaused && !gameOver) {
                g.setColor(Color.YELLOW);
                g.setFont(new Font("Arial", Font.BOLD, 24));
                FontMetrics fm = g.getFontMetrics();
                String pauseText = "PAUSED";
                int x = (BOARD_PIXEL_WIDTH - fm.stringWidth(pauseText)) / 2;
                int y = BOARD_PIXEL_HEIGHT / 2;
                g.drawString(pauseText, x, y);
            }
        }

        private void drawCell(Graphics g, int x, int y, Color color) {
            g.setColor(color);
            g.fillRect(x * CELL_SIZE + 1, y * CELL_SIZE + 1, CELL_SIZE - 2, CELL_SIZE - 2);
            g.setColor(color.brighter());
            g.drawRect(x * CELL_SIZE + 1, y * CELL_SIZE + 1, CELL_SIZE - 2, CELL_SIZE - 2);
        }
    }

    private class NextPiecePanel extends JPanel {
        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);

            // Draw background
            g.setColor(Color.BLACK);
            g.fillRect(0, 0, getWidth(), getHeight());

            // Draw next piece
            if (nextPiece != null) {
                Color pieceColor = PIECE_COLORS[nextPiece.type];
                int offsetX = (getWidth() - nextPiece.shape[0].length * CELL_SIZE) / 2;
                int offsetY = (getHeight() - nextPiece.shape.length * CELL_SIZE) / 2;

                for (int i = 0; i < nextPiece.shape.length; i++) {
                    for (int j = 0; j < nextPiece.shape[i].length; j++) {
                        if (nextPiece.shape[i][j] != ' ') {
                            int x = offsetX + j * CELL_SIZE;
                            int y = offsetY + i * CELL_SIZE;
                            g.setColor(pieceColor);
                            g.fillRect(x + 1, y + 1, CELL_SIZE - 2, CELL_SIZE - 2);
                            g.setColor(pieceColor.brighter());
                            g.drawRect(x + 1, y + 1, CELL_SIZE - 2, CELL_SIZE - 2);
                        }
                    }
                }
            }
        }
    }

    public TetrisGame() {
        initializeGame();
        setupGUI();
        newGame();
    }

    private void initializeGame() {
        board = new char[BOARD_HEIGHT][BOARD_WIDTH];
        score = 0;
        level = 1;
        linesCleared = 0;
        gameOver = false;
        gamePaused = false;

        // Initialize empty board
        for (int i = 0; i < BOARD_HEIGHT; i++) {
            Arrays.fill(board[i], ' ');
        }
    }

    private void setupGUI() {
        setTitle("Tetris Game");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setResizable(false);
        setLayout(new BorderLayout());

        // Create game panel
        gamePanel = new GamePanel();
        gamePanel.setPreferredSize(new Dimension(BOARD_PIXEL_WIDTH, BOARD_PIXEL_HEIGHT));
        gamePanel.setBackground(Color.BLACK);
        add(gamePanel, BorderLayout.CENTER);

        // Create info panel
        JPanel infoPanel = new JPanel();
        infoPanel.setLayout(new BoxLayout(infoPanel, BoxLayout.Y_AXIS));
        infoPanel.setBackground(Color.DARK_GRAY);
        infoPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        // Score info
        scoreLabel = new JLabel("Score: 0");
        scoreLabel.setForeground(Color.WHITE);
        scoreLabel.setFont(new Font("Arial", Font.BOLD, 14));
        infoPanel.add(scoreLabel);

        levelLabel = new JLabel("Level: 1");
        levelLabel.setForeground(Color.WHITE);
        levelLabel.setFont(new Font("Arial", Font.BOLD, 14));
        infoPanel.add(levelLabel);

        linesLabel = new JLabel("Lines: 0");
        linesLabel.setForeground(Color.WHITE);
        linesLabel.setFont(new Font("Arial", Font.BOLD, 14));
        infoPanel.add(linesLabel);

        infoPanel.add(Box.createVerticalStrut(20));

        // Next piece
        nextPieceLabel = new JLabel("Next Piece:");
        nextPieceLabel.setForeground(Color.WHITE);
        nextPieceLabel.setFont(new Font("Arial", Font.BOLD, 14));
        infoPanel.add(nextPieceLabel);

        nextPiecePanel = new NextPiecePanel();
        nextPiecePanel.setPreferredSize(new Dimension(120, 120));
        nextPiecePanel.setBackground(Color.BLACK);
        nextPiecePanel.setBorder(BorderFactory.createLoweredBevelBorder());
        infoPanel.add(nextPiecePanel);

        infoPanel.add(Box.createVerticalStrut(20));

        // Buttons
        pauseButton = new JButton("Pause");
        pauseButton.addActionListener(this);
        pauseButton.setFocusable(false);
        infoPanel.add(pauseButton);

        restartButton = new JButton("New Game");
        restartButton.addActionListener(this);
        restartButton.setFocusable(false);
        infoPanel.add(restartButton);

        infoPanel.add(Box.createVerticalStrut(20));

        // Controls info
        JLabel controlsLabel = new JLabel("<html><b>Controls:</b><br>" +
                "A/← - Move Left<br>" +
                "D/→ - Move Right<br>" +
                "S/↓ - Soft Drop<br>" +
                "W/↑ - Rotate<br>" +
                "Space - Hard Drop<br>" +
                "P - Pause</html>");
        controlsLabel.setForeground(Color.WHITE);
        controlsLabel.setFont(new Font("Arial", Font.PLAIN, 12));
        infoPanel.add(controlsLabel);

        add(infoPanel, BorderLayout.EAST);

        // Set up key listener
        addKeyListener(this);
        setFocusable(true);
        requestFocus();

        // Set up game timer
        gameTimer = new Timer(getDropDelay(), this);

        pack();
        setLocationRelativeTo(null);
    }

    private void newGame() {
        initializeGame();
        nextPiece = generateRandomPiece();
        spawnNewPiece();
        updateLabels();
        gameTimer.start();
        requestFocus();
    }

    private Piece generateRandomPiece() {
        Random random = new Random();
        int index = random.nextInt(PIECES.length);
        return new Piece(PIECES[index], index);
    }

    private void spawnNewPiece() {
        currentPiece = nextPiece;
        nextPiece = generateRandomPiece();
        currentX = BOARD_WIDTH / 2 - currentPiece.shape[0].length / 2;
        currentY = 0;

        // Check if game over
        if (!canPlacePiece(currentX, currentY, currentPiece)) {
            gameOver = true;
            gameTimer.stop();
        }

        nextPiecePanel.repaint();
    }

    private boolean canPlacePiece(int x, int y, Piece piece) {
        for (int i = 0; i < piece.shape.length; i++) {
            for (int j = 0; j < piece.shape[i].length; j++) {
                if (piece.shape[i][j] != ' ') {
                    int newX = x + j;
                    int newY = y + i;

                    if (newX < 0 || newX >= BOARD_WIDTH ||
                            newY >= BOARD_HEIGHT ||
                            (newY >= 0 && board[newY][newX] != ' ')) {
                        return false;
                    }
                }
            }
        }
        return true;
    }

    private void placePiece() {
        for (int i = 0; i < currentPiece.shape.length; i++) {
            for (int j = 0; j < currentPiece.shape[i].length; j++) {
                if (currentPiece.shape[i][j] != ' ') {
                    int x = currentX + j;
                    int y = currentY + i;
                    if (y >= 0 && y < BOARD_HEIGHT && x >= 0 && x < BOARD_WIDTH) {
                        board[y][x] = currentPiece.symbol;
                    }
                }
            }
        }
    }

    private void clearLines() {
        int cleared = 0;
        for (int i = BOARD_HEIGHT - 1; i >= 0; i--) {
            boolean fullLine = true;
            for (int j = 0; j < BOARD_WIDTH; j++) {
                if (board[i][j] == ' ') {
                    fullLine = false;
                    break;
                }
            }

            if (fullLine) {
                // Remove the line
                for (int k = i; k > 0; k--) {
                    System.arraycopy(board[k - 1], 0, board[k], 0, BOARD_WIDTH);
                }
                Arrays.fill(board[0], ' ');
                cleared++;
                i++; // Check the same line again
            }
        }

        if (cleared > 0) {
            linesCleared += cleared;
            score += cleared * 100 * level;
            level = Math.min(10, linesCleared / 10 + 1);
            gameTimer.setDelay(getDropDelay());
            updateLabels();
        }
    }

    private Color getPieceColor(char symbol) {
        switch (symbol) {
            case 'I': return PIECE_COLORS[0];
            case 'O': return PIECE_COLORS[1];
            case 'T': return PIECE_COLORS[2];
            case 'S': return PIECE_COLORS[3];
            case 'Z': return PIECE_COLORS[4];
            case 'J': return PIECE_COLORS[5];
            case 'L': return PIECE_COLORS[6];
            default: return Color.WHITE;
        }
    }

    private int getDropDelay() {
        return Math.max(50, 500 - (level - 1) * 50);
    }

    private void updateLabels() {
        scoreLabel.setText("Score: " + score);
        levelLabel.setText("Level: " + level);
        linesLabel.setText("Lines: " + linesCleared);
    }

    private boolean moveLeft() {
        if (canPlacePiece(currentX - 1, currentY, currentPiece)) {
            currentX--;
            gamePanel.repaint();
            return true;
        }
        return false;
    }

    private boolean moveRight() {
        if (canPlacePiece(currentX + 1, currentY, currentPiece)) {
            currentX++;
            gamePanel.repaint();
            return true;
        }
        return false;
    }

    private boolean moveDown() {
        if (canPlacePiece(currentX, currentY + 1, currentPiece)) {
            currentY++;
            gamePanel.repaint();
            return true;
        }
        return false;
    }

    private void rotatePiece() {
        Piece rotated = currentPiece.rotate();
        if (canPlacePiece(currentX, currentY, rotated)) {
            currentPiece = rotated;
            gamePanel.repaint();
        }
    }

    private void hardDrop() {
        while (moveDown()) {
            score += 2;
        }
        updateLabels();
    }

    private void togglePause() {
        gamePaused = !gamePaused;
        if (gamePaused) {
            gameTimer.stop();
            pauseButton.setText("Resume");
        } else {
            gameTimer.start();
            pauseButton.setText("Pause");
            requestFocus();
        }
        gamePanel.repaint();
    }

    @Override
    public void actionPerformed(ActionEvent e) {
        if (e.getSource() == gameTimer) {
            if (!gameOver && !gamePaused) {
                if (!moveDown()) {
                    placePiece();
                    clearLines();
                    spawnNewPiece();
                    gamePanel.repaint();
                }
            }
        } else if (e.getSource() == pauseButton) {
            togglePause();
        } else if (e.getSource() == restartButton) {
            newGame();
        }
    }

    @Override
    public void keyPressed(KeyEvent e) {
        if (gameOver || gamePaused) return;

        switch (e.getKeyCode()) {
            case KeyEvent.VK_LEFT:
            case KeyEvent.VK_A:
                moveLeft();
                break;
            case KeyEvent.VK_RIGHT:
            case KeyEvent.VK_D:
                moveRight();
                break;
            case KeyEvent.VK_DOWN:
            case KeyEvent.VK_S:
                if (moveDown()) {
                    score += 1;
                    updateLabels();
                }
                break;
            case KeyEvent.VK_UP:
            case KeyEvent.VK_W:
                rotatePiece();
                break;
            case KeyEvent.VK_SPACE:
                hardDrop();
                break;
            case KeyEvent.VK_P:
                togglePause();
                break;
        }
    }

    @Override
    public void keyReleased(KeyEvent e) {}

    @Override
    public void keyTyped(KeyEvent e) {}

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            new TetrisGame().setVisible(true);
        });
    }
}