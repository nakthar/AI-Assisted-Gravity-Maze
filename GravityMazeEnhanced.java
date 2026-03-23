/* GravityMazeEnhanced.java (Enemies Removed Version)
 *
 * Single-file JavaFX (Java 1.8 compatible) Gravity Maze starter expanded:
 * - Sliding movement (player slides until wall)
 * - BFS and A* (modified neighbor generation -> slide endpoints)
 * - Smooth TranslateTransition animations
 * - UI: move counter, countdown timer, status label, auto-solve buttons
 * - Multiple levels with loader and Next Level button
 *
 * ENEMIES REMOVED CLEANLY.
 */

import javafx.animation.*;
import javafx.application.Application;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Rectangle;
import javafx.stage.Stage;
import javafx.util.Duration;
import javafx.scene.effect.DropShadow;
import javafx.scene.effect.BlurType;

import java.util.*;

/* Main class */
public class GravityMazeEnhanced extends Application {
    private Label levelLabel = new Label("Level: 1");
    private Label scoreLabel = new Label("Score: 0");
    private int totalScore = 0;
    private BorderPane root;
    // add this near other UI fields:
    private HBox topBar;

    // Tile types
    private static final int EMPTY = 0;
    private static final int WALL  = 1;
    private static final int GOAL  = 2;

    // Visuals
    private static final int TILE_SIZE = 48;
    private static final Color COLOR_EMPTY = Color.web("#e9eef8");
    private static final Color COLOR_WALL  = Color.web("#394867");
    private static final Color COLOR_GOAL  = Color.web("#ffd166");
    private static final Color COLOR_PLAYER = Color.web("#ef476f");

    // Levels
    private List<Level> levels = new ArrayList<>();
    private int currentLevelIndex = 0;

    // UI
    private GridPane boardGrid;
    private Pane overlay;                  // <-- overlay pane for the player ball (centered coordinates)
    private Label movesLabel = new Label("Moves: 0");
    private Label timerLabel = new Label("Time: 0");
    private Label statusLabel = new Label("Status: Ready");
    private Button resetBtn = new Button("Reset");
    private Button homeBtn = new Button("Home");
    private Button previousBtn = new Button("Previous");
    private Button autoAStarBtn = new Button("Auto-solve (A*)");
    private Button autoBfsBtn = new Button("Auto-solve (BFS)");
    private ToggleGroup solverToggle = new ToggleGroup();

    // Game state
    private int rows, cols;
    private int[][] grid;
    private Pane[][] cellPanes;
    private Node playerNode;
    private int playerR, playerC;
    private Circle playerCircle;
    private Node goalNode;
    private int moveCount = 0;
    private Timeline countdown;
    private int timeRemaining;
    private boolean inputEnabled = true;
    private boolean autoSolving = false;

    private static final double SLIDE_DURATION_MS = 220;

    private static class P {
        int r, c;
        P(int r,int c){ this.r=r; this.c=c; }
        public boolean equals(Object o){ if(!(o instanceof P)) return false; P p=(P)o; return p.r==r && p.c==c; }
        public int hashCode(){ return r*31 + c; }
        public String toString(){ return "(" + r + "," + c + ")"; }
    }

    /* Level definition */
    private static class Level {
        int rows, cols;
        int[][] layout;
        P playerStart;
        int timeLimitSeconds;

        Level(int rows, int cols, int[][] layout, P playerStart, int timeLimitSeconds) {
            this.rows = rows; this.cols = cols; this.layout = layout;
            this.playerStart = playerStart;
            this.timeLimitSeconds = timeLimitSeconds;
        }
    }

    @Override
    public void start(Stage primaryStage) {
        createLevels();
        setupUI(primaryStage);
        loadLevel(0);
    }

