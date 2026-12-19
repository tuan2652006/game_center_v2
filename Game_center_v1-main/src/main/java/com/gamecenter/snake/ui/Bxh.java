package com.gamecenter.snake.ui;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public final class Bxh {

    public static final int MAX = 5;

    public static class Entry {
        private final String ten;
        private final int diemSo;

        public Entry(String ten, int diemSo) {
            this.ten = ten;
            this.diemSo = diemSo;
        }

        public String ten() { return ten; }
        public int diemSo() { return diemSo; }
    }

    private final VBox box;
    private final List<Entry> entries = new ArrayList<>();

    public Bxh(VBox box) {
        this.box = box;
        render();
    }

    public void them(String ten, int diemSo) {
        entries.add(new Entry(ten, diemSo));
        entries.sort(Comparator.comparingInt(Entry::diemSo).reversed());
        while (entries.size() > MAX) {
            entries.remove(entries.size() - 1);
        }
        render();
    }

    private void render() {
        box.getChildren().clear();
        box.setSpacing(6);
        box.setPadding(new Insets(8));

        for (int i = 0; i < MAX; i++) {
            boolean has = i < entries.size();
            Entry e = has ? entries.get(i) : null;

            Label rank = new Label((i + 1) + ".");
            Label ten = new Label(has ? e.ten() : "---");
            Label diemSo = new Label(has ? e.diemSo() + "đ" : "-");
            ten.setMaxWidth(Double.MAX_VALUE);
            HBox.setHgrow(ten, Priority.ALWAYS);

            HBox row = new HBox(8, rank, ten, diemSo);
            row.setAlignment(Pos.CENTER_LEFT);
            row.setPadding(new Insets(6));

            // Người có điểm cao nhất
            if (has && i == 0) {
                row.setStyle("-fx-background-color: #ffd700; -fx-background-radius: 6;");
                ten.setText("★ " + e.ten());
                ten.setStyle("-fx-font-weight: bold;");
                diemSo.setStyle("-fx-font-weight: bold;");
            }
            box.getChildren().add(row);
        }

        if (!entries.isEmpty()) {
            Entry best = entries.get(0);
            Label lbl = new Label("Cao nhất: " + best.ten() + " (" + best.diemSo() + "đ)");
            lbl.setStyle("-fx-font-weight: bold; -fx-text-fill: #b8860b;");
            box.getChildren().add(lbl);
        }
    }
}