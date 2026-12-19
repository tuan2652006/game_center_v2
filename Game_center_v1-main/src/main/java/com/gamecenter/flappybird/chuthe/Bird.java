
package com.gamecenter.flappybird.chuthe;

import com.gamecenter.flappybird.tuongtac.GameConfig;

public class Bird {

    private final double x = GameConfig.BIRD_START_X;
    private double y = GameConfig.BIRD_START_Y;
    private double velocityY = 0;

    public void update(double deltaTime) {
        velocityY += GameConfig.GRAVITY * deltaTime;
        y += velocityY * deltaTime;
    }

    public void flap() {
        velocityY = GameConfig.JUMP_FORCE;
    }

    public double getX() {
        return x;
    }

    public double getY() {
        return y;
    }

    public double getRadius() {
        return GameConfig.BIRD_RADIUS;
    }
}