    /* --- Level creation, now without enemies --- */
    /* --- Level creation, increasing complexity, no enemies --- */
    private void createLevels() {

        levels.clear();

        /* -------------------------
         * LEVEL 1 — Snake Maze
         * ------------------------- */
        {
            int R = 9, C = 11;
            int[][] L = new int[R][C];

            for(int r=0;r<R;r++) for(int c=0;c<C;c++) L[r][c]=EMPTY;
            for(int r=0;r<R;r++){ L[r][0]=WALL; L[r][C-1]=WALL; }
            for(int c=0;c<C;c++){ L[0][c]=WALL; L[R-1][c]=WALL; }

            L[1][2]=EMPTY; L[1][3]=WALL;
            L[1][5]=WALL; L[1][6]=WALL;

            L[2][2]=EMPTY;
            L[2][6]=WALL;
            L[2][7]=WALL;

            L[3][1]=WALL;
            L[3][3]=WALL; L[3][4]=WALL;
            L[3][6]=EMPTY;        // your fix kept
            L[3][8]=WALL;// removed 3,7 and 3,8 to keep corridor open

            L[4][1]=WALL;
            L[4][5]=WALL;
            L[4][6]=WALL;// removed 4,6 to prevent slide trap
            L[4][8]=WALL;

            L[5][3]=WALL;
            L[5][4]=WALL;
            L[5][8]=WALL;// removed 5,8 to open slide path

            L[6][2]=WALL;
            L[6][3]=EMPTY;        // ← YOU WANTED THIS
            L[6][5]=WALL;
            L[6][6]=WALL;

            L[7][9] = GOAL;

            levels.add(new Level(R,C,L,new P(1,1), 90));
        }


        /* -------------------------
         * LEVEL 2 — Snake Maze (Improved)
         * ------------------------- */
        {
            int R = 12, C = 12;
            int[][] L = new int[R][C];

            // fill all empty
            for(int r=0;r<R;r++)
                for(int c=0;c<C;c++)
                    L[r][c]=EMPTY;

            // border walls
            for(int r=0;r<R;r++){ L[r][0]=WALL; L[r][C-1]=WALL; }
            for(int c=0;c<C;c++){ L[0][c]=WALL; L[R-1][c]=WALL; }

            // --- TOP SNAKE STRIP ---
            // REMOVED: L[1][2], L[1][3], L[1][4] (you want them empty)
            L[1][5]=WALL;
            L[1][6]=WALL;
            L[1][7]=WALL;
            L[1][9]=WALL;

            // --- SECOND BAND WITH OPENINGS ---
            L[2][3]=WALL;
            L[2][5]=EMPTY;
            L[2][7]=EMPTY;
            L[2][8]=WALL;
            L[2][9]=WALL;

            // --- MIDDLE SNAKE BODY ---
            L[3][1]=WALL;
            L[3][3]=WALL;
            L[3][4]=WALL;
            L[3][6]=WALL;

            L[4][1]=WALL;
            L[4][4]=WALL;
            L[4][6]=WALL;
            L[4][7]=WALL;
            L[4][8]=EMPTY;

            L[5][2]=WALL;
            L[5][4]=WALL;
            L[5][7]=WALL;
            L[5][8]=WALL;
            L[5][9]=WALL;

            // --- LOWER S-CURVE ---
            L[6][2]=WALL;
            // (6,3) is empty already; (6,4) must stay EMPTY
            L[6][5]=EMPTY;
            L[6][8]=EMPTY;
            L[6][9]=WALL;

            L[7][1]=WALL;
            L[7][3]=EMPTY;
            // (7,4) stays EMPTY as before
            L[7][5]=WALL;
            L[7][7]=WALL;
            L[7][9]=EMPTY;

            // --- LOWER FLOOR VARIATION ---
            L[8][3]=WALL;
            L[8][4]=WALL;
            L[8][6]=WALL;
            L[8][8]=WALL;

            L[9][2]=WALL;
            L[9][7]=WALL;

            // Explicitly enforce your required open spaces:
            L[1][2] = EMPTY;
            L[1][3] = EMPTY;
            L[1][4] = EMPTY;
            L[6][4] = EMPTY; // though already empty, enforce explicitly

            // Goal
            L[10][10] = GOAL;

            levels.add(new Level(R, C, L, new P(1, 1), 120));
        }



        /* -------------------------
         * LEVEL 3 — Snake Maze
         * ------------------------- */
        {
            int R = 11, C = 13;
            int[][] L = new int[R][C];

            for(int r=0;r<R;r++) for(int c=0;c<C;c++) L[r][c]=EMPTY;
            for(int r=0;r<R;r++){ L[r][0]=WALL; L[r][C-1]=WALL; }
            for(int c=0;c<C;c++){ L[0][c]=WALL; L[R-1][c]=WALL; }

            L[1][2]=L[1][3]=L[1][4]=L[1][6]=WALL;

            L[2][6]=L[2][8]=L[2][9]=WALL;

            L[3][1]=L[3][3]=L[3][4]=L[3][9]=L[3][8]=L[3][10]=WALL;

            L[4][1]=L[4][5]=WALL; L[4][6]=L[4][10]=EMPTY;

            L[5][3]=EMPTY; L[5][4]=L[5][9]=L[5][10]=WALL;

            L[6][2]=L[6][6]=L[6][7]=WALL; L[6][5]=EMPTY;

            L[7][3]=L[7][5]=L[7][7]=L[7][9]=L[7][10]=WALL; L[7][1]=EMPTY;

            L[8][1]=WALL; L[8][5]=WALL; L[8][7]=WALL; L[8][9]=WALL; L[8][12]=WALL;

            L[9][3]=EMPTY; L[9][11]=GOAL; L[9][12]=WALL;

            L[10][12]=WALL;

            //L[11][2]=WALL; L[10][12]=WALL;

            levels.add(new Level(R,C,L,new P(1,1), 130));
        }

        /* -------------------------
         * LEVEL 4 — Snake Maze
         * ------------------------- */
        {
            int R = 14, C = 14;
            int[][] L = new int[R][C];

            for(int r=0;r<R;r++) for(int c=0;c<C;c++) L[r][c]=EMPTY;
            for(int r=0;r<R;r++){ L[r][0]=WALL; L[r][C-1]=WALL; }
            for(int c=0;c<C;c++){ L[0][c]=WALL; L[R-1][c]=WALL; }

            L[1][2]=L[1][3]=L[1][4]=L[1][6]=L[1][7]=WALL;

            L[2][7]=L[2][9]=WALL;

            L[3][1]=L[3][3]=L[3][4]=L[3][9]=L[3][10]=WALL;

            L[4][1]=L[4][5]=L[4][6]=L[4][10]=WALL;

            L[5][3]=L[5][4]=L[5][10]=WALL;

            L[6][2]=L[6][3]=L[6][6]=L[6][7]=L[6][8]=L[6][11]=WALL;

            L[7][1]=L[7][3]=L[7][5]=L[7][7]=L[7][9]=L[7][11]=WALL;

            L[8][1]=L[8][6]=L[8][8]=L[8][12]=WALL; L[8][2]=EMPTY;

            L[9][3]=L[9][4]=L[9][10]=WALL;

            L[10][1]=L[10][3]=L[10][5]=L[10][6]=L[10][12]=WALL;

            L[11][7]=L[11][9]=WALL;

            L[12][2]=WALL; L[12][12] = GOAL;
            L[13][3]=WALL; L[13][4]=WALL;

            levels.add(new Level(R,C,L,new P(1,1), 150));
        }

    }


