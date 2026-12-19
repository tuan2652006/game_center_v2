
module com.gamecenter {
    requires javafx.controls;
    requires javafx.fxml;
    requires java.net.http;

    opens com.gamecenter.menu to javafx.fxml;
    opens com.gamecenter.covua.ui to javafx.fxml;
    opens com.gamecenter.caro to javafx.fxml;
    opens com.gamecenter.cotuong to javafx.fxml;
    opens com.gamecenter.flappybird.tuongtac to javafx.fxml;
    opens com.gamecenter.snake to javafx.fxml;
    exports com.gamecenter;
}
