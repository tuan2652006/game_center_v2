
package com.gamecenter.flappybird.diem;

import com.gamecenter.flappybird.tuongtac.GameConfig;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public class HighScoreManager {

    private final Path path = Path.of(GameConfig.HIGH_SCORE_FILE);
    private int highScore = load();

    private int load() {
        try {
            if (Files.exists(path)) {
                String data = Files.readString(path).trim();

                if (!data.isEmpty()) {
                    return Math.max(0, Integer.parseInt(data));
                }
            }
        } catch (IOException | NumberFormatException e) {
            System.err.println("Lỗi đọc điểm: " + e.getMessage());
        }

        return GameConfig.INITIAL_SCORE;
    }

    public int getHighScore() {
        return highScore;
    }

    public int updateHighScore(int score) {
        if (score > highScore) {
            highScore = score;

            try {
                Files.createDirectories(
                        path.toAbsolutePath().getParent()
                );

                Files.writeString(path, String.valueOf(highScore));

            } catch (IOException e) {
                System.err.println("Lỗi lưu điểm: " + e.getMessage());
            }
        }

        return highScore;
    }
}
