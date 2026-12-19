package com.gamecenter.snake;

import com.gamecenter.snake.logic.AnTrung;
import com.gamecenter.snake.logic.ChamTuong;
import com.gamecenter.snake.logic.ChamVaoBanThan;
import com.gamecenter.snake.logic.DiChuyen;
import com.gamecenter.snake.logic.TocDoRan;
import com.gamecenter.snake.ui.BatDau;
import com.gamecenter.snake.ui.Bxh;
import com.gamecenter.snake.ui.Diem;
import com.gamecenter.snake.ui.DoKho;
import com.gamecenter.snake.ui.Name;
import javafx.animation.FadeTransition;
import javafx.animation.PauseTransition;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.image.PixelReader;
import javafx.scene.image.PixelWriter;
import javafx.scene.image.WritableImage;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Rectangle;
import javafx.util.Duration;

import java.io.InputStream;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

public class SnakeController {

    // ===== fx:id đặt trong snake.fxml =====
    @FXML private GridPane gameGrid;
    @FXML private ComboBox<String> dokhoBox;
    @FXML private Label diemLabel;
    @FXML private VBox bxhBox;
    @FXML private Button batdauButton;
    @FXML private Button dungButton;

    // ===== Ảnh nằm trong src/main/resources/com/gamecenter/snake/images/ =====
    private static final String IMG_HEAD = "/com/gamecenter/snake/images/snake_head.png";
    private static final String IMG_BODY = "/com/gamecenter/snake/images/snake_body.png";
    private static final String IMG_TAIL = "/com/gamecenter/snake/images/snake_tail.png";
    private static final String IMG_EGG  = "/com/gamecenter/snake/images/eggsnake.png";

    private static final double HEAD_OFFSET = 180;
    private static final double BODY_OFFSET = 180;
    private static final double TAIL_OFFSET = 180;

    private static final boolean FLIP_HEAD = false;
    private static final boolean FLIP_TAIL = false;

    private static final double SNAKE_THICKNESS = 0.35;
    private static final double EGGSNAKE_SCALE = 0.85;

    // ===== MÀU SẮC CARO =====
    private static final Color CELL_LIGHT = Color.web("#a7d948");
    private static final Color CELL_DARK  = Color.web("#8ecc39");
    private static final Color WALL       = Color.web("#5C4033");
    private static final Color EGG_COLOR  = Color.GOLD;

    private final Deque<int[]> snake = new ArrayDeque<>();
    private final DiChuyen move = new DiChuyen();
    private final AnTrung egg = new AnTrung();
    private final Name player = new Name();

    private Diem score;
    private Bxh board;
    private DoKho level;
    private BatDau starter;

    private Rectangle[][] bg;
    private ImageView[][] sprite;
    private boolean[][] walls;
    private Image headImg, bodyImg, tailImg, eggImg;
    private Image cornerImg;
    private double cell;
    private int diemCaoNhat = 0;
    private boolean tamDung = false;

    // Thành phần thông báo trên bàn cờ
    private StackPane overlayLayer;
    private Label bannerVaoGame;

    @FXML
    private void initialize() {
        headImg = load(IMG_HEAD);
        bodyImg = load(IMG_BODY);
        tailImg = load(IMG_TAIL);
        eggImg = load(IMG_EGG);

        score = new Diem(diemLabel);
        board = new Bxh(bxhBox);
        level = new DoKho(dokhoBox);
        starter = new BatDau(batdauButton, this::startGame);

        buildGrid();
        taoThanhDieuKhienDuoi();
        taoLopThongBao();

        if (bodyImg != null) {
            cornerImg = makeCorner(orient(bodyImg, BODY_OFFSET), cell);
        }

        dokhoBox.getParent().setStyle("-fx-background-color: #9999ff;");

        gameGrid.sceneProperty().addListener((obs, old, scene) -> {
            if (scene != null) move.attach(scene, starter::isRunning);
        });

        level.onChange(() -> {
            if (!starter.isRunning() && !tamDung) {
                prepare();
                draw(false);
            }
        });

        prepare();
        draw(false);
        hienThongBaoMoDau();
    }

    // ================== THANH ĐIỀU KHIỂN PHÍA DƯỚI ==================
    private void taoThanhDieuKhienDuoi() {
        if (batdauButton != null) {
            batdauButton.setFocusTraversable(false);
        }
        if (dungButton != null) {
            dungButton.setFocusTraversable(false);
            capNhatStyleNutDung(false);
            dungButton.setOnAction(e -> toggleDungTroChoi());
        }
    }

