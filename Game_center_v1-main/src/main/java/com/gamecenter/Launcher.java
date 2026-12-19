package com.gamecenter;

import javafx.application.Application;

/** Chạy từ IDE / file jar không cần cấu hình module JavaFX. */
public class Launcher {
    public static void main(String[] args) {
        Application.launch(GameCenterApp.class, args);
    }
}
