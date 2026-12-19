package com.gamecenter.cotuong.model;

import java.util.ArrayList;
import java.util.List;

import static com.gamecenter.cotuong.model.PieceType.*;

/**
 * Bàn cờ tướng 10 hàng x 9 cột và toàn bộ luật đi quân.
 * Hàng 0..4 là nửa bàn của Đen (ở trên), hàng 5..9 là nửa bàn của Đỏ (ở dưới); "sông" nằm giữa hàng 4 và hàng 5.
 * Cung tướng: cột 3..5, hàng 0..2 (Đen) và hàng 7..9 (Đỏ).
 * Không phụ thuộc JavaFX nên test và cho máy tính nước đi được.
 */
public class Board {
    public static final int ROWS = 10, COLS = 9;

    // 4 hướng thẳng và 4 hướng chéo, dạng {dòng, cột}
    private static final int[][] STRAIGHT = {{-1, 0}, {1, 0}, {0, -1}, {0, 1}};
    private static final int[][] DIAGONAL = {{-1, -1}, {-1, 1}, {1, -1}, {1, 1}};
    // 8 bước nhảy của Mã
    private static final int[][] HORSE_JUMPS = {{-2, -1}, {-2, 1}, {2, -1}, {2, 1}, {-1, -2}, {1, -2}, {-1, 2}, {1, 2}};

    private final Piece[][] cells = new Piece[ROWS][COLS];               // cells[hàng][cột], null = ô trống

    // ---------- Tạo bàn ----------

    /** Bàn cờ ở thế khai cuộc. */
    public static Board initial() {
        Board b = new Board();
        PieceType[] backRow = {CHARIOT, HORSE, ELEPHANT, ADVISOR, GENERAL, ADVISOR, ELEPHANT, HORSE, CHARIOT};
        for (int c = 0; c < COLS; c++) {
            b.cells[0][c] = new Piece(backRow[c], Side.BLACK);
            b.cells[9][c] = new Piece(backRow[c], Side.RED);
        }
        for (int c : new int[]{1, 7}) {                                  // Pháo
            b.cells[2][c] = new Piece(CANNON, Side.BLACK);
            b.cells[7][c] = new Piece(CANNON, Side.RED);
        }
        for (int c = 0; c < COLS; c += 2) {                              // 5 con Tốt mỗi bên
            b.cells[3][c] = new Piece(SOLDIER, Side.BLACK);
            b.cells[6][c] = new Piece(SOLDIER, Side.RED);
        }
        return b;
    }

    /** Bàn trống, dùng để dựng thế cờ trong test. */
    public static Board empty() { return new Board(); }

    /** Bản sao độc lập (để máy tính nước đi ở luồng riêng mà không đụng bàn đang hiển thị). */
    public Board copy() {
        Board b = new Board();
        for (int r = 0; r < ROWS; r++) b.cells[r] = cells[r].clone();
        return b;
    }

    // ---------- Đọc / ghi ô ----------

    /** Quân ở ô (r, c), null nếu trống. */
    public Piece get(int r, int c) { return cells[r][c]; }

    /** Đặt quân vào ô (null = xóa quân); dùng khi dựng thế cờ. */
    public void set(int r, int c, Piece p) { cells[r][c] = p; }

    /** Thực hiện nước đi (không kiểm tra luật); trả về quân bị ăn, null nếu không ăn quân nào. */
    public Piece apply(Move m) {
        Piece captured = cells[m.toRow()][m.toCol()];
        cells[m.toRow()][m.toCol()] = cells[m.fromRow()][m.fromCol()];
        cells[m.fromRow()][m.fromCol()] = null;
        return captured;
    }

    /** Hoàn tác nước đi đã apply, trả lại quân bị ăn về chỗ cũ. */
    public void undo(Move m, Piece captured) {
        cells[m.fromRow()][m.fromCol()] = cells[m.toRow()][m.toCol()];
        cells[m.toRow()][m.toCol()] = captured;
    }

    // ---------- Nước đi hợp lệ ----------

    /** Các nước hợp lệ của quân ở (r, c): đi đúng luật của quân đó và sau khi đi tướng mình không bị chiếu. */
    public List<Move> legalMoves(int r, int c) {
        Piece p = cells[r][c];
        List<Move> result = new ArrayList<>();
        if (p == null) return result;
        for (Move m : pieceMoves(r, c)) if (keepsGeneralSafe(m, p.side())) result.add(m);
        return result;
    }

