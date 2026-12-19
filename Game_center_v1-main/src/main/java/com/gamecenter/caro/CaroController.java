package com.gamecenter.caro;

import javafx.animation.AnimationTimer;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.geometry.Bounds;
import javafx.scene.Cursor;
import javafx.scene.control.Button;
import javafx.scene.control.ChoiceBox;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyCodeCombination;
import javafx.scene.input.KeyCombination;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.Pane;
import javafx.scene.paint.Color;
import javafx.scene.shape.Arc;
import javafx.scene.shape.ArcType;
import javafx.scene.shape.Line;
import javafx.scene.shape.Rectangle;
import javafx.scene.shape.Shape;
import javafx.scene.shape.StrokeLineCap;
import javafx.stage.WindowEvent;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Random;

/**
 * Controller của màn hình cờ caro (gắn với caro.fxml qua fx:controller).
 * - Giao diện: GridPane 15x15 trong caro.fxml, mỗi ô là một Cell (Pane) chứa hình X/O.
 * - Dữ liệu: CaroBoard giữ mảng quân cờ; CaroAI tính nước đi cho máy (chạy ở luồng riêng).
 * - Chức năng: chơi với máy / 2 người, chọn độ khó, đi lại, tỉ số, hiệu ứng đặt quân và hàng thắng.
 */
public class CaroController {
    // ---------- Hằng số: kích thước, thời gian hiệu ứng, chữ hiển thị, màu ----------

    private static final int N = CaroBoard.N, C = 40, PAD = 9;          // số ô, cỡ ô, khoảng cách quân tới mép ô (pixel)
    // Thời gian hiệu ứng (nano giây): vẽ quân 0.2s, kéo gạch thắng 0.45s, ô thắng nhấp nháy 3s
    private static final long PLACE_NS = 200_000_000L, WIN_LINE_NS = 450_000_000L, PULSE_NS = 3_000_000_000L;
    private static final long MIN_THINK_MS = 350;                       // máy đi quá nhanh thì người chơi không kịp thấy nước của mình
    // Các lựa chọn trong ChoiceBox chế độ chơi và ai đi trước
    private static final String VS_AI = "Chơi với máy", TWO_PLAYERS = "2 người";
    private static final String HUMAN_FIRST = "Bạn đi trước", AI_FIRST = "Máy đi trước";

    private static final Color X_COLOR = Color.web("#d63031"), O_COLOR = Color.web("#0b5ed7");       // X đỏ, O xanh dương
    private static final Color LAST_MOVE = Color.web("#ffd666", 0.6), WIN_CELL = Color.web("#2ecc71"); // ô vừa đi vàng, ô thắng xanh lá

    // ---------- Các control lấy từ caro.fxml (trùng tên với fx:id) ----------

    @FXML private GridPane grid;                                        // lưới 15x15 chứa các ô cờ
    @FXML private Line winStroke;                                       // gạch ngang hàng thắng
    @FXML private ChoiceBox<String> mode, first;                        // chế độ chơi, ai đi trước
    @FXML private ChoiceBox<CaroAI.Level> level;                        // độ khó của máy
    @FXML private Label status, score;                                  // dòng trạng thái, tỉ số
    @FXML private Button undoButton;                                    // nút "Đi lại"
    @FXML private ProgressIndicator thinkingIndicator;                  // vòng xoay khi máy đang nghĩ

    // ---------- Trạng thái ván cờ ----------

    private final Random rng = new Random();                            // cho máy chọn ngẫu nhiên ở mức Dễ
    private final Deque<int[]> history = new ArrayDeque<>();            // {hàng, cột, quân}, nước mới nhất ở đầu
    private CaroBoard board = new CaroBoard();                          // dữ liệu bàn cờ: 0 trống, 1 = X, 2 = O
    private int current = 1, human = 1;                                 // 1 = X (luôn đi trước), 2 = O
    private int leftWins, rightWins;                                    // Bạn–Máy hoặc X–O
    private boolean gameOver, dirty = true;                             // dirty = cần vẽ lại ở khung hình tới
    private int[] winLine;                                              // {r1, c1, r2, c2}
    private CaroAI thinking;                                            // AI đang tính, null nếu không
    private int hoverR = -1, hoverC = -1;                               // ô đang rê chuột, -1 nếu không có
    private long placedAt, wonAt;                                       // nanoTime để chạy hiệu ứng
    private final Cell[][] cells = new Cell[N][N];                      // các ô giao diện, cells[hàng][cột]

