
package com.gamecenter.flappybird.tuongtac;

import javafx.fxml.FXML;
import javafx.scene.Scene;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;
import javafx.stage.Window;
import javafx.stage.WindowEvent;

public class FlappyBirdController {

    @FXML
    private StackPane root;

    private FlappyBirdGame game;
    private Scene currentScene;
    private Stage currentStage;

    @FXML
    private void initialize() {
        game = new FlappyBirdGame();
        game.attachToRoot(root);

        root.sceneProperty().addListener((obs, oldScene, newScene) -> {
            if (oldScene != null) {
                oldScene.removeEventFilter(
                        javafx.scene.input.KeyEvent.KEY_PRESSED,
                        keyHandler
                );
            }

            currentScene = newScene;

            if (newScene != null) {
                newScene.addEventFilter(
                        javafx.scene.input.KeyEvent.KEY_PRESSED,
                        keyHandler
                );

                attachWindow(newScene.getWindow());

                newScene.windowProperty().addListener(
                        (windowObs, oldWindow, newWindow) ->
                                attachWindow(newWindow)
                );
            }
        });
    }

    private final javafx.event.EventHandler<javafx.scene.input.KeyEvent>
            keyHandler = event -> {

        if (event.getCode() == KeyCode.SPACE) {
            game.flap();
            event.consume();
        }

        if (event.getCode() == KeyCode.ESCAPE) {
            if (currentStage != null) {
                currentStage.close();
            }
            event.consume();
        }
    };

    private void attachWindow(Window window) {
        if (!(window instanceof Stage stage)) {
            return;
        }

        if (currentStage == stage) {
            return;
        }

        currentStage = stage;

        stage.addEventHandler(
                WindowEvent.WINDOW_HIDDEN,
                event -> game.stop()
        );

        game.start();
    }
}
