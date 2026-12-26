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
    private VBox asistanSecenekAlani;
    private ScrollPane asistanSecenekScroll;
    private String asistanAramaModu = null;
    private Timeline saatZamanlayici;
    private MediaPlayer tanitimOynatici;
    private MediaPlayer doktorMuzikOynatici;
    private Button bildirimButonu;
    private final Set<SistemBildirimi> okunanBildirimler = new LinkedHashSet<>();

    private record SistemBildirimi(String baslik, String aciklama,
                                   String hedef, String ikon) {}
    private record AramaSonucu(
            String baslik,
            String bilgi,
            String hedef,
            String kategori,
            Personel personel
    ) {}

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
                // Okunamayan ortak veri dosyasının üzerine demo verisi yazma.
                Alert uyari = new Alert(Alert.AlertType.ERROR,
                        "Ortak hasta verileri okunamadı. Veri dosyası korunuyor; uygulama kapatılacak.");
                uyari.showAndWait();
                Platform.exit();
                return;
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
            new Alert(Alert.AlertType.ERROR, "Acil servis verileri okunamadı. Veri dosyası korunuyor; uygulama kapatılacak.").showAndWait();
            Platform.exit();
            return;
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

        // Ortak doktorlar hazır olduğunda, mevcut kayıtları silmeden acil hasta sayısını tamamla.
        PersonelPaneli baslangicPaneli = personelPaneliniAl();
        Set<String> baslangicDoktorlari = baslangicPaneli.getKayitlar().stream()
                .filter(Doktor.class::isInstance).map(Doktor.class::cast)
                .map(Doktor::getPersonelNo).collect(java.util.stream.Collectors.toSet());
        if (!baslangicDoktorlari.isEmpty()) {
            AcilServisBaslangicVerileri.tamamla(ortakHastane::getHastalar,
                    this::ortakHastaEkleKaydet, ortakAcilServis, baslangicDoktorlari);
            ortakAcilServis.baslangicTamamlandiIsaretle();
            try {
                ortakDosyaYonetimi.kaydet(ortakHastane);
                acilDosyaYonetimi.kaydet(ortakAcilServis);
            } catch (java.io.IOException e) {
                System.err.println("Acil başlangıç kayıtları kaydedilemedi: " + e.getMessage());
            }
        }

        sayfalariHazirla();

        // Uygulamanın bütün modülleri aynı üst navigasyonu kullanır.
        VBox ustBolum = new VBox(0, ustMenuOlustur(), yatayMenuOlustur());
        anaDuzen.setTop(ustBolum);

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

        Platform.runLater(() -> anaDuzen.requestFocus());
    }

    // =====================================
    // SAYFA YONETIMI
    // =====================================

    private void sayfalariHazirla() {

        sayfaKaydet("Ana Sayfa", this::anaSayfaOlustur);

        sayfaKaydet("Hasta Yönetimi",
                () -> new HastaYonetimTasarimi(ortakHastane, ortakDosyaYonetimi,
                        hastaNo -> ortakAcilServis.getKayitlar().stream().anyMatch(
                                k -> hastaNo.equalsIgnoreCase(k.getHasta().getHastaNo())),
                        personelPaneliniAl()).sevkKaynagi(ortakAcilServis));

        sayfaKaydet("Doktor ve Personel", this::personelPaneliniAl);

        // Acil servis, hasta yönetimi ve raporlar aynı veri kaynağını kullanır.
        sayfaKaydet("Acil Servis", () -> {
            PersonelPaneli panel = personelPaneliniAl();

            AcilServisView ekran = new AcilServisView(
                    ortakAcilServis,
                    ortakHastane::getHastalar,
                    this::ortakHastaEkleKaydet);

            ekran.setKaliciKaydet(() -> {
                try {
                    ortakDosyaYonetimi.kaydet(ortakHastane);
                    acilDosyaYonetimi.kaydet(ortakAcilServis);
                } catch (java.io.IOException ex) {
                    throw new IllegalStateException("Acil işlem bellekte yapıldı ancak dosyaya kaydedilemedi: " + ex.getMessage(), ex);
                }
            });
            ekran.setDoktorKaynagi(() -> panel.getKayitlar().stream()
                    .filter(Doktor.class::isInstance)
                    .map(Doktor.class::cast)
                    .map(d -> new AcilServisView.DoktorBilgisi(
                            d.getPersonelNo(),
                            d.getAdSoyad(),
                            d.getUzmanlikAlani(),
                            d.isMusait()))
                    .toList());

            return ekran;
        });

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
                    hastaneEkrani.bilgileriYenile();
                    raporEkrani.yenile();
                };
            }

            hastaneSayfasiYenile.run();
            return hastaneSayfasi;
        });
    }

    private PersonelPaneli personelPaneliniAl() {
        if (personelPaneli == null) {
            personelPaneli = new PersonelPaneli();
            personelPaneli.setAcilServis(ortakAcilServis);
            ortakAcilServis.setOrtakDoktorlar(() -> personelPaneli.getKayitlar().stream()
                    .filter(Doktor.class::isInstance).map(Doktor.class::cast).toList());
            ortakAcilServis.setDoktorBulucu(no -> personelPaneli.getKayitlar().stream()
                    .filter(Doktor.class::isInstance).map(Doktor.class::cast)
                    .filter(d -> d.getPersonelNo().equalsIgnoreCase(no)).findFirst().orElse(null));
        }

        // Doktor paneli her açıldığında en güncel hastane hastalarını alır.
        // Kopya liste, ortak Hasta nesnelerini kullanır; yeni demo hasta oluşturmaz.
        personelPaneli.setHastaKaynak(
                FXCollections.observableArrayList(ortakHastane.getHastalar()));
        personelPaneli.setRandevuKaynak(this::doktorRandevulariniGetir);
        personelPaneli.ortakDoktorDurumunuYenile();
        return personelPaneli;
    }

    // Her takvim sorgusunda güncel ortak hasta kayıtlarını salt okunur kullan.
    private java.util.List<PersonelPaneli.TakvimRandevusu> doktorRandevulariniGetir(
            Doktor doktor, java.time.LocalDate tarih) {
        java.util.List<PersonelPaneli.TakvimRandevusu> sonuc = new java.util.ArrayList<>();
        if (doktor == null || tarih == null) return sonuc;

        String adSoyad = doktor.getAdSoyad().strip();
        String sabitDoktorAdi = "Dr. " + adSoyad;
        String numaraliAd = sabitDoktorAdi + " (" + doktor.getPersonelNo() + ")";
        // Hasta Yönetimi aynı adlı doktorları personel numarasıyla ayırır.
        long ayniAdSayisi = personelPaneli.getKayitlar().stream()
                .filter(Doktor.class::isInstance)
                .map(Doktor.class::cast)
                .filter(d -> adSoyad.equalsIgnoreCase(d.getAdSoyad().strip()))
                .count();

        for (Hasta hasta : ortakHastane.getHastalar()) {
            java.util.Map<String, String> bilgiler = hasta.getHastaYonetimBilgileri();
            String kayitliDoktor = java.util.Objects.toString(bilgiler.get("doktor"), "").strip();
            boolean ayniDoktor = numaraliAd.equalsIgnoreCase(kayitliDoktor)
                    || (ayniAdSayisi == 1 && (sabitDoktorAdi.equalsIgnoreCase(kayitliDoktor)
                    || adSoyad.equalsIgnoreCase(kayitliDoktor)
                    || doktor.getDoktorUnvani().strip().equalsIgnoreCase(kayitliDoktor)));

            String randevuTarihi = java.util.Objects.toString(bilgiler.get("randevuTarihi"), "");
            String randevuSaati = java.util.Objects.toString(bilgiler.get("randevuSaati"), "").strip();
            if (!ayniDoktor || !tarih.toString().equals(randevuTarihi)
                    || randevuSaati.isBlank()) continue;

            try {
                java.time.LocalTime saat = java.time.LocalTime.parse(randevuSaati);
                String sikayet = java.util.Objects.toString(hasta.getHastalikBilgisi(), "").strip();
                sonuc.add(new PersonelPaneli.TakvimRandevusu(saat, hasta.getAdSoyad(),
                        sikayet.isBlank() ? "Şikâyet belirtilmemiş." : sikayet));
            } catch (java.time.format.DateTimeParseException e) {
                System.err.println("Geçersiz randevu saati: " + hasta.getHastaNo());
            }
        }
        for (AcilKayit k : ortakAcilServis.getKayitlar()) {
            if (!"SEVK".equals(k.getCikisSonucu()) || !doktor.getPersonelNo().equals(k.getSevkDoktorNo())
                    || k.getSevkZamani() == null || !tarih.equals(k.getSevkZamani().toLocalDate())) continue;
            sonuc.add(new PersonelPaneli.TakvimRandevusu(k.getSevkZamani().toLocalTime().withSecond(0).withNano(0),
                    k.getHasta().getAdSoyad(), "Acil sevk – muayene bekliyor (" + k.getKayitNo() + ")"));
        }
        sonuc.sort(java.util.Comparator.comparing(PersonelPaneli.TakvimRandevusu::saat));
        return sonuc;
    }

    private void ortakHastaEkleKaydet(Hasta hasta) {
        ortakHastane.hastaEkle(hasta);
        try {
            ortakDosyaYonetimi.kaydet(ortakHastane);
        } catch (java.io.IOException ex) {
            ortakHastane.hastaSil(hasta.getHastaNo());
            throw new IllegalStateException("Hasta ortak dosyaya kaydedilemedi.", ex);
        }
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

            if ("Doktor ve Personel".equals(sayfaAdi)) {
                doktorMuziginiBaslat();
            } else {
                doktorMuziginiDurdur();
            }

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
                yatayMenuStiliniGuncelle(buton);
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
        arama.setFocusTraversable(false);
        arama.setPromptText("Hasta, doktor, sicil veya bölüm ara...");
        arama.setPrefWidth(290);
        arama.setMinWidth(150);

        Button ara = buton("Ara", "primary-button");
        ara.setGraphic(ikonOlustur("fas-search"));
        ara.setGraphicTextGap(8);


        ContextMenu aramaMenusu = new ContextMenu();

        aramaMenusu.getStyleClass().add("dc-search-menu");
        aramaMenusu.setAutoHide(true);
        aramaMenusu.setHideOnEscape(true);

        arama.setPromptText(
                "Hasta, doktor, sicil veya bölüm ara..."
        );

        arama.setPrefWidth(340);

        javafx.animation.PauseTransition aramaBekleme =
                new javafx.animation.PauseTransition(
                        Duration.millis(180)
                );

        Runnable aramaIslemi = () -> {

            aramaBekleme.stop();

            aramaSonuclariniGoster(
                    arama, aramaMenusu
            );
        };

        ara.setOnAction(e -> aramaIslemi.run());

        arama.setOnAction(e -> aramaIslemi.run());

        aramaBekleme.setOnFinished(
                e -> aramaIslemi.run()
        );

        arama.textProperty().addListener(
                (obs, eski, yeni) -> {

                    aramaBekleme.stop();

                    if (yeni.isBlank()) {

                        aramaMenusu.hide();

                    } else {

                        aramaBekleme.playFromStart();
                    }
                }
        );

        arama.setOnKeyPressed(e -> {

            if (e.getCode()
                    == javafx.scene.input.KeyCode.ESCAPE) {

                aramaBekleme.stop();
                aramaMenusu.hide();

                e.consume();
            }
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

        VBox ustMenu = new VBox(8, ustSatir, altSatir);

        ustMenu.getStyleClass().add("header");
        ustMenu.setPadding(new Insets(10, 28, 10, 28));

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
        PersonelPaneli panel = personelPaneliniAl();

        long toplam = panel.getKayitlar().stream()
                .filter(Doktor.class::isInstance)
                .count();

        long musait = panel.getKayitlar().stream()
                .filter(Doktor.class::isInstance)
                .filter(Personel::isMusait)
                .count();

        liste.add(new SistemBildirimi(
                "Doktor kadrosu",
                toplam + " doktor, " + musait + " panelde müsait.",
                "Doktor ve Personel",
                "fas-user-md"
        ));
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

        javafx.stage.Popup popup = new javafx.stage.Popup();

        popup.setAutoHide(true);
        popup.setHideOnEscape(true);
        popup.setAutoFix(true);

        VBox panel = new VBox(16);
        panel.getStyleClass().add("notification-panel");
        panel.setPrefWidth(480);

        URL css = getClass().getResource("/css/style.css");

        if (css != null) {
            panel.getStylesheets().add(css.toExternalForm());
        }

        // Başlık alanı
        Label baslik = etiket(
                "Bildirim Merkezi",
                "notification-title"
        );

        Label ozet = etiket(
                "",
                "notification-subtitle"
        );

        VBox basliklar = new VBox(5, baslik, ozet);

        Region bosluk = new Region();
        HBox.setHgrow(bosluk, Priority.ALWAYS);

        Button kapat = new Button("✕");
        kapat.getStyleClass().add("notification-close");
        kapat.setOnAction(e -> popup.hide());

        HBox ustAlan = new HBox(
                12, basliklar, bosluk, kapat
        );

        ustAlan.setAlignment(Pos.CENTER_LEFT);

        // Kategori filtreleri
        ToggleGroup filtreGrubu = new ToggleGroup();

        HBox filtreler = new HBox(6);
        filtreler.setAlignment(Pos.CENTER_LEFT);

        String[] kategoriler = {
                "Tümü",
                "Okunmamış",
                "Acil",
                "Hasta",
                "Personel"
        };

        for (String kategori : kategoriler) {

            ToggleButton filtre = new ToggleButton(kategori);

            filtre.getStyleClass().add("notification-filter");
            filtre.setToggleGroup(filtreGrubu);
            filtre.setUserData(kategori);

            filtreler.getChildren().add(filtre);

            if (kategori.equals("Tümü")) {
                filtre.setSelected(true);
            }
        }

        // Kaydırılabilir bildirim alanı
        VBox bildirimListesi = new VBox(10);

        ScrollPane scroll = new ScrollPane(bildirimListesi);

        scroll.setFitToWidth(true);
        scroll.setPrefHeight(345);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);

        scroll.getStyleClass().add("notification-scroll");

        // Bildirim listesini güncelle
        Runnable yenile = () -> {

            List<SistemBildirimi> bildirimler =
                    guncelBildirimler();

            okunanBildirimler.retainAll(bildirimler);

            long okunmayan = bildirimler.stream()
                    .filter(b -> !okunanBildirimler.contains(b))
                    .count();

            ozet.setText(
                    okunmayan + " okunmamış bildirim"
            );

            bildirimListesi.getChildren().clear();

            Toggle secili = filtreGrubu.getSelectedToggle();

            String filtre = secili == null
                    ? "Tümü"
                    : secili.getUserData().toString();

            for (SistemBildirimi b : bildirimler) {

                boolean yeni =
                        !okunanBildirimler.contains(b);

                String kategori = switch (b.hedef()) {
                    case "Acil Servis" -> "Acil";
                    case "Hasta Yönetimi" -> "Hasta";
                    case "Doktor ve Personel" -> "Personel";
                    default -> "Sistem";
                };

                boolean goster = switch (filtre) {
                    case "Tümü" -> true;
                    case "Okunmamış" -> yeni;
                    default -> kategori.equals(filtre);
                };

                if (!goster) {
                    continue;
                }

                String renk = switch (kategori) {
                    case "Acil" -> "#C62940";
                    case "Personel" -> "#168565";
                    case "Hasta" -> "#0076A8";
                    default -> "#60788B";
                };

                // Bildirim simgesi
                FontIcon simge = ikonOlustur(b.ikon());

                simge.setIconSize(23);
                simge.setIconColor(Color.web(renk));

                StackPane simgeAlani = new StackPane(simge);

                simgeAlani.setMinSize(46, 46);
                simgeAlani.setMaxSize(46, 46);

                simgeAlani.setStyle(
                        "-fx-background-color: " + renk + "18;"
                                + "-fx-background-radius: 13;"
                );

                // Bildirim başlığı
                Label ad = etiket(
                        b.baslik(),
                        "notification-card-title"
                );

                ad.setWrapText(true);

                Region baslikBosluk = new Region();
                HBox.setHgrow(
                        baslikBosluk, Priority.ALWAYS
                );

                HBox kartBaslik = new HBox(8, ad, baslikBosluk);
                kartBaslik.setAlignment(Pos.CENTER_LEFT);

                if (yeni) {

                    javafx.scene.shape.Circle nokta =
                            new javafx.scene.shape.Circle(
                                    4, Color.web("#0076A8")
                            );

                    kartBaslik.getChildren().add(nokta);
                }

                Label detay = etiket(
                        b.aciklama(),
                        "notification-description"
                );

                detay.setWrapText(true);

                Label kategoriEtiketi = new Label(kategori);

                kategoriEtiketi.setStyle(
                        "-fx-background-color: " + renk + "18;"
                                + "-fx-text-fill: " + renk + ";"
                                + "-fx-background-radius: 8;"
                                + "-fx-padding: 4 9;"
                                + "-fx-font-size: 11px;"
                );

                VBox metin = new VBox(
                        7, kartBaslik, detay, kategoriEtiketi
                );

                HBox.setHgrow(metin, Priority.ALWAYS);

                HBox kart = new HBox(
                        12, simgeAlani, metin
                );

                kart.setAlignment(Pos.TOP_LEFT);

                kart.getStyleClass().add("notification-card");

                if (yeni) {
                    kart.getStyleClass().add(
                            "notification-card-unread"
                    );
                }

                // Bildirime basıldığında ilgili ekranı aç
                kart.setOnMouseClicked(e -> {

                    okunanBildirimler.add(b);

                    bildirimSayisiniGuncelle();

                    popup.hide();

                    sayfaGoster(b.hedef());
                });

                bildirimListesi.getChildren().add(kart);
            }

            if (bildirimListesi.getChildren().isEmpty()) {

                FontIcon bosIkon =
                        ikonOlustur("fas-check-circle");

                bosIkon.setIconSize(35);
                bosIkon.setIconColor(
                        Color.web("#168565")
                );

                Label bosMesaj = etiket(
                        "Bu kategoride bildirim bulunmuyor.",
                        "notification-subtitle"
                );

                VBox bosAlan = new VBox(
                        12, bosIkon, bosMesaj
                );

                bosAlan.setAlignment(Pos.CENTER);
                bosAlan.setPadding(new Insets(60, 10, 60, 10));

                bildirimListesi.getChildren().add(bosAlan);
            }

            bildirimSayisiniGuncelle();
        };

        filtreGrubu.selectedToggleProperty()
                .addListener((obs, eski, yeni) -> {

                    if (yeni == null && eski != null) {
                        filtreGrubu.selectToggle(eski);
                        return;
                    }

                    yenile.run();
                });

        // Tümünü okundu olarak işaretle
        Button tumunuOku = new Button(
                "Tümünü okundu olarak işaretle"
        );

        tumunuOku.getStyleClass().add(
                "notification-read-all"
        );

        tumunuOku.setMaxWidth(Double.MAX_VALUE);

        tumunuOku.setOnAction(e -> {

            okunanBildirimler.addAll(guncelBildirimler());

            yenile.run();
        });

        panel.getChildren().addAll(
                ustAlan,
                new Separator(),
                filtreler,
                scroll,
                new Separator(),
                tumunuOku
        );

        popup.getContent().add(panel);

        yenile.run();

        // Paneli bildirim butonunun altında aç
        javafx.geometry.Bounds konum =
                bildirimButonu.localToScreen(
                        bildirimButonu.getBoundsInLocal()
                );

        if (konum == null) {
            return;
        }

        popup.show(
                bildirimButonu,
                konum.getMaxX() - 480,
                konum.getMaxY() + 10
        );

        // Panel açıkken değişen verileri takip et
        List<SistemBildirimi> sonBildirimler =
                new ArrayList<>(guncelBildirimler());

        Timeline takip = new Timeline(

                new KeyFrame(Duration.seconds(1), e -> {

                    List<SistemBildirimi> guncel =
                            guncelBildirimler();

                    if (!sonBildirimler.equals(guncel)) {

                        sonBildirimler.clear();
                        sonBildirimler.addAll(guncel);

                        yenile.run();
                    }
                })
        );

        takip.setCycleCount(Timeline.INDEFINITE);
        takip.play();

        popup.setOnHidden(e -> takip.stop());

        // Yumuşak açılış animasyonu
        FadeTransition animasyon =
                new FadeTransition(
                        Duration.millis(200), panel
                );

        animasyon.setFromValue(0);
        animasyon.setToValue(1);
        animasyon.play();
    }

    private boolean aramaEslesiyor(
            String kaynak, String sorgu
    ) {

        String metin = asistanMetni(kaynak);
        String aranan = asistanMetni(sorgu);

        if (aranan.isBlank()) {
            return false;
        }

        for (String kelime : aranan.split(" ")) {

            if (!metin.contains(kelime)) {
                return false;
            }
        }

        return true;
    }

    private List<AramaSonucu> aramaSonuclari(
            String sorgu
    ) {

        List<AramaSonucu> sonuclar =
                new ArrayList<>();

        String q = asistanMetni(sorgu);

        // Yönetim ekranları
        for (String sayfa : sayfalar.keySet()) {

            if (q.isBlank()
                    || aramaEslesiyor(sayfa, q)
                    || sayfa.equals(sayfaBul(sorgu))) {

                sonuclar.add(new AramaSonucu(
                        sayfa,
                        "Yönetim ekranı",
                        sayfa,
                        "Bölüm",
                        null
                ));
            }
        }

        if (q.isBlank()) {
            return sonuclar;
        }

        PersonelPaneli panel = personelPaneliniAl();

        Set<String> departmanlar =
                new LinkedHashSet<>();

        // Doktor ve personel araması
        for (Personel kisi : panel.getKayitlar()) {

            String uzmanlik =
                    kisi instanceof Doktor d
                            ? d.getUzmanlikAlani()
                            : kisi.getDepartman();

            String kategori =
                    kisi instanceof Doktor
                            ? "Doktor"
                            : "Personel";

            departmanlar.add(kisi.getDepartman());
            departmanlar.add(uzmanlik);

            String aramaMetni =
                    kisi.getAdSoyad() + " "
                            + kisi.getPersonelNo() + " "
                            + kisi.getDepartman() + " "
                            + uzmanlik + " "
                            + kategori;

            if (aramaEslesiyor(aramaMetni, q)) {

                String ad = kisi.getAdSoyad();

                sonuclar.add(new AramaSonucu(
                        ad,
                        uzmanlik + " • "
                                + kisi.getPersonelNo(),
                        "Doktor ve Personel",
                        kategori,
                        kisi
                ));
            }
        }

        // Uzmanlık ve departman araması
        for (String departman : departmanlar) {

            if (departman != null
                    && !departman.isBlank()
                    && aramaEslesiyor(departman, q)) {

                sonuclar.add(new AramaSonucu(
                        departman,
                        "Uzmanlık ve doktor kadrosu",
                        "Doktor ve Personel",
                        "Bölüm",
                        null
                ));
            }
        }

        // Hasta araması
        for (Hasta hasta : ortakHastane.getHastalar()) {

            String aramaMetni =
                    hasta.getAdSoyad() + " "
                            + hasta.getHastaNo()
                            + " hasta";

            if (aramaEslesiyor(aramaMetni, q)) {

                sonuclar.add(new AramaSonucu(
                        hasta.getAdSoyad(),
                        "Hasta No: " + hasta.getHastaNo(),
                        "Hasta Yönetimi",
                        "Hasta",
                        null
                ));
            }
        }

        return sonuclar;
    }


// =====================================
// ARAMA KARTI FOTOĞRAF ALANI
// =====================================

    private StackPane aramaFotografi(
            AramaSonucu sonuc
    ) {

        StackPane alan = new StackPane();

        alan.setMinSize(52, 52);
        alan.setPrefSize(52, 52);
        alan.setMaxSize(52, 52);

        alan.getStyleClass().add("search-avatar");

        Image fotograf = null;

        if (sonuc.personel() != null
                && personelPaneli != null) {

            fotograf =
                    personelPaneli.getPersonelFotografi(
                            sonuc.personel()
                    );
        }

        if (fotograf != null && !fotograf.isError()) {

            ImageView resim = new ImageView(fotograf);

            double boyut = Math.min(
                    fotograf.getWidth(),
                    fotograf.getHeight()
            );

            resim.setViewport(
                    new javafx.geometry.Rectangle2D(
                            (fotograf.getWidth() - boyut) / 2,
                            (fotograf.getHeight() - boyut) / 2,
                            boyut,
                            boyut
                    )
            );

            resim.setFitWidth(52);
            resim.setFitHeight(52);
            resim.setPreserveRatio(true);
            resim.setSmooth(true);

            javafx.scene.shape.Rectangle kirpma =
                    new javafx.scene.shape.Rectangle(
                            52, 52
                    );

            kirpma.setArcWidth(20);
            kirpma.setArcHeight(20);

            resim.setClip(kirpma);

            alan.getChildren().add(resim);

        } else {

            String ikonKodu = switch (sonuc.kategori()) {

                case "Doktor" -> "fas-user-md";

                case "Hasta" -> "fas-user-injured";

                case "Personel" -> "fas-user";

                default -> "fas-hospital";
            };

            FontIcon ikon = ikonOlustur(ikonKodu);

            ikon.setIconSize(23);
            ikon.setIconColor(Color.web("#0076A8"));

            alan.getChildren().add(ikon);
        }

        return alan;
    }


// =====================================
// MODERN ARAMA SONUÇLARI
// =====================================

    private void aramaSonuclariniGoster(
            TextField arama,
            ContextMenu menu
    ) {

        List<AramaSonucu> sonuclar =
                aramaSonuclari(arama.getText());

        menu.getItems().clear();

        Label sonucSayisi = etiket(
                sonuclar.size() + " sonuç bulundu",
                "search-result-count"
        );

        CustomMenuItem ust =
                new CustomMenuItem(sonucSayisi, false);

        ust.setDisable(true);

        menu.getItems().add(ust);

        String[] kategoriler = {
                "Bölüm",
                "Doktor",
                "Personel",
                "Hasta"
        };

        int gosterilen = 0;

        for (String kategori : kategoriler) {

            List<AramaSonucu> grup =
                    sonuclar.stream()
                            .filter(s ->
                                    s.kategori().equals(kategori))
                            .toList();

            if (grup.isEmpty()) {
                continue;
            }

            Label kategoriBasligi = etiket(
                    kategori.toUpperCase(
                            Locale.forLanguageTag("tr-TR")
                    ) + " • " + grup.size(),
                    "search-category"
            );

            CustomMenuItem kategoriSatiri =
                    new CustomMenuItem(
                            kategoriBasligi, false
                    );

            kategoriSatiri.setDisable(true);

            menu.getItems().add(kategoriSatiri);

            for (AramaSonucu sonuc :
                    grup.stream().limit(5).toList()) {

                StackPane fotograf =
                        aramaFotografi(sonuc);

                Label ad = etiket(
                        sonuc.baslik(),
                        "search-result-title"
                );

                ad.setWrapText(true);

                Label bilgi = etiket(
                        sonuc.bilgi(),
                        "search-result-info"
                );

                bilgi.setWrapText(true);

                VBox metinler = new VBox(
                        5, ad, bilgi
                );

                HBox.setHgrow(
                        metinler, Priority.ALWAYS
                );

                // Güncel müsaitlik durumunu göster
                if (sonuc.personel() != null) {

                    boolean musait =
                            sonuc.personel().isMusait();

                    Label durum = new Label(
                            musait ? "● Müsait" : "● Meşgul"
                    );

                    durum.getStyleClass().add(
                            musait
                                    ? "search-available"
                                    : "search-busy"
                    );

                    metinler.getChildren().add(durum);
                }

                FontIcon ok = ikonOlustur(
                        "fas-chevron-right"
                );

                ok.setIconColor(
                        Color.web("#60788B")
                );

                ok.setIconSize(12);

                HBox kart = new HBox(
                        12, fotograf, metinler, ok
                );

                kart.setAlignment(Pos.CENTER_LEFT);

                kart.setPrefWidth(365);

                kart.getStyleClass().add(
                        "search-result-card"
                );

                CustomMenuItem secenek =
                        new CustomMenuItem(kart, true);

                secenek.setOnAction(e -> {

                    menu.hide();

                    arama.clear();

                    if (sonuc.personel() != null) {

                        personelProfilineGit(
                                sonuc.personel()
                        );

                    } else {

                        sayfaGoster(sonuc.hedef());
                    }
                });

                menu.getItems().add(secenek);

                gosterilen++;
            }
        }

        if (sonuclar.isEmpty()) {

            Label bos = etiket(
                    "Sonuç bulunamadı.\n"
                            + "Farklı bir isim veya sicil numarası deneyin.",
                    "search-result-info"
            );

            bos.setWrapText(true);
            bos.setPrefWidth(340);
            bos.setPadding(new Insets(16));

            menu.getItems().add(
                    new CustomMenuItem(bos, false)
            );

        } else if (gosterilen < sonuclar.size()) {

            MenuItem alt = new MenuItem(
                    "Daha fazla sonuç için aramayı daraltın."
            );

            alt.setDisable(true);

            menu.getItems().add(alt);
        }

        if (!menu.isShowing()) {

            menu.show(
                    arama,
                    Side.BOTTOM,
                    0,
                    6
            );
        }
    }


    // =====================================
    // YATAY UST MENU
    // =====================================

    private GridPane yatayMenuOlustur() {

        GridPane menu = new GridPane();
        menu.setAlignment(Pos.CENTER);
        menu.setHgap(5);
        menu.setMinWidth(0);
        menu.setMaxWidth(Double.MAX_VALUE);
        menu.setPadding(new Insets(6, 22, 6, 22));
        menu.setStyle("-fx-background-color: #103653;");

        menuButonlari.clear();

        // Tüm düğmeler tek satırda; uzun başlıklara daha geniş sütun.
        int toplamAgirlik = 0;
        List<Button> dugmeler = new ArrayList<>();
        List<Integer> agirliklar = new ArrayList<>();

        for (String isim : sayfalar.keySet()) {
            Button menuButonu = yatayMenuButonu(isim);
            menuButonu.setOnAction(e -> sayfaGoster(isim));
            menuButonlari.put(isim, menuButonu);
            int agirlik = Math.max(11, isim.length() + 3);
            dugmeler.add(menuButonu);
            agirliklar.add(agirlik);
            toplamAgirlik += agirlik;
        }

        Button destek = yatayMenuButonu("Dijital Asistan");
        destek.setOnAction(e -> asistanAcKapat());
        dugmeler.add(destek);
        agirliklar.add(17);
        toplamAgirlik += 17;

        Button cikis = yatayMenuButonu("Çıkış");
        cikis.setOnAction(e -> {
            Alert onay = new Alert(Alert.AlertType.CONFIRMATION);
            onay.setTitle("DC MEDICA");
            onay.setHeaderText("Uygulamadan çıkmak istiyor musunuz?");
            onay.showAndWait().ifPresent(sonuc -> {
                if (sonuc == ButtonType.OK) Platform.exit();
            });
        });
        dugmeler.add(cikis);
        agirliklar.add(8);
        toplamAgirlik += 8;

        for (int i = 0; i < dugmeler.size(); i++) {
            ColumnConstraints sutun = new ColumnConstraints();
            sutun.setPercentWidth(100.0 * agirliklar.get(i) / toplamAgirlik);
            sutun.setMinWidth(0);
            sutun.setHgrow(Priority.ALWAYS);
            menu.getColumnConstraints().add(sutun);
            menu.add(dugmeler.get(i), i, 0);
        }
        return menu;
    }

    private Button yatayMenuButonu(String isim) {
        Button dugme = buton(isim, "menu-button");
        dugme.setMinWidth(0);
        dugme.setMaxWidth(Double.MAX_VALUE);
        dugme.setMinHeight(43);
        dugme.setMaxHeight(Double.MAX_VALUE);
        dugme.setAlignment(Pos.CENTER);
        dugme.setWrapText(true);
        FontIcon ikon = menuIkonu(isim);
        ikon.setIconSize(16);
        dugme.setGraphic(ikon);
        dugme.setGraphicTextGap(7);
        yatayMenuStiliniGuncelle(dugme);
        dugme.hoverProperty().addListener((o, e, y) -> yatayMenuStiliniGuncelle(dugme));
        return dugme;
    }

    private void yatayMenuStiliniGuncelle(Button dugme) {
        boolean aktif = dugme.getStyleClass().contains("menu-button-active");
        String renk = aktif ? "#0076A8" : dugme.isHover() ? "#21536C" : "transparent";
        dugme.setStyle("-fx-background-color: " + renk + ";"
                + "-fx-background-radius: 8; -fx-text-fill: white;"
                + "-fx-alignment: center; -fx-font-size: 13px;"
                + "-fx-padding: 9 6; -fx-cursor: hand;"
                + (aktif ? "-fx-font-weight: bold;" : ""));
    }

    // =====================================
    // ANA SAYFA TASARIMI
    // =====================================

    private ScrollPane anaSayfaOlustur() {

        VBox sayfa = new VBox(20);
        sayfa.getStyleClass().add("content-area");

        Label baslik = etiket("Hastane Yönetim Merkezi", "page-title");
        Label aciklama = etiket(
                "Hastane operasyonlarını tek merkezden yönetin.", "subtitle");
        VBox sayfaBaslikAlani = new VBox(6, baslik, aciklama);

        StackPane hero = tanitimAlaniOlustur();

        sayfa.getChildren().addAll(
                sayfaBaslikAlani,
                hero,
                sayilarlaHastaneOlustur(),
                kurulusHikayesiOlustur(),
                tibbiBirimlerOlustur(),
                saglikTeknolojileriOlustur(),
                footerOlustur()
        );

        ScrollPane scroll = new ScrollPane(sayfa);
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        return scroll;
    }

    private VBox sayilarlaHastaneOlustur() {
        List<Doktor> doktorlar = personelPaneliniAl().getKayitlar().stream()
                .filter(Doktor.class::isInstance).map(Doktor.class::cast).toList();
        long uzmanlikSayisi = doktorlar.stream().map(Doktor::getUzmanlikAlani)
                .filter(a -> a != null && !a.isBlank()).distinct().count();
        VBox basliklar = new VBox(7,
                etiket("DC MEDICA • KURUMSAL", "home-section-tag"),
                etiket("Sayılarla DC MEDICA", "home-section-title"),
                etiket("Güçlü kadromuz, uzmanlığımız ve sağlık altyapımız.", "home-section-description"));
        basliklar.setAlignment(Pos.CENTER);
        HBox kartlar = new HBox(18,
                anaSayfaIstatistikKarti("fas-user-md", String.valueOf(doktorlar.size()), "Uzman Doktor"),
                anaSayfaIstatistikKarti("fas-users", String.valueOf(ortakHastane.getToplamHastaSayisi()), "Kayıtlı Hasta"),
                anaSayfaIstatistikKarti("fas-hospital", String.valueOf(uzmanlikSayisi), "Uzmanlık Alanı"),
                anaSayfaIstatistikKarti("fas-bed", String.valueOf(ortakHastane.getYatakKapasitesi()), "Yatak Kapasitesi"));
        VBox alan = new VBox(25, basliklar, kartlar);
        alan.getStyleClass().add("home-statistics-section");
        return alan;
    }

    private VBox anaSayfaIstatistikKarti(String ikonKodu, String deger, String baslik) {
        FontIcon ikon = ikonOlustur(ikonKodu);
        ikon.setIconSize(30);
        ikon.setIconColor(Color.web("#0076A8"));
        StackPane ikonAlani = new StackPane(ikon);
        ikonAlani.getStyleClass().add("home-stat-icon");
        ikonAlani.setMinSize(64, 64);
        ikonAlani.setMaxSize(64, 64);
        Region cizgi = new Region();
        cizgi.getStyleClass().add("home-stat-line");
        cizgi.setMinSize(36, 3);
        cizgi.setMaxSize(36, 3);
        VBox kart = new VBox(12, ikonAlani, etiket(deger, "home-stat-value"), cizgi,
                etiket(baslik, "home-stat-label"));
        kart.setAlignment(Pos.CENTER);
        kart.getStyleClass().add("home-stat-card");
        kart.setMinWidth(0);
        kart.setMaxWidth(Double.MAX_VALUE);
        kart.setPrefWidth(240);
        kart.setPrefHeight(205);
        HBox.setHgrow(kart, Priority.ALWAYS);
        return kart;
    }

    private VBox tibbiBirimlerOlustur() {
        VBox basliklar = new VBox(8,
                etiket("UZMANLIĞIMIZLA YANINIZDAYIZ", "home-section-tag"),
                etiket("Tıbbi Birimlerimiz", "home-section-title"),
                etiket("Alanında uzman hekimlerimizle kapsamlı sağlık hizmetleri.", "home-section-description"));
        basliklar.setAlignment(Pos.CENTER);
        List<String> birimler = personelPaneliniAl().getKayitlar().stream()
                .filter(Doktor.class::isInstance).map(Doktor.class::cast)
                .map(Doktor::getUzmanlikAlani).filter(a -> a != null && !a.isBlank())
                .distinct().sorted().limit(12).toList();
        GridPane kartlar = new GridPane();
        kartlar.setHgap(18);
        kartlar.setVgap(18);
        kartlar.setAlignment(Pos.CENTER);
        kartlar.setMaxWidth(Double.MAX_VALUE);
        for (int i = 0; i < 4; i++) {
            ColumnConstraints sutun = new ColumnConstraints();
            sutun.setPercentWidth(25);
            sutun.setHgrow(Priority.ALWAYS);
            kartlar.getColumnConstraints().add(sutun);
        }
        for (int i = 0; i < birimler.size(); i++) {
            kartlar.add(tibbiBirimKarti(birimler.get(i)), i % 4, i / 4);
        }
        Button tumu = new Button("Tüm Tıbbi Birimlerimiz  →");
        tumu.getStyleClass().add("home-department-all");
        tumu.setOnAction(e -> sayfaGoster("Doktor ve Personel"));
        VBox alan = new VBox(28, basliklar, kartlar, tumu);
        alan.setAlignment(Pos.CENTER);
        alan.getStyleClass().add("home-departments-section");
        return alan;
    }

    private Button tibbiBirimKarti(String birim) {
        FontIcon ikon = ikonOlustur(tibbiBirimIkonu(birim));
        ikon.setIconSize(32);
        ikon.setIconColor(Color.web("#0076A8"));
        StackPane ikonAlani = new StackPane(ikon);
        ikonAlani.getStyleClass().add("home-department-icon");
        ikonAlani.setMinSize(68, 68);
        ikonAlani.setMaxSize(68, 68);
        Label isim = etiket(birim, "home-department-name");
        isim.setWrapText(true);
        isim.setAlignment(Pos.CENTER);
        isim.setTextAlignment(javafx.scene.text.TextAlignment.CENTER);
        VBox icerik = new VBox(15, ikonAlani, isim, etiket("İncele  →", "home-department-link"));
        icerik.setAlignment(Pos.CENTER);
        Button kart = new Button();
        kart.setGraphic(icerik);
        kart.getStyleClass().add("home-department-card");
        kart.setMinWidth(0);
        kart.setMaxWidth(Double.MAX_VALUE);
        kart.setPrefHeight(185);
        kart.setOnAction(e -> sayfaGoster("Doktor ve Personel"));
        return kart;
    }

    private String tibbiBirimIkonu(String birim) {
        String ad = asistanMetni(birim);
        if (ad.contains("kalp") || ad.contains("kardiyoloji")) return "fas-heartbeat";
        if (ad.contains("noroloji") || ad.contains("beyin")) return "fas-brain";
        if (ad.contains("ortopedi")) return "fas-bone";
        if (ad.contains("cocuk")) return "fas-baby";
        if (ad.contains("goz")) return "fas-eye";
        if (ad.contains("dis")) return "fas-tooth";
        if (ad.contains("acil")) return "fas-ambulance";
        if (ad.contains("cerrahi")) return "fas-procedures";
        if (ad.contains("kadin")) return "fas-female";
        if (ad.contains("psikiyatri")) return "fas-brain";
        if (ad.contains("gogus")) return "fas-lungs";
        return "fas-stethoscope";
    }

    private VBox saglikTeknolojileriOlustur() {

        Label etiket = etiket(
                "GELECEĞİN SAĞLIK TEKNOLOJİLERİ",
                "home-section-tag"
        );

        Label baslik = etiket(
                "Sağlıkta Teknoloji",
                "home-section-title"
        );

        Label aciklama = etiket(
                "Modern teknoloji, uzman kadro ve bütünleşik sağlık hizmetleri.",
                "home-section-description"
        );

        VBox basliklar = new VBox(
                8, etiket, baslik, aciklama
        );

        basliklar.setAlignment(Pos.CENTER);

        GridPane kartlar = new GridPane();

        kartlar.setHgap(22);
        kartlar.setVgap(22);

        for (int i = 0; i < 4; i++) {

            ColumnConstraints sutun =
                    new ColumnConstraints();

            sutun.setPercentWidth(25);
            sutun.setMinWidth(0);
            sutun.setHgrow(Priority.ALWAYS);

            kartlar.getColumnConstraints().add(sutun);
        }

        kartlar.add(teknolojiKarti(
                "/images/teknoloji-mr.jpg",
                "fas-heartbeat",
                "İleri Görüntüleme Sistemleri",
                "Modern tanı ve görüntüleme teknolojileri."
        ), 0, 0);

        kartlar.add(teknolojiKarti(
                "/images/teknoloji-cerrahi.jpg",
                "fas-procedures",
                "Modern Cerrahi Teknolojileri",
                "Yenilikçi cerrahi uygulamalar."
        ), 1, 0);

        kartlar.add(teknolojiKarti(
                "/images/teknoloji-laboratuvar.jpg",
                "fas-flask",
                "Akıllı Laboratuvar Sistemleri",
                "Teknoloji destekli analiz süreçleri."
        ), 2, 0);

        kartlar.add(teknolojiKarti(
                "/images/teknoloji-dijital.jpg",
                "fas-desktop",
                "Dijital Hastane Yönetimi",
                "Entegre hasta, doktor ve acil servis yönetimi."
        ), 3, 0);

        VBox alan = new VBox(28, basliklar, kartlar);

        alan.getStyleClass().add(
                "home-technology-section"
        );

        return alan;
    }

    private VBox teknolojiKarti(
            String resimYolu,
            String ikonKodu,
            String baslik,
            String aciklama
    ) {

        StackPane gorsel = new StackPane();

        gorsel.setPrefHeight(200);
        gorsel.setMinHeight(200);
        gorsel.setMaxHeight(200);


        URL kaynak = getClass().getResource(resimYolu);

        if (kaynak != null) {

            Image resim = new Image(
                    kaynak.toExternalForm()
            );

            BackgroundSize boyut = new BackgroundSize(
                    100, 100,
                    true, true,
                    false, true
            );

            gorsel.setBackground(new Background(
                    new BackgroundImage(
                            resim,
                            BackgroundRepeat.NO_REPEAT,
                            BackgroundRepeat.NO_REPEAT,
                            BackgroundPosition.CENTER,
                            boyut
                    )
            ));

        } else {

            FontIcon ikon = ikonOlustur(ikonKodu);

            ikon.setIconSize(65);
            ikon.setIconColor(Color.web("#0076A8"));

            gorsel.getChildren().add(ikon);
        }

        Label ad = etiket(
                baslik, "home-technology-title"
        );

        Label detay = etiket(
                aciklama, "home-technology-text"
        );

        ad.setWrapText(true);
        detay.setWrapText(true);

        VBox metin = new VBox(12, ad, detay);

        metin.setPadding(new Insets(24));

        VBox kart = new VBox(gorsel, metin);

        kart.getStyleClass().add(
                "home-technology-card"
        );

        kart.setMaxWidth(Double.MAX_VALUE);
        kart.setMinWidth(0);

        javafx.scene.shape.Rectangle kirpma =
                new javafx.scene.shape.Rectangle();

        kirpma.widthProperty().bind(
                kart.widthProperty()
        );

        kirpma.heightProperty().bind(
                kart.heightProperty()
        );

        kirpma.setArcWidth(32);
        kirpma.setArcHeight(32);

        kart.setClip(kirpma);
        kart.setPrefHeight(350);

        return kart;
    }

    private VBox footerOlustur() {

        Label marka = etiket(
                "DC MEDICA", "footer-brand"
        );

        Label slogan = etiket(
                "Sağlıkta güven, hizmette mükemmellik.",
                "footer-text"
        );

        slogan.setWrapText(true);

        Region altinCizgi = new Region();
        altinCizgi.getStyleClass().add("footer-gold-line");
        altinCizgi.setMinSize(45, 3);
        altinCizgi.setMaxSize(45, 3);

        VBox markaAlani = new VBox(
                14, marka, altinCizgi, slogan
        );

        VBox kurumsal = new VBox(
                12,
                etiket("Kurumsal", "footer-heading"),
                footerBaglantisi("Ana Sayfa", "Ana Sayfa"),
                footerBaglantisi("Tıbbi Birimlerimiz",
                        "Doktor ve Personel"),
                footerBaglantisi("Hastane Yönetimi",
                        "Hastane ve Raporlar")
        );

        VBox hizmetler = new VBox(
                12,
                etiket("Hizmetlerimiz", "footer-heading"),
                footerBaglantisi("Hasta Yönetimi",
                        "Hasta Yönetimi"),
                footerBaglantisi("Doktorlarımız",
                        "Doktor ve Personel"),
                footerBaglantisi("Acil Servis",
                        "Acil Servis")
        );

        VBox iletisim = new VBox(
                12,
                etiket("Bize Ulaşın", "footer-heading"),
                footerIletisimSatiri(
                        "fas-phone", "444 55 44"),
                footerIletisimSatiri(
                        "fas-map-marker-alt", "İstanbul, Türkiye"),
                footerIletisimSatiri(
                        "fas-clock", "7/24 Acil Servis")
        );

        HBox sutunlar = new HBox(
                35, markaAlani, kurumsal,
                hizmetler, iletisim
        );

        for (VBox sutun : List.of(
                markaAlani, kurumsal, hizmetler, iletisim
        )) {
            sutun.setPrefWidth(250);
            sutun.setMinWidth(0);
            sutun.setMaxWidth(Double.MAX_VALUE);
            HBox.setHgrow(sutun, Priority.ALWAYS);
        }

        Region ayirici = new Region();
        ayirici.getStyleClass().add("footer-divider");
        ayirici.setMinHeight(1);
        ayirici.setMaxHeight(1);

        Label telif = etiket(
                "© 2026 DC MEDICA | Tüm hakları saklıdır.",
                "footer-copyright"
        );

        Label altBilgi = etiket(
                "Hastane ve Acil Servis Yönetim Sistemi",
                "footer-copyright"
        );

        VBox altAlan = new VBox(7, telif, altBilgi);
        altAlan.setAlignment(Pos.CENTER);

        VBox footer = new VBox(
                30, sutunlar, ayirici, altAlan
        );

        footer.getStyleClass().add("home-footer");

        return footer;
    }

    private Button footerBaglantisi(
            String metin, String hedef
    ) {

        Button dugme = new Button(metin);

        dugme.getStyleClass().add("footer-link");
        dugme.setWrapText(true);

        dugme.setOnAction(e -> sayfaGoster(hedef));

        return dugme;
    }

    private HBox footerIletisimSatiri(
            String ikonKodu, String metin
    ) {

        FontIcon ikon = ikonOlustur(ikonKodu);

        ikon.setIconSize(17);
        ikon.setIconColor(Color.web("#C6A66A"));

        Label yazi = etiket(metin, "footer-text");
        yazi.setWrapText(true);

        HBox satir = new HBox(10, ikon, yazi);
        satir.setAlignment(Pos.CENTER_LEFT);

        return satir;
    }

    private StackPane tanitimAlaniOlustur() {
        StackPane goruntu = new StackPane();
        goruntu.getStyleClass().add("hospital-hero");
        goruntu.setMinHeight(520);
        goruntu.setPrefHeight(520);
        goruntu.setMaxHeight(520);
        goruntu.setMinWidth(0);
        goruntu.setMaxWidth(Double.MAX_VALUE);
        goruntu.setPickOnBounds(true);
        goruntu.setStyle("-fx-background-color: #103653;");

        javafx.scene.shape.Rectangle kirpma = new javafx.scene.shape.Rectangle();
        kirpma.widthProperty().bind(goruntu.widthProperty());
        kirpma.heightProperty().bind(goruntu.heightProperty());
        kirpma.setArcWidth(36);
        kirpma.setArcHeight(36);
        goruntu.setClip(kirpma);

        ImageView afis = anaSayfaKapakGorseli(goruntu,
                "/images/hastane-ana-ekran.jpg", "/images/hastane.png");

        // Video oranını korur; kaynak görüntü ortadan kırpılarak alanı doldurur.
        MediaView video = new MediaView();
        video.fitWidthProperty().bind(goruntu.widthProperty());
        video.fitHeightProperty().bind(goruntu.heightProperty());
        video.setPreserveRatio(true);
        video.setSmooth(true);
        video.setOpacity(0);
        video.setMouseTransparent(true);

        Region videoArka = new Region();
        videoArka.setStyle("-fx-background-color: #101820;");
        videoArka.setMouseTransparent(true);
        videoArka.opacityProperty().bind(video.opacityProperty());

        Region golge = new Region();
        golge.getStyleClass().add("hospital-overlay");
        golge.setMouseTransparent(true);

        Label baslik = etiket("Sağlıkta Güven,\nYönetimde Teknoloji", "hospital-hero-title");
        baslik.setStyle("-fx-font-size: 38px;");
        baslik.setWrapText(true);
        Label aciklama = etiket("DC MEDICA ile sağlık yönetiminde\ngüven, kalite ve teknoloji.",
                "hospital-hero-text");
        aciklama.setWrapText(true);
        Button hastaButonu = buton("Hasta Yönetimine Git", "hospital-hero-button");
        hastaButonu.setGraphic(ikonOlustur("fas-arrow-right"));
        hastaButonu.setGraphicTextGap(10);
        hastaButonu.setOnAction(e -> sayfaGoster("Hasta Yönetimi"));

        VBox metinler = new VBox(18, baslik, aciklama, hastaButonu);
        metinler.setAlignment(Pos.CENTER_LEFT);
        metinler.setPadding(new Insets(35));
        metinler.setMaxWidth(640);
        metinler.setMinWidth(0);
        metinler.setMaxHeight(Region.USE_PREF_SIZE);
        metinler.setPickOnBounds(false);
        StackPane.setAlignment(metinler, Pos.CENTER_LEFT);

        goruntu.getChildren().addAll(afis, videoArka, video, golge, metinler);

        URL kaynak = getClass().getResource("/videos/dc-medica-tanitim.mp4");
        if (kaynak == null) {
            System.err.println("Tanıtım videosu kaynağı bulunamadı: /videos/dc-medica-tanitim.mp4");
            return goruntu;
        }

        try {
            Media medya = new Media(kaynak.toExternalForm());
            MediaPlayer oynatici = new MediaPlayer(medya);
            tanitimOynatici = oynatici;

            oynatici.setMute(true);
            oynatici.setAutoPlay(false);
            oynatici.setCycleCount(1);

            oynatici.setOnEndOfMedia(() -> {
                oynatici.seek(javafx.util.Duration.ZERO);
                oynatici.play();
            });

            video.setMediaPlayer(oynatici);

            // Letterbox yerine cover: video kaynağını görüntü alanının
            // en-boy oranında kırp. MediaView boyutu ve yerleşimi değişmez.
            Runnable videoKirpmasiniGuncelle = () -> {
                double alanGenislik = goruntu.getWidth();
                double alanYukseklik = goruntu.getHeight();
                double videoGenislik = medya.getWidth();
                double videoYukseklik = medya.getHeight();
                if (alanGenislik <= 0 || alanYukseklik <= 0
                        || videoGenislik <= 0 || videoYukseklik <= 0) return;

                double oran = alanGenislik / alanYukseklik;
                double kirpGenislik = Math.min(videoGenislik, videoYukseklik * oran);
                double kirpYukseklik = Math.min(videoYukseklik, videoGenislik / oran);

                video.setViewport(new javafx.geometry.Rectangle2D(
                        (videoGenislik - kirpGenislik) / 2,
                        (videoYukseklik - kirpYukseklik) / 2,
                        kirpGenislik, kirpYukseklik));
            };
            goruntu.widthProperty().addListener((o, e, y) -> videoKirpmasiniGuncelle.run());
            goruntu.heightProperty().addListener((o, e, y) -> videoKirpmasiniGuncelle.run());
            medya.widthProperty().addListener((o, e, y) -> videoKirpmasiniGuncelle.run());
            medya.heightProperty().addListener((o, e, y) -> videoKirpmasiniGuncelle.run());
            videoKirpmasiniGuncelle.run();

            FadeTransition gecis = new FadeTransition(Duration.millis(300), video);

            java.util.function.BooleanSupplier oynatilmali = () ->
                    tanitimOynatici == oynatici
                            && goruntu.isHover();

            Runnable goster = () -> {
                if (!oynatilmali.getAsBoolean()) return;
                gecis.stop();
                gecis.setFromValue(video.getOpacity());
                gecis.setToValue(1);
                gecis.playFromStart();
            };

            Runnable durumGuncelle = () -> {
                if (tanitimOynatici != oynatici) return;
                if (oynatilmali.getAsBoolean()) {
                    if (oynatici.getStatus() == MediaPlayer.Status.PLAYING) {
                        goster.run();
                    } else {
                        oynatici.play();
                    }
                } else {
                    gecis.stop();
                    gecis.setFromValue(video.getOpacity());
                    gecis.setToValue(0);
                    gecis.playFromStart();
                    oynatici.pause();
                }
            };

            // İlk hover, medya henüz hazır değilken gerçekleşse de onReady tekrar dener.
            oynatici.setOnReady(() -> {
                videoKirpmasiniGuncelle.run();
                durumGuncelle.run();
            });
            oynatici.setOnPlaying(goster);
            goruntu.hoverProperty().addListener((obs, eski, yeni) -> durumGuncelle.run());

            Runnable videoHatasi = () -> {
                gecis.stop();
                video.setOpacity(0);
                System.err.println("Tanıtım videosu hatası: "
                        + (oynatici.getError() != null ? oynatici.getError() : medya.getError()));
            };
            oynatici.setOnError(videoHatasi);
            medya.setOnError(videoHatasi);
        } catch (RuntimeException hata) {
            video.setOpacity(0);
            System.err.println("Tanıtım videosu açılamadı: " + hata.getMessage());
        }
        return goruntu;
    }

    private ImageView anaSayfaKapakGorseli(StackPane alan, String... yollar) {
        ImageView gorsel = new ImageView();
        for (String yol : yollar) {
            URL kaynak = getClass().getResource(yol);
            if (kaynak != null) {
                gorsel.setImage(new Image(kaynak.toExternalForm()));
                break;
            }
        }
        gorsel.fitWidthProperty().bind(alan.widthProperty());
        gorsel.fitHeightProperty().bind(alan.heightProperty());
        gorsel.setPreserveRatio(true);
        gorsel.setSmooth(true);
        gorsel.setMouseTransparent(true);
        Runnable guncelle = () -> {
            Image resim = gorsel.getImage();
            double w = alan.getWidth(), h = alan.getHeight();
            if (resim == null || w <= 0 || h <= 0
                    || resim.getWidth() <= 0 || resim.getHeight() <= 0) return;
            double oran = w / h;
            double iw = resim.getWidth(), ih = resim.getHeight();
            double vw = Math.min(iw, ih * oran);
            double vh = Math.min(ih, iw / oran);
            gorsel.setViewport(new javafx.geometry.Rectangle2D(
                    (iw - vw) / 2, (ih - vh) / 2, vw, vh));
        };
        alan.widthProperty().addListener((o, e, y) -> guncelle.run());
        alan.heightProperty().addListener((o, e, y) -> guncelle.run());
        return gorsel;
    }

    private void tanitimVideosunuKapat() {
        if (tanitimOynatici != null) {
            MediaPlayer eski = tanitimOynatici;
            tanitimOynatici = null;
            eski.dispose();
        }
    }
    private void doktorMuziginiBaslat() {
        if (doktorMuzikOynatici != null) {
            return;
        }

        try {
            URL kaynak = getClass().getResource(
                    "/audio/doktorlar-jenerik.mp3"
            );

            if (kaynak == null) {
                System.err.println("Doktor jenerik müziği bulunamadı.");
                return;
            }

            Media medya = new Media(kaynak.toExternalForm());

            doktorMuzikOynatici = new MediaPlayer(medya);
            doktorMuzikOynatici.setVolume(0.25);
            doktorMuzikOynatici.setCycleCount(1);
            doktorMuzikOynatici.play();

        } catch (RuntimeException e) {
            doktorMuziginiDurdur();
            System.err.println("Müzik hatası: " + e.getMessage());
        }
    }

    private void doktorMuziginiDurdur() {
        if (doktorMuzikOynatici != null) {
            doktorMuzikOynatici.stop();
            doktorMuzikOynatici.dispose();
            doktorMuzikOynatici = null;
        }
    }

    // =====================================
    // HIZLI ISLEM KARTLARI
    // =====================================

    private VBox islemKarti(String baslik, String aciklama, String hedef) {
        FontIcon kartIkonu = menuIkonu(hedef);
        kartIkonu.setIconSize(23);
        kartIkonu.setIconColor(Color.web("#0076A8"));

        Label kartBaslik = etiket(baslik, "page-title");
        kartBaslik.setStyle("-fx-font-size: 17px;");
        kartBaslik.setWrapText(true);
        kartBaslik.setMinWidth(0);
        HBox.setHgrow(kartBaslik, Priority.ALWAYS);

        HBox kartBaslikAlani = new HBox(9, kartIkonu, kartBaslik);
        kartBaslikAlani.setAlignment(Pos.CENTER_LEFT);

        Label kartAciklama = etiket(aciklama, "subtitle");
        kartAciklama.setWrapText(true);
        kartAciklama.setStyle("-fx-font-size: 13px;");

        Button detay = buton("Bölüme Git", "primary-button");
        detay.setGraphic(ikonOlustur("fas-arrow-right"));
        detay.setGraphicTextGap(7);
        detay.setStyle("-fx-font-size: 13px; -fx-padding: 9 13;");
        detay.setOnAction(e -> sayfaGoster(hedef));

        Region bosluk = new Region();
        VBox.setVgrow(bosluk, Priority.ALWAYS);
        VBox kart = new VBox(9, kartBaslikAlani, kartAciklama, bosluk, detay);
        kart.getStyleClass().add("card");
        kart.setStyle("-fx-padding: 15;");
        kart.setMinWidth(0);
        kart.setMaxWidth(Double.MAX_VALUE);
        kart.setPrefHeight(166);
        return kart;
    }

    private VBox kurulusHikayesiOlustur() {
        Label baslik = etiket("Kuruluş Hikâyemiz", "page-title");

        StackPane fotograf = new StackPane();
        fotograf.setMinWidth(0);
        fotograf.setPrefHeight(270);
        fotograf.setMinHeight(270);
        fotograf.setMaxHeight(270);
        fotograf.setStyle("-fx-background-color: #103653;");
        fotograf.getChildren().add(anaSayfaKapakGorseli(fotograf,
                "/images/hasta-karsilama.jpg", "/images/hastane-ana-ekran.jpg", "/images/hastane.png"));
        javafx.scene.shape.Rectangle clip = new javafx.scene.shape.Rectangle();
        clip.widthProperty().bind(fotograf.widthProperty());
        clip.heightProperty().bind(fotograf.heightProperty());
        clip.setArcWidth(22);
        clip.setArcHeight(22);
        fotograf.setClip(clip);

        Label alt = new Label("İnsana değer veren sağlık anlayışı");
        alt.setWrapText(true);
        alt.setStyle("-fx-font-size: 25px; -fx-font-weight: bold; -fx-text-fill: #103653;");
        Label hikaye = new Label("DC MEDICA, güveni, kaliteyi ve dijital teknolojiyi "
                + "bir araya getiren bir hastane yönetimi konsepti olarak geliştirildi.\n\n"
                + "Hasta, doktor, acil servis ve hastane yönetimini tek merkezde "
                + "buluşturarak daha düzenli, erişilebilir ve verimli bir sağlık deneyimi "
                + "sunmayı amaçlıyoruz.");
        hikaye.setWrapText(true);
        hikaye.setStyle("-fx-font-size: 15px; -fx-text-fill: #526B7D; -fx-line-spacing: 5px;");
        VBox yazi = new VBox(16, alt, hikaye);
        yazi.setMinWidth(0);
        yazi.setAlignment(Pos.CENTER_LEFT);
        yazi.setPadding(new Insets(14, 12, 14, 10));

        GridPane hikayePanel = new GridPane();
        hikayePanel.getStyleClass().add("card");
        hikayePanel.setStyle("-fx-padding: 18;");
        hikayePanel.setHgap(22);
        hikayePanel.setVgap(12);
        ColumnConstraints sol = new ColumnConstraints();
        sol.setPercentWidth(43);
        sol.setMinWidth(0);
        ColumnConstraints sag = new ColumnConstraints();
        sag.setPercentWidth(57);
        sag.setMinWidth(0);
        ColumnConstraints tek = new ColumnConstraints();
        tek.setPercentWidth(100);
        tek.setMinWidth(0);
        hikayePanel.getColumnConstraints().addAll(sol, sag);
        hikayePanel.add(fotograf, 0, 0);
        hikayePanel.add(yazi, 1, 0);
        hikayePanel.widthProperty().addListener((o, e, n) -> {
            if (n.doubleValue() <= 0) return;
            boolean dar = n.doubleValue() < 680;
            if (dar == (hikayePanel.getColumnConstraints().size() == 1)) return;
            hikayePanel.getColumnConstraints().setAll(dar ? new ColumnConstraints[]{tek}
                    : new ColumnConstraints[]{sol,sag});
            GridPane.setColumnIndex(yazi, dar ? 0 : 1);
            GridPane.setRowIndex(yazi, dar ? 1 : 0);
        });

        VBox misyon = kurumsalBilgiKarti("Misyonumuz",
                "Hasta odaklı, güvenilir ve erişilebilir sağlık hizmetleri yaklaşımını desteklemek.",
                "fas-heart");
        VBox vizyon = kurumsalBilgiKarti("Vizyonumuz",
                "Teknoloji ve yenilikçi yönetim anlayışıyla geleceğin dijital hastane modelini geliştirmek.",
                "fas-eye");
        HBox degerler = new HBox(18, misyon, vizyon);
        HBox.setHgrow(misyon, Priority.ALWAYS);
        HBox.setHgrow(vizyon, Priority.ALWAYS);
        return new VBox(16, baslik, hikayePanel, degerler);
    }

    private VBox kurumsalBilgiKarti(String baslik, String aciklama, String ikonKodu) {
        FontIcon ikon = ikonOlustur(ikonKodu);
        ikon.setIconSize(24);
        ikon.setIconColor(Color.web("#0076A8"));
        StackPane ikonKutu = new StackPane(ikon);
        ikonKutu.setMinSize(48, 48);
        ikonKutu.setMaxSize(48, 48);
        ikonKutu.setStyle("-fx-background-color: #E6F4F9; -fx-background-radius: 14;");
        Label ad = new Label(baslik);
        ad.setStyle("-fx-font-size: 20px; -fx-font-weight: bold; -fx-text-fill: #103653;");
        Label metin = new Label(aciklama);
        metin.setWrapText(true);
        metin.setStyle("-fx-font-size: 15px; -fx-text-fill: #526B7D;");
        VBox bilgi = new VBox(8, ad, metin);
        HBox.setHgrow(bilgi, Priority.ALWAYS);
        HBox satir = new HBox(14, ikonKutu, bilgi);
        satir.setAlignment(Pos.TOP_LEFT);
        VBox kart = new VBox(satir);
        kart.getStyleClass().add("card");
        kart.setStyle("-fx-padding: 22;");
        kart.setMinWidth(0);
        kart.setMaxWidth(Double.MAX_VALUE);
        kart.setPrefWidth(300);
        return kart;
    }

    private VBox iletisimAlaniOlustur() {
        Label baslik = new Label("Bize Ulaşın");
        baslik.setStyle("-fx-font-size: 30px; -fx-font-weight: bold; -fx-text-fill: white;");
        Label aciklama = new Label("İletişim bilgileri ve yönetim desteği");
        aciklama.setStyle("-fx-font-size: 15px; -fx-text-fill: #BBD9E6;");
        VBox mesaj = new VBox(5, baslik, aciklama);
        HBox.setHgrow(mesaj, Priority.ALWAYS);

        Button destek = new Button("Dijital Asistan   →");
        destek.setStyle("-fx-background-color: #0076A8; -fx-text-fill: white;"
                + "-fx-font-size: 15px; -fx-font-weight: bold; -fx-background-radius: 9;"
                + "-fx-padding: 13 19; -fx-cursor: hand;");
        destek.setOnAction(e -> asistanAcKapat());
        HBox ust = new HBox(18, mesaj, destek);
        ust.setAlignment(Pos.CENTER_LEFT);

        Region bolucu = new Region();
        bolucu.setMinHeight(1);
        bolucu.setMaxHeight(1);
        bolucu.setStyle("-fx-background-color: #41657A;");

        Label telefon = new Label(iletisimDegeri(ortakHastane.getTelefon()));
        Label adres = new Label(iletisimDegeri(ortakHastane.getAdres()));
        VBox bilgiler = new VBox(12, altBilgiBasligi("İletişim"),
                iletisimBilgisiKarti("Telefon", telefon, "fas-phone"),
                iletisimBilgisiKarti("Adres", adres, "fas-map-marker-alt"));

        VBox yonetim = new VBox(9, altBilgiBasligi("Yönetim"),
                altBilgiBaglanti("Hasta Yönetimi", () -> sayfaGoster("Hasta Yönetimi")),
                altBilgiBaglanti("Doktor ve Personel", () -> sayfaGoster("Doktor ve Personel")),
                altBilgiBaglanti("Acil Servis", () -> sayfaGoster("Acil Servis")),
                altBilgiBaglanti("Hastane ve Raporlar", () -> sayfaGoster("Hastane ve Raporlar")));

        VBox yardim = new VBox(9, altBilgiBasligi("Destek"),
                altBilgiBaglanti("Ana Sayfa", () -> sayfaGoster("Ana Sayfa")),
                altBilgiBaglanti("Dijital Asistan", this::asistanAcKapat),
                altBilgiBaglanti("Hastane bilgilerini görüntüle",
                        () -> sayfaGoster("Hastane ve Raporlar")));

        GridPane alt = new GridPane();
        alt.setHgap(30);
        alt.setVgap(20);
        for (double oran : new double[]{42, 30, 28}) {
            ColumnConstraints c = new ColumnConstraints();
            c.setPercentWidth(oran);
            c.setMinWidth(0);
            alt.getColumnConstraints().add(c);
        }
        alt.add(bilgiler,0,0);
        alt.add(yonetim,1,0);
        alt.add(yardim,2,0);

        Label marka = new Label("DC MEDICA  ·  Hastane ve Acil Servis Yönetim Merkezi");
        marka.setWrapText(true);
        marka.setStyle("-fx-text-fill: #BBD9E6; -fx-font-size: 12px;");
        VBox alan = new VBox(22, ust, bolucu, alt, marka);
        alan.setPadding(new Insets(28,30,34,30));
        alan.setStyle("-fx-background-color: #103653; -fx-background-radius: 18;");
        VBox.setMargin(alan,new Insets(0,0,60,0));
        alan.sceneProperty().addListener((o,e,n) -> {
            if(n != null) {
                telefon.setText(iletisimDegeri(ortakHastane.getTelefon()));
                adres.setText(iletisimDegeri(ortakHastane.getAdres()));
            }
        });
        return alan;
    }

    private Label altBilgiBasligi(String metin) {
        Label baslik = new Label(metin);
        baslik.setStyle("-fx-text-fill: white; -fx-font-size: 17px; -fx-font-weight: bold;");
        return baslik;
    }

    private Button altBilgiBaglanti(String metin, Runnable islem) {
        Button b = new Button(metin + "  ›");
        b.setWrapText(true);
        b.setAlignment(Pos.CENTER_LEFT);
        b.setMaxWidth(Double.MAX_VALUE);
        String stil = "-fx-background-color: transparent; -fx-text-fill: #D1E8F3;"
                + "-fx-font-size: 14px; -fx-padding: 5 0; -fx-cursor: hand;";
        b.setStyle(stil);
        b.setOnMouseEntered(e -> b.setStyle(stil + "-fx-underline: true; -fx-text-fill: white;"));
        b.setOnMouseExited(e -> b.setStyle(stil));
        b.setOnAction(e -> islem.run());
        return b;
    }

    private String iletisimDegeri(String bilgi) {
        return bilgi == null || bilgi.isBlank() ? "Henüz tanımlanmadı" : bilgi;
    }

    private VBox iletisimBilgisiKarti(String baslik, Label deger, String ikonKodu) {
        FontIcon ikon = ikonOlustur(ikonKodu);
        ikon.setIconColor(Color.web("#8DD4EE"));
        ikon.setIconSize(18);
        Label etiket = new Label(baslik);
        etiket.setStyle("-fx-text-fill: #8DD4EE; -fx-font-size: 13px;");
        HBox ust = new HBox(8, ikon, etiket);
        ust.setAlignment(Pos.CENTER_LEFT);
        deger.setStyle("-fx-font-size: 16px; -fx-text-fill: white;");
        deger.setWrapText(true);
        VBox alan = new VBox(5, ust, deger);
        alan.setMinWidth(0);
        alan.setMaxWidth(Double.MAX_VALUE);
        return alan;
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
        sohbetScroll.setMinHeight(0);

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


        asistanSecenekAlani = new VBox(8);

        asistanSecenekAlani.getStyleClass().add(
                "assistant-options"
        );

        asistanSecenekScroll =
                new ScrollPane(asistanSecenekAlani);

        asistanSecenekScroll.setFitToWidth(true);

        asistanSecenekScroll.setHbarPolicy(
                ScrollPane.ScrollBarPolicy.NEVER
        );

        asistanSecenekScroll.getStyleClass().add(
                "assistant-options-scroll"
        );

        asistanPaneli = new VBox(
                baslikAlani,
                sohbetScroll,
                asistanSecenekScroll,
                mesajGiris
        );

        asistanPaneli.getStyleClass().add(
                "assistant-panel"
        );

        asistanPaneli.setPrefSize(440, 600);
        asistanPaneli.setMaxSize(440, 600);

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

        asistanAnaMenu();
        return asistan;
    }


// =====================================
// DIJITAL ASISTAN - ANA MENU
// =====================================

    private void asistanAnaMenu() {

        asistanAramaModu = null;

        asistanSecenekleriGoster(
                List.of(
                        "Doktor bul",
                        "Müsait doktorlar",
                        "Departmanlar",
                        "Hastane bilgileri"
                ),
                this::asistanAnaSecim,
                true
        );
    }


// =====================================
// SECENEK BUTONLARI
// =====================================

    private void asistanSecenekleriGoster(
            List<String> secenekler,
            java.util.function.Consumer<String> islem,
            boolean anaMenu
    ) {

        asistanSecenekAlani.getChildren().clear();

        GridPane grid = new GridPane();

        grid.setHgap(8);
        grid.setVgap(8);

        ColumnConstraints sutun1 =
                new ColumnConstraints();

        sutun1.setPercentWidth(50);

        ColumnConstraints sutun2 =
                new ColumnConstraints();

        sutun2.setPercentWidth(50);

        grid.getColumnConstraints().addAll(
                sutun1, sutun2
        );

        for (int i = 0; i < secenekler.size(); i++) {

            String secenek = secenekler.get(i);

            Button secim = new Button(secenek);

            secim.getStyleClass().add(
                    "assistant-option"
            );

            secim.setWrapText(true);

            secim.setMaxWidth(Double.MAX_VALUE);

            secim.setMinHeight(
                    anaMenu ? 68 : 42
            );

            if (anaMenu) {

                String ikonKodu = switch (secenek) {

                    case "Doktor bul" ->
                            "fas-user-md";

                    case "Müsait doktorlar" ->
                            "fas-calendar-check";

                    case "Departmanlar" ->
                            "fas-hospital";

                    default ->
                            "fas-info-circle";
                };

                FontIcon ikon = ikonOlustur(ikonKodu);

                ikon.setIconSize(24);

                ikon.setIconColor(
                        Color.web("#0076A8")
                );

                secim.setGraphic(ikon);

                secim.setContentDisplay(
                        ContentDisplay.TOP
                );

                secim.setGraphicTextGap(8);
            }

            secim.setOnAction(e -> {

                islem.accept(secenek);

                Platform.runLater(
                        () -> sohbetScroll.setVvalue(1)
                );
            });

            grid.add(secim, i % 2, i / 2);
        }

        if (!secenekler.isEmpty()) {

            asistanSecenekAlani
                    .getChildren().add(grid);
        }

        if (!anaMenu) {

            Button geri = new Button(
                    "← Ana menüye dön"
            );

            geri.getStyleClass().add(
                    "assistant-back"
            );

            geri.setMaxWidth(Double.MAX_VALUE);

            geri.setOnAction(e -> {

                mesajEkle(
                        "Başka hangi konuda yardımcı olabilirim?",
                        false
                );

                asistanAnaMenu();
            });

            asistanSecenekAlani
                    .getChildren().add(geri);
        }

        double yukseklik = anaMenu
                ? 180
                : Math.min(
                190,
                60 + Math.ceil(
                        secenekler.size() / 2.0
                ) * 50
        );

        asistanSecenekScroll.setMinHeight(yukseklik);
        asistanSecenekScroll.setPrefHeight(yukseklik);
        asistanSecenekScroll.setMaxHeight(yukseklik);

        VBox.setVgrow(
                asistanSecenekScroll,
                Priority.NEVER
        );

        asistanSecenekScroll.setVvalue(0);

        asistanSecenekScroll.setPrefHeight(
                yukseklik
        );

        asistanSecenekScroll.setMaxHeight(
                yukseklik
        );

        asistanSecenekScroll.setVvalue(0);
    }


// =====================================
// ANA MENU SECIMLERI
// =====================================

    private void asistanAnaSecim(
            String secim
    ) {

        asistanAramaModu = null;

        mesajEkle(secim, true);

        switch (secim) {

            case "Doktor bul" -> {

                mesajEkle(
                        "Doktoru hangi bilgiye göre aramak istersiniz?",
                        false
                );

                asistanSecenekleriGoster(
                        List.of(
                                "Doktor adı",
                                "Uzmanlık alanı",
                                "Sicil numarası"
                        ),
                        this::asistanAramaSecimi,
                        false
                );
            }

            case "Müsait doktorlar" -> {

                mesajEkle(
                        "Hangi bölümdeki müsait doktorları görmek istersiniz?",
                        false
                );

                asistanDepartmanlariGoster(true);
            }

            case "Departmanlar" -> {

                mesajEkle(
                        "Hangi departman hakkında bilgi almak istersiniz?",
                        false
                );

                asistanDepartmanlariGoster(false);
            }

            case "Hastane bilgileri" -> {

                mesajEkle(
                        "Hastanemiz hakkında ne öğrenmek istersiniz?",
                        false
                );

                asistanSecenekleriGoster(
                        List.of(
                                "Hasta sayısı",
                                "Yatak kapasitesi",
                                "Doktor ve personel sayısı",
                                "Acil servis durumu"
                        ),
                        this::asistanHastaneBilgisi,
                        false
                );
            }
        }
    }


// =====================================
// GUNCEL DOKTOR LISTESI
// =====================================

    private List<Doktor> asistanDoktorlariAl() {

        return personelPaneliniAl()
                .getKayitlar()
                .stream()
                .filter(Doktor.class::isInstance)
                .map(Doktor.class::cast)
                .toList();
    }


// =====================================
// DEPARTMAN SECIMI
// =====================================

    private void asistanDepartmanlariGoster(
            boolean sadeceMusait
    ) {

        List<String> departmanlar =
                new ArrayList<>();

        departmanlar.add("Tüm departmanlar");

        departmanlar.addAll(

                asistanDoktorlariAl()
                        .stream()
                        .map(Doktor::getDepartman)
                        .filter(d ->
                                d != null && !d.isBlank())
                        .distinct()
                        .sorted()
                        .toList()
        );

        asistanSecenekleriGoster(

                departmanlar,

                departman -> {

                    mesajEkle(departman, true);

                    List<Doktor> doktorlar =
                            asistanDoktorlariAl()
                                    .stream()
                                    .filter(d ->

                                            departman.equals(
                                                    "Tüm departmanlar"
                                            )

                                                    || asistanMetni(
                                                    d.getDepartman()
                                            ).equals(
                                                    asistanMetni(
                                                            departman
                                                    )
                                            )
                                    )
                                    .filter(d ->
                                            !sadeceMusait
                                                    || d.isMusait()
                                    )
                                    .toList();

                    asistanDoktorKartlariGoster(
                            doktorlar,
                            sadeceMusait
                    );
                },

                false
        );
    }


// =====================================
// DOKTOR ARAMA YONTEMI
// =====================================

    private void asistanAramaSecimi(
            String secim
    ) {

        mesajEkle(secim, true);

        asistanAramaModu = secim;

        String soru = switch (secim) {

            case "Doktor adı" ->
                    "Aramak istediğiniz doktorun adını yazınız.";

            case "Uzmanlık alanı" ->
                    "Aramak istediğiniz uzmanlık alanını yazınız.";

            default ->
                    "Doktorun sicil numarasını yazınız.";
        };

        mesajEkle(soru, false);

        asistanSecenekleriGoster(
                List.of(),
                s -> {},
                false
        );

        mesajKutusu.requestFocus();
    }


// =====================================
// DOKTOR ARAMA SONUCLARI
// =====================================

    private void asistanYonlendirmeliArama(
            String sorgu
    ) {

        String mod = asistanAramaModu;

        asistanAramaModu = null;

        List<Doktor> bulunanlar =
                asistanDoktorlariAl()
                        .stream()
                        .filter(d -> {

                            String kaynak = switch (mod) {

                                case "Doktor adı" ->
                                        d.getAdSoyad();

                                case "Uzmanlık alanı" ->
                                        d.getUzmanlikAlani()
                                                + " "
                                                + d.getDepartman();

                                default ->
                                        d.getPersonelNo();
                            };

                            return aramaEslesiyor(
                                    kaynak, sorgu
                            );
                        })
                        .toList();

        asistanDoktorKartlariGoster(
                bulunanlar,
                false
        );
    }


// =====================================
// FOTOGRAFLI DOKTOR KARTLARI
// =====================================

    private void asistanDoktorKartlariGoster(
            List<Doktor> doktorlar,
            boolean sadeceMusait
    ) {

        if (doktorlar.isEmpty()) {

            mesajEkle(

                    sadeceMusait

                            ? "Bu bölümde şu anda müsait olarak işaretlenmiş doktor bulunmuyor."

                            : "Aramanıza uygun doktor bulunamadı.",

                    false
            );

        } else {

            mesajEkle(
                    doktorlar.size() + " "
                            + (sadeceMusait
                            ? "müsait doktor"
                            : "doktor")
                            + " bulundu.",
                    false
            );

            for (Doktor doktor :
                    doktorlar.stream().limit(10).toList()) {

                AramaSonucu sonuc = new AramaSonucu(
                        doktor.getAdSoyad(),
                        doktor.getUzmanlikAlani(),
                        "Doktor ve Personel",
                        "Doktor",
                        doktor
                );

                StackPane fotograf =
                        aramaFotografi(sonuc);

                Label ad = etiket(
                        doktor.getAdSoyad(),
                        "assistant-doctor-name"
                );

                ad.setWrapText(true);

                Label uzmanlik = etiket(
                        doktor.getUzmanlikAlani(),
                        "assistant-doctor-info"
                );

                uzmanlik.setWrapText(true);

                Label durum = new Label(

                        doktor.isMusait()
                                ? "● Müsait"
                                : "● Meşgul"
                );

                durum.getStyleClass().add(
                        doktor.isMusait()
                                ? "search-available"
                                : "search-busy"
                );

                Label vardiya = etiket(
                        "Vardiya: " + doktor.getVardiya(),
                        "assistant-doctor-info"
                );

                vardiya.setWrapText(true);

                VBox metin = new VBox(
                        6, ad, uzmanlik, durum, vardiya
                );

                metin.getChildren().add(
                        asistanProfilButonu(doktor)
                );

                HBox.setHgrow(
                        metin, Priority.ALWAYS
                );

                HBox kart = new HBox(
                        12, fotograf, metin
                );

                kart.setAlignment(Pos.CENTER_LEFT);

                kart.getStyleClass().add(
                        "assistant-doctor-card"
                );

                kart.setMaxWidth(350);

                mesajAlani.getChildren().add(kart);
            }

            if (doktorlar.size() > 10) {

                mesajEkle(
                        "İlk 10 doktor gösteriliyor. Tüm kayıtlar için doktor panelini açabilirsiniz.",
                        false
                );
            }
        }

        asistanMenuButonu(
                "Doktor ve Personel",
                "Doktor ve Personel panelini aç"
        );

        asistanSecenekleriGoster(
                List.of(),
                s -> {},
                false
        );

        Platform.runLater(
                () -> sohbetScroll.setVvalue(1)
        );
    }


// =====================================
// GUNCEL HASTANE BILGILERI
// =====================================

    private void asistanHastaneBilgisi(
            String secim
    ) {

        mesajEkle(secim, true);

        switch (secim) {

            case "Hasta sayısı" -> {

                mesajEkle(
                        "Hastanemizde "
                                + ortakHastane.getToplamHastaSayisi()
                                + " kayıtlı hasta bulunmaktadır.",
                        false
                );

                asistanMenuButonu(
                        "Hasta Yönetimi",
                        "Hasta Yönetimini aç"
                );
            }

            case "Yatak kapasitesi" -> {

                mesajEkle(
                        "Hastanemizin toplam yatak kapasitesi "
                                + ortakHastane.getYatakKapasitesi()
                                + " yataktır.",
                        false
                );

                asistanMenuButonu(
                        "Hastane ve Raporlar",
                        "Hastane bilgilerini aç"
                );
            }

            case "Doktor ve personel sayısı" -> {

                long doktorSayisi =
                        asistanDoktorlariAl().size();

                int toplam =
                        personelPaneliniAl()
                                .getKayitlar().size();

                mesajEkle(
                        "Hastanemizde "
                                + doktorSayisi
                                + " doktor ve "
                                + (toplam - doktorSayisi)
                                + " diğer personel bulunmaktadır.",
                        false
                );

                asistanMenuButonu(
                        "Doktor ve Personel",
                        "Personel kadrosunu aç"
                );
            }

            case "Acil servis durumu" -> {

                mesajEkle(
                        "Acil servisimizde "
                                + ortakAcilServis
                                .getBekleyenHastaSayisi()
                                + " bekleyen ve "
                                + ortakAcilServis
                                .getTedavidekiHastaSayisi()
                                + " tedavisi devam eden kayıt bulunmaktadır.",
                        false
                );

                asistanMenuButonu(
                        "Acil Servis",
                        "Acil Servis ekranını aç"
                );
            }
        }

        asistanSecenekleriGoster(
                List.of(),
                s -> {},
                false
        );
    }


    private void personelProfilineGit(Personel kisi) {

        if (kisi == null) {
            return;
        }

        PersonelPaneli panel = personelPaneliniAl();

        sayfaGoster("Doktor ve Personel");

        if (anaDuzen.getCenter() != panel) {
            return;
        }

        boolean acildi =
                panel.personelProfiliniAc(
                        kisi.getPersonelNo()
                );

        if (!acildi) {

            bilgiGoster(
                    "Personel kaydı artık mevcut değil."
            );

            return;
        }

        // Profil açıldığında asistan ekranı kapansın.
        if (asistanPaneli != null
                && asistanPaneli.isVisible()) {

            asistanAcKapat();
        }
    }


    private Button asistanProfilButonu(Personel kisi) {

        Button profil = buton(
                "Profili Görüntüle",
                "primary-button"
        );

        FontIcon ikon = ikonOlustur("fas-user-md");
        ikon.setIconSize(14);

        profil.setGraphic(ikon);
        profil.setGraphicTextGap(8);

        profil.setMaxWidth(Double.MAX_VALUE);

        profil.setOnAction(
                e -> personelProfilineGit(kisi)
        );

        return profil;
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

        if (asistanAramaModu != null) {

            asistanYonlendirmeliArama(mesaj);

            Platform.runLater(
                    () -> sohbetScroll.setVvalue(1)
            );

            return;
        }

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
            kart.getChildren().add(
                    asistanProfilButonu(d)
            );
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
        doktorMuziginiDurdur();

        if (saatZamanlayici != null) {

            saatZamanlayici.stop();
        }
    }

    public static void main(String[] args) {

        launch(args);
    }
}
