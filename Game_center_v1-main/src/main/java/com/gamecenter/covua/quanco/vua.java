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

public class vua extends Piece {
    public vua(Side side) { super(side); }

    @Override
    public List<Pos> getPseudoMoves(Board board, Pos from) {
        List<Pos> moves = new ArrayList<>();
        for (int dr = -1; dr <= 1; dr++)
            for (int dc = -1; dc <= 1; dc++) {
                if (dr == 0 && dc == 0) continue;
                Pos to = from.plus(dr, dc);
                if (canLandOn(board, to)) moves.add(to);
            }
        return moves;
    }

    @Override public String getName() { return "vua"; }
    @Override public int getValue() { return 20000; }
    @Override protected char getWhiteSymbol() { return '♔'; }
}