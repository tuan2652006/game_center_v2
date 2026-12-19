package com.gamecenter.snake.ui;

import javafx.collections.FXCollections;
import javafx.scene.control.ComboBox;
import com.gamecenter.snake.logic.TocDoRan;

public final class DoKho {

    public static final int COLS = 25;
    public static final int ROWS = 25;
    public static final int DEFAULT_INDEX = 1; // Trung bình

    private static final String[] TEN = {
            "Dễ | " + TocDoRan.TEN[0],
            "Trung bình | " + TocDoRan.TEN[1],
            "Khó | " + TocDoRan.TEN[2]
    };

    private final ComboBox<String> box;

    public DoKho(ComboBox<String> box) {
        this.box = box;
        box.setItems(FXCollections.observableArrayList(TEN));
        box.getSelectionModel().select(DEFAULT_INDEX);
    }

    public int selected() {
        int i = box.getSelectionModel().getSelectedIndex();
        return i < 0 ? DEFAULT_INDEX : i;
    }

    public void onChange(Runnable r) {
        box.setOnAction(e -> r.run());
    }

    public void setEnabled(boolean enabled) {
        box.setDisable(!enabled);
    }

    // Trả về bàn cờ trống hoàn toàn (không có tường cản bên trong)
    public boolean[][] buildMap() {
        return new boolean[ROWS][COLS];
    }
}