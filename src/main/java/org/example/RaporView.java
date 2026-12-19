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
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.DayOfWeek;
import java.time.temporal.TemporalAdjusters;

public class RaporView extends VBox {

    private final Hastane hastane;
    private final AcilServis acilServis;

    private final Label acilKayitSayisi = new Label();
    private final Label bekleyenHastaSayisi = new Label();
    private final Label tedavidekiHastaSayisi = new Label();
    private final Label tamamlananHastaSayisi = new Label();
    private final Label iptalKayitSayisi = new Label();

    private final PieChart acilDurumGrafigi = new PieChart();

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

    private final ComboBox<String> donemSecimi = new ComboBox<>();
    private final DatePicker baslangicTarihi = new DatePicker();
    private final DatePicker bitisTarihi = new DatePicker();

    private List<Hasta> filtreliHastalar = List.of();
    private LocalDate filtreBaslangic;
    private LocalDate filtreBitis;

    public RaporView(Hastane hastane, AcilServis acilServis) {

        this.hastane = hastane;
        this.acilServis = acilServis;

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
        kanGrafigi.setPrefHeight(360);
        kanGrafigi.setLabelsVisible(false);
        kanGrafigi.setLegendVisible(true);
        kanGrafigi.setLegendSide(javafx.geometry.Side.BOTTOM);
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

        Label acilBaslik = etiket(
                "Acil Servis İstatistikleri", "page-title");

        HBox acilKartlar1 = new HBox(16,
                istatistikKarti("Toplam Acil Kayıt", acilKayitSayisi),
                istatistikKarti("Bekleyen Hasta", bekleyenHastaSayisi),
                istatistikKarti("Tedavideki Hasta", tedavidekiHastaSayisi)
        );

        HBox acilKartlar2 = new HBox(16,
                istatistikKarti("Tamamlanan Tedavi", tamamlananHastaSayisi),
                istatistikKarti("İptal Edilen Kayıt", iptalKayitSayisi)
        );

        acilDurumGrafigi.setAnimated(false);
        acilDurumGrafigi.setPrefHeight(340);
        acilDurumGrafigi.setLegendVisible(true);

        VBox acilGrafikKarti = new VBox(
                12,
                kartBasligi("Acil Servis Durum Dağılımı"),
                acilDurumGrafigi
        );

        acilGrafikKarti.getStyleClass().add("card");

        bosVeri.setWrapText(true);
        bosVeri.getStyleClass().add("subtitle");

        durum.setWrapText(true);

        getChildren().addAll(
                baslikAlani,
                butonlar,
                filtreAlaniOlustur(),
                kartlar,
                bosVeri,
                grafikler,
                new Separator(),
                acilBaslik,
                acilKartlar1,
                acilKartlar2,
                acilGrafikKarti,
                durum
        );
    }

    private HBox filtreAlaniOlustur() {

        donemSecimi.getItems().addAll(
                "Tüm Zamanlar",
                "Günlük",
                "Haftalık",
                "Aylık",
                "Yıllık",
                "Özel Tarih Aralığı"
        );

        donemSecimi.setValue("Tüm Zamanlar");
        donemSecimi.setPrefWidth(190);

        baslangicTarihi.setPromptText("Başlangıç tarihi");
        bitisTarihi.setPromptText("Bitiş tarihi");

        baslangicTarihi.setPrefWidth(155);
        bitisTarihi.setPrefWidth(155);
        baslangicTarihi.setEditable(false);
        bitisTarihi.setEditable(false);

        Button uygula = buton("Filtreyi Uygula");

        uygula.setOnAction(e -> {
            try {
                yenile();
                durum.setText("Seçilen tarih aralığı uygulandı.");
            } catch (IllegalArgumentException hata) {
                new Alert(
                        Alert.AlertType.WARNING,
                        hata.getMessage()
                ).showAndWait();
            }
        });

        donemSecimi.valueProperty().addListener(
                (observable, eskiDeger, yeniDeger) ->
                        tarihSecicileriGuncelle()
        );

        tarihSecicileriGuncelle();

        HBox alan = new HBox(
                12,
                new Label("Rapor Dönemi:"),
                donemSecimi,
                baslangicTarihi,
                bitisTarihi,
                uygula
        );

        alan.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
        alan.setPadding(new Insets(12));
        alan.setStyle(
                "-fx-background-color: white;"
                + "-fx-background-radius: 12;"
        );

        return alan;
    }

