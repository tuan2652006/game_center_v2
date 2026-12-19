//package com.example.demo1.quanco;
package com.gamecenter.covua.quanco;

//import com.example.demo1.Core.Side;
import com.gamecenter.covua.Core.Side;

public class tuong extends SilidingPiece {
    private static final int[][] DIRS = {{1, 1}, {1, -1}, {-1, 1}, {-1, -1}};

    public tuong(Side side) { super(side); }

    @Override protected int[][] getDirections() { return DIRS; }
    @Override public String getName() { return "tuong"; }
    @Override public int getValue() { return 330; }
    @Override protected char getWhiteSymbol() { return '♗'; }
}