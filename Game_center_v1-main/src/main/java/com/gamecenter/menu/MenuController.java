package com.gamecenter.menu;

import javafx.animation.ParallelTransition;
import javafx.animation.ScaleTransition;
import javafx.animation.TranslateTransition;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Cursor;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Label;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.stage.Stage;
import javafx.util.Duration;

/** */

/**
 * Màn hình chọn game: băng chuyền 5 thẻ, ← → để chọn, Enter / click thẻ giữa để
 * chơi.
 */
public class MenuController {
    private static final int CARO = 0, FLAPPY = 1, CHESS = 2, SNAKE = 3, CO_TUONG = 4;

    @FXML
    private StackPane card0, card1, card2, card3, card4;
    @FXML
    private Circle dot0, dot1, dot2, dot3, dot4;
    @FXML
    private Label gameName;

    // Thứ tự phải khớp với card0 -> card4 trong menu.fxml
    private final String[] names = { "CỜ CARO", "FLAPPY BIRD", "CỜ VUA", "RẮN SĂN MỒI", "CỜ TƯỚNG" };

    // 5 vị trí trên màn hình, từ trái sang phải
    private final double[] slotX = { -266, -144, 0, 144, 267 };
    private final double[] slotScale = { 0.75, 0.85, 1.0, 0.85, 0.75 };

    private StackPane[] cards;
    private Circle[] dots;
    private int selected = CHESS;

    @FXML
    private void initialize() {
        cards = new StackPane[] { card0, card1, card2, card3, card4 };
        dots = new Circle[] { dot0, dot1, dot2, dot3, dot4 };

        for (int i = 0; i < cards.length; i++) {
            int index = i;
            // Chỉ nhận click trên ảnh, tránh khung trong suốt che card bên cạnh
            cards[i].setPickOnBounds(false);
            cards[i].setCursor(Cursor.HAND);
            cards[i].setOnMouseClicked(e -> {
                if (index == selected)
                    openGame(index);
                else
                    select(index);
            });
            dots[i].setCursor(Cursor.HAND);
            dots[i].setOnMouseClicked(e -> select(index));
        }

        card0.sceneProperty().addListener((obs, oldScene, scene) -> {
            if (scene != null)
                scene.addEventFilter(KeyEvent.KEY_PRESSED, this::handleKey);
        });
        select(selected);
    }

    private void handleKey(KeyEvent e) {
        if (e.getCode() == KeyCode.LEFT)
            previousGame();
        else if (e.getCode() == KeyCode.RIGHT)
            nextGame();
        else if (e.getCode() == KeyCode.ENTER)
            openGame(selected);
        else
            return;
        e.consume();
    }

    @FXML
    private void previousGame() {
        select((selected + cards.length - 1) % cards.length);
    }

    @FXML
    private void nextGame() {
        select((selected + 1) % cards.length);
    }

    private void select(int index) {
        selected = index;
        ParallelTransition animation = new ParallelTransition();

        for (int i = 0; i < cards.length; i++) {
            int slot = (i - selected + 2 + cards.length) % cards.length;

            TranslateTransition move = new TranslateTransition(Duration.millis(250), cards[i]);
            move.setToX(slotX[slot]);

            ScaleTransition scale = new ScaleTransition(Duration.millis(250), cards[i]);
            scale.setToX(slotScale[slot]);
            scale.setToY(slotScale[slot]);

            animation.getChildren().addAll(move, scale);
            dots[i].setFill(i == selected ? Color.WHITE : Color.web("#66607a"));
        }

        // Card càng gần giữa càng nằm trên
        for (int distance = 2; distance >= 0; distance--) {
            cards[(selected + distance) % cards.length].toFront();
            cards[(selected - distance + cards.length) % cards.length].toFront();
        }

        gameName.setText(names[selected]);
        animation.play();
    }

    private void openGame(int index) {
        if (index == CARO) {
            openWindow("/com/gamecenter/caro/caro.fxml", "Cờ caro", Region.USE_COMPUTED_SIZE, Region.USE_COMPUTED_SIZE);
        } else if (index == CO_TUONG) {
            openWindow("/com/gamecenter/cotuong/cotuong.fxml", "Cờ tướng", Region.USE_COMPUTED_SIZE,
                    Region.USE_COMPUTED_SIZE);
        } else if (index == CHESS) {
            openWindow("/com/gamecenter/covua/banco.fxml", "Cờ vua", 600, 600);
        } else if (index == FLAPPY) {
            openWindow("/com/gamecenter/flappybird/flappybird.fxml", "Flappy Bird", 400, 600);
        } else if (index == SNAKE) {
            openWindow("/com/gamecenter/snake/snake.fxml", "Rắn săn mồi",  Region.USE_COMPUTED_SIZE, Region.USE_COMPUTED_SIZE);
        } else {
            Alert alert = new Alert(Alert.AlertType.INFORMATION);
            alert.setHeaderText(names[index]);
            alert.setContentText("Game này chưa được thêm vào.");
            alert.show();
        }
    }

    /** Mở game trong cửa sổ mới, ẩn menu; đóng game thì menu hiện lại. */
    private void openWindow(String fxml, String title, double width, double height) {
        try {
            Stage gameStage = new Stage();
            gameStage.setScene(new Scene(new FXMLLoader(getClass().getResource(fxml)).load(), width, height));
            gameStage.setTitle(title);
            gameStage.setResizable(false);

            Stage menu = (Stage) card0.getScene().getWindow();
            gameStage.setOnHidden(e -> menu.show());
            gameStage.show();
            menu.hide();
        } catch (Exception e) {
            e.printStackTrace();
            Throwable cause = e;
            while (cause.getCause() != null)
                cause = cause.getCause();
            new Alert(Alert.AlertType.ERROR, cause.toString()).show();
        }
    }
}