    private void tarihSecicileriGuncelle() {

        boolean ozel = "Özel Tarih Aralığı".equals(
                donemSecimi.getValue()
        );

        baslangicTarihi.setDisable(!ozel);
        bitisTarihi.setDisable(!ozel);

        if (!ozel) {
            baslangicTarihi.setValue(null);
            bitisTarihi.setValue(null);
        }
    }

    private void tarihAraliginiBelirle() {

        LocalDate bugun = LocalDate.now();
        String secim = donemSecimi.getValue();

        filtreBaslangic = null;
        filtreBitis = null;

        if ("Günlük".equals(secim)) {
            filtreBaslangic = bugun;
            filtreBitis = bugun;

        } else if ("Haftalık".equals(secim)) {
            filtreBaslangic =
                    bugun.with(DayOfWeek.MONDAY);
            filtreBitis =
                    bugun.with(DayOfWeek.SUNDAY);

        } else if ("Aylık".equals(secim)) {
            filtreBaslangic =
                    bugun.withDayOfMonth(1);
            filtreBitis =
                    bugun.with(TemporalAdjusters.lastDayOfMonth());

        } else if ("Yıllık".equals(secim)) {
            filtreBaslangic =
                    bugun.withDayOfYear(1);
            filtreBitis =
                    bugun.with(TemporalAdjusters.lastDayOfYear());

        } else if ("Özel Tarih Aralığı".equals(secim)) {

            filtreBaslangic = baslangicTarihi.getValue();
            filtreBitis = bitisTarihi.getValue();

            if (filtreBaslangic == null || filtreBitis == null) {
                throw new IllegalArgumentException(
                        "Başlangıç ve bitiş tarihlerini seçmelisiniz."
                );
            }

            if (filtreBaslangic.isAfter(filtreBitis)) {
                throw new IllegalArgumentException(
                        "Başlangıç tarihi bitiş tarihinden sonra olamaz."
                );
            }
        }
    }

    private boolean tarihAraliginda(LocalDate tarih) {

        if (filtreBaslangic == null || filtreBitis == null) {
            return true;
        }

        return !tarih.isBefore(filtreBaslangic)
                && !tarih.isAfter(filtreBitis);
    }

    private List<AcilKayit> filtreliAcilKayitlar() {

        return acilServis.getKayitlar().stream()
                .filter(kayit -> tarihAraliginda(
                        kayit.getKayitZamani().toLocalDate()))
                .toList();
    }

    public void yenile() {

        tarihAraliginiBelirle();

        filtreliHastalar = hastane.getHastalar().stream()
                .filter(hasta -> tarihAraliginda(
                        hasta.getKayitTarihi().toLocalDate()))
                .toList();

        List<Hasta> hastalar = filtreliHastalar;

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

        acilIstatistikleriniYenile();
    }

    private void acilIstatistikleriniYenile() {

        List<AcilKayit> kayitlar = filtreliAcilKayitlar();

        int toplam = kayitlar.size();
        int bekleyen = (int) kayitlar.stream()
                .filter(k -> k.getDurum() == AcilKayit.Durum.BEKLIYOR)
                .count();
        int tedavide = (int) kayitlar.stream()
                .filter(k -> k.getDurum() == AcilKayit.Durum.TEDAVIDE)
                .count();
        int tamamlanan = (int) kayitlar.stream()
                .filter(k -> k.getDurum() == AcilKayit.Durum.TAMAMLANDI)
                .count();
        int iptal = (int) kayitlar.stream()
                .filter(k -> k.getDurum() == AcilKayit.Durum.IPTAL)
                .count();

        acilKayitSayisi.setText(String.valueOf(toplam));
        bekleyenHastaSayisi.setText(String.valueOf(bekleyen));
        tedavidekiHastaSayisi.setText(String.valueOf(tedavide));
        tamamlananHastaSayisi.setText(String.valueOf(tamamlanan));
        iptalKayitSayisi.setText(String.valueOf(iptal));

        acilDurumGrafigi.getData().clear();

        if (toplam == 0) {
            acilDurumGrafigi.setTitle("Henüz acil servis kaydı yok");
            return;
        }

        acilDurumGrafigi.setTitle("");

        acilDurumGrafigi.getData().addAll(
                new PieChart.Data("Bekleyen", bekleyen),
                new PieChart.Data("Tedavide", tedavide),
                new PieChart.Data("Tamamlanan", tamamlanan),
                new PieChart.Data("İptal Edilen", iptal)
        );
    }