    /** Mọi nước hợp lệ của một bên. */
    public List<Move> legalMoves(Side side) {
        List<Move> result = new ArrayList<>();
        for (int r = 0; r < ROWS; r++)
            for (int c = 0; c < COLS; c++)
                if (cells[r][c] != null && cells[r][c].side() == side) result.addAll(legalMoves(r, c));
        return result;
    }

    /** Bên này còn nước nào để đi không (hết nước đi là thua, kể cả khi không bị chiếu). */
    public boolean hasLegalMove(Side side) {
        for (int r = 0; r < ROWS; r++)
            for (int c = 0; c < COLS; c++)
                if (cells[r][c] != null && cells[r][c].side() == side && !legalMoves(r, c).isEmpty()) return true;
        return false;
    }

    /** Tướng của bên này có đang bị chiếu không (kể cả bị tướng đối phương "lộ mặt" nhìn thẳng). */
    public boolean inCheck(Side side) {
        int[] g = findGeneral(side);
        return g == null || isAttacked(g[0], g[1], side.opposite());
    }

    /** Vị trí {hàng, cột} của tướng bên này, null nếu không còn tướng. Tướng luôn ở trong cung nên chỉ tìm 9 ô. */
    public int[] findGeneral(Side side) {
        int top = side == Side.RED ? 7 : 0;
        for (int r = top; r < top + 3; r++)
            for (int c = 3; c <= 5; c++)
                if (cells[r][c] != null && cells[r][c].type() == GENERAL && cells[r][c].side() == side) return new int[]{r, c};
        return null;
    }

    // Đi thử nước m rồi xem tướng bên mình còn bị chiếu không, xong thì trả bàn về như cũ
    private boolean keepsGeneralSafe(Move m, Side side) {
        Piece captured = apply(m);
        boolean safe = !inCheck(side);
        undo(m, captured);
        return safe;
    }

    // ---------- Cách đi của từng loại quân (chưa xét tướng có bị chiếu không) ----------

    private List<Move> pieceMoves(int r, int c) {
        Piece p = cells[r][c];
        Side side = p.side();
        List<Move> moves = new ArrayList<>();
        switch (p.type()) {
            case GENERAL -> {                                            // 1 ô thẳng, trong cung
                for (int[] d : STRAIGHT)
                    if (inPalace(side, r + d[0], c + d[1])) addIfFree(moves, r, c, r + d[0], c + d[1]);
            }
            case ADVISOR -> {                                            // 1 ô chéo, trong cung
                for (int[] d : DIAGONAL)
                    if (inPalace(side, r + d[0], c + d[1])) addIfFree(moves, r, c, r + d[0], c + d[1]);
            }
            case ELEPHANT -> {                                           // 2 ô chéo, ô giữa ("mắt tượng") phải trống, không qua sông
                for (int[] d : DIAGONAL) {
                    int tr = r + 2 * d[0], tc = c + 2 * d[1];
                    if (inside(tr, tc) && onOwnHalf(side, tr) && cells[r + d[0]][c + d[1]] == null)
                        addIfFree(moves, r, c, tr, tc);
                }
            }
            case HORSE -> {                                              // chữ L, ô sát bên theo cạnh dài ("chân mã") phải trống
                for (int[] j : HORSE_JUMPS) {
                    int tr = r + j[0], tc = c + j[1];
                    if (inside(tr, tc) && cells[r + j[0] / 2][c + j[1] / 2] == null) addIfFree(moves, r, c, tr, tc);
                }
            }
            case CHARIOT -> {                                            // trượt thẳng tới khi gặp quân
                for (int[] d : STRAIGHT) {
                    int tr = r + d[0], tc = c + d[1];
                    while (inside(tr, tc) && cells[tr][tc] == null) {
                        moves.add(new Move(r, c, tr, tc));
                        tr += d[0];
                        tc += d[1];
                    }
                    if (inside(tr, tc)) addIfFree(moves, r, c, tr, tc);   // quân đầu tiên gặp: ăn được nếu là quân địch
                }
            }
            case CANNON -> {                                             // đi như Xe; ăn quân phải nhảy qua đúng 1 quân làm ngòi
                for (int[] d : STRAIGHT) {
                    int tr = r + d[0], tc = c + d[1];
                    while (inside(tr, tc) && cells[tr][tc] == null) {
                        moves.add(new Move(r, c, tr, tc));
                        tr += d[0];
                        tc += d[1];
                    }
                    tr += d[0];                                          // bỏ qua ngòi
                    tc += d[1];
                    while (inside(tr, tc) && cells[tr][tc] == null) {
                        tr += d[0];
                        tc += d[1];
                    }
                    if (inside(tr, tc) && cells[tr][tc].side() != side) moves.add(new Move(r, c, tr, tc));
                }
            }
            case SOLDIER -> {                                            // tiến 1 ô; qua sông thì thêm đi ngang 1 ô
                int forward = side == Side.RED ? -1 : 1;
                if (inside(r + forward, c)) addIfFree(moves, r, c, r + forward, c);
                if (!onOwnHalf(side, r)) {
                    if (inside(r, c - 1)) addIfFree(moves, r, c, r, c - 1);
                    if (inside(r, c + 1)) addIfFree(moves, r, c, r, c + 1);
                }
            }
        }
        return moves;
    }

