package com.gamecenter.chess.ai;

import com.gamecenter.covua.Core.Board;
import com.gamecenter.covua.Core.Game;
import com.gamecenter.covua.Core.Move;
import com.gamecenter.covua.Core.Pos;
import com.gamecenter.covua.Core.Rules;
import com.gamecenter.covua.Core.Side;
import com.gamecenter.covua.Core.choivoimay;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ChessSmokeTest {

    @Test
    void startPositionHas20Moves() {
        assertEquals(20, Rules.allLegalMoves(new Board(), Side.WHITE).size());
    }

    @Test
    void foolsMateEndsGame() {
        Game game = new Game();
        assertTrue(game.move(new Pos(6, 5), new Pos(5, 5))); // f2f3
        assertTrue(game.move(new Pos(1, 4), new Pos(3, 4))); // e7e5
        assertTrue(game.move(new Pos(6, 6), new Pos(4, 6))); // g2g4
        assertTrue(game.move(new Pos(0, 3), new Pos(4, 7))); // d8h4#
        assertTrue(game.isOver());
        assertEquals(Side.BLACK, game.getWinner());
        assertTrue(game.undo());
        assertFalse(game.isOver());
    }

    @Test
    void minimaxReturnsLegalMove() {
        Board board = new Board();
        Move m = new choivoimay().chooseMove(board, Side.WHITE);
        assertTrue(Rules.allLegalMoves(board, Side.WHITE).contains(m));
    }
}
