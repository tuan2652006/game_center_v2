package com.gamecenter.cotuong;

import com.gamecenter.cotuong.ai.CoTuongAI;
import com.gamecenter.cotuong.model.Board;
import com.gamecenter.cotuong.model.Game;
import com.gamecenter.cotuong.model.Move;
import com.gamecenter.cotuong.model.Piece;
import com.gamecenter.cotuong.model.PieceType;
import com.gamecenter.cotuong.model.Side;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Random;

import static com.gamecenter.cotuong.model.PieceType.*;
import static org.junit.jupiter.api.Assertions.*;

class CoTuongTest {

    // Số thế cờ sau n nước từ khai cuộc; số chuẩn của cờ tướng: 44, 1920, 79666
    private static long perft(Board b, Side side, int depth) {
        if (depth == 0) return 1;
        long n = 0;
        for (Move m : b.legalMoves(side)) {
            Piece cap = b.apply(m);
            n += perft(b, side.opposite(), depth - 1);
            b.undo(m, cap);
        }
        return n;
    }

    @Test
    void perftFromStartMatchesKnownCounts() {
        Board b = Board.initial();
        assertEquals(44, perft(b, Side.RED, 1));
        assertEquals(1920, perft(b, Side.RED, 2));
        assertEquals(79666, perft(b, Side.RED, 3));
    }

    @Test
    void horseIsBlockedByLegAndCannonCapturesOverScreen() {
        Board b = Board.initial();
        assertEquals(2, b.legalMoves(9, 1).size(), "Mã đỏ khai cuộc chỉ có 2 nước, hướng còn lại bị Tượng cản chân");
        List<Move> cannon = b.legalMoves(7, 1);
        assertTrue(cannon.contains(new Move(7, 1, 0, 1)), "Pháo nhảy qua Pháo đen ăn Mã");
        assertFalse(cannon.contains(new Move(7, 1, 2, 1)), "Pháo không ăn quân khi không có ngòi");
    }

    @Test
    void elephantCannotCrossRiverAndSoldierMovesSidewaysAfterCrossing() {
        Board b = withGenerals();
        b.set(5, 2, new Piece(ELEPHANT, Side.RED));
        assertTrue(b.legalMoves(5, 2).stream().allMatch(m -> m.toRow() >= 5), "Tượng không qua sông");

        b.set(6, 0, new Piece(SOLDIER, Side.RED));
        assertEquals(1, b.legalMoves(6, 0).size(), "Tốt chưa qua sông chỉ tiến");
        b.set(6, 0, null);
        b.set(4, 6, new Piece(SOLDIER, Side.RED));
        assertEquals(3, b.legalMoves(4, 6).size(), "Tốt qua sông: tiến, sang trái, sang phải");
    }

    @Test
    void generalsMayNotFaceEachOther() {
        Board b = Board.empty();
        b.set(9, 4, new Piece(GENERAL, Side.RED));
        b.set(0, 4, new Piece(GENERAL, Side.BLACK));
        b.set(5, 4, new Piece(CHARIOT, Side.RED));
        assertTrue(b.legalMoves(5, 4).stream().allMatch(m -> m.toCol() == 4), "Xe đang che mặt tướng thì không được rời cột");
        b.set(5, 4, null);
        assertTrue(b.inCheck(Side.RED), "2 tướng nhìn thẳng mặt nhau = bị chiếu");
    }

    @Test
    void checkmateEndsTheGameAndAiFindsIt() {
        Board b = mateInOne();
        Move mate = new Move(5, 0, 0, 0);
        assertTrue(b.legalMoves(Side.RED).contains(mate));
        Piece cap = b.apply(mate);
        assertTrue(b.inCheck(Side.BLACK));
        assertFalse(b.hasLegalMove(Side.BLACK), "Đen bị chiếu bí");
        b.undo(mate, cap);

        // Máy phải chọn một nước thắng ngay (có thể là nước khác cũng làm Đen hết nước đi)
        for (CoTuongAI.Level level : CoTuongAI.Level.values()) {
            Move m = new CoTuongAI(new Random(1)).chooseMove(b, Side.RED, level);
            cap = b.apply(m);
            assertFalse(b.hasLegalMove(Side.BLACK), "mức " + level + " không thắng ngay: " + m);
            b.undo(m, cap);
        }
    }

    @Test
    void gameTurnsUndoAndRejectsIllegalMoves() {
        Game g = new Game();
        assertFalse(g.play(new Move(0, 0, 1, 0)), "Đen không được đi trước");
        assertFalse(g.play(new Move(9, 0, 5, 1)), "Xe không đi chéo");
        assertTrue(g.play(new Move(7, 1, 7, 4)), "Pháo đầu");
        assertEquals(Side.BLACK, g.turn());
        assertTrue(g.undo());
        assertEquals(Side.RED, g.turn());
        assertEquals(PieceType.CANNON, g.board().get(7, 1).type());
        assertFalse(g.isOver());

        assertTrue(g.play(new Move(7, 1, 0, 1)), "Pháo ăn Mã");
        assertEquals(List.of(new Piece(HORSE, Side.BLACK)), g.lostPieces(Side.BLACK));
        assertTrue(g.lostPieces(Side.RED).isEmpty());
    }

    @Test
    void aiAnswersQuicklyFromStartAtHardLevel() {
        long start = System.currentTimeMillis();
        Move m = new CoTuongAI(new Random(2)).chooseMove(Board.initial(), Side.RED, CoTuongAI.Level.HARD);
        assertNotNull(m);
        assertTrue(System.currentTimeMillis() - start < 5000, "máy nghĩ quá 5 giây");
    }

    private static Board withGenerals() {
        Board b = Board.empty();
        b.set(9, 3, new Piece(GENERAL, Side.RED));
        b.set(0, 4, new Piece(GENERAL, Side.BLACK));
        return b;
    }

    // Xe (5,0) lên (0,0) chiếu; Xe (1,8) khóa hàng 1 nên tướng Đen không chạy được
    private static Board mateInOne() {
        Board b = withGenerals();
        b.set(5, 0, new Piece(CHARIOT, Side.RED));
        b.set(1, 8, new Piece(CHARIOT, Side.RED));
        return b;
    }
}