    // Thêm nước đi nếu ô đích trống hoặc có quân địch (không ăn quân mình)
    private void addIfFree(List<Move> moves, int r, int c, int tr, int tc) {
        Piece target = cells[tr][tc];
        if (target == null || target.side() != cells[r][c].side()) moves.add(new Move(r, c, tr, tc));
    }

    /**
     * Ô (r, c) có bị bên "by" tấn công không. Chỉ dùng để xét ô của tướng, nên chỉ cần xét
     * Xe, Pháo, Mã, Tốt và tướng đối phương "lộ mặt" (Sĩ, Tượng không bao giờ với tới cung đối phương).
     */
    private boolean isAttacked(int r, int c, Side by) {
        // Xe, Pháo, Tướng lộ mặt: dò theo 4 hướng thẳng
        for (int[] d : STRAIGHT) {
            int tr = r + d[0], tc = c + d[1];
            boolean screened = false;                                    // đã gặp 1 quân làm ngòi chưa
            while (inside(tr, tc)) {
                Piece p = cells[tr][tc];
                if (p != null) {
                    if (!screened) {
                        if (p.side() == by && (p.type() == CHARIOT || (p.type() == GENERAL && d[1] == 0))) return true;
                        screened = true;
                    } else {
                        if (p.side() == by && p.type() == CANNON) return true;
                        break;
                    }
                }
                tr += d[0];
                tc += d[1];
            }
        }
        // Mã: đứng ở 8 vị trí nhảy tới được ô này, và chân mã (ô chéo sát ô này về phía con mã) trống
        for (int[] j : HORSE_JUMPS) {
            int hr = r + j[0], hc = c + j[1];
            if (!inside(hr, hc)) continue;
            Piece p = cells[hr][hc];
            if (p != null && p.side() == by && p.type() == HORSE
                    && cells[r + Integer.signum(j[0])][c + Integer.signum(j[1])] == null) return true;
        }
        // Tốt: đứng ngay phía sau ô này (theo hướng tiến của nó), hoặc đứng ngang cạnh khi đã qua sông
        int forward = by == Side.RED ? -1 : 1;
        if (isPiece(r - forward, c, SOLDIER, by)) return true;
        for (int dc : new int[]{-1, 1})
            if (!onOwnHalf(by, r) && isPiece(r, c + dc, SOLDIER, by)) return true;
        return false;
    }

    private boolean isPiece(int r, int c, PieceType type, Side side) {
        return inside(r, c) && cells[r][c] != null && cells[r][c].type() == type && cells[r][c].side() == side;
    }

    // ---------- Vùng trên bàn cờ ----------

    /** Ô (r, c) có nằm trong bàn không. */
    public static boolean inside(int r, int c) { return r >= 0 && r < ROWS && c >= 0 && c < COLS; }

    /** Ô (r, c) có nằm trong cung của bên này không. */
    public static boolean inPalace(Side side, int r, int c) {
        return c >= 3 && c <= 5 && (side == Side.RED ? r >= 7 && r <= 9 : r >= 0 && r <= 2);
    }

    /** Hàng r có thuộc nửa bàn (chưa qua sông) của bên này không. */
    public static boolean onOwnHalf(Side side, int r) { return side == Side.RED ? r >= 5 : r <= 4; }
}
