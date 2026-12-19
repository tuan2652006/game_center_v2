//package com.example.demo1.Core;
package com.gamecenter.covua.Core;

//import com.example.demo1.quanco.*;
import com.gamecenter.covua.quanco.*;

public class Board {
    private final Piece[][] grid = new Piece[8][8];
    /** Ô nào từng có quân đi khỏi hoặc đi tới thì đánh dấu (dùng cho luật nhập thành) */
    private final boolean[][] touched = new boolean[8][8];

    public Board() {
        setup();
    }

    private Board(boolean empty) {
    }

    public void setup() {
        for (int r = 0; r < 8; r++)
            for (int c = 0; c < 8; c++) {
                grid[r][c] = null;
                touched[r][c] = false;
            }

        fillBackRank(0, Side.BLACK);
        fillBackRank(7, Side.WHITE);
        for (int c = 0; c < 8; c++) {
            grid[1][c] = new tot(Side.BLACK);
            grid[6][c] = new tot(Side.WHITE);
        }
    }

    private void fillBackRank(int row, Side s) {
        grid[row][0] = new xe(s);
        grid[row][1] = new ma(s);
        grid[row][2] = new tuong(s);
        grid[row][3] = new hau(s);
        grid[row][4] = new vua(s);
        grid[row][5] = new tuong(s);
        grid[row][6] = new ma(s);
        grid[row][7] = new xe(s);
    }

    public Board copy() {
        Board b = new Board(false);
        for (int r = 0; r < 8; r++) {
            System.arraycopy(grid[r], 0, b.grid[r], 0, 8);
            System.arraycopy(touched[r], 0, b.touched[r], 0, 8);
        }
        return b;
    }

    public Piece get(Pos p) {
        return p.isValid() ? grid[p.row()][p.col()] : null;
    }

    public void set(Pos p, Piece piece) {
        grid[p.row()][p.col()] = piece;
    }

    /** Ô này đã từng có quân di chuyển qua chưa */
    public boolean isTouched(Pos p) {
        return touched[p.row()][p.col()];
    }

    /** Thực hiện nước đi (không kiểm tra luật). Tự xử lý nhập thành và phong cấp. */
    /*public Piece applyMove(Pos from, Pos to) {
        Piece p = get(from);
        Piece captured = get(to);

        touched[from.row()][from.col()] = true;
        touched[to.row()][to.col()] = true;
        set(to, p);
        set(from, null);

        // Nhập thành: vua đi 2 ô thì xe nhảy sang bên kia vua
        if (p instanceof vua && Math.abs(to.col() - from.col()) == 2) {
            int r = from.row();
            if (to.col() == 6) moveRook(r, 7, 5);
            else moveRook(r, 0, 3);
        }

        if (p != null && Promotion.isPromotion(p, to)) {
            set(to, Promotion.promote(p));
        }
        return captured;
    }*/
    /** Thực hiện nước đi, tốt đến cuối bàn thì phong thành hậu. */
    public Piece applyMove(Pos from, Pos to) {
        return applyMove(from, to, "hau");
    }

    /** Thực hiện nước đi (không kiểm tra luật), tự xử lý nhập thành; promotionName là quân được phong. */
    public Piece applyMove(Pos from, Pos to, String promotionName) {
        Piece p = get(from);
        Piece captured = get(to);

        touched[from.row()][from.col()] = true;
        touched[to.row()][to.col()] = true;
        set(to, p);
        set(from, null);

        // Nhập thành: vua đi 2 ô thì xe nhảy sang bên kia vua
        if (p instanceof vua && Math.abs(to.col() - from.col()) == 2) {
            int r = from.row();
            if (to.col() == 6) moveRook(r, 7, 5);
            else moveRook(r, 0, 3);
        }

        if (p != null && Promotion.isPromotion(p, to)) {
            set(to, Promotion.create(promotionName, p.getSide()));
        }
        return captured;
    }

    private void moveRook(int row, int fromCol, int toCol) {
        grid[row][toCol] = grid[row][fromCol];
        grid[row][fromCol] = null;
        touched[row][fromCol] = true;
        touched[row][toCol] = true;
    }

    public Pos findKing(Side side) {
        for (int r = 0; r < 8; r++)
            for (int c = 0; c < 8; c++) {
                Piece p = grid[r][c];
                if (p instanceof vua && p.getSide() == side) return new Pos(r, c);
            }
        return null;
    }

    public boolean isSquareAttacked(Pos target, Side bySide) {
        for (int r = 0; r < 8; r++)
            for (int c = 0; c < 8; c++) {
                Piece p = grid[r][c];
                if (p != null && p.getSide() == bySide
                        && p.getAttacks(this, new Pos(r, c)).contains(target)) {
                    return true;
                }
            }
        return false;
    }

    public boolean isInCheck(Side side) {
        Pos k = findKing(side);
        return k != null && isSquareAttacked(k, side.opposite());
    }
}