package com.gamecenter.cotuong.model;

/** 7 loại quân cờ tướng: tên tiếng Việt và chữ Hán khắc trên quân (bên Đỏ và bên Đen viết khác nhau, như quân cờ thật). */
public enum PieceType {
    GENERAL("Tướng", "帥", "將"),     // đi 1 ô ngang/dọc, không ra khỏi cung
    ADVISOR("Sĩ", "仕", "士"),        // đi 1 ô chéo, không ra khỏi cung
    ELEPHANT("Tượng", "相", "象"),    // đi 2 ô chéo, bị cản nếu ô giữa có quân, không qua sông
    HORSE("Mã", "傌", "馬"),          // đi hình chữ L, bị cản nếu ô sát bên (chân mã) có quân
    CHARIOT("Xe", "俥", "車"),        // đi thẳng ngang/dọc bao nhiêu ô cũng được
    CANNON("Pháo", "炮", "砲"),       // đi như Xe, nhưng muốn ăn phải nhảy qua đúng 1 quân (ngòi)
    SOLDIER("Tốt", "兵", "卒");       // đi thẳng 1 ô về phía trước; qua sông thì được đi ngang

    private final String label, redSymbol, blackSymbol;

    PieceType(String label, String redSymbol, String blackSymbol) {
        this.label = label;
        this.redSymbol = redSymbol;
        this.blackSymbol = blackSymbol;
    }

    /** Tên tiếng Việt: "Xe", "Pháo"... */
    public String label() { return label; }

    /** Chữ Hán khắc trên quân của bên này. */
    public String symbol(Side side) { return side == Side.RED ? redSymbol : blackSymbol; }
}