    private void capNhatStyleNutDung(boolean dangTamDung) {
        if (dungButton == null) return;
        String mauNen = dangTamDung ? "#0284c7" : "#ea580c";
        dungButton.setStyle(
                "-fx-background-color: " + mauNen + ";" +
                        "-fx-text-fill: #ffffff;" +
                        "-fx-background-radius: 6;" +
                        "-fx-cursor: hand;"
        );
    }

    private void toggleDungTroChoi() {
        if (!tamDung && starter.isRunning()) {
            tamDung = true;
            starter.dung();
            bannerVaoGame.setVisible(false);
            dungButton.setText("Tiếp tục");
            capNhatStyleNutDung(true);
            hienThongBaoTamDung();
        } else if (tamDung) {
            tamDung = false;
            overlayLayer.setVisible(false);
            dungButton.setText("Dừng trò chơi");
            capNhatStyleNutDung(false);
            starter.chay(TocDoRan.ms(level.selected()), this::step);
        }
    }

    // ================== THÔNG BÁO MỞ ĐẦU / TẠM DỪNG / GAME OVER ==================
    private void taoLopThongBao() {
        overlayLayer = new StackPane();
        overlayLayer.setPickOnBounds(true);
        overlayLayer.setStyle("-fx-background-color: rgba(15, 23, 42, 0.32);");

        bannerVaoGame = new Label();
        bannerVaoGame.setVisible(false);
        bannerVaoGame.setMouseTransparent(true);
        bannerVaoGame.setStyle(
                "-fx-background-color: rgba(15, 23, 42, 0.82);" +
                        "-fx-text-fill: #ffffff;" +
                        "-fx-font-size: 13px;" +
                        "-fx-font-weight: bold;" +
                        "-fx-padding: 7 18;" +
                        "-fx-background-radius: 20;"
        );
        StackPane.setAlignment(bannerVaoGame, Pos.TOP_CENTER);
        StackPane.setMargin(bannerVaoGame, new Insets(14, 0, 0, 0));

        if (gameGrid.getParent() instanceof BorderPane borderPane) {
            StackPane wrapper = new StackPane(gameGrid, overlayLayer, bannerVaoGame);
            wrapper.setMaxSize(DoKho.COLS * cell, DoKho.ROWS * cell);
            borderPane.setCenter(wrapper);
        }
    }

    private void hienThongBaoMoDau() {
        VBox card = taoKhungThe();

        Label title = new Label("SNAKE GAME");
        title.setStyle("-fx-text-fill: #4d8b14; -fx-font-size: 24px; -fx-font-weight: bold;");

        Label startHint = new Label("↓  Nhấn nút \"Bắt đầu\" ở dưới để chơi");
        startHint.setStyle(
                "-fx-background-color: #ecfccb;" +
                        "-fx-text-fill: #3f6212;" +
                        "-fx-font-size: 13.5px;" +
                        "-fx-font-weight: bold;" +
                        "-fx-padding: 9 18;" +
                        "-fx-background-radius: 12;"
        );

        card.getChildren().addAll(title, startHint);
        overlayLayer.getChildren().setAll(card);
        overlayLayer.setVisible(true);
    }

    private void hienThongBaoTamDung() {
        VBox card = taoKhungThe();

        Label title = new Label("TẠM DỪNG");
        title.setStyle("-fx-text-fill: #ea580c; -fx-font-size: 23px; -fx-font-weight: bold;");

        Label resumeHint = new Label("↓  Nhấn \"Tiếp tục\" ở dưới để chơi tiếp");
        resumeHint.setStyle(
                "-fx-background-color: #e0f2fe;" +
                        "-fx-text-fill: #0369a1;" +
                        "-fx-font-size: 13px;" +
                        "-fx-font-weight: bold;" +
                        "-fx-padding: 8 16;" +
                        "-fx-background-radius: 12;"
        );

        card.getChildren().addAll(title, resumeHint);
        overlayLayer.getChildren().setAll(card);
        overlayLayer.setVisible(true);
    }

    private void hienThongBaoVaoGame(String tenNguoiChoi) {
        bannerVaoGame.setText("Lượt của " + tenNguoiChoi);
        bannerVaoGame.setOpacity(1.0);
        bannerVaoGame.setVisible(true);

        PauseTransition cho = new PauseTransition(Duration.seconds(0.9));
        cho.setOnFinished(e -> {
            FadeTransition moDan = new FadeTransition(Duration.millis(300), bannerVaoGame);
            moDan.setFromValue(1.0);
            moDan.setToValue(0.0);
            moDan.setOnFinished(ev -> bannerVaoGame.setVisible(false));
            moDan.play();
        });
        cho.play();
    }

