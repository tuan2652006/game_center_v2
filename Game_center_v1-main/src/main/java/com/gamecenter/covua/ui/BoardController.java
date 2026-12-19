//package com.example.demo1.ui;
package com.gamecenter.covua.ui;

import com.gamecenter.covua.Core.*;
import com.gamecenter.covua.quanco.Piece;
import com.gamecenter.covua.quanco.vua;
//import com.example.demo1.Core.*;
//import com.example.demo1.quanco.Piece;
//import com.example.demo1.quanco.vua;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
//import javafx.geometry.Pos;
import javafx.scene.Node;
import java.io.File;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import java.util.Optional;

public class BoardController {
    private static final String LIGHT = "#FFF1AB";
    private static final String DARK = "#795548";
    private static final String SELECTED = "#F4D03F";
    private static final String TARGET = "#8BC34A";
    private static final String CHECK = "#E57373";
    private static final int CELL = 58;

    @FXML private GridPane boardGrid;
    @FXML private Label lblTurn, lblDen, lblTrang, lblSide;
    @FXML private ComboBox<String> comboMode, comboSide;
    @FXML private Button btnNew, btnUndo, btnResign;

    private final StackPane[][] cells = new StackPane[8][8]; // theo toạ độ hiển thị
    private final Game game = new Game();
    private final choivoimay ai = new choivoimay();
    private final claudeplayer claude = new claudeplayer(); //claude
    private final geminiplayer gemini = new geminiplayer(); //gemini
    private final Map<String, Image> imageCache = new HashMap<>();

    private com.gamecenter.covua.Core.Pos selected = null;
    private List<com.gamecenter.covua.Core.Pos> targets = List.of();
    private boolean thinking = false;
    private boolean flipped = false;

    @FXML
    private void initialize() {
        comboMode.getItems().addAll("Chơi 2 người", "Chơi với máy","chơi vơ claude","chơi với gemini");
        comboMode.getSelectionModel().select(0);
        comboSide.getItems().addAll("Bên trắng", "Bên đen");
        comboSide.getSelectionModel().select(0);
        setSideChooserVisible(false);

        collectCells();

        /*comboMode.setOnAction(e -> {
            setSideChooserVisible(comboMode.getSelectionModel().getSelectedIndex() == 1);
            startNewGame();
        });*/
        comboMode.setOnAction(e -> {
            setSideChooserVisible(comboMode.getSelectionModel().getSelectedIndex() >= 1);
            startNewGame();
        });
        comboSide.setOnAction(e -> startNewGame());
        btnNew.setOnAction(e -> startNewGame());
        btnUndo.setOnAction(e -> onUndo());
        btnResign.setOnAction(e -> onResign());

        startNewGame();
    }

    private void setSideChooserVisible(boolean visible) {
        lblSide.setVisible(visible);
        comboSide.setVisible(visible);
    }

    /*private void buildBoard() {
        for (int dr = 0; dr < 8; dr++) {
            for (int dc = 0; dc < 8; dc++) {
                StackPane cell = new StackPane();
                cell.setPrefSize(CELL, CELL);
                cell.setAlignment(Pos.CENTER);
                final int r = dr, c = dc;
                cell.setOnMouseClicked(e -> onCellClicked(r, c));
                cells[dr][dc] = cell;
                boardGrid.add(cell, dc, dr);
            }
        }
    }*/
    /** Lấy 64 ô StackPane có sẵn trong banco.fxml, xoá quân tĩnh và gắn sự kiện click. */
    private void collectCells() {
        for (Node n : boardGrid.getChildren()) {
            if (n instanceof StackPane cell) {
                Integer r = GridPane.getRowIndex(cell);
                Integer c = GridPane.getColumnIndex(cell);
                final int row = (r == null) ? 0 : r;
                final int col = (c == null) ? 0 : c;
                cells[row][col] = cell;
                cell.getChildren().clear();
                cell.setOnMouseClicked(e -> onCellClicked(row, col));
            }
        }
    }

    // ---------- Điều khiển ----------

    private void startNewGame() {
        //boolean vsComputer = comboMode.getSelectionModel().getSelectedIndex() == 1;
        boolean vsComputer = comboMode.getSelectionModel().getSelectedIndex() >= 1;
        Side human = comboSide.getSelectionModel().getSelectedIndex() == 1 ? Side.BLACK : Side.WHITE;

        game.newGame(vsComputer ? Game.Mode.VS_COMPUTER : Game.Mode.TWO_PLAYERS, human);
        flipped = vsComputer && human == Side.BLACK; // người chơi đen: quân đen nằm dưới
        clearSelection();
        refresh();
        maybeAiMove();
    }

