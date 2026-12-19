package org.example;

import javafx.animation.FadeTransition;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.stage.Stage;
import javafx.util.Duration;

import org.kordamp.ikonli.javafx.FontIcon;

import java.net.URL;
import java.text.Normalizer;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.function.Supplier;

public class MainApp extends Application {

    private final Hastane ortakHastane =
            new Hastane("DC MEDİCA", "İstanbul", "", 200);

    private final DosyaYonetimi ortakDosyaYonetimi =
            new DosyaYonetimi();

    private final AcilServis ortakAcilServis =
            new AcilServis();

    private final AcilServisDosyaYonetimi acilDosyaYonetimi =
            new AcilServisDosyaYonetimi();

    private TabPane hastaneSayfasi;


    private Stage anaPencere;
    private BorderPane anaDuzen;
    private Label sayfaBasligi;
    private PersonelPaneli personelPaneli;
    private VBox asistanPaneli;
    private VBox mesajAlani;
    private ScrollPane sohbetScroll;
    private TextField mesajKutusu;
    private Timeline saatZamanlayici;

    private final Map<String, Supplier<Node>> sayfalar =
            new LinkedHashMap<>();

    private final Map<String, Button> menuButonlari =
            new LinkedHashMap<>();

    // =====================================
    // UYGULAMA BASLANGICI
    // =====================================

    @Override
    public void start(Stage stage) {

        anaPencere = stage;
        anaDuzen = new BorderPane();

        // Kayitli hastane verilerini uygulama acilisinda yukle
        if (ortakDosyaYonetimi.dosyaVarMi()) {
            try {
                ortakHastane.verileriAktar(
                        ortakDosyaYonetimi.yukle());
                System.out.println(
                        "Kayitli hastane verileri otomatik yuklendi.");
            } catch (java.io.IOException e) {
                System.err.println(
                        "Hastane verileri yuklenemedi: "
                                + e.getMessage());
            }
        }

        // Acil servis kayitlarini dosyadan yukle
        try {
            acilDosyaYonetimi.yukle(
                    ortakAcilServis, ortakHastane);
        } catch (java.io.IOException e) {
            System.err.println(
                    "Acil servis verileri yuklenemedi: "
                            + e.getMessage());
        }

        // Demo verilerini yalnizca bir kez olustur
        if (ortakHastane.hastaAra("DEMO-H001") == null) {
            DemoVeriOlusturucu.olustur(
                    ortakHastane, ortakAcilServis);

            try {
                ortakDosyaYonetimi.kaydet(ortakHastane);
                acilDosyaYonetimi.kaydet(ortakAcilServis);
            } catch (java.io.IOException e) {
                System.err.println(
                        "Demo verileri kaydedilemedi: "
                                + e.getMessage());
            }
        }

        sayfalariHazirla();

        anaDuzen.setTop(ustMenuOlustur());
        anaDuzen.setLeft(solMenuOlustur());

        StackPane root = new StackPane(anaDuzen);

        VBox asistan = asistanOlustur();

        StackPane.setAlignment(asistan, Pos.BOTTOM_RIGHT);
        StackPane.setMargin(asistan, new Insets(24));

        root.getChildren().add(asistan);

        sayfaGoster("Ana Sayfa");

        Scene scene = new Scene(root, 1440, 900);

        URL css = getClass().getResource("/css/style.css");

        if (css != null) {
            scene.getStylesheets().add(css.toExternalForm());
        } else {
            System.out.println("CSS dosyasi bulunamadi.");
        }

        stage.setTitle("DC MEDICA | Hastane Yönetim Merkezi");
        stage.setMinWidth(1100);
        stage.setMinHeight(750);
        stage.setScene(scene);
        stage.setMaximized(true);
        stage.setOnCloseRequest(e -> {
            try {
                ortakDosyaYonetimi.kaydet(ortakHastane);
                acilDosyaYonetimi.kaydet(ortakAcilServis);
                System.out.println("Tum hastane verileri kaydedildi.");
            } catch (java.io.IOException hata) {
                System.err.println(
                        "Kapanista kayit hatasi: "
                                + hata.getMessage());
            }
        });

        stage.show();
    }

