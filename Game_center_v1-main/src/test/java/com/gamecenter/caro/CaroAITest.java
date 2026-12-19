package com.gamecenter.caro;

import com.gamecenter.caro.CaroAI.Level;
import org.junit.jupiter.api.Test;

import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

class CaroAITest {

    private static CaroBoard board(int[]... stones) {          // {hàng, cột, quân}
        CaroBoard b = new CaroBoard();
        for (int[] s : stones) assertTrue(b.place(s[0], s[1], s[2]));
        return b;
    }

    @Test
    void winLineReturnsBothEnds() {
        CaroBoard b = board(new int[]{3, 3, 1}, new int[]{4, 4, 1}, new int[]{5, 5, 1}, new int[]{6, 6, 1});
        assertNull(b.winLine(6, 6));
        assertTrue(b.place(7, 7, 1));
        assertArrayEquals(new int[]{3, 3, 7, 7}, b.winLine(5, 5));
        b.remove(7, 7);
        assertFalse(b.wins(6, 6));
    }

    @Test
    void completesOwnFive() {
        // O có 4 quân hàng 7 cột 3..6, X có 4 quân hàng 9 (chặn một đầu) -> O phải thắng ngay chứ không chặn
        CaroBoard b = board(new int[]{7, 3, 2}, new int[]{7, 4, 2}, new int[]{7, 5, 2}, new int[]{7, 6, 2}, new int[]{7, 2, 1},
                new int[]{9, 4, 1}, new int[]{9, 5, 1}, new int[]{9, 6, 1}, new int[]{9, 7, 1});
        for (Level lvl : new Level[]{Level.MEDIUM, Level.HARD})
            assertArrayEquals(new int[]{7, 7}, new CaroAI(2, 1, new Random(1)).move(b, lvl), lvl.name());
    }

    @Test
    void blocksOpponentFour() {
        // X có tứ hàng 5 cột 4..7, đầu trái bị O chặn -> O phải chặn ở cột 8
        CaroBoard b = board(new int[]{5, 4, 1}, new int[]{5, 5, 1}, new int[]{5, 6, 1}, new int[]{5, 7, 1},
                new int[]{5, 3, 2}, new int[]{8, 8, 2}, new int[]{9, 9, 2});
        for (Level lvl : new Level[]{Level.MEDIUM, Level.HARD})
            assertArrayEquals(new int[]{5, 8}, new CaroAI(2, 1, new Random(1)).move(b, lvl), lvl.name());
    }

    @Test
    void cancelStopsSearchQuickly() throws Exception {
        CaroBoard b = board(new int[]{7, 7, 1}, new int[]{7, 8, 2}, new int[]{8, 7, 1}, new int[]{6, 6, 2}, new int[]{8, 8, 1});
        CaroAI ai = new CaroAI(2, 1, new Random(1));
        int[][] result = new int[1][];
        Thread t = new Thread(() -> result[0] = ai.move(b, Level.HARD));
        t.start();
        Thread.sleep(50);
        long start = System.nanoTime();
        ai.cancel();
        t.join(2000);
        assertFalse(t.isAlive());
        assertTrue(System.nanoTime() - start < 500_000_000L, "hủy phải dừng trong < 0.5s");
        assertNotNull(result[0]);
        assertEquals(0, b.get(result[0][0], result[0][1]));
    }

    @Test
    void aiVsAiGameEndsWithLegalMoves() {
        CaroBoard b = new CaroBoard();
        Random rng = new Random(42);
        int player = 1;
        for (int ply = 0; ply < CaroBoard.N * CaroBoard.N; ply++) {
            Level lvl = player == 1 ? Level.EASY : Level.MEDIUM;
            int[] mv = new CaroAI(player, 3 - player, rng).move(b, lvl);
            assertNotNull(mv);
            assertTrue(b.place(mv[0], mv[1], player), "nước đi không hợp lệ");
            if (b.wins(mv[0], mv[1])) return;
            player = 3 - player;
        }
        assertTrue(b.full());
    }
}
