package com.gamecenter;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.io.IOException;

public class GameCenterApp extends Application {
    @Override
    public void start(Stage stage) throws IOException {
        FXMLLoader loader = new FXMLLoader(GameCenterApp.class.getResource("menu/menu.fxml"));
        stage.setScene(new Scene(loader.load(), 680, 580));
        stage.setTitle("Game Center");
        stage.show();
    }
}