    // =====================================
    // SAYFA YONETIMI
    // =====================================

    private void sayfalariHazirla() {

        sayfaKaydet("Ana Sayfa", this::anaSayfaOlustur);

        sayfaKaydet("Hasta Yönetimi",
                () -> new HastaPaneli(ortakHastane));

        sayfaKaydet("Doktor ve Personel", () -> {

            if (personelPaneli == null) {
                personelPaneli = new PersonelPaneli();
            }

            return personelPaneli;
        });

        // ACIL_SUNUM_VERISI_V3
        // Bu kurgusal başlangıç verileri ortak hasta/veri deposu entegrasyonunda değiştirilir.
        AcilServis acilServis = new AcilServis();
        java.util.List<Hasta> denemeHastalari = new java.util.ArrayList<>();

        String[][] acilHastaIsimleri = {
            {"Ayşe", "Yılmaz"}, {"Mehmet", "Kaya"}, {"Selin", "Demir"},
            {"Ece", "Çelik"}, {"Burak", "Aydın"}, {"Deniz", "Koç"},
            {"Mert", "Şahin"}, {"Elvan", "Arslan"}, {"Seda", "Yıldız"},
            {"Kerem", "Öztürk"}, {"Aslı", "Aksoy"}, {"Emre", "Kurt"},
            {"Derya", "Kılıç"}, {"Can", "Güneş"}, {"Elif", "Özkan"},
            {"Ozan", "Yalçın"}, {"Zeynep", "Tekin"}, {"Eren", "Bulut"},
            {"Melis", "Acar"}, {"Berk", "Özer"}, {"Ceren", "Keskin"},
            {"Onur", "Polat"}, {"Nazlı", "Ergin"}, {"Arda", "Yücel"},
            {"İlayda", "Sarı"}, {"Umut", "Doğan"}, {"Pelin", "Avcı"},
            {"Kaan", "Erdem"}, {"Sinem", "Işık"}, {"Alp", "Durmaz"},
            {"Nil", "Karaca"}, {"Buse", "Korkmaz"}
        };

        String[] acilKanGruplari = {"A+", "0+", "B+", "AB+", "A-", "0-", "B-", "AB-"};
        String[] acilSikayetler = {"Baş ağrısı", "Karın ağrısı", "Burkulma",
                "Baş dönmesi", "Öksürük", "Bel ağrısı", "Bulantı", "Halsizlik"};

        for (int i = 0; i < acilHastaIsimleri.length; i++) {
            denemeHastalari.add(new Hasta(
                    acilHastaIsimleri[i][0], acilHastaIsimleri[i][1],
                    String.format("0000000%04d", i + 1),
                    String.format("0500000%04d", i + 1),
                    String.format("H%03d", i + 1),
                    22 + (i * 7) % 55,
                    acilKanGruplari[i % acilKanGruplari.length],
                    "Başvuru kaydı"
            ));
        }

        // Öncelik değerleri kurgusal olup yalnızca durum ve sıra işlemlerini göstermek içindir.
        for (int i = 0; i < 24; i++) {
            String no = String.format("AC-%03d", i + 1);
            AcilKayit.Oncelik oncelik = AcilKayit.Oncelik.values()[(i + 1) % 3];
            acilServis.kayitEkle(no, denemeHastalari.get(i),
                    acilSikayetler[i % acilSikayetler.length], oncelik);

            if (i < 10) {
                if (i % 3 == 0) acilServis.doktorAta(no, String.format("D%03d", (i % 7) + 1));
            } else if (i < 16) {
                acilServis.doktorAta(no, String.format("D%03d", (i % 7) + 1));
                acilServis.tedaviBaslat(no);
            } else if (i < 23) {
                acilServis.doktorAta(no, String.format("D%03d", (i % 7) + 1));
                acilServis.tedaviBaslat(no);
                acilServis.tedaviTamamla(no);
                // ACIL_V4_CIKIS_ORNEKLERI
                if (i < 19) acilServis.taburcuEt(no);
                else if (i < 21) acilServis.sevkEt(no, "İlgili klinik");
            } else {
                acilServis.kayitIptalEt(no);
            }
        }

        sayfaKaydet("Acil Servis",
                () -> new AcilServisView(acilServis, denemeHastalari));

        sayfaKaydet("Hastane ve Raporlar", () -> {

            if (hastaneSayfasi == null) {

                RaporView raporEkrani =
                        new RaporView(ortakHastane, ortakAcilServis);

                HastaneView hastaneEkrani = new HastaneView(
                        ortakHastane,
                        ortakDosyaYonetimi,
                        raporEkrani::yenile
                );

                ScrollPane hastaneScroll =
                        new ScrollPane(hastaneEkrani);

                hastaneScroll.setFitToWidth(true);

                ScrollPane raporScroll =
                        new ScrollPane(raporEkrani);

                raporScroll.setFitToWidth(true);

                Tab hastaneTab = new Tab(
                        "Hastane Yönetimi", hastaneScroll);

                Tab raporTab = new Tab(
                        "Raporlar ve İstatistikler", raporScroll);

                hastaneSayfasi = new TabPane(
                        hastaneTab, raporTab);

                hastaneSayfasi.setTabClosingPolicy(
                        TabPane.TabClosingPolicy.UNAVAILABLE);

                hastaneSayfasi.setStyle(
                        "-fx-tab-min-width: 180px;"
                        + "-fx-tab-min-height: 35px;");

                hastaneTab.setOnSelectionChanged(e -> {
                    if (hastaneTab.isSelected()) {
                        hastaneEkrani.bilgileriYenile();
                    }
                });

                raporTab.setOnSelectionChanged(e -> {
                    if (raporTab.isSelected()) {
                        raporEkrani.yenile();
                    }
                });
            }

            return hastaneSayfasi;
        });
    }

