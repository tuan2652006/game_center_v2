package com.gamecenter.snake.logic;

import javafx.scene.Scene;
import javafx.scene.input.KeyEvent;

import java.util.function.BooleanSupplier;

public final class DiChuyen {

    private int dx = 1, dy = 0;          // hướng đã áp dụng ở bước vừa rồi
    private int nextDx = 1, nextDy = 0;  // hướng chờ áp dụng ở bước kế tiếp
    private BooleanSupplier running = () -> false;

    public void reset() {
        dx = 1; dy = 0;
        nextDx = 1; nextDy = 0;
    }

    public void attach(Scene scene, BooleanSupplier running) {
        this.running = running;
        scene.addEventFilter(KeyEvent.KEY_PRESSED, this::onKey);
    }

    // Gọi mỗi bước game, trả về {dx, dy}
    public int[] advance() {
        dx = nextDx;
        dy = nextDy;
        return new int[]{dx, dy};
    }

    private void turn(int ndx, int ndy) {
        // Không cho quay ngược 180° so với hướng đang đi
        if (ndx == -dx && ndy == -dy) return;
        nextDx = ndx;
        nextDy = ndy;
    }

    private void onKey(KeyEvent e) {
        if (!running.getAsBoolean()) return;
        switch (e.getCode()) {
            case W, UP    -> turn(0, -1);
            case S, DOWN  -> turn(0, 1);
            case A, LEFT  -> turn(-1, 0);
            case D, RIGHT -> turn(1, 0);
            default -> { return; }
        }
        e.consume();
    }
}