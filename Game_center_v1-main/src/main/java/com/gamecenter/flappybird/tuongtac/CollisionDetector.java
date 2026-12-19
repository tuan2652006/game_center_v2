
package com.gamecenter.flappybird.tuongtac;

import com.gamecenter.flappybird.chuthe.Bird;
import com.gamecenter.flappybird.chuthe.Pipe;

public final class CollisionDetector {

    private CollisionDetector() {
    }

    public static boolean hitBoundary(Bird bird) {
        double radius = bird.getRadius();
        double y = bird.getY();

        return y - radius < 0
                || y + radius >= GameConfig.PLAY_HEIGHT;
    }

    public static boolean hitPipe(Bird bird, Pipe pipe) {

        double birdX = bird.getX();
        double birdY = bird.getY();
        double radius = bird.getRadius();

        double pipeX = pipe.getX();
        double pipeWidth = pipe.getWidth();

        double topHeight = pipe.getTopHeight();
        double bottomY = pipe.getBottomY();

        boolean hitTop =
                circleIntersectsRect(
                        birdX,
                        birdY,
                        radius,
                        pipeX,
                        0,
                        pipeWidth,
                        topHeight
                );

        boolean hitBottom =
                circleIntersectsRect(
                        birdX,
                        birdY,
                        radius,
                        pipeX,
                        bottomY,
                        pipeWidth,
                        GameConfig.PLAY_HEIGHT - bottomY
                );

        return hitTop || hitBottom;
    }

    private static boolean circleIntersectsRect(
            double cx,
            double cy,
            double radius,
            double rx,
            double ry,
            double rw,
            double rh
    ) {
        double closestX =
                Math.max(rx, Math.min(cx, rx + rw));

        double closestY =
                Math.max(ry, Math.min(cy, ry + rh));

        double dx = cx - closestX;
        double dy = cy - closestY;

        return dx * dx + dy * dy <= radius * radius;
    }
}
