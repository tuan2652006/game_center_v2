package com.gamecenter.cotuong.model;

/** Hai bên chơi: Đỏ ở dưới, đi trước; Đen ở trên. */
public enum Side {
    RED("Đỏ"), BLACK("Đen");

    private final String label;

    Side(String label) { this.label = label; }

    /** Tên hiển thị: "Đỏ" / "Đen". */
    public String label() { return label; }

    /** Bên còn lại. */
    public Side opposite() { return this == RED ? BLACK : RED; }
}