    public void sayfaKaydet(String isim, Supplier<Node> sayfa) {

        sayfalar.put(isim, sayfa);
    }

    public void sayfaGoster(String sayfaAdi) {

        try {

            Supplier<Node> sayfa = sayfalar.get(sayfaAdi);

            if (sayfa == null) {

                throw new IllegalArgumentException(
                        "Sayfa bulunamadı."
                );
            }

            Node icerik = sayfa.get();

            anaDuzen.setCenter(icerik);

            sayfaBasligi.setText(sayfaAdi);

            menuButonlari.forEach((isim, buton) -> {

                buton.getStyleClass().remove(
                        "menu-button-active"
                );

                if (isim.equals(sayfaAdi)) {

                    buton.getStyleClass().add(
                            "menu-button-active"
                    );
                }
            });

            FadeTransition animasyon =
                    new FadeTransition(
                            Duration.millis(250), icerik
                    );

            animasyon.setFromValue(0.4);
            animasyon.setToValue(1);
            animasyon.play();

        } catch (RuntimeException e) {

            hataGoster(e.getMessage());
        }
    }

    // =====================================
    // UST NAVIGASYON VE LOGO
    // =====================================

    private VBox ustMenuOlustur() {

        Label marka = etiket("DC MEDICA", "brand");

        Label kurum = etiket(
                "Hastane ve Acil Servis Yönetim Merkezi",
                "subtitle"
        );

        VBox markaYazilari = new VBox(2, marka, kurum);

        HBox markaAlani = new HBox(15);

        markaAlani.setAlignment(Pos.CENTER_LEFT);

        URL logoKaynak = getClass().getResource(
                "/images/logo.png"
        );

        if (logoKaynak != null) {

            Image logoResmi = new Image(
                    logoKaynak.toExternalForm()
            );

            ImageView logo = new ImageView(logoResmi);

            logo.setFitWidth(65);
            logo.setFitHeight(65);
            logo.setPreserveRatio(true);

            markaAlani.getChildren().add(logo);

            anaPencere.getIcons().add(logoResmi);
        }

        markaAlani.getChildren().add(markaYazilari);

        Label saat = etiket("", "subtitle");

        Runnable saatGuncelle = () -> saat.setText(

                LocalDateTime.now().format(

                        DateTimeFormatter.ofPattern(
                                "dd MMMM yyyy  HH:mm",
                                Locale.forLanguageTag("tr-TR")
                        )
                )
        );

        saatGuncelle.run();

        saatZamanlayici = new Timeline(

                new KeyFrame(
                        Duration.seconds(1),
                        e -> saatGuncelle.run()
                )
        );

        saatZamanlayici.setCycleCount(Timeline.INDEFINITE);
        saatZamanlayici.play();

        Region bosluk = new Region();

        HBox.setHgrow(bosluk, Priority.ALWAYS);

        HBox ustSatir = new HBox(
                20, markaAlani, bosluk, saat
        );

        ustSatir.setAlignment(Pos.CENTER_LEFT);

        sayfaBasligi = etiket("Ana Sayfa", "header-title");

        TextField arama = new TextField();

        arama.setPromptText("Sistemde bölüm ara...");
        arama.setPrefWidth(260);

        Button ara = buton("Ara", "primary-button");

        ara.setGraphic(ikonOlustur("fas-search"));
        ara.setGraphicTextGap(8);

        Runnable aramaIslemi = () -> {

            String sonuc = sayfaBul(arama.getText());

            if (sonuc != null) {

                sayfaGoster(sonuc);
                arama.clear();

            } else {

                bilgiGoster("Aradığınız bölüm bulunamadı.");
            }
        };

        ara.setOnAction(e -> aramaIslemi.run());

        arama.setOnAction(e -> aramaIslemi.run());

        Button bildirim = buton(
                "Bildirimler", "primary-button"
        );

        bildirim.setGraphic(ikonOlustur("fas-bell"));
        bildirim.setGraphicTextGap(8);

        bildirim.setOnAction(e -> bilgiGoster(

                "Bildirim altyapısı diğer modüllerle "
                        + "entegrasyon aşamasındadır."
        ));

        Region ikinciBosluk = new Region();

        HBox.setHgrow(ikinciBosluk, Priority.ALWAYS);

        HBox altSatir = new HBox(
                12,
                sayfaBasligi,
                ikinciBosluk,
                arama,
                ara,
                bildirim
        );

        altSatir.setAlignment(Pos.CENTER_LEFT);

        VBox ustMenu = new VBox(15, ustSatir, altSatir);

        ustMenu.getStyleClass().add("header");

        return ustMenu;
    }

