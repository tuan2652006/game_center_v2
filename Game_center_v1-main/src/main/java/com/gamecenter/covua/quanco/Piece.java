//package com.example.demo1.quanco;
package com.gamecenter.covua.quanco;
import com.gamecenter.covua.Core.Board;
import com.gamecenter.covua.Core.Pos;
import com.gamecenter.covua.Core.Side;
/*import com.example.demo1.Core.Board;
import com.example.demo1.Core.Pos;
import com.example.demo1.Core.Side;*/

import java.util.List;

public abstract class Piece {
    protected final Side side;

    protected Piece(Side side) { this.side = side; }

    public Side getSide() { return side; }

    /** "xe", "ma", "tuong", "hau", "vua", "tot" */
    public abstract String getName();

    public abstract int getValue();

    /** Ký tự Unicode của quân TRẮNG (dùng khi thiếu ảnh) */
    protected abstract char getWhiteSymbol();

    /** Các ô có thể đi (chưa kiểm tra vua bị chiếu) */
    public abstract List<Pos> getPseudoMoves(Board board, Pos from);

    /** Các ô quân này đang khống chế (tốt khác nước đi thường) */
    public List<Pos> getAttacks(Board board, Pos from) {
        return getPseudoMoves(board, from);
    }

    /** Tên file ảnh, ví dụ den_xe / trang_tot */
    public String getImageName() {
        return (side == Side.BLACK ? "den_" : "trang_") + getName();
    }

    public String getSymbol() {
        return String.valueOf((char) (getWhiteSymbol() + (side == Side.BLACK ? 6 : 0)));
    }

    protected boolean canLandOn(Board board, Pos to) {
        if (!to.isValid()) return false;
        Piece p = board.get(to);
        return p == null || p.getSide() != side;
    }
}