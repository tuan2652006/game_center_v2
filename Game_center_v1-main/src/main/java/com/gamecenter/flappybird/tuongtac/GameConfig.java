
package com.gamecenter.flappybird.tuongtac;

public final class GameConfig {

    // Giao diện
    public static final String GAME_TITLE = "Flappy Bird";
    public static final int WIDTH = 400;
    public static final int HEIGHT = 600;

    // Mặt đất
    public static final int GROUND_HEIGHT = 60;
    public static final int PLAY_HEIGHT = HEIGHT - GROUND_HEIGHT;

    // Kích thước ảnh và hitbox chim
    public static final double BIRD_WIDTH = 48;
    public static final double BIRD_HEIGHT = 36;
    public static final double BIRD_RADIUS = 14;

    // Vị trí ban đầu của chim
    public static final double BIRD_START_X = WIDTH * 0.25;
    public static final double BIRD_START_Y = PLAY_HEIGHT * 0.50;

    // Hoạt ảnh vỗ cánh
    public static final double BIRD_FRAME_DURATION = 0.1;

    // Vật lý
    public static final double GRAVITY = 650;
    public static final double JUMP_FORCE = -280;
    public static final double MAX_DELTA_TIME = 0.05;

    // Kích thước ống nước
    public static final double PIPE_WIDTH = 60;
    public static final double PIPE_BODY_WIDTH = PIPE_WIDTH * 0.81;
    public static final double PIPE_CAP_HEIGHT = 26;

    // Chuyển động và sinh ống
    public static final double PIPE_GAP = 160;
    public static final double PIPE_SPEED = 150;
    public static final double PIPE_SPAWN_INTERVAL = 1.8;
    public static final double PIPE_MIN_HEIGHT = 60;

    // Điểm số
    public static final int SCORE_PER_PIPE = 1;
    public static final int INITIAL_SCORE = 0;

    // Lưu trữ
    public static final String HIGH_SCORE_FILE = "data/highscore.txt";

    private GameConfig() {
    }
}