    /* --- UI Setup --- */
    private void setupUI(Stage primaryStage) {
        root = new BorderPane();
        boardGrid = new GridPane();
        boardGrid.setAlignment(Pos.CENTER);
        boardGrid.setHgap(0);
        boardGrid.setVgap(0);

        // overlay pane sits on top of the grid and receives the player Circle
        overlay = new Pane();
        overlay.setPickOnBounds(false); // let mouse events pass through if needed

        // We'll stack grid + overlay so the overlay uses the same coordinate system
        StackPane centerStack = new StackPane(boardGrid, overlay);
        centerStack.setAlignment(Pos.CENTER);
        root.setCenter(centerStack);

        movesLabel.setStyle("-fx-font-size:14px; -fx-font-weight:600; -fx-text-fill:#16324f;");
        timerLabel.setStyle("-fx-font-size:14px; -fx-font-weight:600; -fx-text-fill:#16324f;");
        statusLabel.setStyle("-fx-font-size:13px; -fx-text-fill:#264653;");
        levelLabel.setStyle("-fx-font-size:14px; -fx-font-weight:600; -fx-text-fill:#16324f;");
        scoreLabel.setStyle("-fx-font-size:14px; -fx-font-weight:600; -fx-text-fill:#16324f;");

        topBar = new HBox(10);
        topBar.setAlignment(Pos.CENTER_LEFT);
        topBar.setPadding(new Insets(10));
        topBar.getChildren().addAll(levelLabel, movesLabel, timerLabel, scoreLabel, statusLabel);
        topBar.setStyle(
                "-fx-background-color: linear-gradient(to right, #ffffff, #f4f7fb);" +
                        "-fx-border-color: transparent transparent #e0e6f0 transparent;"
        );

        final String btnBase = ""
                + "-fx-background-radius:8; "
                + "-fx-border-radius:8; "
                + "-fx-padding:8 14 8 14; "
                + "-fx-font-weight:600; "
                + "-fx-cursor:hand;";

        final String btnPrimary = btnBase +
                "-fx-background-color: linear-gradient(#36D1DC, #5B86E5);" +
                "-fx-text-fill: white; -fx-effect: dropshadow(one-pass-box,rgba(0,0,0,0.12),4,0,0,2);";

        final String btnSecondary = btnBase +
                "-fx-background-color: linear-gradient(#ffffff, #f3f6fb);" +
                "-fx-text-fill: #1f3b59; -fx-border-color: #d9e2f2;";

        // create buttons with styles
        resetBtn.setStyle(btnSecondary);
        homeBtn.setStyle(btnSecondary);
        autoAStarBtn.setStyle(btnPrimary);
        autoBfsBtn.setStyle(btnPrimary);
        previousBtn.setStyle(btnSecondary);


        addAnimatedButtonEffects(previousBtn);
        addAnimatedButtonEffects(resetBtn);
        addAnimatedButtonEffects(homeBtn);
        addAnimatedButtonEffects(autoAStarBtn);
        addAnimatedButtonEffects(autoBfsBtn);

        // add simple hover transitions for nicer feedback
        addHoverEffect(previousBtn, btnSecondary, "-fx-background-color: linear-gradient(#f8fafc, #e9f1ff);");
        addHoverEffect(resetBtn, btnSecondary, "-fx-background-color: linear-gradient(#f8fafc, #e9f1ff);");
        addHoverEffect(homeBtn, btnSecondary, "-fx-background-color: linear-gradient(#f8fafc, #e9f1ff);");
        addHoverEffect(autoAStarBtn, btnPrimary, "-fx-background-color: linear-gradient(#2BC0E4, #2A52BE);");
        addHoverEffect(autoBfsBtn, btnPrimary, "-fx-background-color: linear-gradient(#2BC0E4, #2A52BE);");

        // ToggleGroup (optional radio-like solver choice)
        RadioButton rbA = new RadioButton("A*");
        RadioButton rbB = new RadioButton("BFS");
        rbA.setToggleGroup(solverToggle);
        rbB.setToggleGroup(solverToggle);
        rbA.setStyle("-fx-font-weight:600; -fx-text-fill:#16324f;");
        rbB.setStyle("-fx-font-weight:600; -fx-text-fill:#16324f;");
        rbA.setSelected(true);
        // hide radio buttons if you prefer only big action buttons:
        rbA.setVisible(false);
        rbB.setVisible(false);


        HBox bottomBar = new HBox(10);
        bottomBar.setAlignment(Pos.CENTER);
        bottomBar.setPadding(new Insets(12, 10, 22, 10));

        resetBtn.setPrefWidth(120);
        homeBtn.setPrefWidth(150);
        autoAStarBtn.setPrefWidth(160);
        autoBfsBtn.setPrefWidth(160);

        resetBtn.setOnAction(e -> loadLevel(currentLevelIndex));
        homeBtn.setOnAction(e -> {
            // showEndPage(win, moves, timeRemain, scoreGain, totalScore);
            // But since they didn't win or lose, we pass neutral values:
            showEndPage(
                    false,        // treat as not winning
                    moveCount,    // current moves
                    timeRemaining,
                    0,            // no score gain
                    totalScore
            );
        });


        autoAStarBtn.setOnAction(e -> { if (!autoSolving) autoSolve(true); });
        autoBfsBtn.setOnAction(e -> { if (!autoSolving) autoSolve(false); });

        bottomBar.getChildren().addAll(resetBtn, homeBtn, autoAStarBtn, autoBfsBtn);
        bottomBar.setStyle("-fx-background-color: linear-gradient(#ffffff, #fbfcff); -fx-border-color: #e6ecf8;");

        root.setTop(topBar);
        root.setCenter(centerStack); // <-- center uses stack with overlay
        root.setBottom(bottomBar);

        Scene scene = new Scene(root, 900, 760);

        centerStack.setStyle("-fx-background-color: linear-gradient(to bottom, #f7fbff, #ffffff); -fx-padding:18; -fx-border-radius:10;");

        scene.setOnKeyPressed(e -> {
            if (!inputEnabled) return;
            if (e.getCode() == KeyCode.UP) playerSlide(-1,0);
            else if (e.getCode() == KeyCode.DOWN) playerSlide(1,0);
            else if (e.getCode() == KeyCode.LEFT) playerSlide(0,-1);
            else if (e.getCode() == KeyCode.RIGHT) playerSlide(0,1);
        });

        primaryStage.setScene(scene);
        primaryStage.setTitle("Gravity Maze");
        primaryStage.show();
    }

