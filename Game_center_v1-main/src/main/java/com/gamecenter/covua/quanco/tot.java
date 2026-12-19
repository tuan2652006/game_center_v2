//package com.example.demo1.quanco;
package com.gamecenter.covua.quanco;

/*import com.example.demo1.Core.Board;
import com.example.demo1.Core.Pos;
import com.example.demo1.Core.Side;*/
import com.gamecenter.covua.Core.Board;
import com.gamecenter.covua.Core.Pos;
import com.gamecenter.covua.Core.Side;

import java.util.ArrayList;
import java.util.List;

public class tot extends Piece {
    public tot(Side side) { super(side); }

    private int dir() { return side == Side.WHITE ? -1 : 1; }

    @Override
    public List<Pos> getPseudoMoves(Board board, Pos from) {
        List<Pos> moves = new ArrayList<>();
        int startRow = side == Side.WHITE ? 6 : 1;

        Pos one = from.plus(dir(), 0);
        if (one.isValid() && board.get(one) == null) {
            moves.add(one);
            Pos two = from.plus(2 * dir(), 0);
            if (from.row() == startRow && board.get(two) == null) moves.add(two);
        }
        for (Pos t : getAttacks(board, from)) {
            Piece target = board.get(t);
            if (target != null && target.getSide() != side) moves.add(t);
        }
        return moves;
    }

    /** Tốt chỉ khống chế 2 ô chéo phía trước */
    @Override
    public List<Pos> getAttacks(Board board, Pos from) {
        List<Pos> list = new ArrayList<>();
        for (int dc = -1; dc <= 1; dc += 2) {
            Pos t = from.plus(dir(), dc);
            if (t.isValid()) list.add(t);
        }
        return list;
    }

    @Override public String getName() { return "tot"; }
    @Override public int getValue() { return 100; }
    @Override protected char getWhiteSymbol() { return '♙'; }
}