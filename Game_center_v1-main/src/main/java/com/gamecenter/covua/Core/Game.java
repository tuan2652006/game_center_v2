//package com.example.demo1.Core;
package com.gamecenter.covua.Core;

//import com.example.demo1.quanco.Piece;
import com.gamecenter.covua.quanco.Piece;

import java.util.ArrayDeque;
import java.util.Deque;

public class Game {
    public enum Mode {
        TWO_PLAYERS, VS_COMPUTER
    }

    private record Snapshot(Board board, Side turn, int whiteMoves, int blackMoves) {
    }

    private Board board = new Board();
    private Side turn = Side.WHITE;
    private int whiteMoves = 0;
    private int blackMoves = 0;
    private Mode mode = Mode.TWO_PLAYERS;
    private Side humanSide = Side.WHITE;
    private boolean over = false;
    private String endMessage = "";
    private Side winner = null;
    private final Deque<Snapshot> history = new ArrayDeque<>();

    public void newGame(Mode mode, Side humanSide) {
        this.board = new Board();
        this.turn = Side.WHITE;
        this.whiteMoves = 0;
        this.blackMoves = 0;
        this.mode = mode;
        this.humanSide = humanSide;
        this.over = false;
        this.endMessage = "";
        this.winner = null;
        this.history.clear();
    }

    /** Đi quân; trả về false nếu nước đi không hợp lệ. */
    /*public boolean move(Pos from, Pos to) {
        if (over) return false;
        Piece p = board.get(from);
        if (p == null || p.getSide() != turn) return false;
        if (!Rules.legalMoves(board, from).contains(to)) return false;

        history.push(new Snapshot(board.copy(), turn, whiteMoves, blackMoves));
        board.applyMove(from, to);
        if (turn == Side.WHITE) whiteMoves++; else blackMoves++;

        Side mover = turn;
        turn = turn.opposite();

        if (!Rules.hasLegalMove(board, turn)) {
            if (board.isInCheck(turn)) {
                endGame("Chiếu hết! " + mover.label() + " thắng.", mover);
            } else {
                endGame("Hòa! Hết nước đi hợp lệ.", null);
            }
        }
        return true;
    }*/
    /** Đi quân, tốt phong thành hậu. */
    public boolean move(Pos from, Pos to) {

        return move(from, to, "hau");
    }
    /** Đi quân; promotionName là quân được phong nếu tốt đến cuối bàn. */
    public boolean move(Pos from, Pos to, String promotionName) {
        if (over) return false;
        Piece p = board.get(from);
        if (p == null || p.getSide() != turn) return false;
        if (!Rules.legalMoves(board, from).contains(to)) return false;
        history.push(new Snapshot(board.copy(), turn, whiteMoves, blackMoves));
        board.applyMove(from, to, promotionName);   // <-- dòng thay đổi
        if (turn == Side.WHITE) whiteMoves++; else blackMoves++;
        Side mover = turn;
        turn = turn.opposite();
        if (!Rules.hasLegalMove(board, turn)) {
            if (board.isInCheck(turn)) {
                endGame("Chiếu hết! " + mover.label() + " thắng.", mover);
            }
            else {
                endGame("Hòa! Hết nước đi hợp lệ.", null);
            }
        }
        return true;
    }
    public boolean undo() {
        if (history.isEmpty()) return false;
        restore(history.pop());
        // Chơi với máy: lùi thêm 1 nước để lại đến lượt người
        if (mode == Mode.VS_COMPUTER && turn != humanSide && !history.isEmpty()) {
            restore(history.pop());
        }
        over = false;
        endMessage = "";
        winner = null;
        return true;
    }

    private void restore(Snapshot s) {
        board = s.board();
        turn = s.turn();
        whiteMoves = s.whiteMoves();
        blackMoves = s.blackMoves();
    }

    public void endGame(String message, Side winner) {
        this.over = true;
        this.endMessage = message;
        this.winner = winner;
    }

    public boolean isCheck() {
        return !over && board.isInCheck(turn);
    }
    public boolean canUndo() {
        return !history.isEmpty();
    }

    public Board getBoard() {
        return board;
    }
    public Side getTurn() {
        return turn;
    }
    public int getWhiteMoves() {
        return whiteMoves;
    }
    public int getBlackMoves() {
        return blackMoves;
    }
    public Mode getMode() {
        return mode;
    }
    public Side getHumanSide() {
        return humanSide;
    }
    public boolean isOver() {
        return over;
    }
    public String getEndMessage() {
        return endMessage;
    }
    public Side getWinner() {
        return winner;
    }
}