    private Map<String, Integer> yasDagilimi() {

        Map<String, Integer> gruplar = new LinkedHashMap<>();

        gruplar.put("0-17", 0);
        gruplar.put("18-39", 0);
        gruplar.put("40-64", 0);
        gruplar.put("65+", 0);

        for (Hasta hasta : filtreliHastalar) {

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

        for (Hasta hasta : filtreliHastalar) {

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
        rapor.append("DC MEDICA HASTANE RAPORU\n");
        rapor.append("Rapor Tarihi;")
                .append(java.time.LocalDate.now()
                        .format(java.time.format.DateTimeFormatter
                                .ofPattern("dd.MM.yyyy")))
                .append("\n");

        rapor.append("Seçilen Dönem;")
                .append(filtreBaslangic == null
                        ? "Tüm Zamanlar"
                        : filtreBaslangic + " - " + filtreBitis)
                .append("\n");

        rapor.append("Hastane Toplam Hasta;")
                .append(hastane.getToplamHastaSayisi())
                .append("\n");

        rapor.append("Filtrelenmiş Hasta;")
                .append(filtreliHastalar.size())
                .append("\n");

        rapor.append("Yatak Kapasitesi;")
                .append(hastane.getYatakKapasitesi())
                .append("\n");

        double ortalamaYasDegeri = filtreliHastalar
                .stream()
                .mapToInt(Hasta::getYas)
                .average()
                .orElse(0);

        rapor.append("Ortalama Yaş;")
                .append(filtreliHastalar.isEmpty()
                        ? "Veri yok"
                        : String.format(
                                Locale.forLanguageTag("tr-TR"),
                                "%.1f", ortalamaYasDegeri))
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

        rapor.append("\nAcil Servis İstatistikleri;Sayı\n");

        rapor.append("Toplam Acil Kayıt;")
                .append(filtreliAcilKayitlar().size())
                .append("\n");

        rapor.append("Bekleyen Hasta;")
                .append(filtreliAcilKayitlar().stream().filter(k -> k.getDurum() == AcilKayit.Durum.BEKLIYOR).count())
                .append("\n");

        rapor.append("Tedavideki Hasta;")
                .append(filtreliAcilKayitlar().stream().filter(k -> k.getDurum() == AcilKayit.Durum.TEDAVIDE).count())
                .append("\n");

        rapor.append("Tamamlanan Tedavi;")
                .append(filtreliAcilKayitlar().stream().filter(k -> k.getDurum() == AcilKayit.Durum.TAMAMLANDI).count())
                .append("\n");

        rapor.append("İptal Edilen Kayıt;")
                .append(filtreliAcilKayitlar().stream()
                        .filter(k -> k.getDurum() == AcilKayit.Durum.IPTAL)
                        .count())
                .append("\n");

        rapor.append("\\nAcil Servis Kayıt Detayları\\n");
        rapor.append("Kayıt No;Hasta No;Hasta Adı Soyadı;")
                .append("Şikayet;Öncelik;Durum;Kayıt Tarihi\\n");

        java.time.format.DateTimeFormatter tarihFormat =
                java.time.format.DateTimeFormatter
                        .ofPattern("dd.MM.yyyy HH:mm");

        for (AcilKayit kayit : filtreliAcilKayitlar()) {

            Hasta hasta = kayit.getHasta();

            rapor.append(csvAlan(kayit.getKayitNo())).append(";")
                    .append(csvAlan(hasta.getHastaNo())).append(";")
                    .append(csvAlan(hasta.getAdSoyad())).append(";")
                    .append(csvAlan(kayit.getSikayet())).append(";")
                    .append(kayit.getOncelik()).append(";")
                    .append(kayit.getDurum()).append(";")
                    .append(kayit.getKayitZamani().format(tarihFormat))
                    .append("\\n");
        }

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

    private String csvAlan(String deger) {
        if (deger == null) {
            return "\"\"";
        }

        return "\"" + deger.replace("\"", "\"\"") + "\"";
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