    // Simple hover changer — changes style on enter/exit
    private void addHoverEffect(final Button btn, final String baseStyle, final String hoverStyle) {
        btn.setOnMouseEntered(e -> btn.setStyle(baseStyle + hoverStyle));
        btn.setOnMouseExited(e -> btn.setStyle(baseStyle));
    }

    /* Animated hover + tap effects for buttons */
    private void addAnimatedButtonEffects(Button btn) {

        // --- Hover Animation (scale up slightly) ---
        ScaleTransition hoverIn = new ScaleTransition(Duration.millis(140), btn);
        hoverIn.setToX(1.06);
        hoverIn.setToY(1.06);

        ScaleTransition hoverOut = new ScaleTransition(Duration.millis(140), btn);
        hoverOut.setToX(1.0);
        hoverOut.setToY(1.0);

        btn.setOnMouseEntered(e -> hoverIn.playFromStart());
        btn.setOnMouseExited(e -> hoverOut.playFromStart());

        // --- Tap (press) animation (quick squish & release) ---
        btn.setOnMousePressed(e -> {
            ScaleTransition press = new ScaleTransition(Duration.millis(90), btn);
            press.setToX(0.93);
            press.setToY(0.93);
            press.play();
        });

        btn.setOnMouseReleased(e -> {
            ScaleTransition release = new ScaleTransition(Duration.millis(120), btn);
            release.setToX(1.06);   // return to hover-size if mouse still on
            release.setToY(1.06);
            release.play();
        });
    }