    // Chạy mỗi khung hình (~60 lần/giây): chỉ vẽ lại khi có thay đổi hoặc đang có hiệu ứng
    private final AnimationTimer timer = new AnimationTimer() {
        @Override public void handle(long now) {
            boolean animating = now - placedAt < PLACE_NS || (winLine != null && now - wonAt < PULSE_NS);
            if (dirty || animating) render(now);
            dirty = false;
        }
    };

    // ---------- Khởi tạo: JavaFX tự gọi sau khi nạp caro.fxml ----------

    @FXML
    private void initialize() {
        // Đổ dữ liệu cho các ChoiceBox và giá trị mặc định
        mode.getItems().addAll(VS_AI, TWO_PLAYERS);
        mode.setValue(VS_AI);
        first.getItems().addAll(HUMAN_FIRST, AI_FIRST);
        first.setValue(HUMAN_FIRST);
        level.getItems().addAll(CaroAI.Level.values());
        level.setValue(CaroAI.Level.MEDIUM);
        // Ẩn vòng xoay thì không chiếm chỗ; chơi 2 người thì khóa lựa chọn "ai đi trước"
        thinkingIndicator.managedProperty().bind(thinkingIndicator.visibleProperty());
        first.disableProperty().bind(mode.valueProperty().isEqualTo(TWO_PLAYERS));
        // Đổi chế độ chơi thì xóa tỉ số và mở ván mới; đổi người đi trước thì mở ván mới
        mode.valueProperty().addListener((o, was, now) -> { leftWins = rightWins = 0; onNewGame(); });
        first.valueProperty().addListener((o, was, now) -> onNewGame());

        // Tạo 225 ô và đặt vào GridPane: grid.add(node, cột, hàng).
        // Mỗi ô tự nhớ hàng/cột của nó nên bấm vào là biết ngay đặt quân ở đâu.
        for (int r = 0; r < N; r++)
            for (int c = 0; c < N; c++) {
                int row = r, col = c;
                Cell cell = cells[r][c] = new Cell();
                cell.setOnMouseClicked(e -> { if (humanCanMove()) play(row, col); });
                cell.setOnMouseEntered(e -> setHover(row, col));
                grid.add(cell, c, r);
            }
        grid.setOnMouseExited(e -> setHover(-1, -1));                   // chuột ra khỏi bàn: bỏ quân mờ

        // Khi màn hình đã gắn vào cửa sổ: đăng ký phím tắt Ctrl+Z (đi lại), F2 (ván mới)
        grid.sceneProperty().addListener((o, was, scene) -> {
            if (scene == null) return;
            scene.getAccelerators().put(new KeyCodeCombination(KeyCode.Z, KeyCombination.SHORTCUT_DOWN), this::onUndo);
            scene.getAccelerators().put(new KeyCodeCombination(KeyCode.F2), this::onNewGame);
            // Đóng cửa sổ: dừng vẽ và dừng máy nghĩ, khỏi tốn CPU khi đã quay về menu
            scene.windowProperty().addListener((o2, w, win) -> {
                if (win != null) win.addEventHandler(WindowEvent.WINDOW_HIDDEN, e -> { timer.stop(); cancelThinking(); });
            });
        });
        onNewGame();
        timer.start();
    }

    // ---------- Xử lý nút bấm và luật chơi ----------

    /** Nút "Ván mới" (và F2): xóa bàn, X đi trước; nếu máy cầm X thì cho máy đi luôn. */
    @FXML
    private void onNewGame() {
        cancelThinking();
        board = new CaroBoard();
        history.clear();
        current = 1;
        human = vsAI() && AI_FIRST.equals(first.getValue()) ? 2 : 1;
        gameOver = false;
        winLine = null;
        placedAt = 0;
        refresh();
        if (computerTurn()) startComputerMove();
    }

    // Nút "Đi lại" (và Ctrl+Z). Chơi với máy: lùi tới lượt người gần nhất (thường là 2 nước); 2 người: lùi 1 nước
    @FXML
    private void onUndo() {
        cancelThinking();
        if (history.isEmpty()) return;
        do {
            int[] m = history.pop();
            board.remove(m[0], m[1]);
            if (winLine != null) addWin(m[2], -1);
            winLine = null;
            gameOver = false;
            current = m[2];
        } while (vsAI() && current != human && !history.isEmpty());
        placedAt = 0;
        refresh();
        if (computerTurn()) startComputerMove();
    }

