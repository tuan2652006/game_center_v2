//package com.example.demo1.quanco;
package com.gamecenter.covua.quanco;

/*import com.example.demo1.Core.Board;
import com.example.demo1.Core.Pos;*/
import com.gamecenter.covua.Core.Board;
import com.gamecenter.covua.Core.Pos;

import java.util.ArrayList;
import java.util.List;

public abstract class SilidingPiece extends Piece {
    //protected SilidingPiece(com.example.demo1.Core.Side side) { super(side); }
    protected SilidingPiece(com.gamecenter.covua.Core.Side side) { super(side); }

    protected abstract int[][] getDirections();

    @Override
    public List<Pos> getPseudoMoves(Board board, Pos from) {
        List<Pos> moves = new ArrayList<>();
        for (int[] d : getDirections()) {
            Pos p = from.plus(d[0], d[1]);
            while (p.isValid()) {
                Piece target = board.get(p);
                if (target == null) {
                    moves.add(p);
                } else {
                    if (target.getSide() != side) moves.add(p);
                    break;
                }
                p = p.plus(d[0], d[1]);
            }
        }
        return moves;
    }
}