package com.gamecenter.cotuong;

import com.gamecenter.cotuong.ai.CoTuongAI;
import com.gamecenter.cotuong.model.Board;
import com.gamecenter.cotuong.model.Game;
import com.gamecenter.cotuong.model.Move;
import com.gamecenter.cotuong.model.Piece;
import com.gamecenter.cotuong.model.Side;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.Cursor;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ChoiceBox;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyCodeCombination;
import javafx.scene.input.KeyCombination;
import javafx.scene.effect.DropShadow;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.RadialGradient;
import javafx.scene.paint.Stop;
import javafx.scene.shape.Circle;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.Text;
import javafx.stage.WindowEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Controller của màn hình cờ tướng (gắn với cotuong.fxml qua fx:controller).
 * - Giao diện: bàn cờ (đường kẻ, sông, cung) vẽ sẵn trong cotuong.fxml; GridPane "grid" 10x9 nằm đè lên,
 *   mỗi ô là một StackPane đặt đúng giao điểm, chứa quân cờ (Circle mặt gỗ + Text chữ Hán) và các dấu gợi ý.
 * - Dữ liệu: Game (lượt, lịch sử, thắng thua) và Board (luật đi quân) trong package model; máy chơi là CoTuongAI.
 * - Cách chơi: bấm quân của mình để chọn (hiện các chấm gợi ý nước đi), bấm chấm để đi.
 */
public class CoTuongController {
    // ---------- Hằng số: chữ hiển thị, màu ----------

    private static final String VS_AI = "Chơi với máy", TWO_PLAYERS = "2 người";
    private static final String PLAY_RED = "Bạn cầm Đỏ (đi trước)", PLAY_BLACK = "Bạn cầm Đen";
    private static final long MIN_THINK_MS = 400;                       // máy đi quá nhanh thì người chơi không kịp thấy nước của mình

    // Quân cờ giống quân gỗ thật: mặt gỗ sáng ở giữa, tối dần ra mép; chữ Hán khắc màu đỏ (bên Đỏ) hoặc đen (bên Đen)
    private static final Color RED_INK = Color.web("#b3261e"), BLACK_INK = Color.web("#1a1a1a");
    private static final RadialGradient WOOD_FACE = new RadialGradient(0, 0, 0.38, 0.32, 0.85, true, CycleMethod.NO_CYCLE,
            new Stop(0, Color.web("#fdf0d2")), new Stop(0.7, Color.web("#ecc992")), new Stop(1, Color.web("#c9965a")));
    private static final Color WOOD_EDGE = Color.web("#7a5126");
    private static final String CHAR_FONT = "Microsoft JhengHei";        // font chữ Hán phồn thể có sẵn trên Windows
    private static final double PIECE_R = 20, MINI_R = 11;               // bán kính quân trên bàn / quân nhỏ ở cột "bị ăn"
    private static final Color SELECTED = Color.web("#f1c40f"), CHECKED = Color.web("#e63946");      // quân đang chọn / tướng bị chiếu
    private static final Color HINT = Color.web("#2e7d32", 0.8), LAST_MOVE = Color.web("#ffb703", 0.5);

    // ---------- Các control lấy từ cotuong.fxml (trùng tên với fx:id) ----------

    @FXML private GridPane grid;                                        // lưới 10 hàng x 9 cột, mỗi ô là một giao điểm
    @FXML private ChoiceBox<String> mode, side;                         // chế độ chơi, bạn cầm quân nào
    @FXML private ChoiceBox<CoTuongAI.Level> level;                     // độ khó của máy
    @FXML private Label status;                                         // dòng trạng thái
    @FXML private FlowPane redLost, blackLost;                          // quân Đỏ / quân Đen đã bị ăn
    @FXML private Button undoButton;                                    // nút "Đi lại"
    @FXML private ProgressIndicator thinkingIndicator;                  // vòng xoay khi máy đang nghĩ

    // ---------- Trạng thái ----------

    private final Random rng = new Random();
    private final Game game = new Game();
    private final StackPane[][] cells = new StackPane[Board.ROWS][Board.COLS];   // các ô giao diện, cells[hàng][cột]
    private Side human = Side.RED;                                      // bên người chơi cầm khi chơi với máy
    private int[] selected;                                             // ô {hàng, cột} của quân đang chọn, null nếu chưa chọn
    private List<Move> hints = List.of();                               // các nước đi được của quân đang chọn
    private CoTuongAI thinking;                                         // máy đang tính, null nếu không

    // ---------- Khởi tạo: JavaFX tự gọi sau khi nạp cotuong.fxml ----------