    /* --- Load a level --- */
    private void loadLevel(int index) {
        // Restore the normal gameplay HUD + center view
        StackPane centerStack = new StackPane(boardGrid, overlay);
        centerStack.setAlignment(Pos.CENTER);

        // restore HUD (in case it was hidden by showEndPage)
        root.setTop(topBar);

        // FIXED — use stored BorderPane root
        root.setCenter(centerStack);


        if (countdown != null) countdown.stop();

        currentLevelIndex = index;
        levelLabel.setText("Level: " + (currentLevelIndex + 1));

        //homeBtn.setDisable(currentLevelIndex == 0);
        Level L = levels.get(index);
        this.rows = L.rows; this.cols = L.cols;
        //----------------------------------------------------
        // AUTO-RESIZE SCENE BASED ON GRID SIZE (LEVEL 4 FIX)
        //----------------------------------------------------
        int newWidth  = Math.max(900,  cols * TILE_SIZE + 300);  // adds room for UI
        int newHeight = Math.max(760,  rows * TILE_SIZE + 280);

        root.getScene().getWindow().setWidth(newWidth);
        root.getScene().getWindow().setHeight(newHeight);


        grid = new int[rows][cols];
        cellPanes = new Pane[rows][cols];

        for (int r=0;r<rows;r++)
            for (int c=0;c<cols;c++)
                grid[r][c] = L.layout[r][c];

        boardGrid.getChildren().clear();
        boardGrid.getColumnConstraints().clear();
        boardGrid.getRowConstraints().clear();

        for (int c=0;c<cols;c++)
            boardGrid.getColumnConstraints().add(new ColumnConstraints(TILE_SIZE));
        for (int r=0;r<rows;r++)
            boardGrid.getRowConstraints().add(new RowConstraints(TILE_SIZE));

        for (int r=0;r<rows;r++){
            for (int c=0;c<cols;c++){
                Rectangle rect = new Rectangle(TILE_SIZE, TILE_SIZE);
                rect.setStroke(Color.web("#e1e8f7"));
                rect.setStrokeWidth(1.0);
                rect.setArcWidth(6);
                rect.setArcHeight(6);
                Pane cell = new Pane(rect);
                cell.setPrefSize(TILE_SIZE, TILE_SIZE);
                updateCellColor(cell, grid[r][c]);
                cellPanes[r][c] = cell;
                boardGrid.add(cell, c, r);
            }
        }

        // resize overlay to cover the whole grid area so coordinates match visualX/visualY
        overlay.setPrefWidth(cols * TILE_SIZE);
        overlay.setPrefHeight(rows * TILE_SIZE);
        overlay.getChildren().clear();

        // Player
        playerR = L.playerStart.r;
        playerC = L.playerStart.c;
        playerCircle = new Circle(TILE_SIZE * 0.35, COLOR_PLAYER);
        playerNode = playerCircle;
        addNodeToCell(playerNode, playerR, playerC);

        DropShadow ds = new DropShadow();
        ds.setRadius(8);
        ds.setOffsetY(2);
        ds.setColor(Color.rgb(0,0,0,0.22));
        ds.setBlurType(BlurType.THREE_PASS_BOX);
        playerCircle.setEffect(ds);
        playerCircle.setStroke(Color.web("#ffffff"));
        playerCircle.setStrokeWidth(2.0);

        goalNode = null;

        moveCount = 0;
        movesLabel.setText("Moves: 0");

        timeRemaining = L.timeLimitSeconds;
        timerLabel.setText("Time: " + timeRemaining);

        statusLabel.setText("Level " + (currentLevelIndex+1) + " loaded");
        inputEnabled = true;
        autoSolving = false;

        countdown = new Timeline(new KeyFrame(Duration.seconds(1), e -> {
            if (!inputEnabled) return;
            timeRemaining--;
            timerLabel.setText("Time: " + timeRemaining);
            if (timeRemaining <= 0) {
                inputEnabled = false;
                statusLabel.setText("Time up! You lose.");
            }
        }));
        countdown.setCycleCount(Timeline.INDEFINITE);
        countdown.play();

        resetBtn.setVisible(true);
        homeBtn.setVisible(true);
        autoAStarBtn.setVisible(true);
        autoBfsBtn.setVisible(true);
    }

    /* Visual helpers */
    private void updateCellColor(Pane cell, int tile) {
        Rectangle r = (Rectangle) cell.getChildren().get(0);
        if (tile == WALL) r.setFill(COLOR_WALL);
        else if (tile == GOAL) r.setFill(COLOR_GOAL);
        else r.setFill(COLOR_EMPTY);
    }
    private double visualX(int c){ return c * TILE_SIZE + TILE_SIZE / 2.0; }
    private double visualY(int r){ return r * TILE_SIZE + TILE_SIZE / 2.0; }