    /** Đặt quân của bên đang tới lượt vào ô (r, c): kiểm tra thắng / hòa, rồi đổi lượt. Người và máy đều đi qua hàm này. */
    private void play(int r, int c) {
        if (!board.place(r, c, current)) return;
        history.push(new int[]{r, c, current});
        placedAt = System.nanoTime();
        winLine = board.winLine(r, c);
        if (winLine != null) {
            gameOver = true;
            wonAt = placedAt;
            addWin(current, 1);
        } else if (board.full()) {
            gameOver = true;
        } else {
            current = 3 - current;                                      // đổi lượt: 1 -> 2, 2 -> 1
        }
        refresh();
        if (computerTurn()) startComputerMove();
    }

    // Máy nghĩ trên luồng riêng (mức Khó có thể vài giây) để giao diện không bị treo
    private void startComputerMove() {
        CaroAI ai = new CaroAI(current, 3 - current, rng);
        CaroBoard snapshot = board.copy();
        CaroAI.Level lvl = level.getValue();
        thinking = ai;
        refresh();
        Thread t = new Thread(() -> {
            long start = System.currentTimeMillis();
            int[] mv = ai.move(snapshot, lvl);
            long wait = MIN_THINK_MS - (System.currentTimeMillis() - start);
            if (wait > 0) try { Thread.sleep(wait); } catch (InterruptedException ignored) { }
            Platform.runLater(() -> {
                if (thinking != ai) return;                             // đã hủy: ván mới / đi lại / đổi chế độ
                thinking = null;
                if (mv != null) play(mv[0], mv[1]);
                else refresh();
            });
        }, "caro-ai");
        t.setDaemon(true);
        t.start();
    }

    /** Hủy lượt máy đang nghĩ (ván mới, đi lại, đóng cửa sổ). */
    private void cancelThinking() {
        if (thinking != null) thinking.cancel();
        thinking = null;
    }

    /** Cộng (delta = 1) hoặc trừ (delta = -1, khi đi lại) một ván thắng vào tỉ số. */
    private void addWin(int player, int delta) {
        boolean left = vsAI() ? player == human : player == 1;
        if (left) leftWins += delta;
        else rightWins += delta;
    }

    // Các câu hỏi nhanh về trạng thái: đang chơi với máy? tới lượt máy? người được đi không?
    private boolean vsAI() { return VS_AI.equals(mode.getValue()); }

    private boolean computerTurn() { return vsAI() && !gameOver && current != human; }

    private boolean humanCanMove() { return !gameOver && thinking == null && !computerTurn(); }

    /** Tên hiển thị của một bên: "Bạn"/"Máy" khi chơi với máy, "X"/"O" khi 2 người. */
    private String name(int player) {
        if (vsAI()) return player == human ? "Bạn" : "Máy";
        return player == 1 ? "X" : "O";
    }

    /** Cập nhật chữ trạng thái, tỉ số, nút đi lại, con trỏ chuột; đánh dấu cần vẽ lại bàn cờ. */
    private void refresh() {
        boolean busy = thinking != null;
        thinkingIndicator.setVisible(busy);
        if (gameOver && winLine == null) status.setText("Hòa! Bàn cờ đã kín");
        else if (gameOver) status.setText(vsAI() ? (current == human ? "Bạn thắng!" : "Máy thắng!") : name(current) + " thắng!");
        else if (busy) status.setText("Máy đang nghĩ...");
        else status.setText("Lượt: " + (vsAI() ? "Bạn (" + (human == 1 ? "X" : "O") + ")" : name(current)));
        score.setText(vsAI() ? "Bạn  " + leftWins + " – " + rightWins + "  Máy" : "X  " + leftWins + " – " + rightWins + "  O");
        undoButton.setDisable(history.isEmpty());
        grid.setCursor(humanCanMove() && hoverR >= 0 && board.get(hoverR, hoverC) == 0 ? Cursor.HAND : Cursor.DEFAULT);
        dirty = true;
    }

    /** Ghi nhớ ô đang rê chuột để hiện quân mờ ở đó. */
    private void setHover(int r, int c) {
        if (r == hoverR && c == hoverC) return;
        hoverR = r;
        hoverC = c;
        refresh();
    }

    // ---------- Hiển thị: cập nhật thuộc tính các node theo trạng thái ván ----------

    /** Duyệt 225 ô: tô ô vừa đi, hiện X/O theo dữ liệu CaroBoard (hoặc quân mờ ở ô đang rê chuột). */
    private void render(long now) {
        int[] last = history.peek();
        boolean hoverable = humanCanMove() && hoverR >= 0 && board.get(hoverR, hoverC) == 0;
        for (int r = 0; r < N; r++)
            for (int c = 0; c < N; c++) {
                Cell cell = cells[r][c];
                boolean newest = last != null && last[0] == r && last[1] == c;
                cell.mark.setFill(newest && winLine == null ? LAST_MOVE : null);
                if (hoverable && r == hoverR && c == hoverC) cell.show(current, 1, 0.3);
                else cell.show(board.get(r, c), newest ? ease((now - placedAt) / (double) PLACE_NS) : 1, 1);
            }
        winStroke.setVisible(false);
        if (winLine != null) renderWin(now);
    }