    @FXML
    private void initialize() {
        // Đổ dữ liệu cho các ChoiceBox và giá trị mặc định
        mode.getItems().addAll(VS_AI, TWO_PLAYERS);
        mode.setValue(VS_AI);
        side.getItems().addAll(PLAY_RED, PLAY_BLACK);
        side.setValue(PLAY_RED);
        level.getItems().addAll(CoTuongAI.Level.values());
        level.setValue(CoTuongAI.Level.MEDIUM);
        // Ẩn vòng xoay thì không chiếm chỗ; chơi 2 người thì khóa lựa chọn "cầm quân nào"
        thinkingIndicator.managedProperty().bind(thinkingIndicator.visibleProperty());
        side.disableProperty().bind(mode.valueProperty().isEqualTo(TWO_PLAYERS));
        mode.valueProperty().addListener((o, was, now) -> onNewGame());
        side.valueProperty().addListener((o, was, now) -> onNewGame());

        // Tạo 90 ô và đặt vào GridPane: grid.add(node, cột, hàng). Mỗi ô tự nhớ hàng/cột nên bấm vào là biết ô nào.
        for (int r = 0; r < Board.ROWS; r++)
            for (int c = 0; c < Board.COLS; c++) {
                int row = r, col = c;
                StackPane cell = new StackPane();
                cell.setCursor(Cursor.HAND);
                cell.setOnMouseClicked(e -> onCellClicked(row, col));
                cells[r][c] = cell;
                grid.add(cell, c, r);
            }

        // Khi màn hình đã gắn vào cửa sổ: phím tắt Ctrl+Z (đi lại), F2 (ván mới); đóng cửa sổ thì dừng máy nghĩ
        grid.sceneProperty().addListener((o, was, scene) -> {
            if (scene == null) return;
            scene.getAccelerators().put(new KeyCodeCombination(KeyCode.Z, KeyCombination.SHORTCUT_DOWN), this::onUndo);
            scene.getAccelerators().put(new KeyCodeCombination(KeyCode.F2), this::onNewGame);
            scene.windowProperty().addListener((o2, w, win) -> {
                if (win != null) win.addEventHandler(WindowEvent.WINDOW_HIDDEN, e -> cancelThinking());
            });
        });
        onNewGame();
    }

    // ---------- Xử lý nút bấm và nước đi ----------

    /** Nút "Ván mới" (và F2): bày lại quân; nếu máy cầm Đỏ thì máy đi trước. */
    @FXML
    private void onNewGame() {
        cancelThinking();
        game.newGame();
        human = PLAY_BLACK.equals(side.getValue()) ? Side.BLACK : Side.RED;
        clearSelection();
        refresh();
        if (computerTurn()) startComputerMove();
    }

    // Nút "Đi lại" (và Ctrl+Z). Chơi với máy: lùi tới lượt của người (thường là 2 nước); 2 người: lùi 1 nước
    @FXML
    private void onUndo() {
        cancelThinking();
        if (!game.undo()) return;
        while (vsAI() && game.turn() != human && game.undo()) { }
        clearSelection();
        refresh();
        if (computerTurn()) startComputerMove();
    }

    /** Bấm vào một giao điểm: đi quân nếu đó là chấm gợi ý, chọn quân nếu đó là quân của bên đang tới lượt. */
    private void onCellClicked(int r, int c) {
        if (!humanCanMove()) return;
        for (Move m : hints)
            if (m.toRow() == r && m.toCol() == c) {
                play(m);
                return;
            }
        Piece p = game.board().get(r, c);
        if (p != null && p.side() == game.turn()) {
            selected = new int[]{r, c};
            hints = game.board().legalMoves(r, c);
        } else {
            clearSelection();
        }
        refresh();
    }

    /** Đi một nước (người hoặc máy), rồi đến lượt máy thì cho máy nghĩ. */
    private void play(Move m) {
        game.play(m);
        clearSelection();
        refresh();
        if (computerTurn()) startComputerMove();
    }

    // Máy nghĩ trên luồng riêng để giao diện không bị treo; xong thì quay lại luồng JavaFX để đi quân
    private void startComputerMove() {
        CoTuongAI ai = new CoTuongAI(rng);
        Board snapshot = game.board().copy();
        Side aiSide = game.turn();
        CoTuongAI.Level lvl = level.getValue();
        thinking = ai;
        refresh();
        Thread t = new Thread(() -> {
            long start = System.currentTimeMillis();
            Move m = ai.chooseMove(snapshot, aiSide, lvl);
            long wait = MIN_THINK_MS - (System.currentTimeMillis() - start);
            if (wait > 0) try { Thread.sleep(wait); } catch (InterruptedException ignored) { }
            Platform.runLater(() -> {
                if (thinking != ai) return;                             // đã hủy: ván mới / đi lại / đổi chế độ
                thinking = null;
                if (m != null) play(m);
                else refresh();
            });
        }, "cotuong-ai");
        t.setDaemon(true);
        t.start();
    }

    /** Hủy lượt máy đang nghĩ. */
    private void cancelThinking() {
        if (thinking != null) thinking.cancel();
        thinking = null;
    }

    private void clearSelection() {
        selected = null;
        hints = List.of();
    }

    // Các câu hỏi nhanh về trạng thái: đang chơi với máy? tới lượt máy? người được đi không?
    private boolean vsAI() { return VS_AI.equals(mode.getValue()); }

    private boolean computerTurn() { return vsAI() && !game.isOver() && game.turn() != human; }

    private boolean humanCanMove() { return !game.isOver() && thinking == null && !computerTurn(); }