    private void onCellClicked(int dr, int dc) {
        if (thinking || game.isOver()) return;
        if (game.getMode() == Game.Mode.VS_COMPUTER && game.getTurn() != game.getHumanSide()) return;

        com.gamecenter.covua.Core.Pos pos = toLogical(dr, dc);

        /*if (selected != null && targets.contains(pos)) {
            game.move(selected, pos);
            clearSelection();
            refresh();
            maybeAiMove();
            return;
        }*/
        if (selected != null && targets.contains(pos)) {
            String promotion = "hau";
            Piece moving = game.getBoard().get(selected);
            if (moving != null && Promotion.isPromotion(moving, pos)) {
                promotion = askPromotion(moving.getSide());
            }
            game.move(selected, pos, promotion);
            clearSelection();
            refresh();
            maybeAiMove();
            return;
        }

        Piece p = game.getBoard().get(pos);
        if (p != null && p.getSide() == game.getTurn()) {
            selected = pos;
            targets = Rules.legalMoves(game.getBoard(), pos);
        } else {
            clearSelection();
        }
        refresh();
    }

    private void onUndo() {
        if (thinking) return;
        if (game.undo()) {
            clearSelection();
            refresh();
            maybeAiMove();
        }
    }

    private void onResign() {
        if (thinking || game.isOver()) return;
        gg.resign(game);
        clearSelection();
        refresh();
    }

    /*private void maybeAiMove() {
        if (game.isOver() || game.getMode() != Game.Mode.VS_COMPUTER
                || game.getTurn() == game.getHumanSide()) return;

        setThinking(true);
        Side aiSide = game.getTurn();
        Board snapshot = game.getBoard().copy();

        Task<Move> task = new Task<Move>() {
            @Override
            protected Move call() {
                return ai.chooseMove(snapshot, aiSide);
            }
        };
        task.setOnSucceeded(e -> {
            setThinking(false);
            Move m = task.getValue();
            if (m != null) game.move(m.from(), m.to());
            refresh();
        });
        task.setOnFailed(e -> {
            setThinking(false);
            refresh();
        });
        Thread t = new Thread(task);
        t.setDaemon(true);
        t.start();
    }*/
    /*private void maybeAiMove() {
        if (game.isOver() || game.getMode() != Game.Mode.VS_COMPUTER
                || game.getTurn() == game.getHumanSide()) return;

        setThinking(true);
        final boolean useClaude = comboMode.getSelectionModel().getSelectedIndex() == 2;
        Side aiSide = game.getTurn();
        Board snapshot = game.getBoard().copy();

        Task<Move> task = new Task<Move>() {
            @Override
            protected Move call() {
                if (useClaude) return claude.chooseMove(snapshot, aiSide, ai);
                return ai.chooseMove(snapshot, aiSide);
            }
        };
        task.setOnSucceeded(e -> {
            setThinking(false);
            Move m = task.getValue();
            if (m != null) game.move(m.from(), m.to());
            refresh();
            if (useClaude && claude.getLastNote() != null && !game.isOver()) {
                lblTurn.setText(lblTurn.getText() + "  [" + claude.getLastNote() + "]");
            }
        });
        task.setOnFailed(e -> {
            setThinking(false);
            refresh();
        });
        Thread t = new Thread(task);
        t.setDaemon(true);
        t.start();
    }*/
    private void maybeAiMove() {
        if (game.isOver() || game.getMode() != Game.Mode.VS_COMPUTER
                || game.getTurn() == game.getHumanSide()) return;

        setThinking(true);
        final int engine = comboMode.getSelectionModel().getSelectedIndex(); // 1 máy, 2 Claude, 3 Gemini
        Side aiSide = game.getTurn();
        Board snapshot = game.getBoard().copy();

        Task<Move> task = new Task<Move>() {
            @Override
            protected Move call() {
                if (engine == 2) return claude.chooseMove(snapshot, aiSide, ai);
                if (engine == 3) return gemini.chooseMove(snapshot, aiSide, ai);
                return ai.chooseMove(snapshot, aiSide);
            }
        };
        task.setOnSucceeded(e -> {
            setThinking(false);
            Move m = task.getValue();
            if (m != null) game.move(m.from(), m.to());
            refresh();
            String note = (engine == 2) ? claude.getLastNote()
                    : (engine == 3) ? gemini.getLastNote() : null;
            if (note != null && !game.isOver()) {
                lblTurn.setText(lblTurn.getText() + "  [" + note + "]");
            }
        });
        task.setOnFailed(e -> {
            setThinking(false);
            refresh();
        });
        Thread t = new Thread(task);
        t.setDaemon(true);
        t.start();
    }