    // =====================================
    // SOL MENU
    // =====================================

    private VBox solMenuOlustur() {

        VBox menu = new VBox(12);

        menu.getStyleClass().add("sidebar");

        menu.setPrefWidth(245);

        for (String isim : sayfalar.keySet()) {

            Button menuButonu = buton(
                    isim, "menu-button"
            );

            menuButonu.setMaxWidth(Double.MAX_VALUE);

            menuButonu.setGraphic(menuIkonu(isim));

            menuButonu.setGraphicTextGap(14);

            menuButonu.setOnAction(
                    e -> sayfaGoster(isim)
            );

            menuButonlari.put(isim, menuButonu);

            menu.getChildren().add(menuButonu);
        }

        Region bosluk = new Region();

        VBox.setVgrow(bosluk, Priority.ALWAYS);

        Button destek = buton(
                "Dijital Asistan", "menu-button"
        );

        destek.setMaxWidth(Double.MAX_VALUE);

        destek.setGraphic(menuIkonu("Dijital Asistan"));

        destek.setGraphicTextGap(14);

        destek.setOnAction(e -> asistanAcKapat());

        Button cikis = buton("Çıkış", "menu-button");

        cikis.setMaxWidth(Double.MAX_VALUE);

        cikis.setGraphic(menuIkonu("Çıkış"));

        cikis.setGraphicTextGap(14);

        cikis.setOnAction(e -> {

            Alert onay = new Alert(
                    Alert.AlertType.CONFIRMATION
            );

            onay.setTitle("DC MEDICA");

            onay.setHeaderText(
                    "Uygulamadan çıkmak istiyor musunuz?"
            );

            onay.showAndWait().ifPresent(sonuc -> {

                if (sonuc == ButtonType.OK) {

                    Platform.exit();
                }
            });
        });

        menu.getChildren().addAll(
                bosluk, destek, cikis
        );

        return menu;
    }