    /**
     * Put the node into the overlay pane and center it on tile (r,c).
     * Using overlay ensures consistent coordinates and keeps the ball centered.
     */
    private void addNodeToCell(Node node, int r, int c) {
        if (!boardGrid.getChildren().contains(node))
            boardGrid.getChildren().add(node);

        // Ensure the node uses the tile’s coordinate space
        node.setLayoutX(0);
        node.setLayoutY(0);

        // Center ball inside the tile
        double centerX = c * TILE_SIZE + TILE_SIZE / 2.0;
        double centerY = r * TILE_SIZE + TILE_SIZE / 2.0;

        node.setTranslateX(centerX - playerCircle.getRadius());
        node.setTranslateY(centerY - playerCircle.getRadius());
    }


    /* --- Player slide logic --- */
    private void playerSlide(int dr, int dc) {
        if (!inputEnabled) return;

        P start = new P(playerR, playerC);
        P dest = slideEndpoint(start, dr, dc);
        if (dest == null) return;
        if (dest.r == playerR && dest.c == playerC) return;

        inputEnabled = false;
        moveCount++;
        movesLabel.setText("Moves: " + moveCount);

        TranslateTransition tt = new TranslateTransition(Duration.millis(SLIDE_DURATION_MS), playerNode);
        tt.setToX(dest.c * TILE_SIZE + TILE_SIZE/2.0 - playerCircle.getRadius());
        tt.setToY(dest.r * TILE_SIZE + TILE_SIZE/2.0 - playerCircle.getRadius());
        tt.play();

        tt.setOnFinished(e -> {
            playerR = dest.r;
            playerC = dest.c;
            inputEnabled = true;
            checkGoalReached();
            statusLabel.setText("Moved to " + dest);

            if (autoSolving) {
                PauseTransition p = new PauseTransition(Duration.millis(120));
                p.setOnFinished(ev -> autoSolveStepContinue());
                p.play();
            }
        });
    }

    private P slideEndpoint(P start, int dr, int dc) {
        int r = start.r, c = start.c;
        while (true) {
            int nr = r + dr, nc = c + dc;
            if (!inBounds(nr, nc)) break;
            if (grid[nr][nc] == WALL) break;
            r = nr; c = nc;
        }
        return new P(r, c);
    }

    private boolean inBounds(int r, int c) {
        return r>=0 && r<rows && c>=0 && c<cols;
    }

    /* Goal check */
    private void checkGoalReached() {
        if (grid[playerR][playerC] == GOAL) {
            inputEnabled = false;
            if (countdown != null) countdown.stop();

            Level L = levels.get(currentLevelIndex);
            int scoreGain = computeScore(moveCount, timeRemaining, L.timeLimitSeconds);
            totalScore += scoreGain;
            scoreLabel.setText("Score: " + totalScore);

            // Switch to WIN page
            showEndPage(
                    true, // win
                    moveCount,
                    timeRemaining,
                    scoreGain,
                    totalScore
            );
        }
    }

