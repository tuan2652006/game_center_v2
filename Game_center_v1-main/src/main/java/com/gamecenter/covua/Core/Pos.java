//package com.example.demo1.Core;
package com.gamecenter.covua.Core;
// dữ liệu nền
public record Pos(int row, int col) {
    public boolean isValid() {
        return row >= 0 && row < 8 && col >= 0 && col < 8;
    }
    public Pos plus(int dr, int dc) {
        return new Pos(row + dr, col + dc);
    }
}