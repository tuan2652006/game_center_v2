package com.gamecenter.cotuong.model;

/** Một nước đi từ ô (fromRow, fromCol) tới ô (toRow, toCol). Hàng 0 ở trên (phía Đen), hàng 9 ở dưới (phía Đỏ). */
public record Move(int fromRow, int fromCol, int toRow, int toCol) {
}
