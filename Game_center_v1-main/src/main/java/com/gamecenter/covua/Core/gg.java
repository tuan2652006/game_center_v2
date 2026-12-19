//package com.example.demo1.Core;
package com.gamecenter.covua.Core;

public final class gg {
    private gg() { }

    /** Bên đang đầu hàng: chế độ 2 người = bên đang tới lượt; chơi với máy = người chơi. */
    public static Side whoResigns(Game game) {
        if (game.getMode() == Game.Mode.VS_COMPUTER) return game.getHumanSide();
        return game.getTurn();
    }

    /** Xử lý đầu hàng, trả về thông báo hiển thị. */
    public static String resign(Game game) {
        if (game.isOver()) return game.getEndMessage();
        Side loser = whoResigns(game);
        String msg = loser.label() + " đã đầu hàng! " + loser.opposite().label() + " thắng.";
        game.endGame(msg, loser.opposite());
        return msg;
    }
}