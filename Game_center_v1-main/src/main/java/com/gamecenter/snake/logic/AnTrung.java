package com.gamecenter.snake.logic;

import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Random;

public final class AnTrung {

    private final Random random = new Random();
    private int x = -1, y = -1;

    // Đặt trứng ở ô trống ngẫu nhiên. Trả về false nếu không còn ô trống.
    public boolean place(Deque<int[]> snake, boolean[][] walls) {
        int rows = walls.length, cols = walls[0].length;
        boolean[][] taken = new boolean[rows][cols];
        for (int[] s : snake) taken[s[1]][s[0]] = true;

        List<int[]> free = new ArrayList<>();
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                if (!walls[r][c] && !taken[r][c]) free.add(new int[]{c, r});
            }
        }
        if (free.isEmpty()) {
            x = -1;
            y = -1;
            return false;
        }
        int[] p = free.get(random.nextInt(free.size()));
        x = p[0];
        y = p[1];
        return true;
    }

    public boolean isAt(int px, int py) { return px == x && py == y; }
    public boolean exists() { return x >= 0; }
    public int getX() { return x; }
    public int getY() { return y; }
}