    // =====================================
    // ANA SAYFA TASARIMI
    // =====================================

    private ScrollPane anaSayfaOlustur() {

        VBox sayfa = new VBox(24);

        sayfa.getStyleClass().add("content-area");

        Label baslik = etiket(
                "Hastane Yönetim Merkezi", "page-title"
        );

        Label aciklama = etiket(
                "Hastane operasyonlarını tek merkezden yönetin.",
                "subtitle"
        );

        HBox hero = new HBox(25);

        hero.getStyleClass().add("hero");

        hero.setAlignment(Pos.CENTER_LEFT);

        hero.setMinHeight(230);

        Label heroBaslik = etiket(
                "Sağlıkta Güven,\nYönetimde Teknoloji",
                "hero-title"
        );

        Label heroMetin = etiket(

                "DC MEDICA ile hasta, personel ve hastane "
                        + "işlemlerini kolayca yönetin.",

                "hero-text"
        );

        heroMetin.setWrapText(true);

        Button islemler = buton(
                "Hasta Yönetimine Git", "primary-button"
        );

        islemler.setGraphic(
                ikonOlustur("fas-arrow-right")
        );

        islemler.setGraphicTextGap(10);

        islemler.setOnAction(
                e -> sayfaGoster("Hasta Yönetimi")
        );

        VBox heroIcerik = new VBox(
                16, heroBaslik, heroMetin, islemler
        );

        HBox.setHgrow(heroIcerik, Priority.ALWAYS);

        hero.getChildren().add(heroIcerik);

        // Hastane fotografi

        URL fotograf = getClass().getResource(
                "/images/hastane.png"
        );

        if (fotograf != null) {

            ImageView gorsel = new ImageView(

                    new Image(fotograf.toExternalForm())
            );

            gorsel.setFitWidth(420);

            gorsel.setFitHeight(240);

            gorsel.setPreserveRatio(true);

            gorsel.setSmooth(true);

            hero.getChildren().add(gorsel);
        }

        Label hizliIslemler = etiket(
                "Hızlı İşlemler", "page-title"
        );

        GridPane kartlar = new GridPane();

        kartlar.setHgap(18);

        kartlar.setVgap(18);

        ColumnConstraints sutun1 = new ColumnConstraints();

        sutun1.setPercentWidth(50);

        ColumnConstraints sutun2 = new ColumnConstraints();

        sutun2.setPercentWidth(50);

        kartlar.getColumnConstraints().addAll(
                sutun1, sutun2
        );

        kartlar.add(islemKarti(

                "Hasta Yönetimi",

                "Hasta kayıtlarını görüntüleyin ve yönetin.",

                "Hasta Yönetimi"

        ), 0, 0);

        kartlar.add(islemKarti(

                "Doktor ve Personel",

                "Doktor ve personel işlemlerine erişin.",

                "Doktor ve Personel"

        ), 1, 0);

        kartlar.add(islemKarti(

                "Acil Servis",

                "Acil servis kayıtlarını ve işlemlerini yönetin.",

                "Acil Servis"

        ), 0, 1);

        kartlar.add(islemKarti(

                "Hastane ve Raporlar",

                "Hastane verilerini ve raporları inceleyin.",

                "Hastane ve Raporlar"

        ), 1, 1);

        sayfa.getChildren().addAll(

                baslik,
                aciklama,
                hero,
                hizliIslemler,
                kartlar
        );

        ScrollPane scroll = new ScrollPane(sayfa);

        scroll.setFitToWidth(true);

        scroll.setHbarPolicy(
                ScrollPane.ScrollBarPolicy.NEVER
        );

        return scroll;
    }

