package com.gamecenter.flappybird.tuongtac;

import com.gamecenter.flappybird.chuthe.Bird;
import com.gamecenter.flappybird.chuthe.Pipe;
import com.gamecenter.flappybird.diem.HighScoreManager;
import com.gamecenter.flappybird.giaodien.GameOverOverlay;
import com.gamecenter.flappybird.quanlyhinhanh.GameRenderer;

import javafx.animation.AnimationTimer;
import javafx.scene.input.MouseButton;
import javafx.scene.layout.StackPane;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

public class FlappyBirdGame {

    private final GameRenderer renderer = new GameRenderer();
    private final HighScoreManager highScoreManager =
            new HighScoreManager();

    private final List<Pipe> pipes = new ArrayList<>();

    private Bird bird;
    private GameOverOverlay overlay;
    private StackPane root;

    private int score;
    private boolean finished;

    private double pipeSpawnTimer;
    private double animationTime;
    private long lastTime;

    private final AnimationTimer timer = new AnimationTimer() {
        @Override
        public void handle(long now) {

            if (lastTime == 0) {
                lastTime = now;
                return;
            }

            double deltaTime =
                    (now - lastTime) / 1_000_000_000.0;

            lastTime = now;

            deltaTime = Math.min(
                    deltaTime,
                    GameConfig.MAX_DELTA_TIME
            );

            update(deltaTime);
            draw();
        }
    };

    public void attachToRoot(StackPane root) {
        this.root = root;

        overlay = new GameOverOverlay(this::restart);

        root.getChildren().addAll(
                renderer.getCanvas(),
                overlay
        );

        renderer.getCanvas().setOnMouseClicked(event -> {
            if (event.getButton() == MouseButton.PRIMARY) {
                flap();
            }
        });

        reset();
        draw();
    }

    public void start() {
        if (finished) {
            return;
        }

        lastTime = 0;
        timer.start();
    }

    public void stop() {
        timer.stop();
    }

    public void flap() {
        if (finished) {
            return;
        }

        bird.flap();
    }

    private void update(double deltaTime) {

        if (finished) {
            return;
        }

        animationTime += deltaTime;

        bird.update(deltaTime);

        pipeSpawnTimer += deltaTime;

        if (pipeSpawnTimer >= GameConfig.PIPE_SPAWN_INTERVAL) {
            pipes.add(new Pipe());
            pipeSpawnTimer = 0;
        }

        Iterator<Pipe> iterator = pipes.iterator();

        while (iterator.hasNext()) {
            Pipe pipe = iterator.next();

            pipe.update(deltaTime);

            if (!pipe.isScored()
                    && pipe.getX() + pipe.getWidth()
                    < bird.getX()) {

                pipe.markScored();
                score += GameConfig.SCORE_PER_PIPE;
            }

            if (pipe.isOffScreen()) {
                iterator.remove();
            }

            if (CollisionDetector.hitPipe(bird, pipe)) {
                gameOver();
                return;
            }
        }

        if (CollisionDetector.hitBoundary(bird)) {
            gameOver();
        }
    }

    private void draw() {
        renderer.draw(
                bird,
                pipes,
                score,
                animationTime
        );
    }

    private void gameOver() {
        if (finished) {
            return;
        }

        finished = true;

        int highScore =
                highScoreManager.updateHighScore(score);

        overlay.show(score, highScore);
    }

    private void restart() {
        reset();
        overlay.setVisible(false);
        start();
    }

    private void reset() {
        bird = new Bird();

        pipes.clear();

        score = 0;
        finished = false;

        pipeSpawnTimer = 0;
        animationTime = 0;
        lastTime = 0;

        draw();
    }
}
