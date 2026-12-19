package com.gamecenter.caro;

/** Bàn cờ caro 15x15, luật tự do: từ 5 quân liên tiếp trở lên là thắng. Ô: 0 trống, 1 = X, 2 = O. */
public class CaroBoard {
    public static final int N = 15;                                     // số hàng = số cột
    private static final int[][] DIRS = {{1, 0}, {0, 1}, {1, 1}, {1, -1}};  // 4 hướng: dọc, ngang, chéo xuống phải, chéo xuống trái

    private final int[][] cells = new int[N][N];                        // cells[hàng][cột]: 0 trống, 1 = X, 2 = O
    private int count;                                                  // số quân đã đặt (để biết bàn đã kín)

    /** Đặt quân vào ô (r, c); trả về false nếu ô ngoài bàn hoặc đã có quân. */
    public boolean place(int r, int c, int player) {
        if (!inside(r, c) || cells[r][c] != 0) return false;
        cells[r][c] = player;
        count++;
        return true;
    }

    /** Gỡ quân ở ô (r, c), dùng khi đi lại. */
    public void remove(int r, int c) {
        if (cells[r][c] != 0) count--;
        cells[r][c] = 0;
    }

    /** Bản sao bàn cờ để đưa cho máy tính nước đi ở luồng riêng. */
    public CaroBoard copy() {
        CaroBoard b = new CaroBoard();
        for (int r = 0; r < N; r++) b.cells[r] = cells[r].clone();
        b.count = count;
        return b;
    }

    /** Quân ở ô (r, c): 0 trống, 1 = X, 2 = O. */
    public int get(int r, int c) { return cells[r][c]; }

    /** Bàn đã kín 225 ô (hòa nếu chưa ai thắng). */
    public boolean full() { return count == N * N; }

    public boolean isEmpty() { return count == 0; }

    /** Quân ở ô (r, c) có tạo thành hàng thắng không. */
    public boolean wins(int r, int c) { return winLine(r, c) != null; }

    /** Hai đầu mút {r1, c1, r2, c2} của hàng thắng đi qua ô (r, c), hoặc null nếu chưa thắng. */
    public int[] winLine(int r, int c) {
        int player = cells[r][c];
        if (player == 0) return null;
        // Mỗi hướng: đếm về phía trước + phía sau + chính ô đó, đủ 5 là thắng
        for (int[] d : DIRS) {
            int fwd = countDir(r, c, d[0], d[1], player), back = countDir(r, c, -d[0], -d[1], player);
            if (1 + fwd + back >= 5)
                return new int[]{r - back * d[0], c - back * d[1], r + fwd * d[0], c + fwd * d[1]};
        }
        return null;
    }

    /** Đếm số quân cùng màu liên tiếp đi từ ô (r, c) theo hướng (dr, dc), không tính chính ô đó. */
    private int countDir(int r, int c, int dr, int dc, int player) {
        int count = 0, rr = r + dr, cc = c + dc;
        while (inside(rr, cc) && cells[rr][cc] == player) {
            count++;
            rr += dr;
            cc += dc;
        }
        return count;
    }

    /** Ô (r, c) có nằm trong bàn cờ không. */
    private static boolean inside(int r, int c) {
        return r >= 0 && r < N && c >= 0 && c < N;
    }
}