    private void hienThongBaoGameOver(String tenNguoiChoi, int diemDatDuoc) {
        if (diemDatDuoc > diemCaoNhat) {
            diemCaoNhat = diemDatDuoc;
        }

        VBox card = taoKhungThe();

        Label title = new Label("GAME OVER");
        title.setStyle("-fx-text-fill: #dc2626; -fx-font-size: 24px; -fx-font-weight: bold;");

        Label scoreBadge = new Label(tenNguoiChoi + "  •  " + diemDatDuoc + " điểm");
        scoreBadge.setStyle(
                "-fx-background-color: #f1f5f9;" +
                        "-fx-text-fill: #1e293b;" +
                        "-fx-font-size: 16px;" +
                        "-fx-font-weight: bold;" +
                        "-fx-padding: 8 18;" +
                        "-fx-background-radius: 12;"
        );

        Label bestLbl = new Label("Kỷ lục: " + diemCaoNhat + " điểm");
        bestLbl.setStyle("-fx-text-fill: #64748b; -fx-font-size: 12.5px;");

        Label replayHint = new Label("↓  Nhấn nút \"Bắt đầu\" ở dưới để chơi lại");
        replayHint.setStyle("-fx-text-fill: #4d8b14; -fx-font-size: 13px; -fx-font-weight: bold;");

        card.getChildren().addAll(title, scoreBadge, bestLbl, replayHint);
        overlayLayer.getChildren().setAll(card);
        overlayLayer.setVisible(true);
    }

    private VBox taoKhungThe() {
        VBox card = new VBox(12);
        card.setAlignment(Pos.CENTER);
        card.setMaxSize(340, 205);
        card.setPadding(new Insets(22, 26, 22, 26));
        card.setStyle(
                "-fx-background-color: #ffffff;" +
                        "-fx-background-radius: 18;" +
                        "-fx-effect: dropshadow(gaussian, rgba(0, 0, 0, 0.22), 20, 0, 0, 6);"
        );
        return card;
    }

    // ================== XỬ LÝ ẢNH ==================
    private Image load(String path) {
        try (InputStream in = SnakeController.class.getResourceAsStream(path)) {
            return in == null ? null : trim(new Image(in));
        } catch (Exception e) {
            return null;
        }
    }

