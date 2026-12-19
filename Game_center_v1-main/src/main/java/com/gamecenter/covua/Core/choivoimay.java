//package com.example.demo1.Core;
package com.gamecenter.covua.Core;

/*import com.example.demo1.quanco.Piece;
import com.example.demo1.quanco.tot;*/
import com.gamecenter.covua.quanco.Piece;
import com.gamecenter.covua.quanco.tot;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Random;

/** Máy: negamax + cắt tỉa alpha-beta, độ sâu 3. Tăng DEPTH để máy mạnh hơn (chậm hơn). */
public class choivoimay {
    private static final int DEPTH = 3;
    private static final int MATE = 100000;
    private static final int INF = 1_000_000;

    private final Random random = new Random();

    public Move chooseMove(Board board, Side aiSide) {
        List<Move> moves = Rules.allLegalMoves(board, aiSide);
        if (moves.isEmpty()) return null;
        orderMoves(board, moves);

        int best = -INF;
        List<Move> bestMoves = new ArrayList<>();
        for (Move m : moves) {
            Board nb = board.copy();
            nb.applyMove(m.from(), m.to());
            int score = -negamax(nb, aiSide.opposite(), DEPTH - 1, -INF, INF);
            if (score > best) {
                best = score;
                bestMoves.clear();
                bestMoves.add(m);
            } else if (score == best) {
                bestMoves.add(m);
            }
        }
        return bestMoves.get(random.nextInt(bestMoves.size()));
    }

    private int negamax(Board board, Side side, int depth, int alpha, int beta) {
        List<Move> moves = Rules.allLegalMoves(board, side);
        if (moves.isEmpty()) {
            return board.isInCheck(side) ? -MATE - depth : 0;
        }
        if (depth == 0) return evaluate(board, side);

        orderMoves(board, moves);
        int best = -INF;
        for (Move m : moves) {
            Board nb = board.copy();
            nb.applyMove(m.from(), m.to());
            int score = -negamax(nb, side.opposite(), depth - 1, -beta, -alpha);
            if (score > best) best = score;
            if (best > alpha) alpha = best;
            if (alpha >= beta) break;
        }
        return best;
    }

    private void orderMoves(Board board, List<Move> moves) {
        moves.sort(Comparator.comparingInt((Move m) -> {
            Piece target = board.get(m.to());
            return target == null ? 0 : -target.getValue();
        }));
    }

    private int evaluate(Board board, Side side) {
        int score = 0;
        for (int r = 0; r < 8; r++)
            for (int c = 0; c < 8; c++) {
                Piece p = board.get(new Pos(r, c));
                if (p == null) continue;
                int v = p.getValue();
                int center = Math.min(r, 7 - r) + Math.min(c, 7 - c); // 0..6
                if (p.getValue() < 20000 && p.getValue() != 500) v += center * 3;
                if (p instanceof tot) {
                    int advanced = p.getSide() == Side.WHITE ? 6 - r : r - 1;
                    v += advanced * 5;
                }
                score += (p.getSide() == side) ? v : -v;
            }
        return score;
    }
}