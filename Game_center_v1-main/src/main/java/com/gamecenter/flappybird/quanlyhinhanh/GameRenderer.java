
package com.gamecenter.flappybird.quanlyhinhanh;

import com.gamecenter.flappybird.chuthe.Bird;
import com.gamecenter.flappybird.chuthe.Pipe;
import com.gamecenter.flappybird.tuongtac.GameConfig;

import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.image.Image;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;

import java.util.List;

public class GameRenderer {

    private final Canvas canvas =
            new Canvas(GameConfig.WIDTH, GameConfig.HEIGHT);

    private final GraphicsContext gc =
            canvas.getGraphicsContext2D();

    public Canvas getCanvas() {
        return canvas;
    }

    public void draw(
            Bird bird,
            List<Pipe> pipes,
            int score,
            double animationTime
    ) {
        drawSky();
        drawPipes(pipes);
        drawBird(bird, animationTime);
        drawGround(animationTime);
        drawScore(score);
    }

    private void drawSky() {
        gc.setFill(Color.web("#70C5CE"));
        gc.fillRect(
                0,
                0,
                GameConfig.WIDTH,
                GameConfig.HEIGHT
        );
    }

    private void drawPipes(List<Pipe> pipes) {

        for (Pipe pipe : pipes) {

            double x = pipe.getX();
            double width = pipe.getWidth();

            double topHeight = pipe.getTopHeight();
            double bottomY = pipe.getBottomY();

            drawPipe(
                    AssetManager.PIPE_TOP,
                    x,
                    0,
                    width,
                    topHeight,
                    true
            );

            drawPipe(
                    AssetManager.PIPE_BOTTOM,
                    x,
                    bottomY,
                    width,
                    GameConfig.PLAY_HEIGHT - bottomY,
                    false
            );
        }
    }

    // Vẽ ống cống, giữ nguyên kích thước miệng.
    private void drawPipe(
            Image image,
            double x,
            double y,
            double width,
            double height,
            boolean isTopPipe
    ) {

        if (image == null || image.isError()
                || width <= 0 || height <= 0) {
            return;
        }

        double imgW = image.getWidth();
        double imgH = image.getHeight();

        // Tỷ lệ miệng theo kích thước ảnh gốc.
        // Ống trên: miệng ở cuối ảnh.
        // Ống dưới: miệng ở đầu ảnh.
        double capSourceHeight = isTopPipe
                ? imgH * 0.288
                : imgH * 0.325;

        // Chiều cao miệng hiển thị đồng nhất.
        double capHeight = Math.min(
                height,
                GameConfig.PIPE_CAP_HEIGHT
        );

        double bodySourceHeight = imgH - capSourceHeight;
        double bodyHeight = height - capHeight;

        if (isTopPipe) {

            // Ống trên: thân phía trên, miệng phía dưới.

            if (bodyHeight > 0) {
                gc.drawImage(
                        image,
                        0, 0,
                        imgW, bodySourceHeight,
                        x, y,
                        width, bodyHeight
                );
            }

            gc.drawImage(
                    image,
                    0, bodySourceHeight,
                    imgW, capSourceHeight,
                    x, y + bodyHeight,
                    width, capHeight
            );

        } else {

            // Ống dưới: miệng phía trên, thân phía dưới.

            gc.drawImage(
                    image,
                    0, 0,
                    imgW, capSourceHeight,
                    x, y,
                    width, capHeight
            );

            if (bodyHeight > 0) {
                gc.drawImage(
                        image,
                        0, capSourceHeight,
                        imgW, bodySourceHeight,
                        x, y + capHeight,
                        width, bodyHeight
                );
            }
        }
    }

    private void drawBird(Bird bird, double animationTime) {

        int frameIndex =
                (int) (animationTime / GameConfig.BIRD_FRAME_DURATION)
                        % AssetManager.BIRD_FRAMES.length;

        Image birdImage =
                AssetManager.BIRD_FRAMES[frameIndex];

        gc.drawImage(
                birdImage,
                bird.getX() - GameConfig.BIRD_WIDTH / 2,
                bird.getY() - GameConfig.BIRD_HEIGHT / 2,
                GameConfig.BIRD_WIDTH,
                GameConfig.BIRD_HEIGHT
        );
    }

    private void drawGround(double animationTime) {

        Image ground = AssetManager.GROUND;

        if (ground == null || ground.isError()) {
            gc.setFill(Color.web("#DED895"));
            gc.fillRect(
                    0,
                    GameConfig.PLAY_HEIGHT,
                    GameConfig.WIDTH,
                    GameConfig.GROUND_HEIGHT
            );
            return;
        }

        double groundWidth = GameConfig.WIDTH;
        double groundHeight = GameConfig.GROUND_HEIGHT;

        double offset =
                (animationTime * GameConfig.PIPE_SPEED)
                        % groundWidth;

        double groundY = GameConfig.PLAY_HEIGHT;

        gc.drawImage(
                ground,
                -offset,
                groundY,
                groundWidth,
                groundHeight
        );

        gc.drawImage(
                ground,
                groundWidth - offset,
                groundY,
                groundWidth,
                groundHeight
        );
    }

    private void drawScore(int score) {

        gc.setFont(Font.font("Arial", 40));
        gc.setFill(Color.WHITE);

        gc.fillText(
                String.valueOf(score),
                GameConfig.WIDTH / 2.0 - 10,
                70
        );
    }
}
