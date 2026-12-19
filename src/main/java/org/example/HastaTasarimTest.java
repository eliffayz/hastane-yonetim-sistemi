package org.example;

import javafx.application.Platform;
import javafx.scene.Scene;
import javafx.stage.Stage;

public class HastaTasarimTest {

    public static void main(String[] args) {

        Platform.startup(() -> {

            Stage stage = new Stage();

            HastaYonetimTasarimi panel =
                    new HastaYonetimTasarimi();

            Scene scene = new Scene(panel, 1250, 850);

            stage.setTitle("DC MEDICA | Hasta Yönetimi");
            stage.setScene(scene);
            stage.show();
        });
    }
}