    // =====================================
    // HIZLI ISLEM KARTLARI
    // =====================================

    private VBox islemKarti(
            String baslik,
            String aciklama,
            String hedef
    ) {

        FontIcon kartIkonu = menuIkonu(hedef);

        kartIkonu.setIconSize(27);

        kartIkonu.setIconColor(
                Color.web("#0076A8")
        );

        Label kartBaslik = etiket(
                baslik, "page-title"
        );

        kartBaslik.setStyle("-fx-font-size: 22px;");

        HBox kartBaslikAlani = new HBox(
                14, kartIkonu, kartBaslik
        );

        kartBaslikAlani.setAlignment(
                Pos.CENTER_LEFT
        );

        Label kartAciklama = etiket(
                aciklama, "subtitle"
        );

        kartAciklama.setWrapText(true);

        // Tum bolumlerde ortak mavi tema kullanilir.

        Button detay = buton(
                "Bölüme Git", "primary-button"
        );

        detay.setGraphic(
                ikonOlustur("fas-arrow-right")
        );

        detay.setGraphicTextGap(10);

        detay.setOnAction(
                e -> sayfaGoster(hedef)
        );

        VBox kart = new VBox(
                14, kartBaslikAlani, kartAciklama, detay
        );

        kart.getStyleClass().add("card");

        return kart;
    }

    // =====================================
    // DIJITAL ASISTAN TASARIMI
    // =====================================

    private VBox asistanOlustur() {

        FontIcon robot = ikonOlustur("fas-robot");

        robot.setIconSize(23);

        Label baslik = etiket(
                "DC MEDICA Asistan", "assistant-title"
        );

        Label durum = new Label("Yardım ve yönlendirme");

        durum.setStyle(
                "-fx-text-fill: #EAF4F9;"
                        + "-fx-font-size: 11px;"
        );

        VBox asistanBaslik = new VBox(
                3, baslik, durum
        );

        Region bosluk = new Region();

        HBox.setHgrow(bosluk, Priority.ALWAYS);

        Button kapa = buton(
                "", "primary-button"
        );

        kapa.setGraphic(
                ikonOlustur("fas-times")
        );

        kapa.setOnAction(
                e -> asistanAcKapat()
        );

        HBox baslikAlani = new HBox(
                10, robot, asistanBaslik, bosluk, kapa
        );

        baslikAlani.getStyleClass().add(
                "assistant-header"
        );

        baslikAlani.setAlignment(Pos.CENTER_LEFT);

        mesajAlani = new VBox(12);

        mesajAlani.setPadding(new Insets(15));

        sohbetScroll = new ScrollPane(mesajAlani);

        sohbetScroll.setFitToWidth(true);

        sohbetScroll.setHbarPolicy(
                ScrollPane.ScrollBarPolicy.NEVER
        );

        sohbetScroll.setStyle(

                "-fx-background: #EAF4F9;"
                        + "-fx-background-color: #EAF4F9;"
        );

        VBox.setVgrow(
                sohbetScroll, Priority.ALWAYS
        );

        mesajKutusu = new TextField();

        mesajKutusu.setPromptText(
                "Sorunuzu yazın..."
        );

        HBox.setHgrow(
                mesajKutusu, Priority.ALWAYS
        );

        Button gonder = buton(
                "", "primary-button"
        );

        gonder.setGraphic(
                ikonOlustur("fas-paper-plane")
        );

        gonder.setOnAction(
                e -> mesajGonder()
        );

        mesajKutusu.setOnAction(
                e -> mesajGonder()
        );

        HBox mesajGiris = new HBox(
                8, mesajKutusu, gonder
        );

        mesajGiris.setPadding(new Insets(12));

        asistanPaneli = new VBox(

                baslikAlani,
                sohbetScroll,
                mesajGiris
        );

        asistanPaneli.getStyleClass().add(
                "assistant-panel"
        );

        asistanPaneli.setPrefSize(370, 460);

        asistanPaneli.setMaxSize(370, 460);

        asistanPaneli.setManaged(false);

        asistanPaneli.setVisible(false);

        mesajEkle(

                "Merhaba! Ben DC MEDICA dijital "
                        + "asistanınızım. Size nasıl "
                        + "yardımcı olabilirim?",

                false
        );

        Button asistanButonu = buton(

                "Dijital Asistan",

                "assistant-launcher"
        );

        asistanButonu.setGraphic(
                menuIkonu("Dijital Asistan")
        );

        asistanButonu.setGraphicTextGap(10);

        asistanButonu.setOnAction(
                e -> asistanAcKapat()
        );

        VBox asistan = new VBox(
                12, asistanPaneli, asistanButonu
        );

        asistan.setAlignment(
                Pos.BOTTOM_RIGHT
        );

        asistan.setMaxSize(

                Region.USE_PREF_SIZE,

                Region.USE_PREF_SIZE
        );

        asistan.setPickOnBounds(false);

        return asistan;
    }