    private void showEndPage(boolean win, int moves, int timeRemain, int scoreGain, int totalScore) {
        resetBtn.setVisible(false);
        homeBtn.setVisible(false);
        autoAStarBtn.setVisible(false);
        autoBfsBtn.setVisible(false);
        root.setTop(null);

        // -------------------------
        // BEAUTIFUL GRADIENT BACKGROUND
        // -------------------------
        VBox page = new VBox(30);
        page.setAlignment(Pos.CENTER);
        page.setPadding(new Insets(40));
        page.setStyle(
                "-fx-background-color: linear-gradient(to bottom, #dfe9f3, #ffffff);" +
                        "-fx-background-radius: 0;"
        );

        // -------------------------
        // STYLISH TITLE
        // -------------------------
        Label title = new Label(win ? "Level Complete!" : "Level Failed!");
        title.setStyle(
                "-fx-font-size: 42px;" +
                        "-fx-font-weight: 800;" +
                        "-fx-text-fill: #1f355c;" +
                        "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.25), 12, 0, 0, 3);"
        );

        // If last level
        if (currentLevelIndex == levels.size() - 1) {
            title.setText("🎉 You Finished All Levels! 🎉");
        }

        // -------------------------
        // BEAUTIFUL STATS CARD
        // -------------------------
        VBox statsCard = new VBox(10);
        statsCard.setAlignment(Pos.CENTER);
        statsCard.setPadding(new Insets(20));
        statsCard.setMaxWidth(550);  // smaller width
        statsCard.setStyle(
                "-fx-background-color: rgba(255, 255, 255, 0.75);" +
                        "-fx-background-radius: 20;" +
                        "-fx-border-radius: 20;" +
                        "-fx-border-color: #d0d8e4;" +
                        "-fx-border-width: 1;" +
                        "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.15), 15, 0, 0, 4);"
        );

        Label stats = new Label(
                "Moves: " + moves +
                        "\nTime Remaining: " + timeRemain +
                        "\nScore Gained: " + scoreGain +
                        "\nTotal Score: " + totalScore
        );
        stats.setStyle(
                "-fx-font-size: 18px;" +
                        "-fx-text-fill: #304d6d;" +
                        "-fx-font-weight: 600;"
        );
        stats.setAlignment(Pos.CENTER);

        statsCard.getChildren().add(stats);

        // -------------------------
        // BUTTONS
        // -------------------------
        Button replayBtn = new Button("Replay");
        Button nextBtn   = new Button("Next");
        Button prevBtn   = new Button("Previous");

        replayBtn.setPrefWidth(220);
        nextBtn.setPrefWidth(220);
        prevBtn.setPrefWidth(220);

        // Previous disabled on level 0
        if (currentLevelIndex == 0) {
            prevBtn.setVisible(false);
            prevBtn.setManaged(false);
        }
        // Next disabled on last level
        if (currentLevelIndex == levels.size() - 1) {
            nextBtn.setVisible(false);
            nextBtn.setManaged(false);
        }

        // -------------------------
        // BUTTON ACTIONS
        // -------------------------
        replayBtn.setOnAction(e -> loadLevel(currentLevelIndex));
        nextBtn.setOnAction(e -> {
            int n = currentLevelIndex + 1;
            if (n < levels.size()) loadLevel(n);
            else loadLevel(0);
        });
        prevBtn.setOnAction(e -> {
            int p = currentLevelIndex - 1;
            if (p >= 0) loadLevel(p);
        });

        // -------------------------
        // STYLISH BUTTON SKINS
        // -------------------------
        String normal = "-fx-background-color:#ffffff; -fx-border-color:#c6d4e5; "
                + "-fx-padding:12; -fx-font-size:17px; -fx-cursor:hand;"
                + "-fx-background-radius:18; -fx-border-radius:18;"
                + "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.10), 8, 0, 0, 2);";

        String hover  = "-fx-background-color:#f1f5fb; -fx-border-color:#b2c3db; "
                + "-fx-padding:12; -fx-font-size:17px; -fx-cursor:hand;"
                + "-fx-background-radius:18; -fx-border-radius:18;"
                + "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.20), 12, 0, 0, 3);";

        addDarkHoverEffect(prevBtn, normal, hover);
        addDarkHoverEffect(replayBtn, normal, hover);

        String nextNormal = "-fx-background-color: linear-gradient(#5B86E5,#36D1DC);" +
                "-fx-text-fill:white; -fx-padding:12; -fx-font-size:17px; -fx-cursor:hand;" +
                "-fx-background-radius:18; -fx-border-radius:18;" +
                "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.15), 10, 0, 0, 3);";

        String nextHover = "-fx-background-color: linear-gradient(#2A52BE,#2BC0E4);" +
                "-fx-text-fill:white; -fx-padding:12; -fx-font-size:17px; -fx-cursor:hand;" +
                "-fx-background-radius:18; -fx-border-radius:18;" +
                "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.30), 15, 0, 0, 3);";

        addDarkHoverEffect(nextBtn, nextNormal, nextHover);

        // -------------------------
        // VERTICAL BUTTON PANEL (CARD STYLE)
        // -------------------------
        VBox buttonColumn = new VBox(15);
        buttonColumn.setAlignment(Pos.CENTER);
        buttonColumn.getChildren().addAll(prevBtn, replayBtn, nextBtn);

        // -------------------------
        // FINAL PAGE LAYOUT
        // -------------------------
        page.getChildren().addAll(title, statsCard, buttonColumn);
        root.setCenter(page);
    }




    private void addDarkHoverEffect(Button btn, String normalStyle, String hoverStyle) {
        btn.setStyle(normalStyle);

        btn.setOnMouseEntered(e -> btn.setStyle(hoverStyle));
        btn.setOnMouseExited(e -> btn.setStyle(normalStyle));
    }



    /* BFS (sliding) */
    private List<P> bfsPath(P start, P goal) {
        Queue<P> q = new LinkedList<>();
        Map<P,P> prev = new HashMap<>();
        Set<P> visited = new HashSet<>();
        q.add(start);
        visited.add(start);

        while (!q.isEmpty()) {
            P cur = q.poll();
            if (cur.equals(goal)) break;

            int[][] dirs = {{-1,0},{1,0},{0,-1},{0,1}};
            for (int[] d : dirs) {
                P nxt = slideEndpoint(cur, d[0], d[1]);
                if (!visited.contains(nxt)) {
                    visited.add(nxt);
                    prev.put(nxt, cur);
                    q.add(nxt);
                }
            }
        }

        if (!start.equals(goal) && !prev.containsKey(goal)) return null;

        LinkedList<P> path = new LinkedList<>();
        P cur = goal;
        path.addFirst(cur);

        while (!cur.equals(start)) {
            cur = prev.get(cur);
            if (cur == null) break;
            path.addFirst(cur);
        }
        return path;
    }

