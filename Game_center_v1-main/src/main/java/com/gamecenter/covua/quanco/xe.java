//package com.example.demo1.quanco;
package com.gamecenter.covua.quanco;

//import com.example.demo1.Core.Side;
import com.gamecenter.covua.Core.Side;

public class xe extends SilidingPiece {
    private static final int[][] DIRS = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};

    public xe(Side side) { super(side); }

    @Override protected int[][] getDirections() { return DIRS; }
    @Override public String getName() { return "xe"; }
    @Override public int getValue() { return 500; }
    @Override protected char getWhiteSymbol() { return '♖'; }
}