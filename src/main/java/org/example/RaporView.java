package org.example;

import javafx.geometry.Insets;
import javafx.scene.chart.*;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.FileChooser;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class RaporView extends VBox {

    private final Hastane hastane;

    private final Label hastaSayisi = new Label();
    private final Label yatakSayisi = new Label();
    private final Label ortalamaYas = new Label();
    private final Label durum = new Label();

    private final CategoryAxis yasEkseni = new CategoryAxis();
    private final NumberAxis sayiEkseni = new NumberAxis();

    private final BarChart<String, Number> yasGrafigi =
            new BarChart<>(yasEkseni, sayiEkseni);

    private final PieChart kanGrafigi = new PieChart();

    private final Label bosVeri = new Label();

    public RaporView(Hastane hastane) {

        this.hastane = hastane;

        setSpacing(22);
        setPadding(new Insets(24));
        setStyle("-fx-background-color: #F2F7FA;");

        ekranOlustur();
        yenile();
    }

    private void ekranOlustur() {

        Label baslik = etiket(
                "Raporlar ve İstatistikler", "page-title");

        Label aciklama = etiket(
                "Hastane kayıtlarına dayalı istatistiksel analizler.",
                "subtitle");

        VBox baslikAlani = new VBox(6, baslik, aciklama);

        Button yenile = buton("Raporu Yenile");

        yenile.setOnAction(e -> {
            yenile();
            durum.setText("Rapor güncellendi.");
        });

        Button disaAktar = buton("CSV Dışa Aktar");

        disaAktar.setOnAction(e -> raporDisaAktar());

        HBox butonlar = new HBox(12, yenile, disaAktar);

        HBox kartlar = new HBox(16);

        kartlar.getChildren().addAll(
                istatistikKarti("Toplam Hasta", hastaSayisi),
                istatistikKarti("Yatak Kapasitesi", yatakSayisi),
                istatistikKarti("Ortalama Yaş", ortalamaYas)
        );

        yasEkseni.setLabel("Yaş Grubu");
        sayiEkseni.setLabel("Hasta Sayısı");

        yasGrafigi.setLegendVisible(false);
        yasGrafigi.setAnimated(false);
        yasGrafigi.setPrefHeight(320);
        yasGrafigi.setMinWidth(0);

        kanGrafigi.setAnimated(false);
        kanGrafigi.setPrefHeight(320);
        kanGrafigi.setMinWidth(0);

        VBox yasKarti = new VBox(
                12,
                kartBasligi("Hasta Yaş Dağılımı"),
                yasGrafigi
        );

        yasKarti.getStyleClass().add("card");
        yasKarti.setMinWidth(0);
        yasKarti.setMaxWidth(Double.MAX_VALUE);

        VBox kanKarti = new VBox(
                12,
                kartBasligi("Kan Grubu Dağılımı"),
                kanGrafigi
        );

        kanKarti.getStyleClass().add("card");
        kanKarti.setMinWidth(0);
        kanKarti.setMaxWidth(Double.MAX_VALUE);

        HBox grafikler = new HBox(18, yasKarti, kanKarti);

        HBox.setHgrow(yasKarti, Priority.ALWAYS);
        HBox.setHgrow(kanKarti, Priority.ALWAYS);

        bosVeri.setWrapText(true);
        bosVeri.getStyleClass().add("subtitle");

        durum.setWrapText(true);

        getChildren().addAll(
                baslikAlani,
                butonlar,
                kartlar,
                bosVeri,
                grafikler,
                durum
        );
    }

    public void yenile() {

        List<Hasta> hastalar = hastane.getHastalar();

        hastaSayisi.setText(
                String.valueOf(hastalar.size()));

        yatakSayisi.setText(
                String.valueOf(hastane.getYatakKapasitesi()));

        double ortalama = hastalar.stream()
                .mapToInt(Hasta::getYas)
                .average()
                .orElse(0);

        ortalamaYas.setText(
                hastalar.isEmpty()
                        ? "—"
                        : String.format(Locale.ROOT, "%.1f", ortalama)
        );

        bosVeri.setText(hastalar.isEmpty()
                ? "Henüz kayıtlı hasta bulunmuyor."
                : "");

        yasGrafigi.getData().clear();

        XYChart.Series<String, Number> seri =
                new XYChart.Series<>();

        yasDagilimi().forEach((grup, sayi) -> {

            XYChart.Data<String, Number> veri =
                    new XYChart.Data<>(grup, sayi);

            veri.nodeProperty().addListener(
                    (obs, eski, yeni) -> {
                        if (yeni != null) {
                            yeni.setStyle(
                                    "-fx-bar-fill: #0076A8;");
                        }
                    }
            );

            seri.getData().add(veri);
        });

        yasGrafigi.getData().add(seri);

        kanGrafigi.getData().clear();

        kanDagilimi().forEach((grup, sayi) ->
                kanGrafigi.getData().add(
                        new PieChart.Data(grup, sayi)
                )
        );

        kanGrafigi.setVisible(!hastalar.isEmpty());
        kanGrafigi.setManaged(!hastalar.isEmpty());
    }

    private Map<String, Integer> yasDagilimi() {

        Map<String, Integer> gruplar = new LinkedHashMap<>();

        gruplar.put("0-17", 0);
        gruplar.put("18-39", 0);
        gruplar.put("40-64", 0);
        gruplar.put("65+", 0);

        for (Hasta hasta : hastane.getHastalar()) {

            int yas = hasta.getYas();
            String grup;

            if (yas < 18) {
                grup = "0-17";
            } else if (yas < 40) {
                grup = "18-39";
            } else if (yas < 65) {
                grup = "40-64";
            } else {
                grup = "65+";
            }

            gruplar.merge(grup, 1, Integer::sum);
        }

        return gruplar;
    }

    private Map<String, Integer> kanDagilimi() {

        Map<String, Integer> gruplar =
                new LinkedHashMap<>();

        for (Hasta hasta : hastane.getHastalar()) {

            String kan = hasta.getKanGrubu();

            if (kan == null || kan.isBlank()) {
                kan = "Belirtilmedi";
            } else {
                kan = kan.trim().toUpperCase(Locale.ROOT);
            }

            gruplar.merge(kan, 1, Integer::sum);
        }

        return gruplar;
    }

    private void raporDisaAktar() {

        FileChooser secici = new FileChooser();

        secici.setTitle("Raporu Kaydet");

        secici.setInitialFileName("DC_MEDICA_Rapor.csv");

        secici.getExtensionFilters().add(
                new FileChooser.ExtensionFilter(
                        "CSV Dosyası", "*.csv")
        );

        File dosya = secici.showSaveDialog(
                getScene().getWindow());

        if (dosya == null) {
            return;
        }

        StringBuilder rapor = new StringBuilder();

        rapor.append("\uFEFF");
        rapor.append("DC MEDICA RAPORU\n");

        rapor.append("Toplam Hasta;")
                .append(hastane.getToplamHastaSayisi())
                .append("\n");

        rapor.append("Yatak Kapasitesi;")
                .append(hastane.getYatakKapasitesi())
                .append("\n\n");

        rapor.append("Yaş Grubu;Hasta Sayısı\n");

        yasDagilimi().forEach((grup, sayi) ->
                rapor.append(grup).append(";")
                        .append(sayi).append("\n"));

        rapor.append("\nKan Grubu;Hasta Sayısı\n");

        kanDagilimi().forEach((grup, sayi) ->
                rapor.append("\"")
                        .append(grup.replace("\"", "\"\""))
                        .append("\";")
                        .append(sayi)
                        .append("\n"));

        try {

            Files.writeString(
                    dosya.toPath(),
                    rapor.toString(),
                    StandardCharsets.UTF_8
            );

            durum.setText("Rapor başarıyla kaydedildi.");

        } catch (IOException e) {

            durum.setText("Rapor kaydedilemedi: " + e.getMessage());
        }
    }

    private VBox istatistikKarti(String baslik, Label deger) {

        deger.getStyleClass().add("card-value");

        VBox kart = new VBox(
                12, etiket(baslik, "card-title"), deger);

        kart.getStyleClass().add("card");
        kart.setMinWidth(0);
        kart.setMaxWidth(Double.MAX_VALUE);

        HBox.setHgrow(kart, Priority.ALWAYS);

        return kart;
    }

    private Label kartBasligi(String metin) {

        Label label = new Label(metin);

        label.setStyle(
                "-fx-font-size: 20px;"
                        + "-fx-font-weight: bold;"
                        + "-fx-text-fill: #103653;");

        return label;
    }

    private Label etiket(String metin, String stil) {

        Label label = new Label(metin);
        label.getStyleClass().add(stil);

        return label;
    }

    private Button buton(String metin) {

        Button button = new Button(metin);
        button.getStyleClass().add("primary-button");

        return button;
    }
}