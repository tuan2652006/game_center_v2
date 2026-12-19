package com.gamecenter.snake.ui;

import javafx.animation.Animation;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.scene.control.Button;
import javafx.util.Duration;

public final class BatDau {

    private final Button button;
    private Timeline timeline;
    private boolean running;

    public BatDau(Button button, Runnable onPressed) {
        this.button = button;
        button.setText("Bắt Đầu");
        button.setFocusTraversable(false);
        button.setOnAction(e -> {
            if (!running) onPressed.run();
        });
    }

    public void chay(int tickMs, Runnable onTick) {
        dung();
        running = true;
        button.setDisable(true);
        timeline = new Timeline(new KeyFrame(Duration.millis(tickMs), e -> onTick.run()));
        timeline.setCycleCount(Animation.INDEFINITE);
        timeline.play();
    }

    public void dung() {
        running = false;
        if (timeline != null) timeline.stop();
        button.setDisable(false);
    }

    public boolean isRunning() {
        return running;
    }
}