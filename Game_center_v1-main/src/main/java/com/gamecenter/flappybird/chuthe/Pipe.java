
package com.gamecenter.flappybird.chuthe;

import com.gamecenter.flappybird.tuongtac.GameConfig;

import java.util.concurrent.ThreadLocalRandom;

public class Pipe {

    private double x = GameConfig.WIDTH;

    private final double topHeight;
    private boolean scored = false;

    public Pipe() {

        double minTop = GameConfig.PIPE_MIN_HEIGHT;

        double maxTop =
                GameConfig.PLAY_HEIGHT
                        - GameConfig.PIPE_GAP
                        - GameConfig.PIPE_MIN_HEIGHT;

        if (maxTop <= minTop) {
            topHeight = GameConfig.PLAY_HEIGHT / 2.0;
        } else {
            topHeight = ThreadLocalRandom.current()
                    .nextDouble(minTop, maxTop);
        }
    }

    public void update(double deltaTime) {
        x -= GameConfig.PIPE_SPEED * deltaTime;
    }

    public boolean isOffScreen() {
        return x + GameConfig.PIPE_WIDTH < 0;
    }

    public double getX() {
        return x;
    }

    public double getWidth() {
        return GameConfig.PIPE_WIDTH;
    }

    public double getTopHeight() {
        return topHeight;
    }

    public double getBottomY() {
        return topHeight + GameConfig.PIPE_GAP;
    }

    public boolean isScored() {
        return scored;
    }

    public void markScored() {
        scored = true;
    }
}
