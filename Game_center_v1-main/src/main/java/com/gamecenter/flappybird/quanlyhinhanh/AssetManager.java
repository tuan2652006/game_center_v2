
package com.gamecenter.flappybird.quanlyhinhanh;

import javafx.scene.image.Image;
import java.util.Objects;

public final class AssetManager {

    private static final String RESOURCE_PATH =
            "/com/gamecenter/flappybird/";

    public static final Image[] BIRD_FRAMES = {
            loadImage("bird_0.png"),
            loadImage("bird_1.png"),
            loadImage("bird_2.png")
    };

    public static final Image PIPE_TOP = loadImage("pipe_top.png");
    public static final Image PIPE_BOTTOM = loadImage("pipe_bottom.png");

    public static final Image GROUND = loadImage("ground.png");

    private static Image loadImage(String name) {
        return new Image(Objects.requireNonNull(
                AssetManager.class.getResource(RESOURCE_PATH + name),
                "Không tìm thấy ảnh: " + name
        ).toExternalForm());
    }

    private AssetManager() {
    }
}