    // 5 ô thắng nhấp nháy vài giây rồi giữ nguyên; gạch ngang kéo dài dần sau khi quân cuối đặt xong
    private void renderWin(long now) {
        long t = now - wonAt;
        double alpha = t < PULSE_NS ? 0.4 + 0.25 * Math.sin(t / 1e9 * Math.PI * 3) : 0.45;
        int dr = Integer.signum(winLine[2] - winLine[0]), dc = Integer.signum(winLine[3] - winLine[1]);
        for (int r = winLine[0], c = winLine[1]; ; r += dr, c += dc) {
            cells[r][c].mark.setFill(WIN_CELL.deriveColor(0, 1, 1, alpha));
            if (r == winLine[2] && c == winLine[3]) break;
        }
        double p = ease((t - PLACE_NS) / (double) WIN_LINE_NS);
        if (p <= 0) return;
        Bounds a = cells[winLine[0]][winLine[1]].getBoundsInParent(), b = cells[winLine[2]][winLine[3]].getBoundsInParent();
        winStroke.setStartX(a.getCenterX());
        winStroke.setStartY(a.getCenterY());
        winStroke.setEndX(a.getCenterX() + (b.getCenterX() - a.getCenterX()) * p);
        winStroke.setEndY(a.getCenterY() + (b.getCenterY() - a.getCenterY()) * p);
        winStroke.setVisible(true);
    }

    // ---------- Một ô cờ ----------

    /** Một ô bàn cờ: nền tô màu (nước vừa đi / ô thắng), 2 nét chéo của X và vòng cung của O. */
    private static final class Cell extends Pane {
        private static final double S = C - 2 * PAD;                    // cỡ quân
        final Rectangle mark = new Rectangle(2, 2, C - 4, C - 4);       // nền ô: vàng = vừa đi, xanh = ô thắng
        private final Line x1 = new Line(), x2 = new Line();            // 2 nét chéo của X
        private final Arc o = new Arc(C / 2.0, C / 2.0, S / 2, S / 2, 90, 0);   // vòng tròn của O (tâm giữa ô)

        // Tạo sẵn các hình (lúc đầu ẩn), đặt màu, độ dày nét, đầu nét bo tròn
        Cell() {
            setPrefSize(C, C);                                          // đường kẻ ô nằm ở nền GridPane (caro.fxml)
            mark.setArcWidth(8);
            mark.setArcHeight(8);
            o.setType(ArcType.OPEN);
            o.setFill(null);
            for (Shape sh : new Shape[]{x1, x2, o}) {
                sh.setStrokeWidth(4);
                sh.setStrokeLineCap(StrokeLineCap.ROUND);
                sh.setStroke(sh == o ? O_COLOR : X_COLOR);
            }
            getChildren().addAll(mark, x1, x2, o);                      // thứ tự thêm = thứ tự vẽ: nền dưới, quân trên
        }

        // player 0 = ô trống; p từ 0 tới 1: X vẽ nét thứ nhất rồi nét thứ hai, O vẽ vòng tròn theo chiều kim đồng hồ
        void show(int player, double p, double opacity) {
            double p1 = Math.min(1, p * 2), p2 = Math.max(0, p * 2 - 1);
            x1.setVisible(player == 1 && p1 > 0);
            x2.setVisible(player == 1 && p2 > 0);
            o.setVisible(player == 2);
            if (player == 1) {
                x1.setStartX(PAD); x1.setStartY(PAD);
                x1.setEndX(PAD + S * p1); x1.setEndY(PAD + S * p1);
                x2.setStartX(C - PAD); x2.setStartY(PAD);
                x2.setEndX(C - PAD - S * p2); x2.setEndY(PAD + S * p2);
            } else if (player == 2) {
                o.setLength(-360 * p);
            }
            x1.setOpacity(opacity);
            x2.setOpacity(opacity);
            o.setOpacity(opacity);
        }
    }

    /** Làm hiệu ứng chạy nhanh lúc đầu, chậm dần về cuối; t từ 0 tới 1. */
    private static double ease(double t) {
        t = Math.max(0, Math.min(1, t));
        return 1 - Math.pow(1 - t, 3);
    }
}
