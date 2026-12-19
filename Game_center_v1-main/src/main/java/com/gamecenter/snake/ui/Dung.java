package com.gamecenter.snake.ui;

import javafx.scene.control.Button;

public class Dung {
    private final Button dungButton;
    private boolean dangTamDung = false;

    public Dung(Button dungButton, Runnable onTamDung, Runnable onTiepTuc) {
        this.dungButton = dungButton;
        this.dungButton.setDisable(true);
        this.dungButton.setText("Tạm dừng");

        this.dungButton.setOnAction(event -> {
            if (!dangTamDung) {
                dangTamDung = true;
                this.dungButton.setText("Tiếp tục");
                if (onTamDung != null) onTamDung.run();
            } else {
                dangTamDung = false;
                this.dungButton.setText("Tạm dừng");
                if (onTiepTuc != null) onTiepTuc.run();
            }
            // Trả lại focus về màn hình chính để phím mũi tên / WASD điều khiển rắn không bị kẹt
            if (this.dungButton.getScene() != null) {
                this.dungButton.getScene().getRoot().requestFocus();
            }
        });
    }

    // Gọi khi người chơi bấm nút Bắt đầu
    public void kichHoat() {
        dangTamDung = false;
        dungButton.setText("Tạm dừng");
        dungButton.setDisable(false);
    }

    // Gọi khi Game Over hoặc kết thúc ván
    public void datLai() {
        dangTamDung = false;
        dungButton.setText("Tạm dừng");
        dungButton.setDisable(true);
    }

    public boolean isDangTamDung() {
        return dangTamDung;
    }
}