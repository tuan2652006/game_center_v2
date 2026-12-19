package com.gamecenter.snake.ui;

import javafx.animation.PauseTransition;
import javafx.scene.control.Label;
import javafx.util.Duration;

public final class Diem {

    public static final int MOI_TRUNG = 10;

    private final Label label;
    private final PauseTransition hideBonus = new PauseTransition(Duration.millis(700));
    private int value;
    private String player = "";
    private boolean showBonus;

    public Diem(Label label) {
        this.label = label;
        hideBonus.setOnFinished(e -> {
            showBonus = false;
            render();
        });
        render();
    }

    public void reset() {
        value = 0;
        player = "";
        showBonus = false;
        hideBonus.stop();
        render();
    }

    public void setPlayer(String player) {
        this.player = player;
        render();
    }

    public void anTrung() {
        value += MOI_TRUNG;
        showBonus = true;
        render();
        hideBonus.playFromStart();
    }

    public int get() {
        return value;
    }

    private void render() {
        String text = (player.isEmpty() ? "" : player + " | ") + "Điểm số: " + value + "đ";
        if (showBonus) text += "  +" + MOI_TRUNG + "đ";
        label.setText(text);
    }
}