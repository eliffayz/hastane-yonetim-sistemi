package org.example;

import javafx.animation.FadeTransition;
import javafx.animation.Interpolator;
import javafx.animation.Transition;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.scene.shape.Arc;
import javafx.scene.shape.ArcType;
import javafx.scene.shape.Circle;
import javafx.scene.shape.StrokeLineCap;
import javafx.util.Duration;

/** Yalnızca görüntü katmanı: hesaplanan değerler ve kayıtlar değiştirilmez. */
final class ZeynepGorselEfektler {
    private ZeynepGorselEfektler() {}

    // Asıl etiket rapor dışa aktarımlarında kullanılır; animasyon ayrı etikettedir.
    static Label sayac(Label kaynak) {
        Label gorunen = new Label(kaynak.getText());
        gorunen.styleProperty().bind(kaynak.styleProperty());
        gorunen.wrapTextProperty().bind(kaynak.wrapTextProperty());
        gorunen.setMinWidth(0);
        gorunen.setMaxWidth(Double.MAX_VALUE);
        final Transition[] animasyon = new Transition[1];

        Runnable yenile = () -> {
            if (animasyon[0] != null) animasyon[0].stop();
            String hedef = kaynak.getText();
            if (gorunen.getScene() == null || hedef == null || !hedef.matches("[0-9]+")) {
                gorunen.setText(hedef);
                return;
            }
            try {
                long son = Long.parseLong(hedef);
                long ilk = gorunen.getText() != null && gorunen.getText().matches("[0-9]+")
                        ? Long.parseLong(gorunen.getText()) : 0;
                if (ilk == son) {
                    gorunen.setText(hedef);
                    return;
                }
                Transition gecis = new Transition() {
                    { setCycleDuration(Duration.millis(420)); setInterpolator(Interpolator.EASE_OUT); }
                    @Override protected void interpolate(double oran) {
                        gorunen.setText(Long.toString(Math.round(ilk + (son - (double) ilk) * oran)));
                    }
                };
                gecis.setOnFinished(e -> gorunen.setText(hedef));
                animasyon[0] = gecis;
                gecis.play();
            } catch (NumberFormatException e) {
                gorunen.setText(hedef);
            }
        };
        kaynak.textProperty().addListener((obs, eski, yeni) -> yenile.run());
        gorunen.sceneProperty().addListener((obs, eski, yeni) -> {
            if (yeni == null) {
                if (animasyon[0] != null) animasyon[0].stop();
                gorunen.setText(kaynak.getText());
            } else {
                String hedef = kaynak.getText();
                if (hedef != null && hedef.matches("[0-9]+")) gorunen.setText("0");
                yenile.run();
            }
        });
        return gorunen;
    }

    static StackPane dolulukHalkasi(Label kaynak, String renk) {
        Circle iz = new Circle(17);
        iz.setFill(Color.TRANSPARENT);
        iz.setStroke(Color.web("#DCE7EE"));
        iz.setStrokeWidth(5);

        Arc dolu = new Arc(0, 0, 17, 17, 90, 0);
        dolu.setType(ArcType.OPEN);
        dolu.setFill(Color.TRANSPARENT);
        dolu.setStroke(Color.web(renk));
        dolu.setStrokeWidth(5);
        dolu.setStrokeLineCap(StrokeLineCap.ROUND);
        // Group içindeki geometrilerin merkezi aynı kalır; kısmi yay kaymaz.
        javafx.scene.Group grup = new javafx.scene.Group(iz, dolu);
        StackPane halka = new StackPane(grup);
        halka.setMinSize(44, 44);
        halka.setPrefSize(44, 44);
        halka.setMaxSize(44, 44);
        halka.setMouseTransparent(true);
        Runnable yenile = () -> {
            double yuzde = 0;
            try {
                yuzde = Double.parseDouble(kaynak.getText().replace("%", "").replace(",", ".").trim());
            } catch (RuntimeException ignored) { }
            double oran = Math.max(0, Math.min(100, yuzde));
            dolu.setLength(-3.6 * oran);
            dolu.setVisible(oran > 0);
        };
        kaynak.textProperty().addListener((obs, eski, yeni) -> yenile.run());
        yenile.run();
        return halka;
    }

    static void yumusakGiris(Node node) {
        FadeTransition gecis = new FadeTransition(Duration.millis(360), node);
        gecis.setFromValue(0.35);
        gecis.setToValue(1.0);
        gecis.setInterpolator(Interpolator.EASE_OUT);
        node.sceneProperty().addListener((obs, eski, yeni) -> {
            gecis.stop();
            node.setOpacity(1);
            if (yeni != null) gecis.playFromStart();
        });
    }

    static String cubukGecisi(String renk, boolean yatay) {
        Color acik = Color.web(renk).interpolate(Color.WHITE, 0.15);
        String hex = String.format("#%02X%02X%02X",
                (int)Math.round(acik.getRed() * 255),
                (int)Math.round(acik.getGreen() * 255),
                (int)Math.round(acik.getBlue() * 255));
        return "linear-gradient(to " + (yatay ? "right" : "bottom")
                + ", " + hex + ", " + renk + ")";
    }
}