    // ---------- Hiển thị ----------

    /** Cập nhật chữ trạng thái, nút đi lại, cột quân bị ăn, rồi vẽ lại 90 ô. */
    private void refresh() {
        Side turn = game.turn();
        thinkingIndicator.setVisible(thinking != null);
        if (game.isOver()) status.setText(game.winner().label() + " thắng! (" + turn.label() + " hết nước đi)");
        else if (thinking != null) status.setText("Máy đang nghĩ...");
        else status.setText("Lượt: " + turn.label() + (vsAI() ? " (bạn)" : "") + (game.inCheck() ? "  ·  Chiếu tướng!" : "") + selectedInfo());
        undoButton.setDisable(game.moveCount() == 0);
        showLost(redLost, game.lostPieces(Side.RED));
        showLost(blackLost, game.lostPieces(Side.BLACK));
        renderBoard();
    }

    // Tên tiếng Việt của quân đang chọn, cho người chưa quen đọc chữ Hán
    private String selectedInfo() {
        if (selected == null) return "";
        Piece p = game.board().get(selected[0], selected[1]);
        return "  ·  Đã chọn: " + p.type().label() + " (" + hints.size() + " nước đi được)";
    }

    /** Cột bên phải: mỗi quân bị ăn là một quân nhỏ. */
    private static void showLost(FlowPane pane, List<Piece> lost) {
        List<Node> minis = new ArrayList<>();
        for (Piece p : lost) minis.add(pieceNode(p, MINI_R, null));
        pane.getChildren().setAll(minis);
    }

    /** Mỗi ô: dấu nước vừa đi (dưới), quân cờ, chấm gợi ý (trên). */
    private void renderBoard() {
        Board board = game.board();
        Move last = game.lastMove();
        int[] checkedGeneral = game.inCheck() ? board.findGeneral(game.turn()) : null;
        for (int r = 0; r < Board.ROWS; r++)
            for (int c = 0; c < Board.COLS; c++) {
                List<Node> layers = new ArrayList<>();
                // Nước vừa đi: quầng vàng sau quân vừa tới, chấm vàng nhỏ ở chỗ vừa rời đi
                if (last != null && last.toRow() == r && last.toCol() == c) layers.add(new Circle(PIECE_R + 3, LAST_MOVE));
                if (last != null && last.fromRow() == r && last.fromCol() == c) layers.add(new Circle(7, LAST_MOVE));
                Piece p = board.get(r, c);
                if (p != null) {
                    Color ring = isAt(selected, r, c) ? SELECTED : isAt(checkedGeneral, r, c) ? CHECKED : null;
                    layers.add(pieceNode(p, PIECE_R, ring));
                }
                if (isHint(r, c)) layers.add(hintNode(p != null));
                cells[r][c].getChildren().setAll(layers);
            }
    }

    /**
     * Một quân cờ bán kính radius: đĩa gỗ có bóng đổ, vòng khắc bên trong và chữ Hán theo màu của bên.
     * ring != null thì viền ngoài đổi màu và phát sáng (quân đang chọn / tướng bị chiếu).
     */
    private static Node pieceNode(Piece p, double radius, Color ring) {
        Color ink = p.side() == Side.RED ? RED_INK : BLACK_INK;
        Circle face = new Circle(radius, WOOD_FACE);
        face.setStroke(ring != null ? ring : WOOD_EDGE);
        face.setStrokeWidth(ring != null ? 3 : 1.5);
        face.setEffect(ring != null ? new DropShadow(10, ring) : new DropShadow(radius / 5, 1, 2, Color.web("#000000", 0.45)));
        Circle carved = new Circle(radius * 0.82, Color.TRANSPARENT);   // vòng khắc bên trong
        carved.setStroke(ink);
        carved.setStrokeWidth(radius > 15 ? 1.2 : 0.8);
        // Dùng Text chứ không dùng Label: Label bị giao diện tối (-fx-base) đổi màu chữ thành trắng
        Text symbol = new Text(p.type().symbol(p.side()));
        symbol.setFont(Font.font(CHAR_FONT, FontWeight.BOLD, radius * 1.1));
        symbol.setFill(ink);
        StackPane piece = new StackPane(face, carved, symbol);
        piece.setMouseTransparent(true);                                // click đi xuyên xuống ô
        return piece;
    }

    /** Dấu gợi ý: chấm nhỏ ở ô trống, vòng tròn bao quanh quân có thể ăn. */
    private static Node hintNode(boolean capture) {
        Circle hint = capture ? new Circle(PIECE_R + 2, Color.TRANSPARENT) : new Circle(6, HINT);
        if (capture) {
            hint.setStroke(HINT);
            hint.setStrokeWidth(3.5);
        }
        hint.setMouseTransparent(true);
        return hint;
    }

    private boolean isHint(int r, int c) {
        for (Move m : hints) if (m.toRow() == r && m.toCol() == c) return true;
        return false;
    }

    private static boolean isAt(int[] pos, int r, int c) { return pos != null && pos[0] == r && pos[1] == c; }
}
