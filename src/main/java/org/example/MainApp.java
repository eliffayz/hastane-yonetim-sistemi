package org.example;

import javafx.animation.FadeTransition;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.geometry.Side;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.media.Media;
import javafx.scene.media.MediaPlayer;
import javafx.scene.media.MediaView;
import javafx.stage.Stage;
import javafx.util.Duration;

import org.kordamp.ikonli.javafx.FontIcon;

import java.net.URL;
import java.text.Normalizer;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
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
    private Runnable hastaneSayfasiYenile = () -> {};


    private Stage anaPencere;
    private BorderPane anaDuzen;
    private Label sayfaBasligi;
    private PersonelPaneli personelPaneli;
    private VBox asistanPaneli;
    private VBox mesajAlani;
    private ScrollPane sohbetScroll;
    private TextField mesajKutusu;
    private Timeline saatZamanlayici;
    private MediaPlayer tanitimOynatici;
    private Button bildirimButonu;
    private final Set<SistemBildirimi> okunanBildirimler = new LinkedHashSet<>();

    private record SistemBildirimi(String baslik, String aciklama,
                                   String hedef, String ikon) {}
    private record AramaSonucu(String baslik, String bilgi, String hedef) {}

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

        sayfaKaydet("Doktor ve Personel", this::personelPaneliniAl);

        // Acil servis, hasta yönetimi ve raporlar aynı veri kaynağını kullanır.
        sayfaKaydet("Acil Servis",
                () -> new AcilServisView(
                        ortakAcilServis, ortakHastane));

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

                // Sekme değişmese bile menüye geri dönünce ortak verileri yeniden oku.
                hastaneSayfasiYenile = () -> {
                    if (raporTab.isSelected()) {
                        raporEkrani.yenile();
                    } else {
                        hastaneEkrani.bilgileriYenile();
                    }
                };
            }

            hastaneSayfasiYenile.run();
            return hastaneSayfasi;
        });
    }

    private PersonelPaneli personelPaneliniAl() {
        if (personelPaneli == null) {
            personelPaneli = new PersonelPaneli();
        }

        // Doktor paneli her açıldığında en güncel hastane hastalarını alır.
        // Kopya liste, ortak Hasta nesnelerini kullanır; yeni demo hasta oluşturmaz.
        personelPaneli.setHastaKaynak(
                FXCollections.observableArrayList(ortakHastane.getHastalar()));
        return personelPaneli;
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

            tanitimVideosunuKapat();
            Node icerik = sayfa.get();

            anaDuzen.setCenter(icerik);

            sayfaBasligi.setText(sayfaAdi);
            bildirimSayisiniGuncelle();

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
                        e -> {
                            saatGuncelle.run();
                            bildirimSayisiniGuncelle();
                        }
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
        arama.setPromptText("Hasta, doktor, sicil veya bölüm ara...");
        arama.setPrefWidth(290);
        arama.setMinWidth(150);

        Button ara = buton("Ara", "primary-button");
        ara.setGraphic(ikonOlustur("fas-search"));
        ara.setGraphicTextGap(8);

        ContextMenu aramaMenusu = new ContextMenu();
        Runnable aramaIslemi = () -> aramaSonuclariniGoster(arama, aramaMenusu);
        ara.setOnAction(e -> aramaIslemi.run());
        arama.setOnAction(e -> aramaIslemi.run());
        arama.textProperty().addListener((o, eski, yeni) -> {
            if (aramaMenusu.isShowing()) aramaIslemi.run();
        });
        arama.setOnKeyPressed(e -> {
            if (e.getCode() == javafx.scene.input.KeyCode.ESCAPE) aramaMenusu.hide();
        });

        bildirimButonu = buton("Bildirimler", "primary-button");
        bildirimButonu.setGraphic(ikonOlustur("fas-bell"));
        bildirimButonu.setGraphicTextGap(8);
        bildirimButonu.setOnAction(e -> bildirimleriGoster());
        bildirimSayisiniGuncelle();

        Region ikinciBosluk = new Region();

        HBox.setHgrow(ikinciBosluk, Priority.ALWAYS);

        HBox altSatir = new HBox(
                12,
                sayfaBasligi,
                ikinciBosluk,
                arama,
                ara,
                bildirimButonu
        );

        altSatir.setAlignment(Pos.CENTER_LEFT);

        VBox ustMenu = new VBox(15, ustSatir, altSatir);

        ustMenu.getStyleClass().add("header");

        return ustMenu;
    }

    private List<SistemBildirimi> guncelBildirimler() {
        List<SistemBildirimi> liste = new ArrayList<>();
        liste.add(new SistemBildirimi("Hasta kayıtları",
                ortakHastane.getToplamHastaSayisi() + " hasta sistemde kayıtlı.",
                "Hasta Yönetimi", "fas-users"));
        liste.add(new SistemBildirimi("Acil servis özeti",
                ortakAcilServis.getBekleyenHastaSayisi() + " bekleyen, "
                        + ortakAcilServis.getTedavidekiHastaSayisi() + " tedavide kayıt.",
                "Acil Servis", "fas-ambulance"));
        liste.add(new SistemBildirimi("Hastane istatistikleri",
                ortakAcilServis.getToplamKayitSayisi() + " acil kayıt; "
                        + ortakHastane.getYatakKapasitesi() + " yatak kapasitesi.",
                "Hastane ve Raporlar", "fas-chart-bar"));
        if (personelPaneli != null) {
            long toplam = personelPaneli.getKayitlar().stream()
                    .filter(Doktor.class::isInstance).count();
            long musait = personelPaneli.getKayitlar().stream()
                    .filter(Doktor.class::isInstance).filter(Personel::isMusait).count();
            liste.add(new SistemBildirimi("Doktor kadrosu",
                    toplam + " doktor, " + musait + " panelde müsait.",
                    "Doktor ve Personel", "fas-user-md"));
        }
        return liste;
    }

    private void bildirimSayisiniGuncelle() {
        if (bildirimButonu == null) return;
        List<SistemBildirimi> liste = guncelBildirimler();
        // Yalnızca güncel içeriklerin okunma bilgisini tut.
        okunanBildirimler.retainAll(liste);
        long okunmayan = liste.stream().filter(b -> !okunanBildirimler.contains(b)).count();
        bildirimButonu.setText(okunmayan == 0 ? "Bildirimler" : "Bildirimler (" + okunmayan + ")");
    }

    private void bildirimleriGoster() {
        List<SistemBildirimi> liste = guncelBildirimler();
        Dialog<Void> pencere = new Dialog<>();
        pencere.initOwner(anaPencere);
        pencere.setTitle("DC MEDICA | Bildirim Merkezi");
        pencere.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);
        URL css = getClass().getResource("/css/style.css");
        if (css != null) pencere.getDialogPane().getStylesheets().add(css.toExternalForm());

        VBox icerik = new VBox(12);
        icerik.setPadding(new Insets(14));
        icerik.setPrefWidth(490);

        Label baslik = etiket("Bildirim Merkezi", "page-title");
        Label alt = etiket("Güncel sistem özeti • Açılışta ve veri değiştiğinde yenilenir.", "subtitle");
        alt.setWrapText(true);
        icerik.getChildren().addAll(baslik, alt);

        for (SistemBildirimi b : liste) {
            boolean yeni = !okunanBildirimler.contains(b);
            FontIcon simge = ikonOlustur(b.ikon());
            simge.setIconSize(23);
            simge.setIconColor(Color.web("#0876A8"));
            Label ad = etiket(b.baslik() + (yeni ? "  • Yeni" : ""), "card-title");
            Label detay = etiket(b.aciklama(), "subtitle");
            detay.setWrapText(true);
            VBox metin = new VBox(5, ad, detay);
            HBox.setHgrow(metin, Priority.ALWAYS);
            Button ac = buton("Aç", "primary-button");
            ac.setOnAction(e -> {
                pencere.close();
                sayfaGoster(b.hedef());
            });
            HBox kart = new HBox(12, simge, metin, ac);
            kart.setAlignment(Pos.CENTER_LEFT);
            kart.setPadding(new Insets(13));
            kart.setStyle("-fx-background-color: " + (yeni ? "#EEF7FC" : "#FFFFFF")
                    + "; -fx-background-radius: 13; -fx-border-color: #D8E5EF; -fx-border-radius: 13;");
            icerik.getChildren().add(kart);
        }

        okunanBildirimler.addAll(liste);
        bildirimSayisiniGuncelle();
        pencere.getDialogPane().setContent(icerik);
        pencere.showAndWait();
    }

    private List<AramaSonucu> aramaSonuclari(String sorgu) {
        String q = asistanMetni(sorgu);
        List<AramaSonucu> sonuc = new ArrayList<>();
        for (String sayfa : sayfalar.keySet()) {
            if (q.isBlank() || asistanMetni(sayfa).contains(q)
                    || sayfa.equals(sayfaBul(sorgu))) {
                sonuc.add(new AramaSonucu(sayfa, "Bölüm", sayfa));
            }
        }
        if (q.isBlank()) return sonuc;
        for (Hasta h : ortakHastane.getHastalar()) {
            String metin = asistanMetni(h.getAdSoyad() + " " + h.getHastaNo());
            if (metin.contains(q)) {
                sonuc.add(new AramaSonucu(h.getAdSoyad(), "Hasta • " + h.getHastaNo(), "Hasta Yönetimi"));
            }
        }
        for (Personel kisi : personelPaneliniAl().getKayitlar()) {
            String brans = kisi instanceof Doktor d ? d.getUzmanlikAlani() : "";
            String metin = asistanMetni(kisi.getAdSoyad() + " " + kisi.getPersonelNo()
                    + " " + kisi.getDepartman() + " " + brans);
            if (metin.contains(q)) {
                String tur = kisi instanceof Doktor ? "Doktor" : "Personel";
                sonuc.add(new AramaSonucu(kisi.getAdSoyad(),
                        tur + " • " + kisi.getPersonelNo() + " • " + kisi.getDepartman(),
                        "Doktor ve Personel"));
            }
        }
        return sonuc;
    }

    private void aramaSonuclariniGoster(TextField arama, ContextMenu menu) {
        List<AramaSonucu> sonuclar = aramaSonuclari(arama.getText());
        menu.getItems().clear();
        MenuItem baslik = new MenuItem(sonuclar.size() + " sonuç • Bölümü açmak için seçin");
        baslik.setDisable(true);
        menu.getItems().add(baslik);
        for (AramaSonucu s : sonuclar.stream().limit(10).toList()) {
            Label ad = new Label(s.baslik());
            ad.setStyle("-fx-font-size: 14px; -fx-font-weight: bold; -fx-text-fill: #163B68;");
            Label bilgi = new Label(s.bilgi());
            bilgi.setWrapText(true);
            bilgi.setStyle("-fx-font-size: 11px; -fx-text-fill: #52677B;");
            VBox satir = new VBox(3, ad, bilgi);
            satir.setPadding(new Insets(8, 14, 8, 10));
            satir.setPrefWidth(320);
            CustomMenuItem secenek = new CustomMenuItem(satir, true);
            secenek.setOnAction(e -> {
                menu.hide();
                sayfaGoster(s.hedef());
                arama.clear();
            });
            menu.getItems().add(secenek);
        }
        if (sonuclar.isEmpty()) {
            MenuItem bos = new MenuItem("Sonuç bulunamadı. Farklı bir ad veya numara yazın.");
            bos.setDisable(true);
            menu.getItems().add(bos);
        } else if (sonuclar.size() > 10) {
            MenuItem daha = new MenuItem("İlk 10 sonuç gösteriliyor. Aramayı daraltın.");
            daha.setDisable(true);
            menu.getItems().add(daha);
        }
        if (!menu.isShowing()) menu.show(arama, Side.BOTTOM, 0, 4);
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

        StackPane hero = tanitimAlaniOlustur();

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


    private StackPane tanitimAlaniOlustur() {

        StackPane goruntu = new StackPane();
        goruntu.getStyleClass().add("hospital-hero");

        goruntu.setMinHeight(520);
        goruntu.setPrefHeight(520);
        goruntu.setMaxHeight(520);
        goruntu.setMaxWidth(Double.MAX_VALUE);
        goruntu.setMinWidth(0);

        // Yuvarlatılmış köşeler
        javafx.scene.shape.Rectangle kirpma =
                new javafx.scene.shape.Rectangle();

        kirpma.widthProperty().bind(goruntu.widthProperty());
        kirpma.heightProperty().bind(goruntu.heightProperty());
        kirpma.setArcWidth(36);
        kirpma.setArcHeight(36);

        goruntu.setClip(kirpma);

        // Hastane fotoğrafı
        ImageView afis = new ImageView();

        URL fotograf = getClass().getResource(
                "/images/hastane-ana-ekran.jpg"
        );

        if (fotograf == null) {
            fotograf = getClass().getResource(
                    "/images/hastane.png"
            );
        }

        if (fotograf != null) {
            afis.setImage(new Image(fotograf.toExternalForm()));
        }

        afis.fitWidthProperty().bind(goruntu.widthProperty());
        afis.fitHeightProperty().bind(goruntu.heightProperty());

        afis.setPreserveRatio(false);
        afis.setSmooth(true);
        afis.setMouseTransparent(true);

        // Video alanı
        MediaView video = new MediaView();

        video.fitWidthProperty().bind(goruntu.widthProperty());
        video.fitHeightProperty().bind(goruntu.heightProperty());

        video.setPreserveRatio(false);
        video.setSmooth(true);
        video.setOpacity(0);
        video.setMouseTransparent(true);

        // Yazıların okunmasını sağlayan gölge
        Region golge = new Region();
        golge.getStyleClass().add("hospital-overlay");
        golge.setMouseTransparent(true);

        Label baslik = etiket(
                "Sağlıkta Güven,\nYönetimde Teknoloji",
                "hospital-hero-title"
        );

        Label aciklama = etiket(
                "DC MEDICA ile sağlık yönetiminde\n"
                        + "güven, kalite ve teknoloji.",
                "hospital-hero-text"
        );

        Button hastaButonu = buton(
                "Hasta Yönetimine Git",
                "hospital-hero-button"
        );

        hastaButonu.setGraphic(
                ikonOlustur("fas-arrow-right")
        );

        hastaButonu.setGraphicTextGap(10);

        hastaButonu.setOnAction(
                e -> sayfaGoster("Hasta Yönetimi")
        );

        VBox metinler = new VBox(
                18, baslik, aciklama, hastaButonu
        );

        metinler.setAlignment(Pos.CENTER_LEFT);
        metinler.setPadding(new Insets(35));
        metinler.setMaxWidth(500);
        metinler.setMaxHeight(Region.USE_PREF_SIZE);
        metinler.setPickOnBounds(false);

        StackPane.setAlignment(metinler, Pos.CENTER_LEFT);

        goruntu.getChildren().addAll(
                afis, video, golge, metinler
        );

        URL kaynak = getClass().getResource(
                "/videos/dc-medica-tanitim.mp4"
        );

        if (kaynak != null) {

            try {

                MediaPlayer oynatici = new MediaPlayer(
                        new Media(kaynak.toExternalForm())
                );

                tanitimOynatici = oynatici;

                oynatici.setMute(true);
                oynatici.setAutoPlay(false);
                oynatici.setCycleCount(MediaPlayer.INDEFINITE);

                video.setMediaPlayer(oynatici);

                FadeTransition gecis =
                        new FadeTransition(
                                Duration.millis(650), video
                        );

                javafx.animation.PauseTransition bekleme =
                        new javafx.animation.PauseTransition(
                                Duration.millis(180)
                        );

                Runnable videoyuGoster = () -> {

                    if (!goruntu.isHover()
                            || tanitimOynatici != oynatici) {
                        return;
                    }

                    gecis.stop();
                    gecis.setOnFinished(null);
                    gecis.setFromValue(video.getOpacity());
                    gecis.setToValue(1);
                    gecis.playFromStart();
                };

                oynatici.setOnPlaying(videoyuGoster);

                bekleme.setOnFinished(e -> {

                    if (goruntu.isHover()
                            && tanitimOynatici == oynatici) {

                        if (oynatici.getStatus()
                                == MediaPlayer.Status.PLAYING) {
                            videoyuGoster.run();
                        } else {
                            oynatici.play();
                        }
                    }
                });

                // Fare fotoğrafın üzerine geldiğinde
                goruntu.setOnMouseEntered(e -> {

                    gecis.stop();
                    gecis.setOnFinished(null);
                    bekleme.playFromStart();
                });

                // Fare fotoğraftan ayrıldığında
                goruntu.setOnMouseExited(e -> {

                    bekleme.stop();
                    gecis.stop();

                    gecis.setFromValue(video.getOpacity());
                    gecis.setToValue(0);

                    gecis.setOnFinished(olay -> {

                        if (!goruntu.isHover()
                                && tanitimOynatici == oynatici) {
                            oynatici.pause();
                        }
                    });

                    gecis.playFromStart();
                });

                oynatici.setOnError(() -> {

                    bekleme.stop();
                    gecis.stop();
                    video.setOpacity(0);
                });

            } catch (RuntimeException hata) {

                video.setOpacity(0);

                System.err.println(
                        "Tanıtım videosu açılamadı: "
                                + hata.getMessage()
                );
            }
        }

        return goruntu;
    }


    private void tanitimVideosunuKapat() {
        if (tanitimOynatici != null) {
            MediaPlayer eski = tanitimOynatici;
            tanitimOynatici = null;
            eski.dispose();
        }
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
                "Branş, doktor veya şikâyet yazın..."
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

                "Merhaba! Ben DC MEDICA dijital asistanıyım. "
                        + "Branş, doktor adı veya bölüm yazarak kadroyu inceleyebilirsiniz. "
                        + "Örneğin: Cildiye doktorları. Bu eğitim amaçlı demo tanı koymaz.",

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

        if (doktorYanitla(mesaj)) {
            Platform.runLater(() -> sohbetScroll.setVvalue(1));
            return;
        }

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
                            + "Branş veya doktor adı yazabilirsiniz. "
                            + "Şikâyetiniz için hasta kabul biriminden profesyonel destek alın. "
                            + "Acil bir durum varsa 112'yi arayın.",

                    false
            );
        }

        Platform.runLater(
                () -> sohbetScroll.setVvalue(1)
        );
    }

    // Türkçe karakterleri ve noktalama işaretlerini arama için sadeleştir.
    private static String asistanMetni(String metin) {
        if (metin == null) return "";
        return Normalizer.normalize(metin.toLowerCase(Locale.ROOT), Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .replace('ı', 'i')
                .replaceAll("[^a-z0-9]+", " ")
                .strip();
    }

    private static boolean ifadeVar(String metin, String ifade) {
        String anahtar = asistanMetni(ifade);
        return !anahtar.isBlank() && (" " + metin + " ").contains(" " + anahtar + " ");
    }

    private static boolean ifadelerdenBiriVar(String metin, String... ifadeler) {
        for (String ifade : ifadeler) {
            if (ifadeVar(metin, ifade)) return true;
        }
        return false;
    }

    // Bu sözlük yalnızca eğitim demosundaki kadro aramasını kolaylaştırır.
    // Tıbbi triyaj, tanı, tedavi veya randevu karar mekanizması değildir.
    private static final Map<String, List<String>> BRANS_TERIMLERI = Map.ofEntries(
            Map.entry("Dermatoloji", List.of("cildiye", "cilt", "sivilce", "sivilceler", "kaşıntı", "cilt döküntüsü", "akne", "cildim kaşınıyor", "cildimde kızarıklık", "sivilcem var", "kaşınıyorum")),
            Map.entry("Kulak Burun Boğaz", List.of("kbb", "kulak", "burun", "boğaz", "kulak ağrısı", "boğaz ağrısı", "kulağım ağrıyor", "boğazım ağrıyor", "burnum tıkalı", "burun akıntısı")),
            Map.entry("Göz Hastalıkları", List.of("göz", "göz doktoru", "gözlük", "gözüm kaşınıyor", "gözüm kızardı")),
            Map.entry("Ortopedi", List.of("ortopedi", "kemik", "eklem", "diz ağrısı", "dizim ağrıyor", "eklem ağrısı", "bileğim ağrıyor")),
            Map.entry("Fizik Tedavi", List.of("fizyoterapi", "rehabilitasyon", "fizik tedavi")),
            Map.entry("Dahiliye", List.of("iç hastalıkları", "dahiliye", "halsizlik", "halsizim", "ateşim var", "karın ağrısı", "karnım ağrıyor")),
            Map.entry("Pediatri", List.of("pediatri", "çocuk doktoru", "çocuk sağlığı", "çocuk hastalıkları", "çocuğum", "bebeğim")),
            Map.entry("Kardiyoloji", List.of("kardiyoloji", "kalp doktoru")),
            Map.entry("Nöroloji", List.of("nöroloji", "sinir hastalıkları", "baş ağrısı", "başım ağrıyor", "migren")),
            Map.entry("Beyin Cerrahisi", List.of("beyin cerrahisi", "beyin ve sinir cerrahisi")),
            Map.entry("Gastroenteroloji", List.of("gastroenteroloji", "mide", "mide doktoru", "hazımsızlık", "reflü", "mide ağrısı", "midem ağrıyor", "şişkinlik", "karın ağrısı", "karnım ağrıyor")),
            Map.entry("Üroloji", List.of("üroloji", "idrar", "ürolog", "idrar yaparken yanma")),
            Map.entry("Nefroloji", List.of("nefroloji", "böbrek doktoru")),
            Map.entry("Kadın Hastalıkları", List.of("kadın doğum", "jinekoloji", "kadın hastalıkları", "gebelik takibi")),
            Map.entry("Göğüs Hastalıkları", List.of("göğüs hastalıkları", "akciğer doktoru", "öksürük", "öksürüyorum")),
            Map.entry("Endokrinoloji", List.of("endokrinoloji", "tiroit", "tiroid", "diyabet kontrolü")),
            Map.entry("Psikiyatri", List.of("psikiyatri", "psikiyatrist", "uykusuzluk", "kaygı")),
            Map.entry("Romatoloji", List.of("romatoloji", "romatizma", "eklem ağrısı")),
            Map.entry("Radyoloji", List.of("radyoloji", "röntgen", "mr")),
            Map.entry("Genel Cerrahi", List.of("genel cerrahi")),
            Map.entry("Enfeksiyon Hastalıkları", List.of("enfeksiyon hastalıkları")),
            Map.entry("Acil Servis", List.of("acil tıp"))
    );

    private boolean doktorYanitla(String mesaj) {
        String metin = asistanMetni(mesaj);

        // Acil belirtilerden söz edildiğinde rutin doktor aramasını başlatma.
        // Anahtar kelimeler tüm acilleri kapsamaz; aciliyet tespiti yapmaz.
        if (ifadelerdenBiriVar(metin, "göğüs ağrısı", "göğsüm ağrıyor",
                "nefes alamıyorum", "nefes alma güçlüğü", "şiddetli nefes darlığı",
                "bilinç kaybı", "bilinci kapalı", "bayıldı", "ciddi kanama",
                "konuşma bozukluğu", "ani görme kaybı", "felç",
                "nöbet geçiriyor", "zehirlenme", "boğulma", "ani şiddetli baş ağrısı",
                "şiddetli karın ağrısı", "nefes darlığı", "kan kusma",
                "kendime zarar vermek", "intihar etmek")) {
            mesajEkle("Bu ifade acil değerlendirme gerektirebilir. "
                    + "Gerçek bir acil durumda 112'yi arayın; uygulamadan yanıt beklemeyin. "
                    + "Bu öğrenci projesi acil durumları değerlendiremez.", false);
            return true;
        }

        // Mevcut menü komutlarının davranışı değişmesin.
        if (Set.of("ana sayfa", "hasta yonetimi", "doktor ve personel",
                "acil servis", "hastane ve raporlar", "raporlar").contains(metin)
                || (ifadeVar(metin, "acil servis")
                && ifadelerdenBiriVar(metin, "ekran", "sayfa", "aç", "git"))) {
            return false;
        }

        Set<String> bolumler = new LinkedHashSet<>();
        for (Map.Entry<String, List<String>> kayit : BRANS_TERIMLERI.entrySet()) {
            if (ifadeVar(metin, kayit.getKey())
                    || kayit.getValue().stream().anyMatch(terim -> ifadeVar(metin, terim))) {
                bolumler.add(asistanMetni(kayit.getKey()));
            }
        }

        // Reyhan'ın panelindeki canlı listeyi kullan: eklenen ve silinen doktorlar
        // bir sonraki aramada otomatik olarak sonuçlara yansır.
        List<Doktor> doktorlar = personelPaneliniAl().getKayitlar().stream()
                .filter(Doktor.class::isInstance)
                .map(Doktor.class::cast)
                .toList();

        List<Doktor> eslesenler = doktorlar.stream()
                .filter(d -> bolumler.contains(asistanMetni(d.getDepartman()))
                        || bolumler.contains(asistanMetni(d.getUzmanlikAlani()))
                        || ifadeVar(metin, d.getDepartman())
                        || ifadeVar(metin, d.getUzmanlikAlani())
                        || ifadeVar(metin, d.getAdSoyad())
                        || ifadeVar(metin, d.getPersonelNo()))
                .sorted(Comparator.comparing((Doktor d) -> !d.isMusait())
                        .thenComparing(Doktor::getPersonelNo))
                .toList();

        if (eslesenler.isEmpty() && bolumler.isEmpty()) return false;

        if (eslesenler.isEmpty()) {
            mesajEkle("Bu arama için kayıtlı doktor bulunamadı. "
                    + "Branşı değiştirin veya hasta kabul birimine danışın. "
                    + "Gerçek bir acil durumda 112'yi arayın.", false);
            asistanMenuButonu("Doktor ve Personel", "Doktor listesini aç");
            return true;
        }

        long musait = eslesenler.stream().filter(Doktor::isMusait).count();
        String bolumOzeti = eslesenler.stream().map(Doktor::getDepartman)
                .distinct().sorted().collect(java.util.stream.Collectors.joining(", "));
        mesajEkle("İncelenebilecek bölüm seçenekleri: " + bolumOzeti + ". "
                + "Kadro aramanız için " + eslesenler.size() + " doktor bulundu; "
                + musait + " kayıt panelde müsait işaretli. "
                + "Bu bir tıbbi yönlendirme veya kesin randevu onayı değildir. "
                + "Uygun branşı sağlık personeliyle doğrulayın. Acil durumda 112'yi arayın.", false);

        for (Doktor d : eslesenler.stream().limit(8).toList()) {
            Label ad = new Label("Dr. " + d.getAdSoyad());
            ad.setWrapText(true);
            ad.setStyle("-fx-font-weight: bold; -fx-text-fill: #163B68;");

            Label brans = new Label(d.getUzmanlikAlani() + " | " + d.getPersonelNo());
            brans.setWrapText(true);
            brans.setStyle("-fx-text-fill: #475569;");

            Label durum = new Label((d.isMusait() ? "Müsait" : "Meşgul")
                    + " (panel durumu) • " + d.getVardiya());
            durum.setWrapText(true);
            durum.setStyle("-fx-text-fill: " + (d.isMusait() ? "#087A4F" : "#9A5B16")
                    + "; -fx-font-size: 11px;");

            VBox kart = new VBox(5, ad, brans, durum);
            kart.setMaxWidth(275);
            kart.setPadding(new Insets(11));
            kart.setStyle("-fx-background-color: white; -fx-background-radius: 12;"
                    + "-fx-border-color: #D5E4EF; -fx-border-radius: 12;");
            mesajAlani.getChildren().add(kart);
        }

        if (eslesenler.size() > 8) {
            mesajEkle("İlk 8 eşleşme gösteriliyor. Diğer kayıtlar için personel panelini açın.", false);
        }
        asistanMenuButonu("Doktor ve Personel", "Doktor ve Personel panelini aç");
        return true;
    }

    private void asistanMenuButonu(String hedef, String baslik) {
        Button git = buton(baslik, "primary-button");
        git.setWrapText(true);
        git.setMaxWidth(275);
        git.setOnAction(e -> sayfaGoster(hedef));
        mesajAlani.getChildren().add(git);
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

        tanitimVideosunuKapat();

        if (saatZamanlayici != null) {

            saatZamanlayici.stop();
        }
    }

    public static void main(String[] args) {

        launch(args);
    }
}
