package org.example;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.geometry.Side;
import javafx.print.PrinterJob;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.transform.Scale;
import javafx.scene.chart.*;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.FileChooser;
import java.io.FileInputStream;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType0Font;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.TreeMap;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.TreeMap;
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
    private final VBox kanAciklama = new VBox(8);
    private final VBox acilAciklama = new VBox(8);
    private final FlowPane yatakAciklama = new FlowPane(18, 10);
    private final Label finansTahsilat = new Label("—");
    private final Label finansBugun = new Label("—");
    private final Label finansBekleyen = new Label("—");
    private final Label finansIslemSayisi = new Label("—");

    private final CategoryAxis finansTarihEkseni =
            new CategoryAxis();

    private final NumberAxis finansTutarEkseni =
            new NumberAxis();

    private final LineChart<String, Number> finansTrendGrafigi =
            new LineChart<>(finansTarihEkseni, finansTutarEkseni);

    private final PieChart finansYontemGrafigi =
            new PieChart();


    private final Label hastaSayisi = new Label();
    private final Label yatakSayisi = new Label();
    private final Label doluYatak = new Label();
    private final Label bosYatak = new Label();
    private final Label yatakDoluluk = new Label();
    private final Label yatakHizmetDisi = new Label();

    private final NumberAxis yatakSayiEkseni = new NumberAxis();
    private final CategoryAxis yatakBirimEkseni = new CategoryAxis();

    private final StackedBarChart<Number, String> yatakGrafigi =
            new StackedBarChart<>(yatakSayiEkseni, yatakBirimEkseni);
    private final Label ortalamaYas = new Label();
    private final Label durum = new Label();
    private final Label donemBilgisi = new Label();
    private final Label bugunkuKayit = new Label();
    private final Label enYogunAy = new Label();
    private final VBox yasYuzdeAlani = new VBox(10);
    private final Label tamamlanmaOrani = new Label();
    private final CheckBox detayliCsv = new CheckBox("Acil kayıt detaylarını CSV’ye ekle");
    private final CategoryAxis trendEkseni = new CategoryAxis();
    private final NumberAxis trendSayiEkseni = new NumberAxis();
    private final LineChart<String, Number> trendGrafigi =
            new LineChart<>(trendEkseni, trendSayiEkseni);
    private final CategoryAxis oncelikEkseni = new CategoryAxis();
    private final NumberAxis oncelikSayiEkseni = new NumberAxis();
    private final BarChart<String, Number> oncelikGrafigi =
            new BarChart<>(oncelikEkseni, oncelikSayiEkseni);
    private Map<String, Integer> trendVerileri = new LinkedHashMap<>();
    private List<AcilKayit> aktifAcilKayitlar = List.of();
    private static final String NAVY = "#103653";
    private static final String GOLD = "#B18B45";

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

        setSpacing(14);
        setPadding(new Insets(16));
        setMinWidth(0);
        setStyle("-fx-background-color: #F8F6F2;");
        ekranOlustur();
        yenile();
        sceneProperty().addListener((obs, eski, yeni) -> {
            if (yeni != null) javafx.application.Platform.runLater(() -> {
                if (getScene() == yeni) yenile();
            });
        });
    }


    private void ekranOlustur() {
        Label marka = new Label("DC MEDICA");
        marka.setStyle(
                "-fx-font-size: 15px;" +
                        "-fx-font-weight: bold;" +
                        "-fx-text-fill: #9ADBD9;"
        );

        Label baslik = new Label("Raporlar ve İstatistikler");
        baslik.setWrapText(true);
        baslik.setStyle(
                "-fx-font-family: 'Georgia';" +
                        "-fx-font-size: 34px;" +
                        "-fx-text-fill: white;"
        );

        Label altBaslik = new Label(
                "Hasta, yatak, acil servis ve finans analizleri"
        );

        altBaslik.setWrapText(true);
        altBaslik.setStyle(
                "-fx-font-size: 15px;" +
                        "-fx-text-fill: #D6EBF4;"
        );

        VBox solAlan = new VBox(12, marka, baslik, altBaslik);
        solAlan.setAlignment(Pos.CENTER_LEFT);
        solAlan.setPadding(new Insets(30));
        solAlan.setMinWidth(0);

        solAlan.setStyle(
                "-fx-background-color: #102B42;" +
                        "-fx-background-radius: 14 0 0 14;"
        );

        StackPane sagAlan = new StackPane();
        sagAlan.setMinWidth(0);
        sagAlan.setMinHeight(205);

        var resimYolu = getClass().getResource(
                "/images/hastane.png"
        );

        if (resimYolu != null) {

            javafx.scene.image.Image resim =
                    new javafx.scene.image.Image(
                            resimYolu.toExternalForm()
                    );

            BackgroundImage arkaPlan = new BackgroundImage(
                    resim,
                    BackgroundRepeat.NO_REPEAT,
                    BackgroundRepeat.NO_REPEAT,
                    BackgroundPosition.CENTER,
                    new BackgroundSize(
                            100, 100,
                            true, true,
                            false, true
                    )
            );

            sagAlan.setBackground(new Background(arkaPlan));

        } else {
            sagAlan.setStyle(
                    "-fx-background-color: #168B8B;"
            );
        }

        GridPane baslikAlani = new GridPane();

        ColumnConstraints solSutun = new ColumnConstraints();
        solSutun.setPercentWidth(54);

        ColumnConstraints sagSutun = new ColumnConstraints();
        sagSutun.setPercentWidth(46);

        baslikAlani.getColumnConstraints().addAll(
                solSutun, sagSutun
        );

        baslikAlani.add(solAlan, 0, 0);
        baslikAlani.add(sagAlan, 1, 0);

        baslikAlani.setMinHeight(205);

        javafx.scene.shape.Rectangle klip =
                new javafx.scene.shape.Rectangle();

        klip.widthProperty().bind(baslikAlani.widthProperty());
        klip.heightProperty().bind(baslikAlani.heightProperty());
        klip.setArcWidth(28);
        klip.setArcHeight(28);

        baslikAlani.setClip(klip);

        VBox filtreKarti = filtreAlaniOlustur();
        GridPane kartlar = kartIzgarasi(4,
                istatistikKarti("Seçili Dönem Hasta", hastaSayisi,
                        "Kayıt tarihine göre", "#0076A8"),

                istatistikKarti("Ortalama Yaş", ortalamaYas,
                        "Seçili hasta kayıtları", GOLD),

                istatistikKarti("Bugünkü Kayıt", bugunkuKayit,
                        "Tüm hastane, bugün", "#16805D"),

                istatistikKarti("En Yoğun Ay", enYogunAy,
                        "Seçili dönemde en fazla kayıt", "#087FA5")
        );
        yasEkseni.setLabel("Yaş Grubu");
        sayiEkseni.setLabel("Hasta sayısı");
        cubukAyarla(yasGrafigi, sayiEkseni);
        pastaAyarla(kanGrafigi);

        trendGrafigi.setLegendVisible(false);
        trendGrafigi.setAnimated(false);
        trendGrafigi.setCreateSymbols(true);
        trendGrafigi.setPrefHeight(235);
        trendGrafigi.setMinWidth(0);
        trendSayiEkseni.setForceZeroInRange(true);
        trendSayiEkseni.setMinorTickVisible(false);
        trendSayiEkseni.setTickUnit(1);
        trendSayiEkseni.setLabel("Hasta kaydı");
        VBox trendKart = grafikKarti("Hasta Kayıt Trendi", "Kayıt tarihine göre hasta sayısındaki değişim", trendGrafigi);

        GridPane grafikler = kartIzgarasi(2,
                grafikKarti("Hasta Yaş Dağılımı",
                        "Yaş gruplarına göre hasta sayısı", yasGrafigi),
                grafikKarti("Kan Grubu Dağılımı",
                        "Kayıtlı kan grupları", kanGrafigi));


        // ACİL SERVİS KARTLARI
        HBox acilBaslik =
                raporBolumBasligi("Acil Servis İstatistikleri");

        GridPane acilKartlar = kartIzgarasi(3,
                istatistikKarti("Toplam Acil Kayıt", acilKayitSayisi, "Seçili dönem", NAVY),
                istatistikKarti("Bekleyen", bekleyenHastaSayisi, "Bekleyen kayıtlar", GOLD),
                istatistikKarti("Tedavide", tedavidekiHastaSayisi, "Aktif tedavide", "#0076A8"),
                istatistikKarti("Tamamlanan", tamamlananHastaSayisi, "Tedavi tamamlandı", "#16805D"),
                istatistikKarti("İptal Edilen", iptalKayitSayisi, "İptal kayıtları", "#60788B"),
                istatistikKarti("Tamamlanma Oranı", tamamlanmaOrani, "Tamamlanan / tüm acil kayıtlar", "#16805D")
        );

        pastaAyarla(acilDurumGrafigi);

        oncelikEkseni.setLabel("Öncelik");
        oncelikSayiEkseni.setLabel("Kayıt sayısı");
        cubukAyarla(oncelikGrafigi, oncelikSayiEkseni);

        GridPane acilGrafikler = kartIzgarasi(2,
                grafikKarti("Acil Servis Öncelik Dağılımı",
                        "Kayıtların triyaj öncelikleri", oncelikGrafigi),
                grafikKarti("Acil Servis Durum Dağılımı",
                        "Mevcut kayıt durumları", acilDurumGrafigi)
        );

        // YATAK KAPASİTESİ KARTLARI
        GridPane yatakKartlar = kartIzgarasi(4,
                istatistikKarti("Dolu Yatak", doluYatak,
                        "Güncel yatak durumu", NAVY),
                istatistikKarti("Boş Yatak", bosYatak,
                        "Atanabilir yataklar", "#16805D"),
                istatistikKarti("Doluluk Oranı", yatakDoluluk,
                        "Güncel kapasite kullanımı", GOLD),
                istatistikKarti("Hizmet Dışı", yatakHizmetDisi,
                        "Temizlik ve bakım", "#60788B")
        );

        yatakGrafigi.setAnimated(false);
        yatakGrafigi.setMinWidth(0);
        yatakGrafigi.setLegendVisible(true);
        yatakSayiEkseni.setLabel("Yatak sayısı");
        yatakSayiEkseni.setForceZeroInRange(true);
        yatakSayiEkseni.setMinorTickVisible(false);

        VBox yatakAnalizi = grafikKarti(
                "Birim Bazlı Yatak Kapasitesi",
                "Güncel dolu ve boş yataklar — tarih filtresinden bağımsızdır.",
                yatakGrafigi
        );

        // BOŞ VERİ VE DURUM MESAJLARI
        bosVeri.setWrapText(true);
        bosVeri.getStyleClass().add("subtitle");
        bosVeri.managedProperty().bind(bosVeri.visibleProperty());
        bosVeri.visibleProperty().bind(
                bosVeri.textProperty().isNotEmpty()
        );

        durum.setWrapText(true);
        durum.setStyle("-fx-text-fill: #103653; -fx-font-weight: bold;");
        durum.setPadding(new Insets(6));

        // 1. HASTA ANALİZLERİ

        VBox yasYuzdeKarti = new VBox(
                14,
                kartBasligi("Yaş Grubu Oranları"),
                yasYuzdeAlani
        );

        kartTasarimi(yasYuzdeKarti);

        VBox hastaBolumu = new VBox(14,
                raporBolumBasligi("Hasta İstatistikleri"),
                kartlar,
                bosVeri,
                trendKart,
                grafikler,
                yasYuzdeKarti
        );


        // 2. YATAK KAPASİTESİ
        VBox yatakBolumu = new VBox(14,
                raporBolumBasligi("Yatak ve Birim Kapasitesi"),
                yatakKartlar,
                yatakAnalizi
        );

        // 3. ACİL SERVİS
        VBox acilBolumu = new VBox(14,
                acilBaslik,
                acilKartlar,
                acilGrafikler
        );

        // ANALİZ İÇERİĞİ
        VBox analizIcerik = new VBox(14);
        analizIcerik.setFillWidth(true);
        analizIcerik.getChildren().setAll(hastaBolumu);

        // SEKME BUTONLARI
        Button hastaButon = new Button("Hasta Analizleri");
        Button yatakButon = new Button("Yatak Kapasitesi");
        Button acilButon = new Button("Acil Servis");
        Button finansButon = new Button("Finans ve Gelirler");
        VBox finansBolumu = finansBolumuOlustur();

        List<Button> sekmeler = List.of(
                hastaButon, yatakButon, acilButon, finansButon
        );

        for (Button b : sekmeler) {
            b.setMaxWidth(Double.MAX_VALUE);
            HBox.setHgrow(b, Priority.ALWAYS);
            sekmeStili(b, b == hastaButon);
        }

        HBox analizMenusu = new HBox(
                10, hastaButon, yatakButon,
                acilButon, finansButon
        );

        analizMenusu.setAlignment(Pos.CENTER);
        analizMenusu.setPadding(new Insets(10));
        analizMenusu.setStyle(
                "-fx-background-color: white;" +
                        "-fx-background-radius: 12;" +
                        "-fx-border-color: #DCE7EE;" +
                        "-fx-border-radius: 12;"
        );

        // SEKME GEÇİŞLERİ
        hastaButon.setOnAction(e -> {
            analizIcerik.getChildren().setAll(hastaBolumu);
            sekmeleriGuncelle(sekmeler, hastaButon);
            yenile();
        });

        yatakButon.setOnAction(e -> {
            analizIcerik.getChildren().setAll(yatakBolumu);
            sekmeleriGuncelle(sekmeler, yatakButon);
            yenile();
        });
        acilButon.setOnAction(e -> {
            analizIcerik.getChildren().setAll(acilBolumu);
            sekmeleriGuncelle(sekmeler, acilButon);
            yenile();
        });
        finansButon.setOnAction(e -> {
            analizIcerik.getChildren().setAll(finansBolumu);
            sekmeleriGuncelle(sekmeler, finansButon);
            yenile();
        });

        // ANA EKRAN
        getChildren().setAll(
                baslikAlani,
                filtreKarti,
                analizMenusu,
                analizIcerik,
                durum
        );

    }

    private VBox finansBolumuOlustur() {

        GridPane finansKartlar = kartIzgarasi(4,

                istatistikKarti(
                        "Toplam Tahsilat",
                        finansTahsilat,
                        "Seçili dönemdeki demo ödemeler",
                        NAVY
                ),

                istatistikKarti(
                        "Bugünkü Gelir",
                        finansBugun,
                        "Bugünkü demo tahsilatlar",
                        "#16805D"
                ),

                istatistikKarti(
                        "Bekleyen Ödemeler",
                        finansBekleyen,
                        "Güncel hasta borçları",
                        GOLD
                ),

                istatistikKarti(
                        "Ödeme İşlemi",
                        finansIslemSayisi,
                        "Seçili dönemdeki işlem sayısı",
                        "#087FA5"
                )
        );

        finansTrendGrafigi.setAnimated(false);
        finansTrendGrafigi.setLegendVisible(false);
        finansTrendGrafigi.setCreateSymbols(true);

        finansTarihEkseni.setLabel("Tarih");
        finansTutarEkseni.setLabel("Tutar (TL)");
        finansTutarEkseni.setForceZeroInRange(true);

        finansTrendGrafigi.setTitle(
                "Veri bağlantısı bekleniyor"
        );

        pastaAyarla(finansYontemGrafigi);

        finansYontemGrafigi.setTitle(
                "Veri bağlantısı bekleniyor"
        );

        GridPane finansGrafikler = kartIzgarasi(2,

                grafikKarti(
                        "Gelir Trendi",
                        "Tarihe göre tahsil edilen tutarlar",
                        finansTrendGrafigi
                ),

                grafikKarti(
                        "Ödeme Yöntemleri",
                        "Nakit, POS ve test kartı dağılımı",
                        finansYontemGrafigi
                )
        );

        Label bilgi = new Label(
                "Vezne sistemiyle veri entegrasyonu bekleniyor."
        );

        bilgi.setWrapText(true);
        bilgi.setMaxWidth(Double.MAX_VALUE);
        bilgi.setPadding(new Insets(14));

        bilgi.setStyle(
                "-fx-background-color: #E1F1F7;" +
                        "-fx-background-radius: 10;" +
                        "-fx-text-fill: #103653;" +
                        "-fx-font-weight: bold;"
        );
        Button finansCsv = ikincilButon("Finans CSV Raporu");
        Button finansPdf = ikincilButon("Finans PDF / Yazdır");
        System.out.println("Finans PDF butonuna basıldı!");
        finansCsv.setOnAction(e -> finansCsvSablonuDisaAktar());
        finansPdf.setOnAction(e -> finansRaporSablonuYazdir());

        FlowPane finansIslemleri = new FlowPane(
                10, 10, finansCsv, finansPdf
        );

        finansIslemleri.setAlignment(Pos.CENTER_LEFT);

        return new VBox(
                14,
                raporBolumBasligi("Finans ve Gelir Analizleri"),
                bilgi,
                finansKartlar,
                finansGrafikler,
                finansIslemleri
        );
    }

    private void sekmeStili(Button buton, boolean secili) {

        buton.setWrapText(true);
        buton.setMinHeight(45);

        buton.setStyle(
                "-fx-background-color: " +
                        (secili ? "#168B8B" : "#F0F5F4") + ";" +
                        "-fx-text-fill: " +
                        (secili ? "#FFFFFF" : "#102B42") + ";" +
                        "-fx-font-size: 14px;" +
                        "-fx-font-weight: bold;" +
                        "-fx-background-radius: 10;" +
                        "-fx-padding: 12 18;" +
                        "-fx-cursor: hand;"
        );
    }

    private void sekmeleriGuncelle(
            List<Button> sekmeler, Button secilen) {

        for (Button buton : sekmeler) {
            sekmeStili(buton, buton == secilen);
        }
    }

    private HBox raporBolumBasligi(String metin) {

        Label baslik = new Label(metin);

        baslik.setWrapText(true);

        baslik.setStyle(
                "-fx-font-family: 'Georgia';" +
                        "-fx-font-size: 25px;" +
                        "-fx-text-fill: #102B42;"
        );

        HBox alan = new HBox(12, baslik);

        alan.setAlignment(Pos.CENTER_LEFT);
        alan.setPadding(new Insets(0, 0, 8, 0));

        return alan;
    }

    private GridPane kartIzgarasi(int sutunSayisi, Region... kartlar) {
        GridPane alan = new GridPane();
        alan.setHgap(14);
        alan.setVgap(14);
        Runnable genislikGuncelle = () -> {
            int sutun = getWidth() > 0 && getWidth() < 760
                    ? Math.min(sutunSayisi, getWidth() < 560 ? 1 : 2)
                    : sutunSayisi;
            if (alan.getColumnConstraints().size() == sutun && !alan.getChildren().isEmpty()) return;
            alan.getChildren().clear();
            alan.getColumnConstraints().clear();
            for (int i=0; i<sutun; i++) {
                ColumnConstraints c = new ColumnConstraints();
                c.setPercentWidth(100.0 / sutun);
                c.setMinWidth(0);
                c.setHgrow(Priority.ALWAYS);
                alan.getColumnConstraints().add(c);
            }
            for (int i=0; i<kartlar.length; i++) alan.add(kartlar[i], i%sutun, i/sutun);
        };
        genislikGuncelle.run();
        widthProperty().addListener((obs, eski, yeni) -> genislikGuncelle.run());
        return alan;
    }




    private VBox grafikKarti(
            String baslik, String aciklama, Chart grafik) {

        Label baslikEtiketi = kartBasligi(baslik);
        Label alt = etiket(aciklama, "subtitle");

        alt.setWrapText(true);

        grafik.setPrefHeight(285);
        grafik.setMinHeight(250);
        grafik.setMinWidth(0);
        grafik.setStyle("-fx-background-color: transparent;");
        ZeynepGorselEfektler.yumusakGiris(grafik);

        VBox kart = new VBox(10, baslikEtiketi, alt);

        if (grafik == kanGrafigi || grafik == acilDurumGrafigi) {

            grafik.setLegendVisible(false);

            VBox aciklamaAlani = grafik == kanGrafigi
                    ? kanAciklama : acilAciklama;

            aciklamaAlani.setAlignment(Pos.CENTER_LEFT);
            aciklamaAlani.setPrefWidth(150);
            aciklamaAlani.setMinWidth(135);

            grafik.setMaxWidth(Double.MAX_VALUE);
            HBox.setHgrow(grafik, Priority.ALWAYS);

            HBox grafikAlani = new HBox(
                    12, grafik, aciklamaAlani
            );

            grafikAlani.setAlignment(Pos.CENTER_LEFT);

            kart.getChildren().add(grafikAlani);


        } else if (grafik == yatakGrafigi) {

            yatakGrafigi.setLegendVisible(false);

            yatakAciklama.setAlignment(Pos.CENTER);
            yatakAciklama.setPadding(new Insets(12));

            yatakAciklama.setStyle(
                    "-fx-background-color: #F2F7FA;" +
                            "-fx-background-radius: 10;"
            );

            kart.getChildren().addAll(
                    grafik, yatakAciklama
            );

            VBox.setVgrow(grafik, Priority.ALWAYS);

        } else {

            kart.getChildren().add(grafik);
            VBox.setVgrow(grafik, Priority.ALWAYS);
        }


        kartTasarimi(kart);

        return kart;
    }





    private void sutunDegeriEkle(
            XYChart.Data<String, Number> veri, int sayi) {

        java.util.function.Consumer<Node> etiketEkle = node -> {

            if (node instanceof StackPane sutun) {

                Label deger = new Label(String.valueOf(sayi));

                deger.setStyle(
                        "-fx-font-size: 12px;" +
                                "-fx-font-weight: bold;" +
                                "-fx-text-fill: #103653;"
                );

                deger.setMouseTransparent(true);

                StackPane.setAlignment(deger, Pos.TOP_CENTER);
                deger.setTranslateY(-20);

                sutun.getChildren().add(deger);
            }
        };

        veri.nodeProperty().addListener((obs, eski, yeni) -> {
            if (yeni != null) {
                etiketEkle.accept(yeni);
            }
        });

        if (veri.getNode() != null) {
            etiketEkle.accept(veri.getNode());
        }
    }

    private void cubukAyarla(
            BarChart<String, Number> grafik, NumberAxis eksen) {

        grafik.setLegendVisible(false);
        grafik.setAnimated(false);
        grafik.setPrefHeight(285);
        grafik.setMinHeight(250);
        grafik.setMinWidth(0);
        grafik.setCategoryGap(28);
        grafik.setBarGap(8);
        grafik.setStyle("-fx-background-color: transparent;");

        eksen.setForceZeroInRange(true);
        eksen.setMinorTickVisible(false);
        eksen.setTickLabelFont(
                javafx.scene.text.Font.font("Arial", 11)
        );
    }



    private void pastaAyarla(PieChart grafik) {

        grafik.setAnimated(false);
        grafik.setPrefHeight(285);
        grafik.setMinHeight(250);
        grafik.setMinWidth(0);

        grafik.setLegendVisible(true);
        grafik.setLegendSide(Side.RIGHT);
        grafik.setLabelsVisible(false);

        grafik.setStyle("-fx-background-color: transparent;");
    }



    private VBox filtreAlaniOlustur() {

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
        donemSecimi.setStyle(
                "-fx-background-radius: 9;" +
                        "-fx-border-radius: 9;" +
                        "-fx-border-color: #DCE7EE;" +
                        "-fx-background-color: #F8FBFD;"
        );

        baslangicTarihi.setPromptText("Başlangıç tarihi");
        bitisTarihi.setPromptText("Bitiş tarihi");

        baslangicTarihi.setPrefWidth(165);
        bitisTarihi.setPrefWidth(165);

        baslangicTarihi.setEditable(false);
        bitisTarihi.setEditable(false);

        String alanStili =
                "-fx-background-radius: 9;" +
                        "-fx-border-radius: 9;" +
                        "-fx-border-color: #DCE7EE;" +
                        "-fx-background-color: #F8FBFD;";

        baslangicTarihi.setStyle(alanStili);
        bitisTarihi.setStyle(alanStili);

        Button uygula = buton("Filtreyi Uygula");
        uygula.setOnAction(e -> filtreUygula());

        Button temizle = ikincilButon("Temizle");
        temizle.setOnAction(e -> {
            donemSecimi.setValue("Tüm Zamanlar");
            filtreUygula();
        });

        Button yenile = ikincilButon("Raporu Yenile");
        yenile.setOnAction(e -> {
            yenile();
            durum.setText("Uygulanan dönemin raporu güncellendi.");
        });

        Button csv = ikincilButon("CSV Dışa Aktar");
        csv.setOnAction(e -> raporDisaAktar());

        Button yazdir = ikincilButon("PDF / Yazdır");
        yazdir.setOnAction(e -> raporYazdir());

        donemSecimi.valueProperty().addListener(
                (o, a, b) -> tarihSecicileriGuncelle()
        );

        tarihSecicileriGuncelle();

        Label filtreBaslik = kartBasligi("Rapor Dönemi");

        Label filtreAciklama = new Label(
                "Raporlamak istediğiniz tarih aralığını seçerek verileri filtreleyin."
        );

        filtreAciklama.setWrapText(true);
        filtreAciklama.setStyle(
                "-fx-text-fill: #718797;" +
                        "-fx-font-size: 12px;"
        );

        FlowPane secimler = new FlowPane(
                10, 10,
                donemSecimi,
                baslangicTarihi,
                bitisTarihi,
                uygula,
                temizle
        );

        secimler.setAlignment(Pos.CENTER_LEFT);

        FlowPane islemler = new FlowPane(
                10, 10,
                yenile,
                csv,
                yazdir,
                detayliCsv
        );

        islemler.setAlignment(Pos.CENTER_LEFT);

        donemBilgisi.setStyle(
                "-fx-text-fill: #087FA5;" +
                        "-fx-font-weight: bold;" +
                        "-fx-font-size: 12px;"
        );

        donemBilgisi.setWrapText(true);
        detayliCsv.setWrapText(true);

        Label islemBaslik = new Label("Rapor İşlemleri");

        islemBaslik.setStyle(
                "-fx-text-fill: #103653;" +
                        "-fx-font-size: 13px;" +
                        "-fx-font-weight: bold;"
        );

        VBox alan = new VBox(
                12,
                filtreBaslik,
                filtreAciklama,
                secimler,
                donemBilgisi,
                new Separator(),
                islemBaslik,
                islemler
        );

        kartTasarimi(alan);

        return alan;
    }

    private void filtreUygula() {
        try {
            tarihAraliginiBelirle();
            yenile();
            durum.setText("Seçilen tarih aralığı uygulandı.");
        } catch (IllegalArgumentException e) {
            new Alert(Alert.AlertType.WARNING, e.getMessage()).showAndWait();
        }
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

        LocalDate baslangic = null;
        LocalDate bitis = null;

        if ("Günlük".equals(secim)) {
            baslangic = bugun;
            bitis = bugun;

        } else if ("Haftalık".equals(secim)) {
            baslangic =
                    bugun.with(DayOfWeek.MONDAY);
            bitis =
                    bugun.with(DayOfWeek.SUNDAY);

        } else if ("Aylık".equals(secim)) {
            baslangic =
                    bugun.withDayOfMonth(1);
            bitis =
                    bugun.with(TemporalAdjusters.lastDayOfMonth());

        } else if ("Yıllık".equals(secim)) {
            baslangic =
                    bugun.withDayOfYear(1);
            bitis =
                    bugun.with(TemporalAdjusters.lastDayOfYear());

        } else if ("Özel Tarih Aralığı".equals(secim)) {

            baslangic = baslangicTarihi.getValue();
            bitis = bitisTarihi.getValue();

            if (baslangic == null || bitis == null) {
                throw new IllegalArgumentException(
                        "Başlangıç ve bitiş tarihlerini seçmelisiniz."
                );
            }

            if (baslangic.isAfter(bitis)) {
                throw new IllegalArgumentException(
                        "Başlangıç tarihi bitiş tarihinden sonra olamaz."
                );
            }
        }
        filtreBaslangic = baslangic;
        filtreBitis = bitis;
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
                .filter(kayit -> kayit.getKayitZamani() != null && tarihAraliginda(
                        kayit.getKayitZamani().toLocalDate()))
                .toList();
    }

    public void yenile() {

        filtreliHastalar = hastane.getHastalar().stream()
                .filter(hasta -> hasta.getKayitTarihi() != null && tarihAraliginda(
                        hasta.getKayitTarihi().toLocalDate()))
                .toList();

        List<Hasta> hastalar = filtreliHastalar;
        aktifAcilKayitlar = filtreliAcilKayitlar();
        donemBilgisi.setText("Uygulanan dönem: " + secilenDonem());
        bugunkuKayit.setText(String.valueOf(hastane.getHastalar().stream()
                .filter(h -> h.getKayitTarihi() != null &&
                        h.getKayitTarihi().toLocalDate().equals(LocalDate.now())).count()));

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
                ? "Seçili dönemde hasta kaydı bulunamadı."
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
                                    "-fx-background-color: " + ZeynepGorselEfektler.cubukGecisi("#168B8B", false) + "; -fx-background-insets: 0; -fx-background-radius: 5 5 0 0;"
                            );
                        }
                    }
            );
            sutunDegeriEkle(veri, sayi);
            seri.getData().add(veri);
        });

        yasGrafigi.getData().add(seri);


        kanGrafigi.getData().clear();
        kanAciklama.getChildren().clear();

        String[] kanRenkleri = {
                "#087FA5",
                "#20B6C5",
                "#103653",
                "#63A6C1",
                "#B18B45",
                "#7C91A3",
                "#A9C7D5",
                "#527D91"
        };

        int renkSirasi = 0;

        for (Map.Entry<String, Integer> kayit
                : kanDagilimi().entrySet()) {

            String grup = kayit.getKey();
            int sayi = kayit.getValue();

            String renk = kanRenkleri[
                    renkSirasi % kanRenkleri.length
                    ];

            renkSirasi++;

            double yuzde = filtreliHastalar.isEmpty()
                    ? 0
                    : 100.0 * sayi / filtreliHastalar.size();

            PieChart.Data veri = new PieChart.Data(grup, sayi);

            veri.nodeProperty().addListener((obs, eski, yeni) -> {
                if (yeni != null) {
                    yeni.setStyle("-fx-pie-color: " + renk + ";");
                }
            });

            kanGrafigi.getData().add(veri);

            if (veri.getNode() != null) {
                veri.getNode().setStyle(
                        "-fx-pie-color: " + renk + ";"
                );
            }

            Region renkKutusu = new Region();

            renkKutusu.setMinSize(11, 11);
            renkKutusu.setMaxSize(11, 11);

            renkKutusu.setStyle(
                    "-fx-background-color: " + renk + ";" +
                            "-fx-background-radius: 3;"
            );

            Label bilgi = new Label(String.format(
                    Locale.forLanguageTag("tr-TR"),
                    "%s: %d hasta (%%%.1f)",
                    grup, sayi, yuzde
            ));

            bilgi.setWrapText(true);

            bilgi.setStyle(
                    "-fx-font-size: 12px;" +
                            "-fx-text-fill: #103653;"
            );

            HBox satir = new HBox(7, renkKutusu, bilgi);
            satir.setAlignment(Pos.CENTER_LEFT);

            kanAciklama.getChildren().add(satir);
        }

        kanGrafigi.setTitle(
                filtreliHastalar.isEmpty()
                        ? "Kayıt bulunamadı" : ""
        );


        pastaAracIpuclari(kanGrafigi);

        trendYenile();
        enYogunAyiHesapla();
        yasYuzdeleriniGuncelle();
        yatakAnaliziniYenile();
        acilIstatistikleriniYenile();
        finansAnaliziniYenile();

    }

    private void finansAnaliziniYenile() {
        try {
            List<OdemeKaydi> tumOdemeler =
                    OdemeDosyaYonetimi.getOdemeKayitlari();

            List<OdemeKaydi> odemeler = tumOdemeler.stream()
                    .filter(k -> tarihAraliginda(
                            k.tarih().toLocalDate()))
                    .toList();

            BigDecimal toplam = odemeler.stream()
                    .map(OdemeKaydi::tutar)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);

            BigDecimal bugun = tumOdemeler.stream()
                    .filter(k -> k.tarih().toLocalDate()
                            .equals(LocalDate.now()))
                    .map(OdemeKaydi::tutar)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);

            finansTahsilat.setText(finansPara(toplam));
            finansBugun.setText(finansPara(bugun));
            finansIslemSayisi.setText(String.valueOf(odemeler.size()));

            finansBekleyen.setText("—");

            finansTrendGrafigi.getData().clear();

            Map<LocalDate, BigDecimal> gunluk = new TreeMap<>();

            for (OdemeKaydi kayit : odemeler) {
                gunluk.merge(
                        kayit.tarih().toLocalDate(),
                        kayit.tutar(),
                        BigDecimal::add
                );
            }

            XYChart.Series<String, Number> seri =
                    new XYChart.Series<>();

            DateTimeFormatter format =
                    DateTimeFormatter.ofPattern("dd.MM");

            gunluk.forEach((tarih, tutar) ->
                    seri.getData().add(
                            new XYChart.Data<>(
                                    tarih.format(format),
                                    tutar.doubleValue()
                            )
                    )
            );

            finansTrendGrafigi.getData().add(seri);
            finansTrendGrafigi.setTitle(
                    odemeler.isEmpty()
                            ? "Henüz ödeme kaydı yok"
                            : ""
            );

            finansYontemGrafigi.getData().clear();

            Map<String, BigDecimal> yontemler = new LinkedHashMap<>();

            for (OdemeKaydi kayit : odemeler) {
                yontemler.merge(
                        kayit.odemeYontemi(),
                        kayit.tutar(),
                        BigDecimal::add
                );
            }

            yontemler.forEach((yontem, tutar) ->
                    finansYontemGrafigi.getData().add(
                            new PieChart.Data(
                                    yontem + " (" + finansPara(tutar) + ")",
                                    tutar.doubleValue()
                            )
                    )
            );

            finansYontemGrafigi.setTitle(
                    odemeler.isEmpty()
                            ? "Henüz ödeme kaydı yok"
                            : ""
            );

        } catch (IOException ex) {
            durum.setText(
                    "Finans verileri okunamadı: " + ex.getMessage()
            );
        }
    }

    private String finansPara(BigDecimal tutar) {
        return String.format(
                Locale.forLanguageTag("tr-TR"),
                "%,.2f TL",
                tutar
        );
    }

    private Map<String, int[]> birimYatakVerileri() {

        Map<String, int[]> veriler = new LinkedHashMap<>();

        int kapasite = hastane.getYatakKapasitesi();
        int katSayisi = kapasite == 0 ? 0 : (kapasite - 1) / 50 + 1;

        for (int kat = 1; kat <= katSayisi; kat++) {

            String birim = switch (kat) {
                case 1 -> "Genel Servis";
                case 2 -> "Dahiliye";
                case 3 -> "Cerrahi";
                case 4 -> "Özel Odalar";
                default -> "Ek Servis";
            };

            int bas = (kat - 1) * 50 + 1;
            int bit = Math.min(kat * 50, kapasite);

            int dolu = 0;
            int temizlik = 0;
            int bakim = 0;

            for (int i = bas; i <= bit; i++) {
                switch (hastane.getYatakDurumu(i)) {
                    case DOLU -> dolu++;
                    case TEMIZLIKTE -> temizlik++;
                    case BAKIMDA -> bakim++;
                    default -> {}
                }
            }

            int bos = bit - bas + 1 - dolu - temizlik - bakim;

            veriler.put(
                    kat + ". Kat - " + birim,
                    new int[]{dolu, bos, temizlik, bakim}
            );
        }

        return veriler;
    }

    private void seriRenginiAyarla(
            XYChart.Series<Number, String> seri,
            String renk) {

        for (XYChart.Data<Number, String> veri : seri.getData()) {

            veri.nodeProperty().addListener((obs, eski, yeni) -> {
                if (yeni != null) {
                    yeni.setStyle("-fx-bar-fill: " + renk + ";");
                }
            });

            if (veri.getNode() != null) {
                veri.getNode().setStyle(
                        "-fx-bar-fill: " + renk + ";"
                );
            }
        }
    }

    private void yatakAnaliziniYenile() {

        doluYatak.setText(
                String.valueOf(hastane.getDoluYatakSayisi())
        );

        bosYatak.setText(
                String.valueOf(hastane.getBosYatakSayisi())
        );

        yatakDoluluk.setText(String.format(
                Locale.forLanguageTag("tr-TR"),
                "%%%.1f",
                hastane.getYatakDolulukOrani()
        ));

        yatakHizmetDisi.setText(String.valueOf(
                hastane.getTemizlikYatakSayisi()
                + hastane.getBakimYatakSayisi()
        ));

        yatakGrafigi.getData().clear();

        XYChart.Series<Number, String> doluSeri = new XYChart.Series<>();
        XYChart.Series<Number, String> bosSeri = new XYChart.Series<>();

        doluSeri.setName("Dolu yatak");
        bosSeri.setName("Boş yatak");

        XYChart.Series<Number, String> temizlikSeri = new XYChart.Series<>();
        XYChart.Series<Number, String> bakimSeri = new XYChart.Series<>();

        temizlikSeri.setName("Temizlikte");
        bakimSeri.setName("Bakımda");

        Map<String, int[]> veriler = birimYatakVerileri();
        yatakBirimEkseni.setAutoRanging(false);
        yatakBirimEkseni.setCategories(
                javafx.collections.FXCollections.observableArrayList(veriler.keySet()));
        yatakBirimEkseni.setSide(Side.LEFT);
        yatakSayiEkseni.setSide(Side.BOTTOM);
        yatakBirimEkseni.setAnimated(false);
        yatakSayiEkseni.setAnimated(false);

        veriler.forEach((birim, sayilar) -> {

            doluSeri.getData().add(
                    new XYChart.Data<>(sayilar[0], birim)
            );

            bosSeri.getData().add(
                    new XYChart.Data<>(sayilar[1], birim)
            );

            temizlikSeri.getData().add(
                    new XYChart.Data<>(sayilar[2], birim)
            );

            bakimSeri.getData().add(
                    new XYChart.Data<>(sayilar[3], birim)
            );
        });

        yatakGrafigi.setPrefHeight(
                Math.max(300, veriler.size() * 65 + 80)
        );
        yatakGrafigi.setMinHeight(280);

        yatakGrafigi.getData().addAll(doluSeri, bosSeri, temizlikSeri, bakimSeri);

        seriRenginiAyarla(doluSeri, "#103653");
        seriRenginiAyarla(bosSeri, "#20B6C5");
        seriRenginiAyarla(temizlikSeri, "#B18B45");
        seriRenginiAyarla(bakimSeri, "#8294A3");

        yatakAciklama.getChildren().clear();

        String[] yatakAdlari = {
                "Dolu Yatak",
                "Boş Yatak",
                "Temizlikte",
                "Bakımda"
        };

        String[] yatakRenkleri = {
                "#103653",
                "#20B6C5",
                "#B18B45",
                "#8294A3"
        };

        int[] yatakSayilari = {
                hastane.getDoluYatakSayisi(),
                hastane.getBosYatakSayisi(),
                hastane.getTemizlikYatakSayisi(),
                hastane.getBakimYatakSayisi()
        };

        for (int i = 0; i < yatakAdlari.length; i++) {

            Region renkKutusu = new Region();

            renkKutusu.setMinSize(13, 13);
            renkKutusu.setMaxSize(13, 13);

            renkKutusu.setStyle(
                    "-fx-background-color: " + yatakRenkleri[i] + ";" +
                            "-fx-background-radius: 3;"
            );

            Label bilgi = new Label(
                    yatakAdlari[i] + ": " + yatakSayilari[i]
            );

            bilgi.setStyle(
                    "-fx-font-size: 13px;" +
                            "-fx-font-weight: bold;" +
                            "-fx-text-fill: #103653;"
            );

            HBox satir = new HBox(8, renkKutusu, bilgi);
            satir.setAlignment(Pos.CENTER_LEFT);

            yatakAciklama.getChildren().add(satir);
        }



        yatakGrafigi.setTitle(
                veriler.isEmpty() ? "Tanımlı yatak bulunamadı" : ""
        );
    }

    private void acilIstatistikleriniYenile() {

        List<AcilKayit> kayitlar = aktifAcilKayitlar;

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

        tamamlanmaOrani.setText(toplam == 0 ? "—" : String.format(
                Locale.forLanguageTag("tr-TR"), "%%%.1f", 100.0 * tamamlanan / toplam));
        oncelikGrafigi.getData().clear();
        XYChart.Series<String, Number> oncelikSeri = new XYChart.Series<>();
        oncelikDagilimi().forEach((grup, sayi) -> {
            XYChart.Data<String, Number> veri = new XYChart.Data<>(grup, sayi);
            String renk = switch (grup) {
                case "Kırmızı" -> "#D64550";
                case "Sarı" -> "#E3B341";
                case "Yeşil" -> "#239B78";
                default -> "#60788B";
            };
            veri.nodeProperty().addListener((o,a,b) -> {
                if (b != null) {
                    b.setStyle("-fx-background-color: " + ZeynepGorselEfektler.cubukGecisi(renk, false) + "; -fx-background-insets: 0; -fx-background-radius: 5 5 0 0;");
                    Tooltip.install(b, new Tooltip(grup + ": " + sayi));
                }
            });
            sutunDegeriEkle(veri, sayi);
            oncelikSeri.getData().add(veri);
        });
        oncelikGrafigi.getData().add(oncelikSeri);

        acilDurumGrafigi.getData().clear();
        acilAciklama.getChildren().clear();

        String[] durumAdlari = {
                "Bekleyen",
                "Tedavide",
                "Tamamlanan",
                "İptal Edilen"
        };

        int[] durumSayilari = {
                bekleyen, tedavide, tamamlanan, iptal
        };

        String[] durumRenkleri = {
                "#B18B45",
                "#087FA5",
                "#16805D",
                "#8294A3"
        };

        acilDurumGrafigi.setTitle(
                toplam == 0 ? "Henüz acil servis kaydı yok" : ""
        );

        for (int i = 0; i < durumAdlari.length; i++) {

            String ad = durumAdlari[i];
            int sayi = durumSayilari[i];
            String renk = durumRenkleri[i];

            double yuzde = toplam == 0
                    ? 0 : 100.0 * sayi / toplam;

            if (toplam > 0) {

                PieChart.Data veri = new PieChart.Data(ad, sayi);

                veri.nodeProperty().addListener((obs, eski, yeni) -> {
                    if (yeni != null) {
                        yeni.setStyle("-fx-pie-color: " + renk + ";");
                    }
                });

                acilDurumGrafigi.getData().add(veri);

                if (veri.getNode() != null) {
                    veri.getNode().setStyle(
                            "-fx-pie-color: " + renk + ";"
                    );
                }
            }

            Region renkKutusu = new Region();

            renkKutusu.setMinSize(11, 11);
            renkKutusu.setMaxSize(11, 11);

            renkKutusu.setStyle(
                    "-fx-background-color: " + renk + ";" +
                            "-fx-background-radius: 3;"
            );

            Label bilgi = new Label(String.format(
                    Locale.forLanguageTag("tr-TR"),
                    "%s\n%d kayıt (%%%.1f)",
                    ad, sayi, yuzde
            ));

            bilgi.setWrapText(true);
            bilgi.setStyle(
                    "-fx-font-size: 12px;" +
                            "-fx-text-fill: #103653;"
            );

            HBox satir = new HBox(8, renkKutusu, bilgi);
            satir.setAlignment(Pos.CENTER_LEFT);

            acilAciklama.getChildren().add(satir);
        }

        pastaAracIpuclari(acilDurumGrafigi);


    }

    private String secilenDonem() {
        DateTimeFormatter f = DateTimeFormatter.ofPattern("dd.MM.yyyy");
        return filtreBaslangic == null ? "Tüm Zamanlar"
                : filtreBaslangic.format(f) + " – " + filtreBitis.format(f);
    }

    private Map<String, Integer> oncelikDagilimi() {
        Map<String, Integer> map = new LinkedHashMap<>();
        map.put("Kırmızı", 0);
        map.put("Sarı", 0);
        map.put("Yeşil", 0);
        for (AcilKayit k : aktifAcilKayitlar) {
            String oncelik = k.getOncelik() == null ? "" : k.getOncelik().name();
            String ad = switch (oncelik) {
                case "KIRMIZI" -> "Kırmızı";
                case "SARI" -> "Sarı";
                case "YESIL" -> "Yeşil";
                default -> "Belirtilmedi";
            };
            map.merge(ad, 1, Integer::sum);
        }
        return map;
    }

    private void yasYuzdeleriniGuncelle() {

        yasYuzdeAlani.getChildren().clear();

        int toplam = filtreliHastalar.size();

        yasDagilimi().forEach((grup, sayi) -> {

            double oran = toplam == 0
                    ? 0 : (double) sayi / toplam;

            Label grupAdi = new Label(grup + " yaş");

            Label yuzde = new Label(
                    String.format(
                            Locale.forLanguageTag("tr-TR"),
                            "%%%.1f", oran * 100
                    )
            );

            grupAdi.setStyle(
                    "-fx-text-fill: #526B7C;"
            );

            yuzde.setStyle(
                    "-fx-text-fill: #103653;" +
                            "-fx-font-weight: bold;"
            );

            Region bosluk = new Region();
            HBox.setHgrow(bosluk, Priority.ALWAYS);

            HBox satir = new HBox(10, grupAdi, bosluk, yuzde);
            satir.setAlignment(Pos.CENTER_LEFT);

            ProgressBar cubuk = new ProgressBar(oran);

            cubuk.setMaxWidth(Double.MAX_VALUE);
            cubuk.setPrefHeight(10);

            cubuk.setStyle(
                    "-fx-accent: #087FA5;"
            );

            yasYuzdeAlani.getChildren().addAll(
                    satir, cubuk
            );
        });
    }

    private void enYogunAyiHesapla() {

        Map<YearMonth, Integer> aylikKayitlar = new TreeMap<>();

        for (Hasta hasta : filtreliHastalar) {

            YearMonth ay = YearMonth.from(
                    hasta.getKayitTarihi()
            );

            aylikKayitlar.merge(ay, 1, Integer::sum);
        }

        DateTimeFormatter format = DateTimeFormatter.ofPattern(
                "MMMM yyyy", Locale.forLanguageTag("tr-TR")
        );

        enYogunAy.setText(
                aylikKayitlar.entrySet().stream()
                        .max(Map.Entry.comparingByValue())
                        .map(e -> e.getKey().format(format)
                                + "\n" + e.getValue() + " hasta")
                        .orElse("—")
        );
    }

    private void trendYenile() {
        trendVerileri = new LinkedHashMap<>();
        trendGrafigi.getData().clear();
        if (filtreliHastalar.isEmpty()) {
            trendGrafigi.setTitle("Kayıt bulunamadı");
            return;
        }
        trendGrafigi.setTitle("");
        LocalDate bas = filtreBaslangic != null ? filtreBaslangic
                : filtreliHastalar.stream().map(h -> h.getKayitTarihi().toLocalDate())
                .min(LocalDate::compareTo).orElse(LocalDate.now());
        LocalDate bit = filtreBitis != null ? filtreBitis
                : filtreliHastalar.stream().map(h -> h.getKayitTarihi().toLocalDate())
                .max(LocalDate::compareTo).orElse(bas);
        long gun = ChronoUnit.DAYS.between(bas, bit);
        boolean gunluk = gun <= 31;
        boolean aylik = !gunluk && ChronoUnit.MONTHS.between(YearMonth.from(bas), YearMonth.from(bit)) <= 23;
        DateTimeFormatter f = DateTimeFormatter.ofPattern(gunluk ? "dd.MM.yyyy" : aylik ? "MM.yyyy" : "yyyy");
        Map<LocalDate, Integer> gruplar = new TreeMap<>();
        for (Hasta h : filtreliHastalar) {
            LocalDate d = h.getKayitTarihi().toLocalDate();
            LocalDate anahtar = gunluk ? d : aylik ? d.withDayOfMonth(1) : d.withDayOfYear(1);
            gruplar.merge(anahtar, 1, Integer::sum);
        }
        // Makul aralıklar için kayıt olmayan gün/ayları da sıfır olarak göster.
        if (gunluk) {
            for (LocalDate d=bas; !d.isAfter(bit); d=d.plusDays(1)) gruplar.putIfAbsent(d, 0);
        } else if (aylik) {
            for (LocalDate d=bas.withDayOfMonth(1); !d.isAfter(bit); d=d.plusMonths(1)) gruplar.putIfAbsent(d, 0);
        } else if (bit.getYear() - bas.getYear() <= 30) {
            for (LocalDate d=bas.withDayOfYear(1); !d.isAfter(bit); d=d.plusYears(1)) gruplar.putIfAbsent(d, 0);
        }
        trendEkseni.setLabel(gunluk ? "Gün" : aylik ? "Ay" : "Yıl");
        trendEkseni.setTickLabelRotation(gruplar.size() > 10 ? -45 : 0);
        XYChart.Series<String, Number> seri = new XYChart.Series<>();
        gruplar.forEach((d,n) -> {
            String tarih = d.format(f);
            trendVerileri.put(tarih,n);
            XYChart.Data<String, Number> veri = new XYChart.Data<>(tarih,n);
            veri.nodeProperty().addListener((o,a,b) -> {
                if (b != null) {
                    b.setStyle("-fx-background-color: #0076A8, white;");
                    Tooltip.install(b,new Tooltip(tarih + ": " + n));
                }
            });
            seri.getData().add(veri);
        });
        seri.nodeProperty().addListener((o,a,b) -> {
            if (b != null) b.setStyle("-fx-stroke: #0076A8; -fx-stroke-width: 3px;");
        });
        trendGrafigi.getData().add(seri);
    }

    private void pastaAracIpuclari(PieChart chart) {
        for (int i=0; i<chart.getData().size(); i++) {
            PieChart.Data veri = chart.getData().get(i);
            // JavaFX'in legend rengiyle dilim renginin aynı kalması için varsayılan palet
            // korunur; dilimler üzerine değer bilgisini ekle.
            veri.nodeProperty().addListener((o,a,b) -> {
                if (b != null) Tooltip.install(b,new Tooltip(veri.getName() + ": " + (int)veri.getPieValue()));
            });
            if (veri.getNode() != null)
                Tooltip.install(veri.getNode(),new Tooltip(veri.getName() + ": " + (int)veri.getPieValue()));
        }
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
        yenile();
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

        rapor.append("\nGüncel Yatak Durumu\n");
        rapor.append("Dolu Yatak;").append(doluYatak.getText()).append("\n");
        rapor.append("Boş Yatak;").append(bosYatak.getText()).append("\n");
        rapor.append("Doluluk Oranı;").append(yatakDoluluk.getText()).append("\n");

        rapor.append("Temizlikte;").append(hastane.getTemizlikYatakSayisi()).append("\n");
        rapor.append("Bakımda;").append(hastane.getBakimYatakSayisi()).append("\n");
        rapor.append("\nBirim;Dolu Yatak;Boş Yatak;Temizlikte;Bakımda\n");

        birimYatakVerileri().forEach((birim, sayilar) ->
                rapor.append(csvAlan(birim)).append(";")
                        .append(sayilar[0]).append(";")
                        .append(sayilar[1]).append(";")
                        .append(sayilar[2]).append(";")
                        .append(sayilar[3]).append("\n")
        );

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
                rapor.append(csvAlan(grup))
                        .append(";")
                        .append(sayi)
                        .append("\n"));

        rapor.append("\nHasta Kayıt Trendi;Sayı\n");
        trendVerileri.forEach((t,n) -> rapor.append(t).append(";").append(n).append("\n"));
        rapor.append("\nAcil Servis Öncelik Dağılımı;Sayı\n");
        oncelikDagilimi().forEach((t,n) -> rapor.append(t).append(";").append(n).append("\n"));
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

        rapor.append("Tamamlanma Oranı;").append(tamamlanmaOrani.getText()).append("\n");
        if (detayliCsv.isSelected()) {
        rapor.append("\nAcil Servis Kayıt Detayları\n");
        rapor.append("Kayıt No;Hasta No;Hasta Adı Soyadı;")
                .append("Şikayet;Öncelik;Durum;Kayıt Tarihi\n");

        java.time.format.DateTimeFormatter tarihFormat =
                java.time.format.DateTimeFormatter
                        .ofPattern("dd.MM.yyyy HH:mm");

        for (AcilKayit kayit : aktifAcilKayitlar) {

            Hasta hasta = kayit.getHasta();

            rapor.append(csvAlan(kayit.getKayitNo())).append(";")
                    .append(csvAlan(hasta == null ? "" : hasta.getHastaNo())).append(";")
                    .append(csvAlan(hasta == null ? "" : hasta.getAdSoyad())).append(";")
                    .append(csvAlan(kayit.getSikayet())).append(";")
                    .append(kayit.getOncelik()).append(";")
                    .append(kayit.getDurum()).append(";")
                    .append(kayit.getKayitZamani().format(tarihFormat))
                    .append("\n");
        }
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
    private void finansCsvSablonuDisaAktar() {

        FileChooser secici = new FileChooser();

        secici.setTitle("Finans Raporunu Kaydet");
        secici.setInitialFileName("DC_MEDICA_Finans_Raporu.csv");

        secici.getExtensionFilters().add(
                new FileChooser.ExtensionFilter(
                        "CSV Dosyası", "*.csv"
                )
        );

        File dosya = secici.showSaveDialog(
                getScene().getWindow()
        );

        if (dosya == null) return;

        try {

            List<OdemeKaydi> odemeler =
                    OdemeDosyaYonetimi.getOdemeKayitlari()
                            .stream()
                            .filter(k -> tarihAraliginda(
                                    k.tarih().toLocalDate()
                            ))
                            .toList();

            BigDecimal toplam = odemeler.stream()
                    .map(OdemeKaydi::tutar)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);

            StringBuilder rapor = new StringBuilder();

            rapor.append("\uFEFF");
            rapor.append("DC MEDICA FINANS RAPORU\n");
            rapor.append("Rapor Tarihi;")
                    .append(LocalDate.now()).append("\n");

            rapor.append("Rapor Dönemi;")
                    .append(csvAlan(secilenDonem())).append("\n");

            rapor.append("Toplam Tahsilat;")
                    .append(finansPara(toplam)).append("\n");

            rapor.append("İşlem Sayısı;")
                    .append(odemeler.size()).append("\n\n");

            rapor.append("İşlem No;Tarih;Ödeme Yöntemi;Tutar (TL)\n");

            for (OdemeKaydi kayit : odemeler) {

                rapor.append(csvAlan(kayit.islemNo()))
                        .append(";")
                        .append(kayit.tarih())
                        .append(";")
                        .append(csvAlan(kayit.odemeYontemi()))
                        .append(";")
                        .append(kayit.tutar().toPlainString()
                                .replace('.', ','))
                        .append("\n");
            }

            Files.writeString(
                    dosya.toPath(),
                    rapor.toString(),
                    StandardCharsets.UTF_8
            );

            new Alert(
                    Alert.AlertType.INFORMATION,
                    "Finans CSV raporu başarıyla kaydedildi."
            ).showAndWait();

        } catch (IOException ex) {

            new Alert(
                    Alert.AlertType.ERROR,
                    "Rapor oluşturulamadı: " + ex.getMessage()
            ).showAndWait();
        }
    }

    private void finansRaporSablonuYazdir() {

        FileChooser secici = new FileChooser();
        secici.setTitle("Finans Raporunu PDF Olarak Kaydet");
        secici.setInitialFileName("DC_MEDICA_Finans_Raporu.pdf");

        secici.getExtensionFilters().add(
                new FileChooser.ExtensionFilter("PDF Dosyası", "*.pdf")
        );

        File dosya = secici.showSaveDialog(getScene().getWindow());

        if (dosya == null) return;

        try (PDDocument document = new PDDocument()) {
            List<OdemeKaydi> tumOdemeler =
                    OdemeDosyaYonetimi.getOdemeKayitlari();

            List<OdemeKaydi> odemeler = tumOdemeler.stream()
                    .filter(k -> tarihAraliginda(
                            k.tarih().toLocalDate()))
                    .toList();

            BigDecimal toplam = odemeler.stream()
                    .map(OdemeKaydi::tutar)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);

            BigDecimal bugun = tumOdemeler.stream()
                    .filter(k -> k.tarih().toLocalDate()
                            .equals(LocalDate.now()))
                    .map(OdemeKaydi::tutar)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);

            Map<String, BigDecimal> yontemler =
                    new LinkedHashMap<>();

            for (OdemeKaydi kayit : odemeler) {
                yontemler.merge(
                        kayit.odemeYontemi(),
                        kayit.tutar(),
                        BigDecimal::add
                );
            }

            PDPage sayfa = new PDPage(PDRectangle.A4);
            document.addPage(sayfa);

            // Mac Türkçe karakter destekli yazı tipi
            PDType0Font font = PDType0Font.load(
                    document,
                    new FileInputStream(
                            "/System/Library/Fonts/Supplemental/Arial.ttf"
                    )
            );

            try (PDPageContentStream icerik =
                         new PDPageContentStream(document, sayfa)) {

                float y = 780;

                icerik.beginText();
                icerik.setFont(font, 22);
                icerik.newLineAtOffset(55, y);
                icerik.showText("DC MEDICA");
                icerik.endText();

                y -= 35;

                icerik.beginText();
                icerik.setFont(font, 15);
                icerik.newLineAtOffset(55, y);
                icerik.showText("FINANS VE GELIR RAPORU");
                icerik.endText();

                y -= 35;

                List<String> satirlar =
                        new java.util.ArrayList<>();

                satirlar.add("Rapor Tarihi: " + LocalDate.now());
                satirlar.add("Rapor Dönemi: " + secilenDonem());
                satirlar.add("");

                satirlar.add("TOPLAM TAHSİLAT: " + finansPara(toplam));
                satirlar.add("BUGÜNKÜ GELİR: " + finansPara(bugun));
                satirlar.add("BEKLEYEN ÖDEMELER: " + finansBekleyen.getText());
                satirlar.add("ÖDEME İŞLEMİ: " + odemeler.size());

                satirlar.add("");
                satirlar.add("ÖDEME YÖNTEMLERİ");

                if (yontemler.isEmpty()) {
                    satirlar.add("Seçili dönemde ödeme kaydı bulunamadı.");
                } else {
                    yontemler.forEach((yontem, tutar) ->
                            satirlar.add(yontem + ": " + finansPara(tutar))
                    );
                }

                satirlar.add("");
                satirlar.add("DC MEDICA | Finans ve Gelir Analizleri");
                satirlar.add("Demo ödeme raporu - gerçek tahsilat değildir.");
                for (String satir : satirlar) {

                    icerik.beginText();
                    icerik.setFont(font, 11);
                    icerik.newLineAtOffset(55, y);
                    icerik.showText(satir);
                    icerik.endText();

                    y -= 23;
                }
            }

            document.save(dosya);

            durum.setText("Finans PDF raporu başarıyla oluşturuldu.");

            new Alert(
                    Alert.AlertType.INFORMATION,
                    "Finans PDF raporu kaydedildi."
            ).showAndWait();

        } catch (Exception ex) {

            durum.setText("PDF oluşturulamadı: " + ex.getMessage());

            new Alert(
                    Alert.AlertType.ERROR,
                    "PDF oluşturulamadı:\n" + ex.getMessage()
            ).showAndWait();
        }
    }
    private String csvAlan(String deger) {
        if (deger == null) {
            return "\"\"";
        }

        if (deger.stripLeading().matches("(?s)^[=+@-].*")) deger = "'" + deger;
        return "\"" + deger.replace("\"", "\"\"") + "\"";
    }

    // Yazdırma penceresinde işletim sisteminin PDF olarak kaydet seçeneği kullanılabilir.
    private void raporYazdir() {
        yenile();
        PrinterJob job = PrinterJob.createPrinterJob();
        if (job == null) {
            new Alert(
                    Alert.AlertType.ERROR,
                    "Yazdırma hizmeti bulunamadı. Mac yazıcı ayarlarını kontrol edin."
            ).showAndWait();
            return;
        }
        if (job == null) {
            durum.setText("Yazdırma hizmeti bulunamadı.");
            return;
        }
        if (!job.showPrintDialog(getScene().getWindow())) {
            job.cancelJob();
            return;
        }
        Label baslik = new Label("DC MEDICA  |  Hastane Raporu");
        baslik.setStyle("-fx-font-size: 20px; -fx-font-weight: bold; -fx-text-fill: #103653;");
        VBox sayfa = new VBox(9, baslik, new Separator(),
                new Label("Rapor tarihi: " + LocalDate.now().format(DateTimeFormatter.ofPattern("dd.MM.yyyy"))),
                new Label("Dönem: " + secilenDonem()),
                new Label("Hasta sayısı: " + hastaSayisi.getText() + "     Yatak kapasitesi: " + yatakSayisi.getText()),
                new Label("Ortalama yaş: " + ortalamaYas.getText()),
                new Label("GÜNCEL YATAK DURUMU"),
                new Label("Dolu: " + doluYatak.getText()
                        + "  Boş: " + bosYatak.getText()
                        + "  Doluluk: " + yatakDoluluk.getText()),
                new Label("Temizlikte: " + hastane.getTemizlikYatakSayisi()
                        + "  Bakımda: " + hastane.getBakimYatakSayisi()),
                new Label("YAŞ DAĞILIMI"), new Label(ozetSatiri(yasDagilimi())),
                new Label("KAN GRUBU DAĞILIMI"), new Label(ozetSatiri(kanDagilimi())),
                new Label("ACİL SERVİS"), new Label("Toplam: " + acilKayitSayisi.getText()
                        + "   Bekleyen: " + bekleyenHastaSayisi.getText()
                        + "   Tedavide: " + tedavidekiHastaSayisi.getText()),
                new Label("Tamamlanan: " + tamamlananHastaSayisi.getText() + "   İptal: " + iptalKayitSayisi.getText()),
                new Label("Tamamlanma oranı: " + tamamlanmaOrani.getText()),
                new Label("Öncelik: " + ozetSatiri(oncelikDagilimi())));
        sayfa.setPadding(new Insets(22));
        sayfa.setStyle("-fx-background-color: white; -fx-font-size: 12px;");
        double w = job.getJobSettings().getPageLayout().getPrintableWidth();
        double h = job.getJobSettings().getPageLayout().getPrintableHeight();
        sayfa.setPrefWidth(w);
        sayfa.setPrefHeight(Region.USE_COMPUTED_SIZE);
        for (Node n : sayfa.getChildren()) if (n instanceof Label l) l.setWrapText(true);
        new Scene(sayfa);
        sayfa.applyCss();
        sayfa.autosize();
        sayfa.layout();
        double oran = Math.min(1, h / Math.max(1,sayfa.getHeight()));
        sayfa.getTransforms().add(new Scale(oran, oran));
        if (job.printPage(sayfa)) {
            job.endJob();
            durum.setText("Rapor yazdırma hizmetine gönderildi.");
        } else {
            job.cancelJob();
            durum.setText("Rapor yazdırılamadı.");
        }
    }

    private String ozetSatiri(Map<String,Integer> map) {
        return map.entrySet().stream().map(e -> e.getKey() + ": " + e.getValue())
                .collect(java.util.stream.Collectors.joining("   |   "));
    }


    private VBox istatistikKarti(
            String baslik, Label deger,
            String aciklama, String renk) {

        Label etiket = new Label(baslik);
        etiket.setWrapText(true);

        etiket.setStyle(
                "-fx-font-size: 14px;" +
                        "-fx-text-fill: #557283;"
        );

        deger.setWrapText(true);

        deger.setStyle(
                "-fx-font-size: 30px;" +
                        "-fx-font-weight: bold;" +
                        "-fx-text-fill: #102B42;"
        );

        Label alt = new Label(aciklama);
        alt.setWrapText(true);

        alt.setStyle(
                "-fx-font-size: 11px;" +
                        "-fx-text-fill: #78909F;"
        );

        String ikonAdi = "fas-chart-bar";

        if (baslik.contains("Yatak")) {
            ikonAdi = "fas-bed";
        } else if (baslik.contains("Hasta")) {
            ikonAdi = "fas-users";
        } else if (baslik.contains("Kayıt")) {
            ikonAdi = "fas-calendar-alt";
        } else if (baslik.contains("Gelir")
                || baslik.contains("Ödeme")
                || baslik.contains("Tahsilat")) {
            ikonAdi = "fas-wallet";
        }

        org.kordamp.ikonli.javafx.FontIcon ikon =
                new org.kordamp.ikonli.javafx.FontIcon(ikonAdi);

        ikon.setIconSize(22);
        ikon.setIconColor(
                javafx.scene.paint.Color.web(renk)
        );

        StackPane ikonKutusu = new StackPane(ikon);
        ikonKutusu.setMinSize(44, 44);
        ikonKutusu.setMaxSize(44, 44);

        ikonKutusu.setStyle(
                "-fx-background-color: " + renk + "18;" +
                        "-fx-background-radius: 50;"
        );

        if (deger == yatakDoluluk) deger.setStyle(deger.getStyle() + "-fx-font-size: 25px;");
        Label gorunenDeger = ZeynepGorselEfektler.sayac(deger);
        HBox.setHgrow(gorunenDeger, Priority.ALWAYS);
        Node gosterge = deger == yatakDoluluk
                ? ZeynepGorselEfektler.dolulukHalkasi(deger, renk)
                : ikonKutusu;
        HBox ustSatir = new HBox(8, gorunenDeger, gosterge);

        ustSatir.setAlignment(Pos.CENTER_LEFT);

        VBox kart = new VBox(7, ustSatir, etiket, alt);

        kart.setMinWidth(0);
        kart.setMinHeight(130);
        kart.setMaxWidth(Double.MAX_VALUE);

        kart.setStyle(
                "-fx-background-color: white;" +
                        "-fx-background-radius: 14;" +
                        "-fx-border-color: #E2E9E8;" +
                        "-fx-border-radius: 14;" +
                        "-fx-padding: 18;" +
                        "-fx-effect: dropshadow(gaussian, " +
                        "rgba(16,54,83,0.07), 12, 0, 0, 3);"
        );

        return kart;
    }



    private void kartTasarimi(VBox kart) {

        kart.getStyleClass().add("card");

        kart.setStyle(
                "-fx-background-color: white;" +
                        "-fx-background-radius: 14;" +
                        "-fx-border-color: #E2E9E8;" +
                        "-fx-border-radius: 14;" +
                        "-fx-padding: 24;" +
                        "-fx-effect: dropshadow(gaussian, " +
                        "rgba(16,54,83,0.06), 14, 0, 0, 4);"
        );

        kart.setMinWidth(0);
        kart.setMaxWidth(Double.MAX_VALUE);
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
        button.setStyle("-fx-background-color: #103653; -fx-text-fill: white;"
                + "-fx-font-weight: bold; -fx-background-radius: 9; -fx-padding: 10 14;"
                + "-fx-cursor: hand;");
        return button;
    }
    private Button ikincilButon(String metin) {
        Button b = buton(metin);
        b.setStyle("-fx-background-color: white; -fx-border-color: #B18B45;"
                + "-fx-border-radius: 9; -fx-background-radius: 9; -fx-text-fill: #79591C;"
                + "-fx-padding: 9 13; -fx-font-weight: bold; -fx-cursor: hand;");
        return b;
    }
}
