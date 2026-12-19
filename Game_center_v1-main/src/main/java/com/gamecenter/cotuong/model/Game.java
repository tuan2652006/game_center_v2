package com.gamecenter.cotuong.model;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.Iterator;
import java.util.List;

/**
 * Một ván cờ tướng: bàn cờ, lượt đi, lịch sử để đi lại, và kết quả.
 * Luật thắng: bên tới lượt mà không còn nước đi hợp lệ nào thì thua (bị chiếu bí hoặc hết nước).
 */
public class Game {
    /** Một nước đã đi, kèm quân bị ăn để hoàn tác được. */
    private record Played(Move move, Piece captured) { }

    private Board board = Board.initial();
    private Side turn = Side.RED;                                         // Đỏ luôn đi trước
    private final Deque<Played> history = new ArrayDeque<>();            // nước mới nhất ở đầu

    /** Bắt đầu ván mới từ thế khai cuộc. */
    public void newGame() {
        board = Board.initial();
        turn = Side.RED;
        history.clear();
    }

    /** Đi nước m nếu hợp lệ (đúng quân của bên tới lượt, đúng luật); trả về false nếu không hợp lệ. */
    public boolean play(Move m) {
        Piece p = board.get(m.fromRow(), m.fromCol());
        if (isOver() || p == null || p.side() != turn || !board.legalMoves(m.fromRow(), m.fromCol()).contains(m)) return false;
        history.push(new Played(m, board.apply(m)));
        turn = turn.opposite();
        return true;
    }

    /** Lùi 1 nước; trả về false nếu chưa đi nước nào. */
    public boolean undo() {
        if (history.isEmpty()) return false;
        Played last = history.pop();
        board.undo(last.move(), last.captured());
        turn = turn.opposite();
        return true;
    }

    /** Bàn cờ hiện tại (chỉ để đọc; muốn đi quân thì gọi play). */
    public Board board() { return board; }

    /** Bên đang tới lượt. */
    public Side turn() { return turn; }

    /** Nước vừa đi, null nếu chưa đi nước nào. */
    public Move lastMove() { return history.isEmpty() ? null : history.peek().move(); }

    /** Số nước đã đi (tính cả 2 bên). */
    public int moveCount() { return history.size(); }

    /** Các quân của bên này đã bị đối phương ăn, theo thứ tự bị ăn. */
    public List<Piece> lostPieces(Side side) {
        List<Piece> lost = new ArrayList<>();
        for (Iterator<Played> it = history.descendingIterator(); it.hasNext(); ) {   // từ nước cũ nhất tới mới nhất
            Piece p = it.next().captured();
            if (p != null && p.side() == side) lost.add(p);
        }
        return lost;
    }

    /** Bên tới lượt có đang bị chiếu không. */
    public boolean inCheck() { return board.inCheck(turn); }

    /** Ván đã kết thúc chưa: bên tới lượt hết nước đi. */
    public boolean isOver() { return !board.hasLegalMove(turn); }

    /** Bên thắng, null nếu ván chưa xong. */
    public Side winner() { return isOver() ? turn.opposite() : null; }
}