    private Image trim(Image img) {
        PixelReader pr = img.getPixelReader();
        if (pr == null) return img;

        int w = (int) img.getWidth();
        int h = (int) img.getHeight();
        int minX = w, minY = h, maxX = -1, maxY = -1;

        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                if (pr.getColor(x, y).getOpacity() > 0.05) {
                    if (x < minX) minX = x;
                    if (x > maxX) maxX = x;
                    if (y < minY) minY = y;
                    if (y > maxY) maxY = y;
                }
            }
        }

        if (maxX < minX || maxY < minY) return img;
        return new WritableImage(pr, minX, minY, maxX - minX + 1, maxY - minY + 1);
    }

    private Image orient(Image src, double deg) {
        int d = (((int) Math.round(deg / 90.0)) % 4 + 4) % 4;
        if (d == 0) return src;

        PixelReader pr = src.getPixelReader();
        if (pr == null) return src;

        int w = (int) src.getWidth();
        int h = (int) src.getHeight();
        int nw = (d == 2) ? w : h;
        int nh = (d == 2) ? h : w;

        WritableImage out = new WritableImage(nw, nh);
        PixelWriter pw = out.getPixelWriter();
        for (int y = 0; y < nh; y++) {
            for (int x = 0; x < nw; x++) {
                int sx, sy;
                if (d == 1)      { sx = y;         sy = h - 1 - x; }
                else if (d == 2) { sx = w - 1 - x; sy = h - 1 - y; }
                else             { sx = w - 1 - y; sy = x; }
                pw.setArgb(x, y, pr.getArgb(sx, sy));
            }
        }
        return out;
    }

    private Image makeCorner(Image body, double cellPx) {
        PixelReader pr = body.getPixelReader();
        if (pr == null) return null;

        int sw = (int) body.getWidth();
        int sh = (int) body.getHeight();

        int n = (int) Math.round(cellPx * 4);
        double thick = n * SNAKE_THICKNESS;
        double radius = n / 2.0;
        double rIn = radius - thick / 2;
        double rOut = radius + thick / 2;

        WritableImage out = new WritableImage(n, n);
        PixelWriter pw = out.getPixelWriter();

        for (int y = 0; y < n; y++) {
            for (int x = 0; x < n; x++) {
                double dx = x + 0.5;
                double dy = n - (y + 0.5);
                double r = Math.hypot(dx, dy);
                if (r < rIn || r > rOut) continue;

                double phi = Math.atan2(dy, dx);
                double u = 1.0 - phi / (Math.PI / 2);
                double v = (rOut - r) / thick;

                int sx = (int) Math.min(sw - 1, Math.max(0, u * (sw - 1)));
                int sy = (int) Math.min(sh - 1, Math.max(0, v * (sh - 1)));
                pw.setArgb(x, y, pr.getArgb(sx, sy));
            }
        }
        return out;
    }

    // ================== BẮT ĐẦU / KẾT THÚC ==================
    private void startGame() {
        tamDung = false;
        String p = player.next();
        prepare();
        score.setPlayer(p);
        level.setEnabled(false);

        if (dungButton != null) {
            dungButton.setDisable(false);
            dungButton.setText("Dừng trò chơi");
            capNhatStyleNutDung(false);
        }

        overlayLayer.setVisible(false);
        draw(false);
        hienThongBaoVaoGame(p);

        starter.chay(TocDoRan.ms(level.selected()), this::step);
    }

    private void gameOver() {
        tamDung = false;
        starter.dung();
        bannerVaoGame.setVisible(false);
        level.setEnabled(true);

        if (dungButton != null) {
            dungButton.setDisable(true);
            dungButton.setText("Dừng trò chơi");
            capNhatStyleNutDung(false);
        }

        board.them(player.current(), score.get());
        draw(true);
        hienThongBaoGameOver(player.current(), score.get());
    }

    private void prepare() {
        walls = level.buildMap();

        snake.clear();
        int cx = DoKho.COLS / 2, cy = DoKho.ROWS / 2;
        snake.addLast(new int[]{cx, cy});
        snake.addLast(new int[]{cx - 1, cy});
        snake.addLast(new int[]{cx - 2, cy});

        move.reset();
        score.reset();
        egg.place(snake, walls);
    }

    // ================== MỖI BƯỚC CỦA GAME ==================
    private void step() {
        int[] dir = move.advance();
        int[] head = snake.peekFirst();

        // Đi xuyên qua cả 4 cạnh tường
        int[] nextPos = ChamTuong.xuyenTuong(head[0] + dir[0], head[1] + dir[1], DoKho.COLS, DoKho.ROWS);
        int nx = nextPos[0];
        int ny = nextPos[1];

        boolean willEat = egg.isAt(nx, ny);

        // Chỉ Game Over khi rắn tự cắn vào thân
        if (ChamVaoBanThan.check(snake, nx, ny, willEat)) {
            gameOver();
            return;
        }

        snake.addFirst(new int[]{nx, ny});

        if (willEat) {
            score.anTrung();
            if (!egg.place(snake, walls)) {
                gameOver();
                return;
            }
        } else {
            snake.removeLast();
        }

        draw(false);
    }

    // ================== VẼ ==================
    private void buildGrid() {
        double size = 24.0;
        cell = size;

        gameGrid.setMinSize(DoKho.COLS * size, DoKho.ROWS * size);
        gameGrid.setPrefSize(DoKho.COLS * size, DoKho.ROWS * size);
        gameGrid.setMaxSize(DoKho.COLS * size, DoKho.ROWS * size);

        gameGrid.setGridLinesVisible(false);
        gameGrid.getChildren().clear();
        gameGrid.getColumnConstraints().clear();
        gameGrid.getRowConstraints().clear();

        bg = new Rectangle[DoKho.ROWS][DoKho.COLS];
        sprite = new ImageView[DoKho.ROWS][DoKho.COLS];

        for (int r = 0; r < DoKho.ROWS; r++) {
            for (int c = 0; c < DoKho.COLS; c++) {
                Color bgColor = (r + c) % 2 == 0 ? CELL_LIGHT : CELL_DARK;
                Rectangle rect = new Rectangle(size, size, bgColor);

                ImageView iv = new ImageView();
                iv.setFitWidth(size);
                iv.setFitHeight(size * SNAKE_THICKNESS);
                iv.setPreserveRatio(false);
                iv.setMouseTransparent(true);

                bg[r][c] = rect;
                sprite[r][c] = iv;
                gameGrid.add(new StackPane(rect, iv), c, r);
            }
        }
    }

    private void draw(boolean dead) {
        for (int r = 0; r < DoKho.ROWS; r++) {
            for (int c = 0; c < DoKho.COLS; c++) {
                Color bgColor = (r + c) % 2 == 0 ? CELL_LIGHT : CELL_DARK;
                bg[r][c].setFill(walls[r][c] ? WALL : bgColor);
                sprite[r][c].setImage(null);
                sprite[r][c].setRotate(0);
                sprite[r][c].setScaleX(1);
                sprite[r][c].setOpacity(1);
                sprite[r][c].setPreserveRatio(false);
                sprite[r][c].setFitWidth(cell);
                sprite[r][c].setFitHeight(cell * SNAKE_THICKNESS);
            }
        }

        if (egg.exists()) {
            int ex = egg.getX(), ey = egg.getY();
            if (eggImg != null) {
                ImageView eggIv = sprite[ey][ex];
                eggIv.setImage(eggImg);
                eggIv.setPreserveRatio(true);
                eggIv.setFitWidth(cell * EGGSNAKE_SCALE);
                eggIv.setFitHeight(cell * EGGSNAKE_SCALE);
            } else {
                bg[ey][ex].setFill(EGG_COLOR);
            }
        }

        List<int[]> parts = new ArrayList<>(snake);
        int n = parts.size();
        for (int i = 0; i < n; i++) {
            int[] p = parts.get(i);
            int x = p[0], y = p[1];
            ImageView iv = sprite[y][x];
            Rectangle rect = bg[y][x];

            if (i == 0) {
                int[] next = parts.get(1);
                if (headImg != null) {
                    int dx = wrapDelta(next[0], x);
                    int dy = wrapDelta(next[1], y);
                    iv.setImage(headImg);
                    iv.setScaleX(FLIP_HEAD ? -1 : 1);
                    iv.setRotate(angle(dx, dy) + HEAD_OFFSET);
                } else {
                    rect.setFill(dead ? Color.RED : Color.DARKRED);
                }
            } else if (i == n - 1) {
                int[] prev = parts.get(n - 2);
                if (tailImg != null) {
                    int dx = wrapDelta(x, prev[0]);
                    int dy = wrapDelta(y, prev[1]);
                    iv.setImage(tailImg);
                    iv.setScaleX(FLIP_TAIL ? -1 : 1);
                    iv.setRotate(angle(dx, dy) + TAIL_OFFSET);
                } else {
                    rect.setFill(Color.DARKOLIVEGREEN);
                }
            } else {
                int[] prev = parts.get(i - 1);
                int[] next = parts.get(i + 1);
                boolean vertical = prev[0] == next[0];
                boolean horizontal = prev[1] == next[1];

                if (bodyImg != null && (vertical || horizontal)) {
                    iv.setImage(bodyImg);
                    iv.setRotate((vertical ? 90 : 0) + BODY_OFFSET);
                } else if (cornerImg != null) {
                    iv.setImage(cornerImg);
                    iv.setFitWidth(cell);
                    iv.setFitHeight(cell);
                    iv.setRotate(cornerRotation(x, y, prev, next));
                } else {
                    rect.setFill(dead ? Color.GRAY : Color.DARKGREEN);
                }
            }

            if (dead) iv.setOpacity(0.5);
        }
    }

    // Tính hướng bước đi chuẩn kể cả khi rắn vừa chui xuyên qua mép bàn cờ
    private static int wrapDelta(int from, int to) {
        int d = to - from;
        if (d > 1) return -1;
        if (d < -1) return 1;
        return d;
    }

    private static int sideFlag(int x, int y, int[] o) {
        int dx = wrapDelta(x, o[0]);
        int dy = wrapDelta(y, o[1]);
        if (dx == -1) return 1;
        if (dx == 1) return 2;
        if (dy == -1) return 4;
        return 8;
    }

    private static double cornerRotation(int x, int y, int[] a, int[] b) {
        int sides = sideFlag(x, y, a) | sideFlag(x, y, b);
        if (sides == 9) return 0;
        if (sides == 5) return 90;
        if (sides == 6) return 180;
        return 270;
    }

    private static double angle(int dx, int dy) {
        if (dx == 1) return 0;
        if (dy == 1) return 90;
        if (dx == -1) return 180;
        return 270;
    }
}