    private void setThinking(boolean value) {
        thinking = value;
        refresh();
    }

    private void clearSelection() {
        selected = null;
        targets = List.of();
    }


    // ---------- Hiển thị ----------

    private com.gamecenter.covua.Core.Pos toLogical(int dr, int dc) {
        return flipped ? new com.gamecenter.covua.Core.Pos(7 - dr, 7 - dc)
                : new com.gamecenter.covua.Core.Pos(dr, dc);
    }

    private void refresh() {
        Board board = game.getBoard();
        Side turn = game.getTurn();

        for (int dr = 0; dr < 8; dr++) {
            for (int dc = 0; dc < 8; dc++) {
                com.gamecenter.covua.Core.Pos lp = toLogical(dr, dc);
                StackPane cell = cells[dr][dc];
                Piece p = board.get(lp);

                String color = ((dr + dc) % 2 == 0) ? LIGHT : DARK;
                if (lp.equals(selected)) color = SELECTED;
                else if (targets.contains(lp)) color = TARGET;
                else if (p instanceof vua && p.getSide() == turn && game.isCheck()) color = CHECK;
                cell.setStyle("-fx-background-color: " + color + ";");

                cell.getChildren().clear();
                if (p != null) cell.getChildren().add(createPieceNode(p));
            }
        }

        // Lượt hiện tại / kết quả (hiện ở trên)
        String text;
        if (game.isOver()) {
            text = game.getEndMessage();
        } else {
            text = "Lượt đi: " + turn.label();
            if (game.getMode() == Game.Mode.VS_COMPUTER) {
                text += (turn == game.getHumanSide()) ? " (bạn)" : " (máy đang nghĩ...)";
            }
            if (game.isCheck()) text += " - Chiếu!";
        }
        lblTurn.setText(text);

        // Số nước đã đi của mỗi bên
        lblDen.setText("Bên đen đã đi:\n" + game.getBlackMoves() + " nước");
        lblTrang.setText("Bên trắng đã đi:\n" + game.getWhiteMoves() + " nước");

        btnNew.setDisable(thinking);
        btnResign.setDisable(thinking || game.isOver());
        btnUndo.setDisable(thinking || !game.canUndo());
        comboMode.setDisable(thinking);
        comboSide.setDisable(thinking);
    }

    private javafx.scene.Node createPieceNode(Piece p) {
        Image img = loadImage(p.getImageName());
        if (img != null) {
            ImageView iv = new ImageView(img);
            iv.setFitWidth(50);
            iv.setFitHeight(50);
            iv.setPreserveRatio(true);
            iv.setMouseTransparent(true);
            return iv;
        }
        Label l = new Label(p.getSymbol());
        l.setFont(Font.font(38));
        l.setTextFill(Color.BLACK);
        l.setMouseTransparent(true);
        return l;
    }

    /*private Image loadImage(String name) {
        if (imageCache.containsKey(name)) return imageCache.get(name);
        Image img = null;
        var url = getClass().getResource("/images/" + name + ".png");
        if (url != null) img = new Image(url.toExternalForm());
        imageCache.put(name, img);
        return img;
    }*/
    private Image loadImage(String name) {
        if (imageCache.containsKey(name)) return imageCache.get(name);
        Image img = null;
        File f = new File("images/" + name + ".png");   // thư mục images ở gốc project
        if (f.exists()) {
            img = new Image(f.toURI().toString());
        } else {
            //var url = getClass().getResource("/images/" + name + ".png");
            var url = getClass().getResource("/com/gamecenter/covua/" + name + ".png");
            if (url != null) img = new Image(url.toExternalForm());
        }
        imageCache.put(name, img);
        return img;
    }
    /** Hộp thoại chọn quân phong; trả về "hau", "xe", "tuong" hoặc "ma". */
    private String askPromotion(Side side) {
        ButtonType btnHau = new ButtonType("Hậu");
        ButtonType btnXe = new ButtonType("Xe");
        ButtonType btnTuong = new ButtonType("Tượng");
        ButtonType btnMa = new ButtonType("Mã");

        Alert alert = new Alert(Alert.AlertType.CONFIRMATION, "", btnHau, btnXe, btnTuong, btnMa);
        alert.setTitle("Phong tốt");
        alert.setHeaderText(side.label() + " phong tốt thành quân nào?");
        alert.setContentText("Chọn một quân:");

        Optional<ButtonType> result = alert.showAndWait();
        if (result.isPresent()) {
            ButtonType r = result.get();
            if (r == btnXe) return "xe";
            if (r == btnTuong) return "tuong";
            if (r == btnMa) return "ma";
        }
        return "hau";
    }
}