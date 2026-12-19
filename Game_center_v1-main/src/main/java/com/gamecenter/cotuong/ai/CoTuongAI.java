package com.gamecenter.cotuong.ai;

import com.gamecenter.cotuong.model.Board;
import com.gamecenter.cotuong.model.Move;
import com.gamecenter.cotuong.model.Piece;
import com.gamecenter.cotuong.model.PieceType;
import com.gamecenter.cotuong.model.Side;

import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Random;

/**
 * Máy chơi cờ tướng: tìm kiếm alpha-beta (negamax) với độ sâu theo mức độ khó,
 * cộng tìm kiếm tĩnh (chỉ xét nước ăn quân) ở cuối để không bỏ sót quân đang bị đe dọa.
 * Điểm thế cờ = tổng giá trị quân mình trừ quân đối phương (Tốt qua sông được cộng thêm).
 * Mỗi lượt máy đi tạo một đối tượng mới, chạy ở luồng riêng; cancel() để dừng sớm.
 */
public class CoTuongAI {
    /** Mức độ khó = số nước nhìn trước. */
    public enum Level {
        EASY("Dễ", 1), MEDIUM("Vừa", 2), HARD("Khó", 3);

        private final String label;
        private final int depth;

        Level(String label, int depth) {
            this.label = label;
            this.depth = depth;
        }

        @Override public String toString() { return label; }           // ChoiceBox hiển thị tên tiếng Việt
    }

    private static final int MATE = 1_000_000;                           // điểm chiếu bí
    private static final int EASY_NOISE = 120;                           // mức Dễ: cộng điểm ngẫu nhiên để đi "ẩu" hơn

    private final Random rng;
    private volatile boolean cancelled;

    public CoTuongAI(Random rng) { this.rng = rng; }

    /** Dừng tìm kiếm (ván mới, đi lại, đóng cửa sổ); gọi được từ luồng khác. */
    public void cancel() { cancelled = true; }

    /** Chọn nước đi cho bên "side", hoặc null nếu hết nước. Không làm thay đổi bàn cờ truyền vào. */
    public Move chooseMove(Board original, Side side, Level level) {
        Board board = original.copy();
        List<Move> moves = board.legalMoves(side);
        if (moves.isEmpty()) return null;
        Collections.shuffle(moves, rng);                                 // các nước bằng điểm thì chọn ngẫu nhiên, ván nào cũng khác
        sortCapturesFirst(board, moves);

        Move best = moves.get(0);
        int bestScore = Integer.MIN_VALUE, alpha = -MATE - 1;
        for (Move m : moves) {
            Piece captured = board.apply(m);
            int score = -search(board, side.opposite(), level.depth - 1, -MATE - 1, -alpha, 1);
            board.undo(m, captured);
            if (cancelled) break;
            if (level == Level.EASY) score += rng.nextInt(EASY_NOISE);
            if (score > bestScore) {
                bestScore = score;
                best = m;
            }
            if (level != Level.EASY) alpha = Math.max(alpha, score);
        }
        return best;
    }

    // Negamax alpha-beta: điểm theo góc nhìn của bên "side" đang tới lượt
    private int search(Board board, Side side, int depth, int alpha, int beta, int ply) {
        if (cancelled) return 0;
        if (depth <= 0) return quiescence(board, side, alpha, beta, 4);
        List<Move> moves = board.legalMoves(side);
        if (moves.isEmpty()) return -MATE + ply;                         // hết nước: thua (chiếu bí càng sớm càng tốt)
        sortCapturesFirst(board, moves);
        for (Move m : moves) {
            Piece captured = board.apply(m);
            int score = -search(board, side.opposite(), depth - 1, -beta, -alpha, ply + 1);
            board.undo(m, captured);
            if (score >= beta) return beta;                              // đối phương sẽ không để xảy ra thế này: cắt nhánh
            if (score > alpha) alpha = score;
        }
        return alpha;
    }

    // Tìm kiếm tĩnh: chỉ xét tiếp các nước ăn quân cho tới khi thế cờ "yên"
    private int quiescence(Board board, Side side, int alpha, int beta, int depthLeft) {
        int standPat = evaluate(board, side);
        if (standPat >= beta || depthLeft == 0) return standPat;
        if (standPat > alpha) alpha = standPat;
        List<Move> moves = board.legalMoves(side);
        if (moves.isEmpty()) return -MATE;
        moves.removeIf(m -> board.get(m.toRow(), m.toCol()) == null);
        sortCapturesFirst(board, moves);
        for (Move m : moves) {
            Piece captured = board.apply(m);
            int score = -quiescence(board, side.opposite(), -beta, -alpha, depthLeft - 1);
            board.undo(m, captured);
            if (score >= beta) return beta;
            if (score > alpha) alpha = score;
        }
        return alpha;
    }

    // Điểm thế cờ theo góc nhìn bên "side": quân mình trừ quân đối phương
    private static int evaluate(Board board, Side side) {
        int score = 0;
        for (int r = 0; r < Board.ROWS; r++)
            for (int c = 0; c < Board.COLS; c++) {
                Piece p = board.get(r, c);
                if (p == null) continue;
                int v = value(p.type());
                if (p.type() == PieceType.SOLDIER && !Board.onOwnHalf(p.side(), r)) v += 100;   // Tốt qua sông mạnh gấp đôi
                score += p.side() == side ? v : -v;
            }
        return score;
    }

    /** Giá trị mỗi loại quân (Tốt = 100). */
    static int value(PieceType type) {
        return switch (type) {
            case GENERAL -> 10_000;
            case CHARIOT -> 900;
            case CANNON -> 450;
            case HORSE -> 400;
            case ADVISOR, ELEPHANT -> 200;
            case SOLDIER -> 100;
        };
    }

    // Xét nước ăn quân giá trị cao trước để alpha-beta cắt nhánh được nhiều hơn
    private static void sortCapturesFirst(Board board, List<Move> moves) {
        moves.sort(Comparator.comparingInt(m -> {
            Piece target = board.get(m.toRow(), m.toCol());
            return target == null ? 0 : -value(target.type());
        }));
    }
}