    private void asistanAcKapat() {

        boolean acik = !asistanPaneli.isVisible();

        asistanPaneli.setVisible(acik);

        asistanPaneli.setManaged(acik);

        if (acik) {

            mesajKutusu.requestFocus();
        }
    }

    // =====================================
    // ASISTAN MESAJ ISLEMLERI
    // =====================================

    private void mesajGonder() {

        String mesaj = mesajKutusu.getText().trim();

        if (mesaj.isEmpty()) {

            return;
        }

        mesajEkle(mesaj, true);

        mesajKutusu.clear();

        String hedef = sayfaBul(mesaj);

        if (hedef != null) {

            mesajEkle(

                    "İşleminiz için ilgili bölüme "
                            + "geçebilirsiniz: " + hedef,

                    false
            );

            Button git = buton(

                    hedef + " bölümüne git",

                    "primary-button"
            );

            git.setOnAction(e -> {

                sayfaGoster(hedef);
            });

            mesajAlani.getChildren().add(git);

        } else {

            mesajEkle(

                    "Hasta, doktor, personel, acil servis "
                            + "ve rapor işlemleri konusunda "
                            + "size yardımcı olabilirim. "
                            + "Hangi bölüme gitmek istiyorsunuz?",

                    false
            );
        }

        Platform.runLater(
                () -> sohbetScroll.setVvalue(1)
        );
    }

    private void mesajEkle(
            String mesaj, boolean kullanici
    ) {

        Label balon = etiket(

                mesaj,

                kullanici

                        ? "user-message"

                        : "assistant-message"
        );

        balon.setWrapText(true);

        balon.setMaxWidth(275);

        HBox satir = new HBox(balon);

        satir.setAlignment(

                kullanici

                        ? Pos.CENTER_RIGHT

                        : Pos.CENTER_LEFT
        );

        mesajAlani.getChildren().add(satir);
    }

    // =====================================
    // GLOBAL ARAMA VE ASISTAN YONLENDIRMESI
    // =====================================