    /* A* (sliding graph) */
    private List<P> aStarPath(P start, P goal) {

        PriorityQueue<NodeA> open = new PriorityQueue<>(Comparator.comparingDouble(n -> n.f));
        Map<P, Double> gScore = new HashMap<>();
        Map<P, P> prev = new HashMap<>();
        Set<P> closed = new HashSet<>();

        gScore.put(start, 0.0);
        open.add(new NodeA(start, heuristic(start, goal), 0.0));

        while (!open.isEmpty()) {
            NodeA curN = open.poll();
            P cur = curN.p;
            if (closed.contains(cur)) continue;

            if (cur.equals(goal)) break;
            closed.add(cur);

            int[][] dirs = {{-1,0},{1,0},{0,-1},{0,1}};
            for (int[] d : dirs) {
                P nxt = slideEndpoint(cur, d[0], d[1]);
                if (closed.contains(nxt)) continue;

                double tentativeG = gScore.getOrDefault(cur, Double.POSITIVE_INFINITY) + 1;

                if (tentativeG < gScore.getOrDefault(nxt, Double.POSITIVE_INFINITY)) {
                    gScore.put(nxt, tentativeG);
                    prev.put(nxt, cur);
                    double f = tentativeG + heuristic(nxt, goal);
                    open.add(new NodeA(nxt, f, tentativeG));
                }
            }
        }

        if (!start.equals(goal) && !prev.containsKey(goal)) return null;

        LinkedList<P> path = new LinkedList<>();
        P cur = goal;
        path.addFirst(cur);

        while (!cur.equals(start)) {
            cur = prev.get(cur);
            if (cur == null) break;
            path.addFirst(cur);
        }
        return path;
    }

    private double heuristic(P a, P b) {
        return Math.abs(a.r - b.r) + Math.abs(a.c - b.c);
    }

    private static class NodeA {
        P p; double f, g;
        NodeA(P p, double f, double g){ this.p=p; this.f=f; this.g=g; }
    }

    /* --- Auto-solve system --- */
    private List<P> currentAutoPath = null;
    private int autoPathIndex = 0;
    private boolean autoUseAStar = true;

    private void autoSolve(boolean useAStar) {
        if (!inputEnabled) return;

        autoUseAStar = useAStar;
        P start = new P(playerR, playerC);
        P goal = findGoal();

        List<P> path = useAStar ? aStarPath(start, goal) : bfsPath(start, goal);

        if (path == null) {
            statusLabel.setText("No path found (" + (useAStar ? "A*" : "BFS") + ")");
            return;
        }

        if (!path.isEmpty() && path.get(0).equals(start))
            path.remove(0);

        currentAutoPath = path;
        autoPathIndex = 0;
        autoSolving = true;

        statusLabel.setText("Auto-solving (" + (useAStar ? "A*" : "BFS") + ") steps: " + currentAutoPath.size());
        autoSolveStepContinue();
    }

    private void autoSolveStepContinue() {
        if (!autoSolving || currentAutoPath == null || autoPathIndex >= currentAutoPath.size()) {
            autoSolving = false;
            statusLabel.setText("Auto-solve complete.");
            return;
        }

        P nxt = currentAutoPath.get(autoPathIndex++);
        int dr = Integer.signum(nxt.r - playerR);
        int dc = Integer.signum(nxt.c - playerC);

        inputEnabled = false;
        moveCount++;
        movesLabel.setText("Moves: " + moveCount);

        TranslateTransition tt = new TranslateTransition(Duration.millis(SLIDE_DURATION_MS), playerNode);
        tt.setToX(visualX(nxt.c));
        tt.setToY(visualY(nxt.r));
        tt.play();

        tt.setOnFinished(e -> {
            playerR = nxt.r;
            playerC = nxt.c;
            checkGoalReached();
            inputEnabled = true;

            if (autoSolving) {
                PauseTransition p = new PauseTransition(Duration.millis(100));
                p.setOnFinished(ev -> autoSolveStepContinue());
                p.play();
            }
        });
    }

    private P findGoal() {
        for (int r=0;r<rows;r++)
            for (int c=0;c<cols;c++)
                if (grid[r][c] == GOAL) return new P(r, c);
        return null;
    }

    private int computeScore(int moves, int timeRemaining, int timeLimit) {
        int timeUsed = timeLimit - timeRemaining;
        int raw = 1000 - (moves * 10) - (timeUsed * 2);
        return Math.max(0, raw);
    }


    public static void main(String[] args) {
        launch(args);
    }
}
