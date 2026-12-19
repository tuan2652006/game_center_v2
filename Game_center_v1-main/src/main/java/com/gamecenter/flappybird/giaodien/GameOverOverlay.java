
package com.gamecenter.flappybird.giaodien;

import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;

public class GameOverOverlay extends VBox {

    private final Label scoreLabel = new Label();
    private final Label highScoreLabel = new Label();

    public GameOverOverlay(Runnable onReplay) {

        Label title = new Label("GAME OVER");
        title.setFont(Font.font(30));
        title.setTextFill(Color.WHITE);

        scoreLabel.setFont(Font.font(20));
        scoreLabel.setTextFill(Color.WHITE);

        highScoreLabel.setFont(Font.font(20));
        highScoreLabel.setTextFill(Color.GOLD);

        Button replayButton = new Button("CHƠI LẠI");
        replayButton.setFont(Font.font(18));
        replayButton.setOnAction(e -> onReplay.run());

        getChildren().addAll(
                title,
                scoreLabel,
                highScoreLabel,
                replayButton
        );

        setSpacing(20);
        setAlignment(Pos.CENTER);

        setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);

        setStyle(
                "-fx-background-color: rgba(0,0,0,0.55);" +
                        "-fx-padding: 30;"
        );

        setVisible(false);
    }

    public void show(int score, int highScore) {

        scoreLabel.setText("Điểm: " + score);
        highScoreLabel.setText("Kỷ lục: " + highScore);

        setVisible(true);
    }
}