    private String sayfaBul(String metin) {

        if (metin == null || metin.isBlank()) {

            return null;
        }

        String kelime = Normalizer.normalize(

                        metin.toLowerCase(Locale.ROOT),

                        Normalizer.Form.NFD

                ).replaceAll("\\p{M}", "")

                .replace('ı', 'i');

        if (kelime.contains("acil")
                || kelime.contains("ambulans")) {

            return "Acil Servis";
        }

        if (kelime.contains("doktor")
                || kelime.contains("personel")
                || kelime.contains("hekim")
                || kelime.contains("hemsire")) {

            return "Doktor ve Personel";
        }

        if (kelime.contains("rapor")
                || kelime.contains("istatistik")) {

            return "Hastane ve Raporlar";
        }

        if (kelime.contains("hastane")) {

            return "Hastane ve Raporlar";
        }

        if (kelime.contains("hasta")) {

            return "Hasta Yönetimi";
        }

        if (kelime.contains("ana sayfa")
                || kelime.contains("anasayfa")) {

            return "Ana Sayfa";
        }

        return null;
    }

    // =====================================
    // DIGER UYELERIN EKRANLARI
    // =====================================

    private VBox hazirlikSayfasi(String sayfaAdi) {

        FontIcon ikon = menuIkonu(sayfaAdi);

        ikon.setIconSize(65);

        ikon.setIconColor(
                Color.web("#0076A8")
        );

        Label baslik = etiket(
                sayfaAdi, "page-title"
        );

        Label bilgi = etiket(

                "Bu bölüm entegrasyon aşamasındadır.",

                "subtitle"
        );

        Button geri = buton(
                "Ana Sayfaya Dön", "primary-button"
        );

        geri.setOnAction(
                e -> sayfaGoster("Ana Sayfa")
        );

        VBox sayfa = new VBox(
                20, ikon, baslik, bilgi, geri
        );

        sayfa.getStyleClass().add("content-area");

        sayfa.setAlignment(Pos.CENTER);

        return sayfa;
    }

    // =====================================
    // IKON YONETIMI
    // =====================================

    private FontIcon menuIkonu(String isim) {

        String ikonKodu = switch (isim) {

            case "Ana Sayfa" -> "fas-home";

            case "Hasta Yönetimi" -> "fas-user-injured";

            case "Doktor ve Personel" -> "fas-user-md";

            case "Acil Servis" -> "fas-ambulance";

            case "Hastane ve Raporlar" -> "fas-chart-bar";

            case "Dijital Asistan" -> "fas-robot";

            case "Çıkış" -> "fas-sign-out-alt";

            default -> "fas-heartbeat";
        };

        return ikonOlustur(ikonKodu);
    }

    private FontIcon ikonOlustur(String ikonKodu) {

        FontIcon ikon = new FontIcon(ikonKodu);

        ikon.setIconSize(18);

        ikon.setIconColor(
                Color.web("#FFFFFF")
        );

        return ikon;
    }

    // =====================================
    // ORTAK YARDIMCI METOTLAR
    // =====================================

    private Label etiket(
            String metin, String stil
    ) {

        Label label = new Label(metin);

        label.getStyleClass().add(stil);

        return label;
    }

    private Button buton(
            String metin, String stil
    ) {

        Button button = new Button(metin);

        button.getStyleClass().add(stil);

        return button;
    }

    // =====================================
    // HATA YAKALAMA
    // =====================================

    private void hataGoster(String mesaj) {

        Alert alert = new Alert(
                Alert.AlertType.ERROR
        );

        alert.setTitle("DC MEDICA");

        alert.setHeaderText(
                "Bir hata oluştu"
        );

        alert.setContentText(mesaj);

        alert.showAndWait();
    }

    private void bilgiGoster(String mesaj) {

        Alert alert = new Alert(
                Alert.AlertType.INFORMATION
        );

        alert.setTitle("DC MEDICA");

        alert.setHeaderText(null);

        alert.setContentText(mesaj);

        alert.showAndWait();
    }

    // =====================================
    // UYGULAMAYI KAPATMA
    // =====================================

    @Override
    public void stop() {

        if (saatZamanlayici != null) {

            saatZamanlayici.stop();
        }
    }

    public static void main(String[] args) {

        launch(args);
    }
}