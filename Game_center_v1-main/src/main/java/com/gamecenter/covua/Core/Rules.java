//package com.example.demo1.Core;
package com.gamecenter.covua.Core;

/*import com.example.demo1.quanco.Piece;
import com.example.demo1.quanco.vua;
import com.example.demo1.quanco.xe;*/
import com.gamecenter.covua.quanco.Piece;
import com.gamecenter.covua.quanco.vua;
import com.gamecenter.covua.quanco.xe;

import java.util.ArrayList;
import java.util.List;

public final class Rules {
    private Rules() { }

    /** Các nước đi hợp lệ của quân tại from (không để vua bị chiếu, có nhập thành). */
    public static List<Pos> legalMoves(Board board, Pos from) {
        List<Pos> result = new ArrayList<>();
        Piece p = board.get(from);
        if (p == null) return result;

        for (Pos to : p.getPseudoMoves(board, from)) {
            Board nb = board.copy();
            nb.applyMove(from, to);
            if (!nb.isInCheck(p.getSide())) result.add(to);
        }

        if (p instanceof vua) addCastling(board, from, result);
        return result;
    }

    /**
     * Nhập thành khi:
     *  - vua và xe chưa từng đi
     *  - giữa vua và xe không có quân
     *  - vua không đang bị chiếu, không đi qua và không đáp xuống ô bị chiếu
     */
    private static void addCastling(Board board, Pos from, List<Pos> result) {
        Side side = board.get(from).getSide();
        int row = (side == Side.WHITE) ? 7 : 0;
        if (from.row() != row || from.col() != 4 || board.isTouched(from)) return;

        Side enemy = side.opposite();
        if (board.isSquareAttacked(from, enemy)) return;

        // Nhập thành cánh vua (ngắn): vua tới cột 6, xe từ cột 7 sang cột 5
        if (canCastle(board, side, row, 7, new int[]{5, 6}, new int[]{5, 6}, enemy)) {
            result.add(new Pos(row, 6));
        }
        // Nhập thành cánh hậu (dài): vua tới cột 2, xe từ cột 0 sang cột 3
        if (canCastle(board, side, row, 0, new int[]{1, 2, 3}, new int[]{3, 2}, enemy)) {
            result.add(new Pos(row, 2));
        }
    }

    private static boolean canCastle(Board board, Side side, int row, int rookCol,
                                     int[] mustBeEmpty, int[] mustBeSafe, Side enemy) {
        Pos rookPos = new Pos(row, rookCol);
        Piece rook = board.get(rookPos);
        if (!(rook instanceof xe) || rook.getSide() != side || board.isTouched(rookPos)) return false;

        for (int c : mustBeEmpty) {
            if (board.get(new Pos(row, c)) != null) return false;
        }
        for (int c : mustBeSafe) {
            if (board.isSquareAttacked(new Pos(row, c), enemy)) return false;
        }
        return true;
    }

    public static List<Move> allLegalMoves(Board board, Side side) {
        List<Move> moves = new ArrayList<>();
        for (int r = 0; r < 8; r++)
            for (int c = 0; c < 8; c++) {
                Pos from = new Pos(r, c);
                Piece p = board.get(from);
                if (p != null && p.getSide() == side) {
                    for (Pos to : legalMoves(board, from)) moves.add(new Move(from, to));
                }
            }
        return moves;
    }

    public static boolean hasLegalMove(Board board, Side side) {
        for (int r = 0; r < 8; r++)
            for (int c = 0; c < 8; c++) {
                Pos from = new Pos(r, c);
                Piece p = board.get(from);
                if (p != null && p.getSide() == side && !legalMoves(board, from).isEmpty()) {
                    return true;
                }
            }
        return false;
    }
}