//package com.example.demo1.Core;
package com.gamecenter.covua.Core;

//import com.example.demo1.quanco.*;
import com.gamecenter.covua.quanco.*;



public final class Promotion {
    private Promotion() { }

    public static boolean isPromotion(Piece p, Pos to) {
        return p instanceof tot && to.row() == (p.getSide() == Side.WHITE ? 0 : 7);
    }

    /** Tạo quân phong theo tên: "hau", "xe", "tuong", "ma" (mặc định hậu) */
    public static Piece create(String name, Side side) {
        if (name == null) return new hau(side);
        return switch (name) {
            case "xe" -> new xe(side);
            case "tuong" -> new tuong(side);
            case "ma" -> new ma(side);
            default -> new hau(side);
        };
    }

    /** Phong mặc định thành hậu (dùng cho máy và khi giả lập nước đi) */
    public static Piece promote(Piece p) {
        return create("hau", p.getSide());
    }
}