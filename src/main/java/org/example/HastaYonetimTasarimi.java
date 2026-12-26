package org.example;

import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Cursor;
import javafx.scene.Group;
import javafx.scene.paint.Color;
import javafx.scene.shape.SVGPath;
import javafx.scene.shape.StrokeLineCap;
import javafx.scene.shape.StrokeLineJoin;
import javafx.scene.transform.Scale;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.shape.Rectangle;
import javafx.scene.text.Font;

import java.net.URL;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.LinkedHashMap;
import javafx.util.StringConverter;
import java.time.LocalTime;
import javafx.scene.Node;
import java.util.Locale;
import java.util.Properties;
import java.util.Objects;
import java.util.Arrays;
import java.time.LocalDateTime;
import java.nio.file.Path;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.charset.StandardCharsets;
import java.io.IOException;
import java.io.ByteArrayOutputStream;
import java.io.ByteArrayInputStream;
import javafx.stage.FileChooser;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;

public class HastaYonetimTasarimi extends ScrollPane {

    private static final String NAVY = "#102B42";
    private static final String TEAL = "#168B8B";
    private static final String CREAM = "#F8F6F2";
    private static final String BUGUN = "Bugün Randevusu Olanlar";
    private static final String TUMU = "Tüm Durumlar";
    private enum HastaKaynagi { TUM, POLIKLINIK, ACIL, YATAN }
    private HastaKaynagi hastaKaynagi = HastaKaynagi.TUM;
    private final Map<HastaKaynagi, Button> kaynakButonlari = new java.util.EnumMap<>(HastaKaynagi.class);
    private static final Locale TR = Locale.forLanguageTag("tr-TR");

    private final Hastane ortakHastane;
    private final DosyaYonetimi ortakDosya;
    private final java.util.function.Predicate<String> acilKaydiVar;
    private AcilServis ortakAcilServis;
    public HastaYonetimTasarimi sevkKaynagi(AcilServis servis) {
        ortakAcilServis = servis;
        listeyiYenile();
        return this;
    }

    private final VBox anaAlan = new VBox(28);
    private final VBox hastaListesi = new VBox(7);
    private final VBox detayPaneli = new VBox(18);
    private final TextField arama = new TextField();
    private final ComboBox<String> filtre = new ComboBox<>();
    private VBox hastalarBolumu;
    private HastaKart seciliHasta;
    private String acikYatisHastaNo;
    private final HBox istatistikler = new HBox(14);
    private final HBox kartlar = new HBox(12);
    private final HBox noktalar = new HBox(7);
    private int kartBaslangici;
    private int yeniHastaNo = 10440;
    private Button solOk, sagOk;
    private VBox gecmisPaneli;
    private final Map<String, SaglikNotu> saglikNotlari = new HashMap<>();
    private final Map<String, List<Tedavi>> tedaviler = new HashMap<>();
    // Kabul, tıbbi durumdan bağımsız olarak randevuya giriş zamanını tutar.
    private final Map<String, LocalDateTime> hastaKabulleri = new HashMap<>();

    // Öğrenci projesine özel yerel dosya: Git deposuna gerçek kimlik verisi yazılmaz.
    // Ortak Hastane/DosyaYonetimi bağlanana kadar yalnızca kurgusal veriler kullanınız.
    private final Path veriDosyasi = Path.of(System.getProperty("user.home"),
            ".dc-medica-demo", "hasta-kayitlari.properties");
    private byte[] sonOkunanDosya;
    private boolean veriOkumaHatasi;
    // Bağımsız önizlemede örnek, ana uygulamada ortak personel listesi kullanılır.
    private final PersonelPaneli ortakPersonel;
    private final Map<String, Doktor> ortakDoktorlar = new HashMap<>();
    private static final int VARSAYILAN_DEMO_MUAYENE_UCRETI = 2200;
    private final Map<String, List<String>> klinikler = new LinkedHashMap<>();

    // DC MEDICA'nın KURGUSAL 2026 muayene tarifesi.
    // Piyasa aralıklarından esinlenen örnek ücretlerdir; gerçek hastane/SGK tarifesi değildir.
    // Tarife tek bir yerde tutulur, hasta kayıt görevlisi manuel olarak değiştirmez.
    private static final Map<String, Integer> MUAYENE_TARIFESI = Map.ofEntries(
            Map.entry("Kardiyoloji", 2400),
            Map.entry("Ortopedi", 2400),
            Map.entry("Dahiliye", 2200),
            Map.entry("Göğüs Hastalıkları", 2200),
            Map.entry("Nöroloji", 2700),
            Map.entry("Gastroenteroloji", 2800),
            Map.entry("Kulak Burun Boğaz", 2400),
            Map.entry("Göz Hastalıkları", 1950),
            Map.entry("Genel Cerrahi", 2500),
            Map.entry("Dermatoloji", 2200),
            Map.entry("Fizik Tedavi", 2100));

    // Doktor paneli bağlandığında isim -> gerçek proje görseli eşlemesi buraya verilebilir.
    // Şimdilik doktor seçilmeden/gerçek fotoğraf yokken yalnızca nötr ikon gösterilir.
    private final Map<String, String> doktorFotograflari = new HashMap<>();

    private record SaglikNotu(String alerji, String kronik, String ilac, String not) {}
    private record Tedavi(LocalDate tarih, String islem, String doktor) {}
    private record IslemKarti(String ad, String resim, Runnable islem) {}
    private static final List<String> DURUMLAR = List.of(
            "Tedavisi Devam Ediyor", "Kontrol Randevusu", "Takipte", "Taburcu Edildi", "Belirtilmedi");
    private static final DateTimeFormatter TARIH = DateTimeFormatter.ofPattern("dd.MM.uuuu").withResolverStyle(java.time.format.ResolverStyle.STRICT);

    // Görünüm ve düzenleme taslağı; ortak modda kayıtların kaynağı Hastane/Hasta'dır.
    private static String hastaNoGoster(String no) {
        return no == null ? "" : no.replaceFirst("(?i)^DEMO-", "");
    }

    private record HastaKart(String adSoyad, String hastaNo, String bolum,
                             String durum, String dogumTarihi, String telefon, String doktor,
                             String kanGrubu, String cinsiyet, String sigorta,
                             String randevuSaati, LocalDate randevuTarihi, LocalDate kayitTarihi,
                             int odenecekUcret, String tcNo, String eposta, String sikayet) {
        // Randevu tarihi de kontrol edilir; ileri tarih bugün olarak sayılmaz.
        boolean bugunRandevusuVar() {
            return LocalDate.now().equals(randevuTarihi) && !randevuSaati.isBlank();
        }
        boolean randevusuVar() {
            return randevuTarihi != null && !randevuSaati.isBlank();
        }
        @Override public String toString() { return adSoyad + " (" + hastaNoGoster(hastaNo) + ")"; }
    }

    private final List<HastaKart> hastalar = new ArrayList<>(List.of(
            demo("Elif Demir", 10428, "Kardiyoloji", 0, "12.03.1992", "Dr. Emre Aksoy", "A Rh+", "Kadın", "SGK", "09:30", 14, 1000),
            demo("Murat Kaya", 10429, "Ortopedi", 1, "18.05.1985", "Dr. Ayşe Arslan", "0 Rh+", "Erkek", "Özel Sağlık Sigortası", "11:15", 1, 1400),
            demo("Zeynep Yıldız", 10430, "Dahiliye", 2, "21.09.1998", "Dr. Can Demir", "B Rh+", "Kadın", "Yok", "14:00", 0, 1300),
            demo("Ahmet Yılmaz", 10431, "Göğüs Hastalıkları", 0, "10.02.1975", "Dr. Selin Aksoy", "AB Rh+", "Erkek", "SGK", "", 3, 1600),
            demo("Selin Arslan", 10432, "Nöroloji", 3, "15.08.1996", "Dr. Burak Aydın", "A Rh-", "Kadın", "SGK", "", 5, 0),
            demo("Deniz Acar", 10433, "Gastroenteroloji", 1, "14.04.1989", "Dr. Ece Çetin", "0 Rh+", "Erkek", "SGK", "", 4, 650),
            demo("Ece Şahin", 10434, "Nöroloji", 1, "07.06.1997", "Dr. Burak Aydın", "B Rh-", "Kadın", "Özel Sağlık Sigortası", "16:00", 0, 500),
            demo("Burak Çetin", 10435, "Kulak Burun Boğaz", 0, "23.11.1988", "Dr. Cem Yıldız", "A Rh+", "Erkek", "Yok", "", 2, 2400),
            demo("Fatma Ersoy", 10436, "Göz Hastalıkları", 0, "08.01.1970", "Dr. Melis Kaya", "0 Rh-", "Kadın", "SGK", "", 6, 800),
            demo("Kerem Aksoy", 10437, "Genel Cerrahi", 2, "03.08.1990", "Dr. Can Demir", "A Rh+", "Erkek", "SGK", "15:30", 1, 1200),
            demo("Nisa Bulut", 10438, "Dermatoloji", 3, "16.02.2001", "Dr. Ayşe Arslan", "AB Rh-", "Kadın", "SGK", "", 7, 0),
            demo("Mehmet Toprak", 10439, "Fizik Tedavi", 1, "09.07.1981", "Dr. Selin Aksoy", "B Rh+", "Erkek", "Özel Sağlık Sigortası", "17:00", 2, 900)
    ));

    private static HastaKart demo(String ad, int no, String bolum, int durum,
                                  String dogum, String doktor, String kan, String cinsiyet,
                                  String sigorta, String randevu, int kayitGunOnce, int ucret) {
        return new HastaKart(ad, "HM-" + no, bolum, DURUMLAR.get(durum), dogum,
                String.format("0500 000 %02d %02d", 0, no - 10427), doktor, kan,
                cinsiyet, sigorta, randevu, randevu.isBlank() ? null : LocalDate.now(),
                LocalDate.now().minusDays(kayitGunOnce), ucret, "", "",
                no == 10428 ? "Kontrol muayenesi talebi." : "");
    }

    // Bağımsız tasarım önizlemesi geriye uyumlu kalır.
    public HastaYonetimTasarimi() {
        this(null, null, no -> false);
    }

    public HastaYonetimTasarimi(Hastane hastane) {
        this(Objects.requireNonNull(hastane), new DosyaYonetimi(), no -> false);
    }

    public HastaYonetimTasarimi(Hastane hastane, DosyaYonetimi dosya,
                                java.util.function.Predicate<String> acilKaydiVar) {
        this(hastane, dosya, acilKaydiVar, null);
    }

    public HastaYonetimTasarimi(Hastane hastane, DosyaYonetimi dosya,
                                java.util.function.Predicate<String> acilKaydiVar,
                                PersonelPaneli personel) {
        this.ortakPersonel = personel;
        this.ortakHastane = hastane;
        this.ortakDosya = hastane == null ? null : Objects.requireNonNull(dosya);
        this.acilKaydiVar = Objects.requireNonNull(acilKaydiVar);
        setFitToWidth(true);
        setHbarPolicy(ScrollBarPolicy.NEVER);
        setVbarPolicy(ScrollBarPolicy.AS_NEEDED);
        anaAlan.setPadding(new Insets(24));
        anaAlan.setStyle("-fx-background-color:" + CREAM + ";");
        for (int i = 0; i < hastalar.size(); i++) {
            HastaKart h = hastalar.get(i);
            klinikler.computeIfAbsent(h.bolum, x -> new ArrayList<>());
            if (!klinikler.get(h.bolum).contains(h.doktor)) klinikler.get(h.bolum).add(h.doktor);
            LocalDate son = LocalDate.now().minusDays(i + 1);
            tedaviler.put(h.hastaNo, List.of(
                            new Tedavi(son, "Muayene (" + h.bolum + ")", h.doktor),
                            new Tedavi(son.minusDays(3), "Laboratuvar kaydı", "Laboratuvar birimi"),
                            new Tedavi(son.minusDays(7), "Önceki başvuru", h.doktor))
                    .stream().filter(t -> !t.tarih.isBefore(h.kayitTarihi)).toList());
        }
        // İlk açılışta örnek alerji gösterilir, sonraki açılışlarda kaydedilmiş veri yüklenir.
        saglikNotlari.put("HM-10428", new SaglikNotu("Polen", "", "", ""));
        if (ortakHastane == null) {
            kayitlariYukle();
        } else {
            ortakVeriyeGec();
            ortakHastalariOku();
        }
        ortakKlinikleriYenile();
        if (ortakHastane != null && !veriOkumaHatasi) sunumVerileriniTamamla();
        hastalarBolumu = hastalarAlani();
        anaAlan.getChildren().addAll(karsilamaAlani(), istatistikAlani(),
                islemKartlari(), hastalarBolumu);
        setContent(anaAlan);
        listeyiYenile();
        if (veriOkumaHatasi) Platform.runLater(() -> bilgiPenceresi(
                Alert.AlertType.ERROR, "Kayıtlar okunamadı",
                "Yerel veri dosyasına dokunulmadı. Veri kaybını önlemek için değişiklikler kapalı."));
    }

    // Ana görsel ekran büyüdüğünde de metinle dengeli kalır.
    private GridPane karsilamaAlani() {
        VBox sol = new VBox(16);
        sol.setAlignment(Pos.CENTER_LEFT);
        sol.setPadding(new Insets(36));
        sol.setStyle("-fx-background-color:" + NAVY +
                ";-fx-background-radius:14 0 0 14;");
        Label baslik = new Label("Hasta Yönetimi");
        baslik.setFont(Font.font("Georgia", 38));
        baslik.setStyle("-fx-text-fill:white;");
        Label aciklama = new Label("Her hasta için özenli bir sağlık yolculuğu.");
        aciklama.setWrapText(true);
        aciklama.setStyle("-fx-text-fill:white;-fx-font-size:18px;");
        Button yeni = buton("Yeni Hasta Kaydı", TEAL);
        yeni.setGraphic(ikon("plus", 24, "#FFFFFF"));
        yeni.setMinWidth(280);
        yeni.setMinHeight(58);
        yeni.setStyle(yeni.getStyle()
                + ";-fx-font-size:18px;-fx-font-weight:bold;");
        yeni.setOnAction(e -> hastaFormu(null));
        sol.getChildren().addAll(baslik, aciklama, yeni);

        GridPane alan = ikiSutun(35, 65, 0);
        alan.add(sol, 0, 0);
        alan.add(fotografAlani("hasta-karsilama.jpg", 320), 1, 0);
        alan.setMinHeight(320);
        return alan;
    }

    // İstatistikler sabit sayılar değil, önizleme listesinden hesaplanır.
    private HBox istatistikAlani() {
        istatistikler.setAlignment(Pos.CENTER);
        istatistikYenile();
        return istatistikler;
    }

    private void istatistikYenile() {
        long bugun = hastalar.stream().filter(h -> h.kayitTarihi.equals(LocalDate.now())).count();
        long aktif = hastalar.stream().filter(h -> h.durum.equals(DURUMLAR.get(0))).count();
        long taburcu = hastalar.stream().filter(h -> h.durum.equals(DURUMLAR.get(3))).count();
        istatistikler.getChildren().setAll(kpi("users", "Toplam Hasta", hastalar.size()),
                kpi("calendar", "Bugünkü Kayıt", bugun), kpi("stethoscope", "Aktif Tedavi", aktif),
                kpi("bed", "Taburcu Edilen", taburcu));
    }

    private HBox kpi(String sembol, String ad, long deger) {
        String renk = switch (sembol) {
            case "calendar" -> "#E8A000";
            case "stethoscope" -> "#008F97";
            case "bed" -> "#009D68";
            default -> "#0093C4";
        };

        String acikRenk = switch (sembol) {
            case "calendar" -> "#FFF3D6";
            case "stethoscope" -> "#E0F5F4";
            case "bed" -> "#DCF6EA";
            default -> "#E5F5FC";
        };

        Label sayi = new Label(Long.toString(deger));
        sayi.setStyle("-fx-text-fill:#06364C;"
                + "-fx-font-size:32px;-fx-font-weight:bold;");

        Label etiket = new Label(ad);
        etiket.setWrapText(true);
        etiket.setStyle("-fx-text-fill:#557283;"
                + "-fx-font-size:14px;");

        StackPane ikonKutu = new StackPane(
                ikon(sembol, 24, renk));
        ikonKutu.setMinSize(44, 44);
        ikonKutu.setPrefSize(44, 44);
        ikonKutu.setMaxSize(44, 44);
        ikonKutu.setStyle("-fx-background-color:" + acikRenk
                + ";-fx-background-radius:50;");

        Region bosluk =
                new Region();
        HBox.setHgrow(bosluk, Priority.ALWAYS);

        HBox kutu = new HBox(10,
                new VBox(3, sayi, etiket), bosluk, ikonKutu);

        kutu.setAlignment(Pos.CENTER_LEFT);
        kutu.setPadding(new Insets(16));
        kutu.setMinWidth(0);
        kutu.setPrefWidth(0);
        kutu.setMinHeight(96);

        kutu.setStyle(
                "-fx-background-color:white;"
                        + "-fx-background-radius:14;"
                        + "-fx-border-color:" + renk
                        + " #DFE9ED #DFE9ED #DFE9ED;"
                        + "-fx-border-width:4 1 1 1;"
                        + "-fx-border-radius:14;"
                        + "-fx-effect:dropshadow(gaussian,"
                        + "rgba(10,55,80,0.10),10,0.15,0,3);");

        HBox.setHgrow(kutu, Priority.ALWAYS);
        return kutu;
    }

    // İşlem kartlarının 4'ü aynı anda görünür. Oklar birer kart ilerletir.
    private VBox islemKartlari() {
        solOk = okButonu("left");
        sagOk = okButonu("right");
        solOk.setOnAction(e -> { kartBaslangici--; kartlariYenile(); });
        sagOk.setOnAction(e -> { kartBaslangici++; kartlariYenile(); });
        kartlar.setMinWidth(0);
        HBox.setHgrow(kartlar, Priority.ALWAYS);
        HBox serit = new HBox(10, solOk, kartlar, sagOk);
        serit.setAlignment(Pos.CENTER);
        noktalar.setAlignment(Pos.CENTER);
        kartlariYenile();
        return new VBox(10, serit, noktalar);
    }

    // Oklar metin değil vektör grafiği: font ve buton padding'inden etkilenmez.
    private Button okButonu(String yon) {
        Button b = new Button();
        b.setGraphic(ikon(yon, 23, "#FFFFFF"));
        b.setContentDisplay(ContentDisplay.GRAPHIC_ONLY);
        b.setAccessibleText(yon.equals("left") ? "Önceki kartlar" : "Sonraki kartlar");
        b.setAlignment(Pos.CENTER);
        b.setPadding(Insets.EMPTY);
        b.setMinSize(40, 40);
        b.setPrefSize(40, 40);
        b.setMaxSize(40, 40);
        b.setStyle("-fx-padding:0;-fx-background-color:" + TEAL + ";"
                + "-fx-background-radius:50;-fx-cursor:hand;");
        return b;
    }

    private void kartlariYenile() {
        long adet = hastalar.stream().filter(HastaKart::bugunRandevusuVar).count();
        long acilAdet = acilHastaSayisi();
        List<IslemKarti> hepsi = List.of(
                new IslemKarti("Hasta Kayıtları", "hasta-kayit.jpg", () -> filtrele(TUMU)),
                new IslemKarti("Acilden Gelen Hastalar (" + acilAdet + ")",
                        "acil-v5-gecmis.jpg", () -> kaynagaGit(HastaKaynagi.ACIL)),
                new IslemKarti("Yatan Hastalar (" + yatanHastaSayisi() + ")",
                        "hasta-tedavi.jpg", () -> kaynagaGit(HastaKaynagi.YATAN)),
                new IslemKarti("Sevk İşlemleri", "acil-v5-gecmis.jpg", this::sevkIslemleri),
                new IslemKarti("Randevu Yönetimi", "hasta-randevu.jpg", this::randevuYonetimi),
                new IslemKarti("Hasta Geçmişi", "hasta-gecmis.jpg", () -> {
                    if (seciliHasta != null && gecmisPaneli != null) {
                        Platform.runLater(() -> alanaKaydir(gecmisPaneli));
                    } else filtrele(TUMU);
                }),
                new IslemKarti(BUGUN + " (" + adet + ")", "hasta-kontrol.jpg", () -> filtrele(BUGUN)),
                new IslemKarti("Tedavisi Devam Edenler", "hasta-tedavi.jpg", () -> filtrele(DURUMLAR.get(0))),
                new IslemKarti("Kontrol Randevuları", "hasta-randevu.jpg", () -> filtrele(DURUMLAR.get(1))),
                new IslemKarti("Taburcu Edilenler", "hasta-taburcu.jpg", () -> filtrele(DURUMLAR.get(3)))
        );
        kartBaslangici = Math.max(0, Math.min(hepsi.size() - 4, kartBaslangici));
        kartlar.getChildren().clear();
        for (int i = kartBaslangici; i < kartBaslangici + 4; i++) {
            IslemKarti k = hepsi.get(i);
            kartlar.getChildren().add(gorselKart(k.ad, k.resim, k.islem));
        }
        solOk.setDisable(kartBaslangici == 0);
        sagOk.setDisable(kartBaslangici == hepsi.size() - 4);
        noktalar.getChildren().clear();
        for (int i = 0; i <= hepsi.size() - 4; i++) {
            final int index = i;
            Button nokta = new Button();
            nokta.setMinSize(10, 10);
            nokta.setMaxSize(10, 10);
            nokta.setStyle("-fx-padding:0;-fx-background-radius:20;-fx-background-color:"
                    + (i == kartBaslangici ? TEAL : "#D1D5D8") + ";");
            nokta.setAccessibleText("Kart konumu " + (i + 1));
            nokta.setOnAction(e -> { kartBaslangici = index; kartlariYenile(); });
            noktalar.getChildren().add(nokta);
        }
    }

    // Yüzdelik kolonlar: sağ kart artık sabit 360 piksel değildir.
    private VBox hastalarAlani() {
        arama.setPromptText("Hasta adı, numarası veya bölüm...");
        arama.setPrefHeight(42);
        arama.setMinWidth(0);
        arama.setStyle("-fx-background-color:white;-fx-background-radius:9;" +
                "-fx-border-color:#DADFE3;-fx-border-radius:9;-fx-padding:10;");
        filtre.getItems().addAll(TUMU, BUGUN, "Tedavisi Devam Ediyor",
                "Kontrol Randevusu", "Takipte", "Taburcu Edildi");
        filtre.setValue(TUMU);
        filtre.setPrefHeight(42);
        filtre.setPrefWidth(205);
        filtre.setStyle("-fx-background-color:white;-fx-background-radius:9;" +
                "-fx-border-color:#DADFE3;-fx-border-radius:9;");
        HBox.setHgrow(arama, Priority.ALWAYS);
        HBox aramaAlani = new HBox(12, arama, filtre);
        VBox sol = new VBox(15, aramaAlani, hastaListesi);
        sol.setMinWidth(0);
        detayPaneli.setMinWidth(0);
        detayPaneli.setPadding(new Insets(22));
        detayPaneli.setStyle("-fx-background-color:white;-fx-background-radius:15;" +
                "-fx-border-color:#D7E5E3;-fx-border-radius:15;");
        GridPane icerik = ikiSutun(58, 42, 20);
        icerik.add(sol, 0, 0);
        icerik.add(detayPaneli, 1, 0);
        GridPane.setValignment(sol, javafx.geometry.VPos.TOP);
        GridPane.setValignment(detayPaneli, javafx.geometry.VPos.TOP);
        GridPane.setFillHeight(sol, false);
        GridPane.setFillHeight(detayPaneli, false);
        arama.textProperty().addListener((obs, eski, yeni) -> listeyiYenile());
        filtre.valueProperty().addListener((obs, eski, yeni) -> listeyiYenile());
        return new VBox(18, ikonluBaslik("users", "Hastalarımız"), kaynakFiltreAlani(), icerik);
    }

    // Tek ortak hasta listesi; acil başvuru tekrarları ayrı hastalar oluşturmaz.
    private boolean acilHastaMi(HastaKart hasta) {
        return acilKaydiVar.test(hasta.hastaNo);
    }

    private long acilHastaSayisi() {
        return hastalar.stream().filter(this::acilHastaMi).count();
    }

    private FlowPane kaynakFiltreAlani() {
        FlowPane alan = new FlowPane(10, 8);
        alan.setAlignment(Pos.CENTER_LEFT);
        for (HastaKaynagi kaynak : HastaKaynagi.values()) {
            Button b = new Button();
            b.setOnAction(e -> {
                hastaKaynagi = kaynak;
                listeyiYenile();
            });
            if (kaynak == HastaKaynagi.POLIKLINIK)
                b.setTooltip(new Tooltip("Ortak acil servis kaydı bulunmayan hastalar"));
            if (kaynak == HastaKaynagi.ACIL)
                b.setTooltip(new Tooltip("En az bir acil servis kaydı bulunan hastalar"));
            if (kaynak == HastaKaynagi.YATAN)
                b.setTooltip(new Tooltip("Ortak hastane sisteminde yatağa atanmış hastalar"));
            kaynakButonlari.put(kaynak, b);
            alan.getChildren().add(b);
        }
        kaynakButonlariniYenile();
        return alan;
    }

    private void kaynakButonlariniYenile() {
        long acil = acilHastaSayisi();
        kaynakButonlari.forEach((kaynak, b) -> {
            String ad = switch (kaynak) {
                case TUM -> "Tüm Hastalar (" + hastalar.size() + ")";
                case POLIKLINIK -> "Poliklinik Hastaları (" + (hastalar.size() - acil) + ")";
                case ACIL -> "Acilden Gelenler (" + acil + ")";
                case YATAN -> "Yatan Hastalar (" + yatanHastaSayisi() + ")";
            };
            boolean secili = kaynak == hastaKaynagi;
            String arka = secili ? (kaynak == HastaKaynagi.ACIL ? "#B62E45"
                    : kaynak == HastaKaynagi.YATAN ? "#087A61" : NAVY)
                    : kaynak == HastaKaynagi.ACIL ? "#FCE8EB"
                    : kaynak == HastaKaynagi.YATAN ? "#DDF3E9" : "#E5F2F1";
            String yazi = secili ? "#FFFFFF" : kaynak == HastaKaynagi.ACIL ? "#B62E45"
                    : kaynak == HastaKaynagi.YATAN ? "#087A61" : "#076F72";
            b.setText(ad);
            b.setGraphic(ikon(switch (kaynak) {
                case TUM -> "users";
                case POLIKLINIK -> "stethoscope";
                case ACIL -> "ambulance";
                case YATAN -> "bed";
            }, 18, yazi));
            b.setStyle("-fx-background-color:" + arka + ";-fx-text-fill:" + yazi
                    + ";-fx-background-radius:9;-fx-padding:11 16;-fx-font-size:14px;"
                    + "-fx-font-weight:bold;-fx-cursor:hand;");
        });
    }

    private void kaynagaGit(HastaKaynagi kaynak) {
        hastaKaynagi = kaynak;
        arama.clear();
        filtre.setValue(TUMU);
        listeyiYenile();
        Platform.runLater(() -> alanaKaydir(hastalarBolumu));
    }

    // En son iptal edilmemiş acil başvurunun gerçek triaj bilgisi.
    private AcilKayit.Oncelik acilAlan(HastaKart hasta) {
        if (ortakAcilServis == null) return null;
        return ortakAcilServis.getKayitlar().stream()
                .filter(k -> hasta.hastaNo.equalsIgnoreCase(k.getHasta().getHastaNo()))
                .filter(k -> k.getDurum() != AcilKayit.Durum.IPTAL)
                .max(java.util.Comparator.comparing(AcilKayit::getKayitZamani))
                .map(AcilKayit::getOncelik).orElse(null);
    }

    private String gorunenDoktor(HastaKart hasta) {
        if (!acilHastaMi(hasta) || ortakAcilServis == null || ortakPersonel == null) return hasta.doktor;
        return ortakAcilServis.getKayitlar().stream()
                .filter(k -> hasta.hastaNo.equalsIgnoreCase(k.getHasta().getHastaNo()))
                .filter(k -> k.getDurum() != AcilKayit.Durum.IPTAL)
                .max(java.util.Comparator.comparing(AcilKayit::getKayitZamani))
                .map(k -> ortakPersonel.getKayitlar().stream()
                        .filter(Doktor.class::isInstance).map(Doktor.class::cast)
                        .filter(d -> d.getPersonelNo().equalsIgnoreCase(k.getSorumluDoktorNo()))
                        .map(Doktor::getAdSoyad).findFirst().orElse("Atanmamış"))
                .orElse(hasta.doktor);
    }

    private String gorunenBolum(HastaKart hasta) {
        if (!acilHastaMi(hasta)) return hasta.bolum;
        AcilKayit.Oncelik alan = acilAlan(hasta);
        if (alan == null) return "Acil Servis";
        return "Acil Servis – " + switch (alan) {
            case KIRMIZI -> "Kırmızı Alan";
            case SARI -> "Sarı Alan";
            case YESIL -> "Yeşil Alan";
        };
    }

    private Label kaynakEtiketi(HastaKart hasta) {
        boolean acil = acilHastaMi(hasta);
        AcilKayit.Oncelik alan = acil ? acilAlan(hasta) : null;
        Label etiket = new Label(acil ? gorunenBolum(hasta) : "Poliklinik");
        String renk = acil ? "#B62E45" : "#076F72";
        String arka = acil ? "#FCE8EB" : "#E5F2F1";
        if (alan != null) {
            switch (alan) {
                case KIRMIZI -> { renk = "#B91C1C"; arka = "#FEE2E2"; }
                case SARI -> { renk = "#854D0E"; arka = "#FEF3C7"; }
                case YESIL -> { renk = "#166534"; arka = "#DCFCE7"; }
            }
            etiket.setGraphic(new javafx.scene.shape.Circle(4.5, javafx.scene.paint.Color.web(renk)));
        } else {
            etiket.setGraphic(ikon(acil ? "ambulance" : "stethoscope", 13, renk));
        }
        etiket.setWrapText(true);
        etiket.setStyle("-fx-background-color:" + arka
                + ";-fx-text-fill:" + renk
                + ";-fx-background-radius:16;-fx-padding:5 9;-fx-font-size:11px;-fx-font-weight:bold;");
        return etiket;
    }

    private GridPane ikiSutun(double solYuzde, double sagYuzde, double aralik) {
        GridPane grid = new GridPane();
        grid.setHgap(aralik);
        grid.setMaxWidth(Double.MAX_VALUE);
        ColumnConstraints sol = new ColumnConstraints();
        sol.setPercentWidth(solYuzde);
        sol.setFillWidth(true);
        ColumnConstraints sag = new ColumnConstraints();
        sag.setPercentWidth(sagYuzde);
        sag.setFillWidth(true);
        grid.getColumnConstraints().addAll(sol, sag);
        return grid;
    }

    // Arama ve filtreleme sonucuna göre seçili hasta da yenilenir.
    private void listeyiYenile() {
        kaynakButonlariniYenile();
        String metin = arama.getText().strip().toLowerCase(TR);
        String durum = filtre.getValue();
        List<HastaKart> sonuc = hastalar.stream().filter(hasta -> {
            boolean aramaUygun = (hasta.adSoyad + " " + hasta.hastaNo + " " + hastaNoGoster(hasta.hastaNo)
                    + " " + hasta.bolum + " " + gorunenBolum(hasta)).toLowerCase(TR).contains(metin);
            boolean filtreUygun = TUMU.equals(durum)
                    || (BUGUN.equals(durum) && hasta.bugunRandevusuVar())
                    || hasta.durum.equals(durum);
            boolean kaynakUygun = switch (hastaKaynagi) {
                case TUM -> true;
                case POLIKLINIK -> !acilHastaMi(hasta);
                case ACIL -> acilHastaMi(hasta);
                case YATAN -> hastaYatakNo(hasta.hastaNo) != null;
            };
            return aramaUygun && filtreUygun && kaynakUygun;
        }).toList();

        // Tüm hastalarda iki kaynağı dengeli dağıt; kayıt sırası ve dosya değişmez.
        if (hastaKaynagi == HastaKaynagi.TUM) {
            List<HastaKart> acil = sonuc.stream().filter(this::acilHastaMi).toList();
            List<HastaKart> diger = sonuc.stream().filter(h -> !acilHastaMi(h)).toList();
            List<HastaKart> karisik = new ArrayList<>();
            int a = 0, d = 0;
            for (int i = 0; i < sonuc.size(); i++) {
                if (a < acil.size() && (d >= diger.size()
                        || (long) (i + 1) * acil.size() > (long) a * sonuc.size())) {
                    karisik.add(acil.get(a++));
                } else {
                    karisik.add(diger.get(d++));
                }
            }
            sonuc = karisik;
        }

        hastaListesi.getChildren().clear();
        if (sonuc.isEmpty()) {
            seciliHasta = null;
            gecmisPaneli = null;
            Label bos = new Label(hastaKaynagi == HastaKaynagi.ACIL && acilHastaSayisi() == 0
                    ? "Henüz acil servis kaydı olan hasta bulunmuyor."
                    : hastaKaynagi == HastaKaynagi.YATAN && yatanHastaSayisi() == 0
                    ? "Henüz yatak ataması yok. Tüm Hastalar bölümünden bir hasta seçerek yatak atayabilirsiniz."
                    : "Seçilen filtrelere uygun hasta bulunamadı.");
            bos.setWrapText(true);
            bos.setStyle("-fx-text-fill:#61747F;-fx-padding:16;");
            hastaListesi.getChildren().add(bos);
            detayPaneli.getChildren().setAll(ikonluBaslik("user", "Hasta Bilgileri"),
                    new Label("Görüntülenecek hasta yok."));
            return;
        }
        if (seciliHasta == null || !sonuc.contains(seciliHasta)) {
            seciliHasta = sonuc.get(0);
        }
        for (HastaKart hasta : sonuc) {
            hastaListesi.getChildren().add(hastaSatiri(hasta));
        }
        hastaDetayGoster(seciliHasta);
    }

    private HBox hastaSatiri(HastaKart hasta) {
        Label isim = new Label(hasta.adSoyad);
        isim.setWrapText(true);
        isim.setStyle("-fx-font-size:17px;-fx-font-weight:bold;-fx-text-fill:" + NAVY + ";");
        Label alt = new Label(hastaNoGoster(hasta.hastaNo) + "  •  " + gorunenBolum(hasta));
        alt.setWrapText(true);
        alt.setStyle("-fx-text-fill:#61747F;-fx-font-size:13px;");
        VBox bilgiler = new VBox(7, isim, alt);
        if (hasta.randevusuVar()) {
            Label saat = new Label((hasta.bugunRandevusuVar() ? "Bugün" :
                    hasta.randevuTarihi.format(TARIH)) + "  " + hasta.randevuSaati);
            saat.setStyle("-fx-text-fill:" + TEAL + ";-fx-font-weight:bold;");
            HBox saatSatiri = new HBox(6, ikon("calendar", 15, TEAL), saat);
            saatSatiri.setAlignment(Pos.CENTER_LEFT);
            bilgiler.getChildren().add(saatSatiri);
        }
        if (hastaKabulleri.containsKey(hasta.hastaNo)) {
            Label kabul = new Label("Hasta kabul edildi");
            kabul.setStyle("-fx-text-fill:#168B8B;-fx-font-weight:bold;-fx-font-size:12px;");
            bilgiler.getChildren().add(kabul);
        }
        Integer yatakNo = hastaYatakNo(hasta.hastaNo);
        if (yatakNo != null) {
            Label yatis = new Label("Yatak " + yatakNo + "  •  Yatış aktif");
            yatis.setGraphic(ikon("bed", 15, "#087A61"));
            yatis.setStyle("-fx-text-fill:#087A61;-fx-font-size:12px;-fx-font-weight:bold;");
            bilgiler.getChildren().add(yatis);
        }
        bilgiler.setMinWidth(0);
        Region bosluk = new Region();
        HBox.setHgrow(bosluk, Priority.ALWAYS);
        HBox detayIsareti = new HBox(4, new Label("Detay"), ikon("right", 14, NAVY));
        detayIsareti.setAlignment(Pos.CENTER_RIGHT);
        VBox sag = new VBox(6, kaynakEtiketi(hasta));
        if (!acilHastaMi(hasta)) sag.getChildren().add(durumEtiketi(hasta.durum));
        sag.getChildren().add(detayIsareti);
        sag.setAlignment(Pos.CENTER_RIGHT);
        HBox satir = new HBox(14, avatar(hasta.adSoyad, 48),
                bilgiler, bosluk, sag);
        satir.setAlignment(Pos.CENTER_LEFT);
        satir.setPadding(new Insets(10));
        satir.setMinHeight(72);
        satir.setCursor(Cursor.HAND);
        boolean secili = hasta.equals(seciliHasta);
        String normal = "-fx-background-color:" + (secili ? "#E2F3EF" : "white")
                + ";-fx-border-color:" + (secili ? TEAL : "#DADFE3")
                + ";-fx-border-radius:12;-fx-background-radius:12;";
        satir.setStyle(normal);
        satir.setOnMouseEntered(e -> satir.setStyle(normal +
                "-fx-background-color:#E5F4F1;"));
        satir.setOnMouseExited(e -> satir.setStyle(normal));
        satir.setOnMouseClicked(e -> {
            seciliHasta = hasta;
            listeyiYenile();
        });
        return satir;
    }

    // Doktor ekranıyla ileride ortak model üzerinden paylaşılacak ön bilgi.
    // Bu metot yalnızca mevcut paneldeki onaylanmış kayıtları okur;
    // gerçek aktarım veya doktor yetkilendirmesi henüz bağlı değildir.
    public record DoktorOnBilgisi(String hastaNo, String adSoyad, String sikayet,
                                  LocalDate randevuTarihi, String randevuSaati) {}

    public List<DoktorOnBilgisi> doktorOnBilgileri(String doktorAdi) {
        if (doktorAdi == null || doktorAdi.isBlank()) return List.of();
        return hastalar.stream()
                .filter(h -> doktorAdi.strip().equalsIgnoreCase(h.doktor))
                .filter(h -> h.randevusuVar() && !h.sikayet.isBlank())
                .map(h -> new DoktorOnBilgisi(h.hastaNo, h.adSoyad, h.sikayet,
                        h.randevuTarihi, h.randevuSaati))
                .toList();
    }

    // Başvuru nedeni doktorun önceden görebileceği hasta beyanıdır, teşhis değildir.
    private VBox sikayetKarti(HastaKart hasta) {
        String acilSikayet = ortakAcilServis == null ? "" : ortakAcilServis.getKayitlar().stream()
                .filter(k -> hasta.hastaNo.equalsIgnoreCase(k.getHasta().getHastaNo()))
                .filter(k -> k.getDurum() != AcilKayit.Durum.IPTAL)
                .max(java.util.Comparator.comparing(AcilKayit::getKayitZamani))
                .map(AcilKayit::getSikayet).orElse("");
        boolean acilden = !acilSikayet.isBlank();
        String metin = acilden ? acilSikayet : hasta.sikayet.isBlank() ? "Henüz şikayet belirtilmemiş." : hasta.sikayet;
        HBox bilgi = ikonluBilgi("file", "Başvuru Nedeni ve Şikayetler", metin);
        Label durum = new Label(acilden ? "Ortak acil servis kaydından alınmıştır" : hasta.sikayet.isBlank() ? "İsteğe bağlı bilgi"
                : hasta.randevusuVar() ? "Doktor ekranı için ön bilgi kaydedildi"
                : "Hasta kaydında saklanıyor");
        durum.setWrapText(true);
        durum.setStyle("-fx-text-fill:"+TEAL+";-fx-font-size:12px;-fx-font-weight:bold;");
        VBox kart = new VBox(9, bilgi, durum);
        kart.setPadding(new Insets(14));
        kart.setStyle("-fx-background-color:#F0F7F6;-fx-border-color:#D4E6E2;"
                + "-fx-background-radius:10;-fx-border-radius:10;");
        return kart;
    }

    // Sağ kart: profil, kişisel bilgiler ve ödeme özeti ayrı bölümlerdedir.
    private void hastaDetayGoster(HastaKart hasta) {
        HBox panelBaslik = ikonluBaslik("user", "Hasta Bilgileri");
        Label isim = baslik(hasta.adSoyad);
        isim.setWrapText(true);
        Label numara = new Label("Hasta No: " + hastaNoGoster(hasta.hastaNo));
        numara.setStyle("-fx-text-fill:#D3E7EA;");
        isim.setStyle("-fx-text-fill:white;-fx-font-weight:bold;");
        FlowPane etiketler = new FlowPane(8, 6, kaynakEtiketi(hasta));
        if (!acilHastaMi(hasta)) etiketler.getChildren().add(durumEtiketi(hasta.durum));
        Integer mevcutYatak = hastaYatakNo(hasta.hastaNo);
        if (mevcutYatak != null) etiketler.getChildren().add(yatisRozeti("Yatak " + mevcutYatak, true));
        VBox kimlik = new VBox(8, isim, numara, etiketler);
        kimlik.setMinWidth(0);
        Label profilAvatar = avatar(hasta.adSoyad, 85);
        profilAvatar.setStyle("-fx-background-color:#D3EDEA;-fx-background-radius:100;"
                + "-fx-text-fill:" + NAVY + ";-fx-font-size:26px;-fx-font-weight:bold;");
        HBox profil = new HBox(18, profilAvatar, kimlik);
        profil.setAlignment(Pos.CENTER_LEFT);
        profil.setPadding(new Insets(18));
        profil.setStyle("-fx-background-color:" + NAVY + ";-fx-background-radius:12;");

        GridPane kisisel = ikiSutun(50, 50, 14);
        kisisel.setVgap(15);
        kisisel.add(ikonluBilgi("calendar", "Doğum Tarihi",
                hasta.dogumTarihi.isBlank() ? "Belirtilmedi" : hasta.dogumTarihi), 0, 0);
        kisisel.add(ikonluBilgi("user", "Cinsiyet", hasta.cinsiyet), 1, 0);
        kisisel.add(ikonluBilgi("phone", "Telefon", hasta.telefon), 0, 1);
        kisisel.add(ikonluBilgi("drop", "Kan Grubu", hasta.kanGrubu), 1, 1);
        kisisel.add(ikonluBilgi("layers", "Bölüm", gorunenBolum(hasta)), 0, 2);
        kisisel.add(ikonluBilgi("stethoscope", "Sorumlu Doktor", gorunenDoktor(hasta)), 1, 2);

        GridPane sigortaRandevu = ikiSutun(50, 50, 14);
        sigortaRandevu.add(ikonluBilgi("shield", "Sigorta", hasta.sigorta), 0, 0);
        sigortaRandevu.add(ikonluBilgi("calendar", hasta.bugunRandevusuVar() ? "Bugünkü Randevu" : "Randevu",
                hasta.randevusuVar() ? hasta.randevuTarihi.format(TARIH) + " • " + hasta.randevuSaati : "Yok"), 1, 0);
        sigortaRandevu.setPadding(new Insets(14));
        sigortaRandevu.setStyle("-fx-background-color:#EAF5F3;-fx-background-radius:9;");

        gecmisPaneli = tedaviGecmisi(hasta);
        HBox odeme = odemeAlani(hasta);
        Button guncelle = buton("Güncelle", TEAL);
        guncelle.setGraphic(ikon("edit", 19, "#FFFFFF"));
        Button sil = new Button("Sil");
        sil.setGraphic(ikon("trash", 19, "#B94B4B"));
        sil.setStyle("-fx-background-color:white;-fx-text-fill:#B94B4B;"
                + "-fx-border-color:#B94B4B;-fx-border-radius:9;-fx-background-radius:9;"
                + "-fx-padding:12 23;-fx-font-weight:bold;-fx-cursor:hand;");
        guncelle.setOnAction(e -> hastaFormu(hasta));
        sil.setOnAction(e -> hastaSil(hasta));
        guncelle.setMaxWidth(Double.MAX_VALUE);
        sil.setMaxWidth(Double.MAX_VALUE);
        guncelle.setPrefWidth(0);
        sil.setPrefWidth(0);
        HBox.setHgrow(guncelle, Priority.ALWAYS);
        HBox.setHgrow(sil, Priority.ALWAYS);
        HBox butonlar = new HBox(12, guncelle, sil);

        // Alerji uyarısı profilin hemen altında, kabul ve PDF randevu bilgilerinin yanında.
        VBox alerji = alerjiKarti(hasta);
        detayPaneli.getChildren().setAll(panelBaslik, profil, alerji,
                bolumBasligi("Kişisel ve Tıbbi Bilgiler"), kisisel,
                sigortaRandevu, kabulVeBelgeKarti(hasta), sikayetKarti(hasta),
                saglikNotuAlani(hasta, alerji), hastaYatisAcKapat(hasta), gecmisPaneli, odeme, butonlar);
    }

    // Kart genişliğindeki buton, not alanını aşağı doğru açar/kapatır.
    private VBox saglikNotuAlani(HastaKart hasta, VBox alerjiUyari) {
        SaglikNotu n = saglikNotlari.getOrDefault(hasta.hastaNo,
                new SaglikNotu("", "", "", ""));
        TextField alerji = new TextField(n.alerji);
        TextField kronik = new TextField(n.kronik);
        TextArea ilac = new TextArea(n.ilac);
        TextArea not = new TextArea(n.not);
        ilac.setPrefRowCount(2); not.setPrefRowCount(3);
        ilac.setWrapText(true); not.setWrapText(true);
        alerji.setPromptText("Kayıtlı bilgi yok");
        kronik.setPromptText("Kayıtlı bilgi yok");
        Button kaydet = buton("Notları Kaydet", TEAL);
        Label mesaj = new Label();
        mesaj.setStyle("-fx-text-fill:" + TEAL + ";");
        VBox form = new VBox(8, new Label("Alerjiler"), alerji,
                new Label("Kronik Rahatsızlıklar"), kronik,
                new Label("Kullanılan İlaçlar"), ilac,
                new Label("Doktor Notları"), not, kaydet, mesaj);
        form.setPadding(new Insets(14));
        form.setStyle("-fx-background-color:#F3F7F6;-fx-background-radius:10;");
        form.setVisible(false);
        form.managedProperty().bind(form.visibleProperty());

        Button acKapat = buton("", NAVY);
        acKapat.setMaxWidth(Double.MAX_VALUE);
        Label metin = new Label("Sağlık Notları");
        metin.setStyle("-fx-text-fill:white;-fx-font-size:16px;-fx-font-weight:bold;");
        StackPane ok = new StackPane(ikon("down", 20, "#FFFFFF"));
        Region bosluk = new Region();
        HBox.setHgrow(bosluk, Priority.ALWAYS);
        HBox grafik = new HBox(10, ikon("file", 22, "#FFFFFF"), metin, bosluk, ok);
        grafik.setAlignment(Pos.CENTER_LEFT);
        grafik.prefWidthProperty().bind(acKapat.widthProperty().subtract(46));
        acKapat.setGraphic(grafik);
        acKapat.setContentDisplay(ContentDisplay.GRAPHIC_ONLY);
        acKapat.setAccessibleText("Sağlık Notları");
        acKapat.setOnAction(e -> {
            form.setVisible(!form.isVisible());
            ok.getChildren().setAll(ikon(form.isVisible() ? "up" : "down", 20, "#FFFFFF"));
        });
        kaydet.setOnAction(e -> {
            // Dosyaya yazılamazsa kayıt eski haline döner; yanıltıcı başarı mesajı gösterilmez.
            if (kaliciIslem(() -> saglikNotlari.put(hasta.hastaNo,
                    new SaglikNotu(alerji.getText(), kronik.getText(), ilac.getText(), not.getText())))) {
                mesaj.setText("Sağlık notları kaydedildi.");
                alerjiKartiniYenile(hasta, alerjiUyari);
            } else mesaj.setText("Notlar kaydedilemedi.");
        });
        return new VBox(8, acKapat, form);
    }

    // Seçili hastanın kendi örnek tedavi kayıtları gösterilir.
    private VBox tedaviGecmisi(HastaKart hasta) {
        VBox alan = new VBox(11, ikonluBaslik("clock", "Tedavi Geçmişi"));
        alan.setPadding(new Insets(14));
        alan.setStyle("-fx-background-color:#FAFAF8;-fx-border-color:#E0E5E3;"
                + "-fx-border-radius:12;-fx-background-radius:12;");
        List<Tedavi> liste = new ArrayList<>(tedaviler.getOrDefault(hasta.hastaNo, List.of()));
        if (ortakAcilServis != null) for (AcilKayit k : ortakAcilServis.getKayitlar()) {
            if (!hasta.hastaNo.equalsIgnoreCase(k.getHasta().getHastaNo()) || !"SEVK".equals(k.getCikisSonucu())) continue;
            liste.add(new Tedavi(k.getSevkZamani() == null ? k.getKayitZamani().toLocalDate() : k.getSevkZamani().toLocalDate(),
                    "Acil servis sevki: " + k.getSevkHedefi(), java.util.Objects.toString(k.getSevkDoktorAdi(), "Kurum sevki")));
        }
        liste.sort(java.util.Comparator.comparing(Tedavi::tarih).reversed());
        if (liste.isEmpty()) alan.getChildren().add(new Label("Henüz tedavi kaydı yok."));
        for (Tedavi t : liste) {
            Label tarih = new Label(t.tarih.format(TARIH));
            tarih.setStyle("-fx-background-color:#D4EEE9;-fx-background-radius:7;"
                    + "-fx-padding:8;-fx-font-weight:bold;-fx-text-fill:" + NAVY + ";");
            Pane nokta = ikon("dot", 13, TEAL);
            String ikonAdi = t.islem.startsWith("Muayene") ? "stethoscope"
                    : t.islem.startsWith("Laboratuvar") ? "flask" : "file";
            VBox metin = bilgiSatiri(t.islem, t.doktor);
            Pane tedaviIkonu = ikon(ikonAdi, 29, TEAL);
            HBox bilgi = new HBox(12, tedaviIkonu, metin);
            bilgi.setAlignment(Pos.CENTER_LEFT);
            bilgi.setPadding(new Insets(12));
            bilgi.setStyle("-fx-border-color:#E1E5E4;-fx-border-radius:9;"
                    + "-fx-background-color:white;-fx-background-radius:9;");
            bilgi.setMaxWidth(Double.MAX_VALUE);
            HBox.setHgrow(bilgi, Priority.ALWAYS);
            HBox satir = new HBox(10, tarih, nokta, bilgi);
            satir.setAlignment(Pos.CENTER_LEFT);
            alan.getChildren().add(satir);
        }
        return alan;
    }

    // Yönetim panelindeki ödeme geçmişini tekrar göstermiyoruz.

    private HBox odemeAlani(HastaKart hasta) {
        Hasta ortak = ortakHastane == null ? null : ortakHastane.hastaAra(hasta.hastaNo);
        boolean ucretBelirsiz = ortak != null
                && !ortak.getHastaYonetimBilgileri().containsKey("ucret");
        boolean odendi = !ucretBelirsiz && hasta.odenecekUcret <= 0;

        Label baslik = new Label(odendi
                ? "Ödeme Tamamlandı" : ucretBelirsiz
                ? "Ücret Henüz Belirlenmedi" : "Ödenecek Ücret");
        baslik.setStyle("-fx-text-fill:white;-fx-font-size:17px;");

        Label kalan = new Label(ucretBelirsiz ? "—" : para(hasta.odenecekUcret));
        kalan.setStyle("-fx-text-fill:white;-fx-font-size:25px;"
                + "-fx-font-weight:bold;");

        Region bosluk = new Region();
        HBox.setHgrow(bosluk, Priority.ALWAYS);

        HBox kart = new HBox(12,
                ikon(odendi ? "check" : "coins", 30, "#FFFFFF"),
                baslik, bosluk, kalan);

        kart.setAlignment(Pos.CENTER_LEFT);
        kart.setPadding(new Insets(18));
        kart.setStyle("-fx-background-color:"
                + (odendi ? "#009D68" : "#087878")
                + ";-fx-background-radius:12;");

        if (!odendi && !ucretBelirsiz) {
            kart.setCursor(Cursor.HAND);
            kart.setOnMouseClicked(e -> odemePenceresi(hasta));
            kart.setOnMouseEntered(e -> kart.setStyle(
                    "-fx-background-color:#009697;-fx-background-radius:12;"));
            kart.setOnMouseExited(e -> kart.setStyle(
                    "-fx-background-color:#087878;-fx-background-radius:12;"));
        }
        return kart;
    }

    private Label odemeYazi(String metin, int boyut, String renk) {
        Label l = new Label(metin);
        l.setStyle("-fx-font-size:" + boyut
                + "px;-fx-text-fill:" + renk + ";");
        return l;
    }

    private void odemePenceresi(HastaKart hasta) {
        if (hasta.odenecekUcret <= 0) return;

        int tutar = hasta.odenecekUcret;

        Dialog<ButtonType> pencere = new Dialog<>();
        pencere.setTitle("DC MEDICA | Vezne");
        if (getScene() != null) {
            pencere.initOwner(getScene().getWindow());
        }

        ButtonType onay = new ButtonType(
                "Ödemeyi Tamamla", ButtonBar.ButtonData.OK_DONE);

        pencere.getDialogPane().getButtonTypes()
                .addAll(ButtonType.CANCEL, onay);

        pencere.setResizable(true);

        javafx.geometry.Rectangle2D ekran =
                javafx.stage.Screen.getPrimary().getVisualBounds();

        pencere.getDialogPane().setPrefWidth(
                Math.min(590, ekran.getWidth() * 0.94));

        pencere.getDialogPane().setPrefHeight(
                Math.min(840, ekran.getHeight() * 0.92));

        Label baslik = odemeYazi("DC MEDICA | Vezne", 24, "#FFFFFF");
        Label toplam = odemeYazi(para(tutar), 32, "#8FE9DC");

        Region ozetBosluk = new Region();
        HBox.setHgrow(ozetBosluk, Priority.ALWAYS);

        HBox ozet = new HBox(18,
                new VBox(7, baslik,
                        odemeYazi(hasta.adSoyad, 15, "#FFFFFF")),
                ozetBosluk,
                new VBox(4,
                        odemeYazi("Ödenecek tutar", 14, "#C7DCE5"),
                        toplam));

        ozet.setAlignment(Pos.CENTER_LEFT);

        ozet.setPadding(new Insets(16));
        ozet.setStyle("-fx-background-color:" + NAVY
                + ";-fx-background-radius:14;");

        ToggleGroup secim = new ToggleGroup();

        RadioButton nakit = new RadioButton("Nakit Ödeme");
        RadioButton pos = new RadioButton("POS Cihazı");
        RadioButton kart = new RadioButton("Kart Bilgileri");

        nakit.setToggleGroup(secim);
        pos.setToggleGroup(secim);
        kart.setToggleGroup(secim);
        nakit.setSelected(true);

        HBox secenekler = new HBox(20, nakit, pos, kart);
        secenekler.setAlignment(Pos.CENTER);

        // NAKIT
        PasswordField pin = new PasswordField();
        pin.setPromptText("••••");
        pin.setPrefHeight(82);
        pin.setMinHeight(82);
        pin.setMaxWidth(340);
        pin.setAlignment(Pos.CENTER);
        pin.setStyle("-fx-font-size:34px;"
                + "-fx-alignment:center;"
                + "-fx-font-weight:bold;"
                + "-fx-border-color:#A9D6D7;"
                + "-fx-border-width:2;"
                + "-fx-border-radius:12;"
                + "-fx-background-radius:12;"
                + "-fx-background-color:white;");
        pin.setTextFormatter(new TextFormatter<String>(c ->
                c.getControlNewText().matches("[0-9]{0,4}")
                        ? c : null));

        VBox nakitAlani = new VBox(10,
                odemeYazi("Kasa Doğrulaması", 21, NAVY),
                odemeYazi("Kasa şifrenizi giriniz.", 14, NAVY),
                pin,
                odemeYazi("Uygulama kasa şifresi: 1234", 12, "#61747F"));

        nakitAlani.setAlignment(Pos.CENTER);
        nakitAlani.setSpacing(22);
        nakitAlani.setPadding(new Insets(28));
        nakitAlani.setMinHeight(290);


        // POS cihaz seçimi
        ComboBox<String> posCihaz = new ComboBox<>();
        posCihaz.getItems().addAll(
                "POS-01 | Ana Vezne",
                "POS-02 | Hasta Kabul",
                "POS-03 | Danışma");

        posCihaz.setPromptText("POS cihazını seçiniz");
        posCihaz.setMaxWidth(Double.MAX_VALUE);
        posCihaz.setPrefHeight(45);

        Label posDurum = odemeYazi(
                "Bir POS cihazı seçiniz.", 19, NAVY);

        String ekgCizim =
                "M0 48 L48 48 L57 40 L66 48 L90 48 "
                        + "L98 60 L108 12 L118 79 L128 48 "
                        + "L175 48 Q185 30 197 48 "
                        + "L240 48 L250 39 L260 48 L280 48 "
                        + "L289 59 L299 10 L309 80 L319 48 L390 48";

        SVGPath ekgTemel = new SVGPath();
        ekgTemel.setContent(ekgCizim);
        ekgTemel.setFill(Color.TRANSPARENT);
        ekgTemel.setStroke(Color.web("#1C6376"));
        ekgTemel.setStrokeWidth(3);

        SVGPath ekgHareket = new SVGPath();
        ekgHareket.setContent(ekgCizim);
        ekgHareket.setFill(Color.TRANSPARENT);
        ekgHareket.setStroke(Color.web("#37F3DE"));
        ekgHareket.setStrokeWidth(4);
        ekgHareket.setStrokeLineCap(StrokeLineCap.ROUND);
        ekgHareket.getStrokeDashArray().setAll(95.0, 400.0);

        StackPane ekgPanel = new StackPane(ekgTemel, ekgHareket);
        ekgPanel.setMinHeight(125);
        ekgPanel.setPadding(new Insets(18));
        ekgPanel.setStyle("-fx-background-color:#082B42;"
                + "-fx-background-radius:14;");

        javafx.animation.Timeline ekgAnim =
                new javafx.animation.Timeline(
                        new javafx.animation.KeyFrame(
                                javafx.util.Duration.ZERO,
                                new javafx.animation.KeyValue(
                                        ekgHareket.strokeDashOffsetProperty(), 0.0)),
                        new javafx.animation.KeyFrame(
                                javafx.util.Duration.seconds(1.5),
                                new javafx.animation.KeyValue(
                                        ekgHareket.strokeDashOffsetProperty(), -495.0,
                                        javafx.animation.Interpolator.LINEAR)));

        ekgAnim.setCycleCount(javafx.animation.Animation.INDEFINITE);

        boolean[] posHazir = {false};

        javafx.animation.PauseTransition posBaglanti =
                new javafx.animation.PauseTransition(
                        javafx.util.Duration.seconds(3));

        VBox posAlani = new VBox(16,
                odemeYazi("POS Cihazı Seçimi", 22, NAVY),
                posCihaz,
                posDurum,
                ekgPanel);

        posAlani.setAlignment(Pos.CENTER);
        posAlani.setPadding(new Insets(12));

        // KART BILGILERI - YALNIZCA TEST KARTI
        String demoNo = "4242424242424242";

        TextField kartNo = new TextField();
        kartNo.setPromptText("4242 4242 4242 4242");

        // Gerçek kart numarası kabul edilmez.
        kartNo.setTextFormatter(new TextFormatter<String>(c ->
                demoNo.startsWith(c.getControlNewText())
                        ? c : null));

        TextField skt = new TextField();
        skt.setPromptText("AA/YY");
        skt.setTextFormatter(new TextFormatter<String>(c ->
                c.getControlNewText().matches("[0-9]{0,2}/?[0-9]{0,2}")
                        ? c : null));

        PasswordField cvv = new PasswordField();
        cvv.setPromptText("123");
        cvv.setTextFormatter(new TextFormatter<String>(c ->
                c.getControlNewText().matches("[0-9]{0,3}")
                        ? c : null));

        Label kartNumara = odemeYazi(
                "•••• •••• •••• ••••", 25, "#FFFFFF");

        kartNumara.setStyle("-fx-font-family:Monospaced;"
                + "-fx-font-size:25px;-fx-text-fill:white;");

        Label kartTarih = odemeYazi("AA/YY", 17, "#FFFFFF");

        Label cip = new Label("▦");
        cip.setPadding(new Insets(3, 12, 3, 12));
        cip.setStyle("-fx-background-color:#D9BF80;"
                + "-fx-background-radius:6;"
                + "-fx-font-size:24px;-fx-text-fill:#80683E;");

        VBox chip = new VBox(cip);
        chip.setAlignment(Pos.CENTER_LEFT);

        Region kartBosluk = new Region();
        HBox.setHgrow(kartBosluk, Priority.ALWAYS);

        HBox kartAlt = new HBox(12,
                new VBox(3,
                        odemeYazi("KART SAHİBİ", 11, "#A6CBD6"),
                        odemeYazi("TEST KARTI", 17, "#FFFFFF")),
                kartBosluk,
                new VBox(3,
                        odemeYazi("SKT", 11, "#A6CBD6"),
                        kartTarih));

        VBox bankaKarti = new VBox(15,
                odemeYazi("DC MEDICA   •   TEST", 19, "#FFFFFF"),
                chip, kartNumara, kartAlt);

        bankaKarti.setPadding(new Insets(22));
        bankaKarti.setStyle(
                "-fx-background-color:linear-gradient(to bottom right,"
                        + "#082B42,#125A70,#008F8F);"
                        + "-fx-background-radius:20;"
                        + "-fx-effect:dropshadow(gaussian,"
                        + "rgba(0,0,0,0.16),16,0.1,0,5);");

        kartNo.textProperty().addListener((o, a, b) -> {
            String rakamlar = b + "•".repeat(16 - b.length());
            kartNumara.setText(
                    rakamlar.replaceAll("(.{4})(?=.)", "$1 "));
        });

        skt.textProperty().addListener((o, a, b) -> {
            String d = b.replace("/", "");
            String goster = d.length() > 2
                    ? d.substring(0, 2) + "/" + d.substring(2) : d;
            kartTarih.setText(goster.isEmpty() ? "AA/YY" : goster);
        });

        VBox formTarih = new VBox(6,
                odemeYazi("Son Kullanma Tarihi", 13, NAVY), skt);
        VBox formCvv = new VBox(6,
                odemeYazi("CVV", 13, NAVY), cvv);

        HBox.setHgrow(formTarih, Priority.ALWAYS);
        HBox.setHgrow(formCvv, Priority.ALWAYS);

        HBox kartAlanlari = new HBox(12, formTarih, formCvv);

        Label testNotu = odemeYazi(
                "Yalnızca test kartı kullanınız. "
                        + "CVV: 123 — SKT: 12/30", 12, "#61747F");
        testNotu.setWrapText(true);

        bankaKarti.setPrefWidth(410);
        bankaKarti.setMinWidth(340);
        bankaKarti.setAlignment(Pos.CENTER_LEFT);

        kartNo.setPrefHeight(46);
        skt.setPrefHeight(46);
        cvv.setPrefHeight(46);

        VBox kartForm = new VBox(14,
                odemeYazi("Kart Bilgileri", 23, NAVY),
                odemeYazi("Kart Numarası", 14, NAVY),
                kartNo, kartAlanlari,
                odemeYazi("Test kartı: 4242 4242 4242 4242", 12, "#61747F"),
                testNotu);

        kartForm.setMinWidth(260);
        kartForm.setPrefWidth(340);
        HBox.setHgrow(kartForm, Priority.ALWAYS);

        bankaKarti.setMinWidth(0);
        bankaKarti.setPrefWidth(440);
        bankaKarti.setMaxWidth(460);
        bankaKarti.setPadding(new Insets(18));
        bankaKarti.setSpacing(11);

        kartForm.setMinWidth(0);
        kartForm.setMaxWidth(480);
        kartForm.setSpacing(9);

        VBox kartAlani = new VBox(18, bankaKarti, kartForm);
        kartAlani.setAlignment(Pos.TOP_CENTER);

        VBox dinamik = new VBox(12, nakitAlani);
        dinamik.setPadding(new Insets(18));
        dinamik.setStyle("-fx-background-color:white;"
                + "-fx-background-radius:14;"
                + "-fx-border-color:#DDE8E7;-fx-border-radius:14;");

        Label hata = odemeYazi("", 13, "#C03939");
        hata.setWrapText(true);

        secim.selectedToggleProperty().addListener((o, a, b) -> {
            hata.setText("");
            if (b == nakit) dinamik.getChildren().setAll(nakitAlani);
            else if (b == pos) dinamik.getChildren().setAll(posAlani);
            else dinamik.getChildren().setAll(kartAlani);
        });

        VBox ana = new VBox(12, ozet, secenekler, dinamik, hata);
        ana.setPadding(new Insets(16));
        ana.setStyle("-fx-background-color:#F2F7FA;");
        Label demoEtiket = odemeYazi(
                "Bu işlem gerçek tahsilat değildir.",
                12, "#61747F");

        ana.getChildren().add(demoEtiket);

        ScrollPane odemeScroll = new ScrollPane(ana);
        odemeScroll.setFitToWidth(true);
        odemeScroll.setHbarPolicy(ScrollBarPolicy.AS_NEEDED);
        odemeScroll.setVbarPolicy(ScrollBarPolicy.AS_NEEDED);

        odemeScroll.setFitToHeight(true);

        odemeScroll.setStyle(
                "-fx-background:#F2F7FA;"
                        + "-fx-background-color:#F2F7FA;"
                        + "-fx-border-color:transparent;"
                        + "-fx-padding:0;");

        pencere.getDialogPane().setStyle(
                "-fx-background-color:#F2F7FA;"
                        + "-fx-background:#F2F7FA;");

        VBox.setVgrow(dinamik, Priority.ALWAYS);
        dinamik.setMaxHeight(Double.MAX_VALUE);
        dinamik.setAlignment(Pos.CENTER);

        demoEtiket.setMaxWidth(Double.MAX_VALUE);
        demoEtiket.setAlignment(Pos.CENTER);

        hata.managedProperty().bind(
                hata.textProperty().isNotEmpty());
        hata.visibleProperty().bind(
                hata.textProperty().isNotEmpty());

        pencere.getDialogPane().setContent(odemeScroll);

        Button odemeButonu = (Button) pencere.getDialogPane()
                .lookupButton(onay);
        odemeButonu.setStyle("-fx-background-color:#008F8F;"
                + "-fx-text-fill:white;-fx-font-size:15px;"
                + "-fx-background-radius:9;-fx-padding:12 22;");

        javafx.animation.PauseTransition bekleme =
                new javafx.animation.PauseTransition(
                        javafx.util.Duration.seconds(2));


        Button vazgecButonu = (Button) pencere.getDialogPane()
                .lookupButton(ButtonType.CANCEL);

        vazgecButonu.setText("Vazgeç");
        vazgecButonu.setStyle(
                "-fx-background-color:#E5EDF2;"
                        + "-fx-text-fill:#082B42;"
                        + "-fx-background-radius:9;"
                        + "-fx-padding:12 24;");

        secim.selectedToggleProperty().addListener((o, a, b) -> {
            if (b == pos) {
                odemeButonu.setDisable(!posHazir[0]);
                odemeButonu.setText("POS ile Öde");
            } else {
                posBaglanti.stop();
                ekgAnim.stop();
                posHazir[0] = false;
                posCihaz.getSelectionModel().clearSelection();
                posDurum.setText("Bir POS cihazı seçiniz.");
                odemeButonu.setDisable(false);
                odemeButonu.setText("Ödemeyi Tamamla");
            }
        });

        posCihaz.setOnAction(e -> {
            if (!pos.isSelected() || posCihaz.getValue() == null)
                return;

            posHazir[0] = false;
            odemeButonu.setDisable(true);
            posDurum.setText("POS cihazına bağlanılıyor...");

            ekgAnim.playFromStart();

            posBaglanti.stop();
            posBaglanti.setOnFinished(ev -> {
                if (!pencere.isShowing() || !pos.isSelected()) return;

                posHazir[0] = true;
                ekgAnim.stop();

                posDurum.setText("Bağlantı başarılı. Ödemeye hazır.");
                odemeButonu.setDisable(false);
            });

            posBaglanti.playFromStart();
        });

        odemeButonu.addEventFilter(javafx.event.ActionEvent.ACTION, e -> {
            hata.setText("");

            if (nakit.isSelected()) {
                if (!"1234".equals(pin.getText())) {
                    e.consume();
                    hata.setText("Kasa şifresi yanlış.");
                }
            } else if (kart.isSelected()) {
                if (!demoNo.equals(kartNo.getText())
                        || !"123".equals(cvv.getText())) {
                    e.consume();
                    hata.setText("Test kartı numarasını ve CVV değerini kontrol edin.");
                    return;
                }

                try {
                    String tarih = skt.getText().replace("/", "");
                    if (tarih.length() != 4)
                        throw new IllegalArgumentException();

                    java.time.YearMonth ay = java.time.YearMonth.of(
                            2000 + Integer.parseInt(tarih.substring(2)),
                            Integer.parseInt(tarih.substring(0, 2)));

                    if (ay.isBefore(java.time.YearMonth.now()))
                        throw new IllegalArgumentException();

                } catch (RuntimeException ex) {
                    e.consume();
                    hata.setText("Geçerli bir son kullanma tarihi giriniz.");
                }

            } else {
                e.consume();
                odemeButonu.setDisable(true);
                secenekler.setDisable(true);

                if (!posHazir[0]) {
                    hata.setText("Önce POS cihazına bağlanınız.");
                    secenekler.setDisable(false);
                    return;
                }

                posCihaz.setDisable(true);
                posDurum.setText("Ödeme onayı bekleniyor...");
                ekgAnim.playFromStart();

                bekleme.setOnFinished(ev -> {
                    if (pencere.isShowing()) {
                        pencere.setResult(onay);
                        pencere.close();
                    }
                });
                bekleme.playFromStart();
            }
        });

        pencere.setOnHidden(e -> {
            bekleme.stop();
            posBaglanti.stop();
            ekgAnim.stop();
            pin.clear();
            kartNo.clear();
            cvv.clear();
            skt.clear();
        });

        if (pencere.showAndWait().orElse(ButtonType.CANCEL) != onay)
            return;

        String yontem = nakit.isSelected()
                ? "Nakit" : pos.isSelected()
                ? "POS (demo)" : "Test kartı";

        int index = hastalar.indexOf(hasta);
        if (index < 0) return;

        HastaKart guncel = new HastaKart(
                hasta.adSoyad, hasta.hastaNo, hasta.bolum,
                hasta.durum, hasta.dogumTarihi, hasta.telefon,
                hasta.doktor, hasta.kanGrubu, hasta.cinsiyet,
                hasta.sigorta, hasta.randevuSaati,
                hasta.randevuTarihi, hasta.kayitTarihi,
                0, hasta.tcNo, hasta.eposta, hasta.sikayet);

        OdemeKaydi kayit = new OdemeKaydi(
                "DC-" + java.util.UUID.randomUUID().toString().toUpperCase(Locale.ROOT),
                hasta.hastaNo, java.math.BigDecimal.valueOf(tutar), yontem, LocalDateTime.now());
        try {
            OdemeDosyaYonetimi.hazirla(kayit);
        } catch (IOException ex) {
            bilgiPenceresi(Alert.AlertType.ERROR, "Ödeme kaydedilemedi", ex.getMessage());
            return;
        }
        if (!kaliciIslem(() -> hastalar.set(index, guncel))) {
            try { OdemeDosyaYonetimi.iptal(kayit); }
            catch (IOException ex) { System.err.println(ex.getMessage()); }
            return;
        }
        seciliHasta = guncel;
        verileriYenile();
        try {
            OdemeDosyaYonetimi.tamamla(kayit);
        } catch (IOException ex) {
            bilgiPenceresi(Alert.AlertType.ERROR, "Finans kaydı bekliyor",
                    "Hasta borcu kapatıldı ancak finans kaydı tamamlanamadı. İşlem: " + kayit.islemNo());
            return;
        }
        odemeFisiGoster(guncel, tutar, yontem, kayit);
    }

    private void odemeFisiGoster(HastaKart hasta, int tutar,
                                 String yontem, OdemeKaydi kayit) {

        String fisNo = kayit.islemNo();

        String tarih = kayit.tarih().format(
                DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm"));

        Dialog<ButtonType> fis = new Dialog<>();
        fis.setTitle("DC MEDICA | Ödeme Fişi");

        if (getScene() != null)
            fis.initOwner(getScene().getWindow());

        ButtonType pdfIndir = new ButtonType(
                "PDF Fiş Kaydet", ButtonBar.ButtonData.OTHER);

        fis.getDialogPane().getButtonTypes()
                .addAll(pdfIndir, new ButtonType("Kapat", ButtonBar.ButtonData.CANCEL_CLOSE));


        HBox ust = new HBox(12,
                ikon("file", 34, "#FFFFFF"),
                new VBox(4,
                        odemeYazi("DC MEDICA", 23, "#FFFFFF"),
                        odemeYazi("Ödeme Fişi", 14, "#C7DCE5")));

        ust.setAlignment(Pos.CENTER_LEFT);
        ust.setPadding(new Insets(20));
        ust.setStyle("-fx-background-color:#082F45;"
                + "-fx-background-radius:14;");

        StackPane onayIkonu = new StackPane(
                ikon("check", 34, "#009D68"));

        onayIkonu.setMinSize(64, 64);
        onayIkonu.setPrefSize(64, 64);
        onayIkonu.setMaxSize(64, 64);
        onayIkonu.setStyle("-fx-background-color:#DDF6EA;"
                + "-fx-background-radius:50;");

        Label basari = odemeYazi(
                "Ödeme Başarılı", 24, "#009D68");

        Label miktar = odemeYazi(
                para(tutar), 38, "#082F45");

        miktar.setStyle("-fx-font-size:38px;"
                + "-fx-font-weight:bold;"
                + "-fx-text-fill:#082F45;");

        Label borc = odemeYazi(
                "Kalan Borç: 0 ₺", 14, "#009D68");

        borc.setPadding(new Insets(7, 16, 7, 16));
        borc.setStyle("-fx-background-color:#DDF6EA;"
                + "-fx-background-radius:20;"
                + "-fx-text-fill:#009D68;"
                + "-fx-font-size:14px;");

        VBox durum = new VBox(10,
                onayIkonu, basari, miktar, borc);
        durum.setAlignment(Pos.CENTER);
        durum.setPadding(new Insets(10));

        GridPane detay = new GridPane();
        detay.setHgap(16);
        detay.setVgap(14);

        ColumnConstraints sol = new ColumnConstraints();
        sol.setPercentWidth(42);

        ColumnConstraints sag = new ColumnConstraints();
        sag.setPercentWidth(58);

        detay.getColumnConstraints().addAll(sol, sag);

        String[][] bilgiler = {
                {"Hasta", hasta.adSoyad},
                {"Hasta No", hastaNoGoster(hasta.hastaNo)},
                {"Ödeme Yöntemi", "POS (demo)".equals(yontem) ? "POS (test)" : yontem},
                {"İşlem Tarihi", tarih},
                {"Fiş Numarası", fisNo}
        };

        for (int i = 0; i < bilgiler.length; i++) {
            Label etiket = odemeYazi(
                    bilgiler[i][0], 13, "#61747F");

            Label deger = odemeYazi(
                    bilgiler[i][1], 14, "#082F45");

            deger.setWrapText(true);
            deger.setMaxWidth(Double.MAX_VALUE);
            deger.setAlignment(Pos.CENTER_RIGHT);

            detay.add(etiket, 0, i);
            detay.add(deger, 1, i);
        }

        Label uyari = odemeYazi(
                "Mali belge değildir; gerçek tahsilat yapılmaz.", 12, "#61747F");

        uyari.setMaxWidth(Double.MAX_VALUE);
        uyari.setAlignment(Pos.CENTER);

        VBox fisKart = new VBox(18,
                durum, new Separator(),
                detay, new Separator(), uyari);

        fisKart.setPadding(new Insets(22));
        fisKart.setStyle("-fx-background-color:white;"
                + "-fx-background-radius:14;"
                + "-fx-border-color:#DEE8EC;"
                + "-fx-border-radius:14;");

        VBox alan = new VBox(14, ust, fisKart);
        alan.setPadding(new Insets(16));
        alan.setStyle("-fx-background-color:#F2F7FA;");

        fis.getDialogPane().setStyle(
                "-fx-background-color:#F2F7FA;");

        fis.getDialogPane().setContent(alan);
        fis.getDialogPane().setPrefWidth(490);
        fis.setResizable(true);

        Button kaydet = (Button) fis.getDialogPane()
                .lookupButton(pdfIndir);

        kaydet.setGraphic(ikon("download", 18, "#FFFFFF"));
        kaydet.setStyle("-fx-background-color:#008F8F;"
                + "-fx-text-fill:white;"
                + "-fx-font-size:15px;"
                + "-fx-background-radius:9;"
                + "-fx-padding:12 20;");

        for (ButtonType tip : fis.getDialogPane().getButtonTypes()) {
            if (tip != pdfIndir) {
                Button kapat = (Button) fis.getDialogPane()
                        .lookupButton(tip);

                kapat.setText("Kapat");
                kapat.setStyle("-fx-background-color:#E1ECF2;"
                        + "-fx-text-fill:#082F45;"
                        + "-fx-font-size:15px;"
                        + "-fx-background-radius:9;"
                        + "-fx-padding:12 24;");
            }
        }



        kaydet.addEventFilter(javafx.event.ActionEvent.ACTION, e -> {
            e.consume();
            try {
                FileChooser secici = new FileChooser();
                secici.setTitle("Ödeme Fişini Kaydet");
                secici.getExtensionFilters().add(
                        new FileChooser.ExtensionFilter("PDF", "*.pdf"));
                secici.setInitialFileName(fisNo + ".pdf");

                java.io.File dosya = secici.showSaveDialog(
                        fis.getDialogPane().getScene().getWindow());

                if (dosya == null) return;

                Path hedef = dosya.toPath();
                if (!hedef.toString().toLowerCase(Locale.ROOT).endsWith(".pdf"))
                    hedef = hedef.resolveSibling(hedef.getFileName() + ".pdf");

                if (Files.exists(hedef)) {
                    if (!temaliOnay("Dosyanın Üzerine Yaz",
                            "Aynı isimde bir PDF mevcut. Dosyayı değiştirmek istiyor musunuz?",
                            "file", null, "Üzerine Yaz")) return;
                }

                BufferedImage resim = new BufferedImage(
                        900, 1273, BufferedImage.TYPE_INT_RGB);

                Graphics2D g = resim.createGraphics();

                try {
                    g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                            RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

                    g.setColor(java.awt.Color.WHITE);
                    g.fillRect(0, 0, 900, 1273);

                    g.setColor(java.awt.Color.decode("#082B42"));
                    g.fillRect(0, 0, 900, 205);

                    g.setColor(java.awt.Color.WHITE);
                    g.setFont(new java.awt.Font("SansSerif",
                            java.awt.Font.BOLD, 39));
                    g.drawString("DC MEDICA", 65, 85);
                    g.setFont(new java.awt.Font("SansSerif",
                            java.awt.Font.PLAIN, 29));
                    g.drawString("Ödeme Fişi", 65, 145);

                    String[][] satirlar = {
                            {"Fiş No", fisNo},
                            {"Tarih", tarih},
                            {"Hasta", hasta.adSoyad},
                            {"Hasta No", hastaNoGoster(hasta.hastaNo)},
                            {"Ödeme Şekli", "POS (demo)".equals(yontem) ? "POS (test)" : yontem},
                            {"Ödenen Tutar", para(tutar)},
                            {"Kalan Borç", "0 ₺"}
                    };

                    int y = 280;
                    for (String[] satir : satirlar) {
                        g.setColor(java.awt.Color.decode("#61747F"));
                        g.setFont(new java.awt.Font("SansSerif",
                                java.awt.Font.PLAIN, 19));
                        g.drawString(satir[0], 65, y);

                        g.setColor(java.awt.Color.decode("#082B42"));
                        g.setFont(new java.awt.Font("SansSerif",
                                java.awt.Font.BOLD, 28));
                        pdfMetinCiz(g, satir[1], 65, y + 35, 770);

                        g.setColor(java.awt.Color.decode("#DFE8EA"));
                        g.drawLine(65, y + 52, 835, y + 52);
                        y += 109;
                    }

                    g.setColor(java.awt.Color.decode("#009D68"));
                    g.fillRoundRect(65, 1060, 770, 90, 16, 16);
                    g.setColor(java.awt.Color.WHITE);
                    g.setFont(new java.awt.Font("SansSerif",
                            java.awt.Font.BOLD, 30));
                    g.drawString("ÖDEME TAMAMLANDI", 90, 1114);

                    g.setColor(java.awt.Color.GRAY);
                    g.setFont(new java.awt.Font("SansSerif",
                            java.awt.Font.PLAIN, 18));
                    g.drawString("Mali belge değildir; gerçek tahsilat yapılmaz.", 65, 1210);
                } finally {
                    g.dispose();
                }

                ByteArrayOutputStream jpeg = new ByteArrayOutputStream();
                if (!ImageIO.write(resim, "jpg", jpeg))
                    throw new IOException("Fiş görseli oluşturulamadı.");

                atomikYaz(hedef, tekSayfaPdf(
                        jpeg.toByteArray(), 900, 1273));

                bilgiPenceresi(Alert.AlertType.INFORMATION,
                        "Fiş kaydedildi", hedef.toString());

            } catch (Exception ex) {
                bilgiPenceresi(Alert.AlertType.ERROR,
                        "Fiş kaydedilemedi",
                        "Ödeme kaydedildi. PDF oluşturmayı tekrar deneyebilirsiniz.");
            }
        });

        fis.showAndWait();
    }

    private String para(int tutar) {
        return NumberFormat.getIntegerInstance(TR).format(tutar) + " ₺";
    }

    private VBox bilgiSatiri(String alan, String deger) {
        Label etiket = new Label(alan);
        etiket.setStyle("-fx-font-size:12px;-fx-text-fill:#64748B;");
        Label bilgi = new Label(deger);
        bilgi.setWrapText(true);
        bilgi.setStyle("-fx-font-size:15px;-fx-font-weight:bold;-fx-text-fill:" + NAVY + ";");
        return new VBox(5, etiket, bilgi);
    }

    private void filtrele(String durum) {
        hastaKaynagi = HastaKaynagi.TUM;
        arama.clear();
        filtre.setValue(durum);
        listeyiYenile();
        Platform.runLater(() -> alanaKaydir(hastalarBolumu));
    }

    private void alanaKaydir(Node hedef) {
        if (hedef.getScene() == null || anaAlan.getScene() == null) return;
        double mesafe = anaAlan.getBoundsInLocal().getHeight() - getViewportBounds().getHeight();
        if (mesafe > 0) {
            double y = hedef.localToScene(0, 0).getY() - anaAlan.localToScene(0, 0).getY();
            setVvalue(Math.max(0, Math.min(1, y / mesafe)));
        }
    }

    // ============================================================
    // YENİ HASTA KAYDI SAYFASI
    // ScrollPane içeriği değiştirilir. MainApp ve üst menüye dokunulmaz.
    // Aynı sayfa mevcut hasta güncellemek için de kullanılabilir.
    // ============================================================
    private void hastaFormu(HastaKart eski) {
        ortakKlinikleriYenile();
        final boolean yeniKayit = eski == null;
        final String hastaNo = yeniKayit ? "HM-" + yeniHastaNo : eski.hastaNo;
        SaglikNotu oncekiNot = yeniKayit ? new SaglikNotu("", "", "", "") :
                saglikNotlari.getOrDefault(eski.hastaNo, new SaglikNotu("", "", "", ""));

        // Form alanları, mevcut hasta güncelleniyorsa eski verilerle doldurulur.
        Hasta ortakKayit = !yeniKayit && ortakHastane != null
                ? ortakHastane.hastaAra(eski.hastaNo) : null;
        String[] isim = yeniKayit ? new String[]{"", ""}
                : ortakKayit != null ? new String[]{ortakKayit.getAd(), ortakKayit.getSoyad()}
                : eski.adSoyad.split(" (?=[^ ]+$)", 2);
        TextField ad = yeniAlan(isim[0], "Ad");
        TextField soyad = yeniAlan(isim.length > 1 ? isim[1] : "", "Soyad");
        TextField tc = yeniAlan(yeniKayit ? "" : eski.tcNo, "11 haneli kimlik numarası");
        TextField telefon = yeniAlan(yeniKayit ? "" : eski.telefon, "05xx xxx xx xx");
        TextField eposta = yeniAlan(yeniKayit ? "" : eski.eposta, "İsteğe bağlı");
        DatePicker dogum = tarihSecici(yeniKayit || eski.dogumTarihi.isBlank()
                ? null : LocalDate.parse(eski.dogumTarihi, TARIH));
        // Doğum tarihi gelecekte olamaz.
        dogum.setDayCellFactory(picker -> new DateCell() {
            @Override public void updateItem(LocalDate tarih, boolean empty) {
                super.updateItem(tarih, empty);
                setDisable(empty || tarih == null || tarih.isAfter(LocalDate.now()));
            }
        });
        ComboBox<String> cinsiyet = secici(List.of("Kadın", "Erkek", "Belirtilmedi"),
                yeniKayit ? "Belirtilmedi" : eski.cinsiyet);
        ComboBox<String> kan = secici(List.of("A Rh+", "A Rh-", "B Rh+", "B Rh-",
                        "AB Rh+", "AB Rh-", "0 Rh+", "0 Rh-", "Belirtilmedi"),
                yeniKayit ? "Belirtilmedi" : eski.kanGrubu);
        ComboBox<String> sigorta = secici(List.of("SGK", "Özel Sağlık Sigortası", "Yok"),
                yeniKayit ? "Yok" : eski.sigorta);
        TextField alerji = yeniAlan(oncekiNot.alerji, "Varsa belirtiniz");
        TextField kronik = yeniAlan(oncekiNot.kronik, "Varsa belirtiniz");

        // Hastanın kendi ifadesiyle başvuru nedeni; yeni kayıt/güncelleme için aynı alan.
        TextArea sikayet = new TextArea(yeniKayit ? "" : eski.sikayet);
        sikayet.setPromptText("Hastanın şikayetlerini ve ne zamandır devam ettiğini yazınız...");
        sikayet.setWrapText(true);
        sikayet.setPrefRowCount(4);
        sikayet.setMaxWidth(Double.MAX_VALUE);
        sikayet.setStyle("-fx-background-color:white;-fx-border-color:#D6DEDF;"
                + "-fx-border-radius:8;-fx-background-radius:8;");
        // Çok uzun metinlerin formu ve özet kartını taşırmasını önler.
        sikayet.setTextFormatter(new TextFormatter<String>(degisim ->
                degisim.getControlNewText().length() <= 1000 ? degisim : null));
        Label sikayetNotu = new Label();
        sikayetNotu.setWrapText(true);
        sikayetNotu.setStyle("-fx-text-fill:#61747F;-fx-font-size:12px;");
        Runnable sikayetNotunuGuncelle = () -> sikayetNotu.setText(
                "Onaylanan kayıt, doktor ekranına aktarılmak üzere ön bilgi olarak saklanır.   "
                        + sikayet.getText().length() + " / 1000");
        sikayet.textProperty().addListener((o, a, b) -> sikayetNotunuGuncelle.run());
        sikayetNotunuGuncelle.run();
        String eskiBolum = yeniKayit ? null : klinikAdi(eski.bolum);
        ComboBox<String> bolum = secici(new ArrayList<>(klinikler.keySet()),
                yeniKayit || "Belirtilmedi".equals(eskiBolum) || eskiBolum.isBlank() ? null : eskiBolum);
        ComboBox<String> doktor = secici(List.of(), null);
        doktor.setPromptText("Önce bölüm seçiniz");
        DatePicker randevu = tarihSecici(yeniKayit ? null : eski.randevuTarihi);
        // Takvimde geçmiş günlerin seçilmesini engeller.
        randevu.setDayCellFactory(picker -> new DateCell() {
            @Override public void updateItem(LocalDate tarih, boolean empty) {
                super.updateItem(tarih, empty);
                setDisable(empty || tarih == null || tarih.isBefore(LocalDate.now()));
            }
        });
        ComboBox<String> saat = secici(List.of(), null);
        saat.setPromptText("Tarih ve doktor seçiniz");
        ComboBox<String> durum = secici(DURUMLAR, yeniKayit ? DURUMLAR.get(2) : eski.durum);
        // Ücret bölümden otomatik gelir; kayıt ekranında elle değiştirilemez.
        TextField ucret = yeniAlan("", "Bölüm seçiniz");
        ucret.setEditable(false);
        ucret.setFocusTraversable(false);
        ucret.setStyle("-fx-background-color:#EAF5F3;-fx-border-color:#C6DFD9;"
                + "-fx-border-radius:8;-fx-background-radius:8;-fx-padding:10;"
                + "-fx-font-weight:bold;-fx-text-fill:" + NAVY + ";");
        Runnable ucretiGuncelle = () -> {
            Integer miktar = kayitUcreti(eski, bolum.getValue());
            ucret.setText(miktar == null ? "" : para(miktar));
        };
        bolum.valueProperty().addListener((obs, once, sonra) -> ucretiGuncelle.run());
        ucretiGuncelle.run();

        // Doktor ve tarih değişince, yalnızca boş randevu saatlerini göster.
        Runnable saatleriYenile = () -> {
            String onceki = saat.getValue();
            saat.getItems().clear();
            saat.setValue(null);
            if (doktor.getValue() == null || randevu.getValue() == null) {
                saat.setDisable(true);
                return;
            }
            saat.setDisable(false);
            for (LocalTime t = LocalTime.of(8, 0); !t.isAfter(LocalTime.of(18, 0)); t = t.plusMinutes(15)) {
                String metin = t.format(DateTimeFormatter.ofPattern("HH:mm"));
                if (!randevuDoluMu(doktor.getValue(), randevu.getValue(), metin, hastaNo)) {
                    saat.getItems().add(metin);
                }
            }
            if (onceki != null && saat.getItems().contains(onceki)) saat.setValue(onceki);
            saat.setPromptText(saat.getItems().isEmpty() ? "Uygun saat yok" : "Saat seçiniz");
        };

        // Doktor listesi seçilen bölüme bağlıdır.
        bolum.valueProperty().addListener((obs, once, sonra) -> {
            doktor.setValue(null);
            doktor.getItems().setAll(klinikler.getOrDefault(sonra, List.of()));
            doktor.setDisable(sonra == null);
            saatleriYenile.run();
        });
        doktor.valueProperty().addListener((obs, once, sonra) -> saatleriYenile.run());
        randevu.valueProperty().addListener((obs, once, sonra) -> saatleriYenile.run());
        doktor.getItems().setAll(klinikler.getOrDefault(bolum.getValue(), List.of()));
        doktor.setDisable(bolum.getValue() == null);
        // Eski isim artık kadroda değilse geçmiş kayıt korunur, yeni seçimde sunulmaz.
        if (!yeniKayit && Objects.equals(bolum.getValue(), eskiBolum)
                && !"Atanmamış".equals(eski.doktor) && !eski.doktor.isBlank()) {
            doktor.setValue(eski.doktor);
        }
        saatleriYenile.run();
        if (!yeniKayit && saat.getItems().contains(eski.randevuSaati)) saat.setValue(eski.randevuSaati);

        // Ortalanmış ve sayfa kenarlarında boşluk kalan ana form kartı.
        VBox sayfa = new VBox(20);
        sayfa.setPadding(new Insets(30, 45, 45, 45));
        sayfa.setAlignment(Pos.TOP_CENTER);
        sayfa.setStyle("-fx-background-color:" + CREAM + ";");
        VBox icerik = new VBox(20);
        icerik.setMaxWidth(1180);
        Button geri = buton("Hasta Yönetimine Dön", NAVY);
        geri.setGraphic(ikon("left", 17, "#FFFFFF"));
        geri.setOnAction(e -> hastaSayfasinaDon());

        // Formun üst kısmındaki kurumsal görsel ve başlık.
        VBox heroYazi = new VBox(12);
        heroYazi.setPadding(new Insets(28));
        heroYazi.setAlignment(Pos.CENTER_LEFT);
        heroYazi.setStyle("-fx-background-color:" + NAVY + ";-fx-background-radius:14 0 0 14;");
        Label heroBaslik = new Label(yeniKayit ? "Yeni Hasta Kaydı" : "Hasta Bilgilerini Güncelle");
        heroBaslik.setWrapText(true);
        heroBaslik.setStyle("-fx-font-family:Georgia;-fx-font-size:31px;-fx-text-fill:white;-fx-font-weight:bold;");
        Label heroAlt = new Label("Hasta bilgilerini ve randevu detaylarını giriniz.");
        heroAlt.setWrapText(true);
        heroAlt.setStyle("-fx-text-fill:white;-fx-font-size:15px;");
        heroYazi.getChildren().addAll(heroBaslik, heroAlt);
        GridPane hero = ikiSutun(44, 56, 0);
        hero.add(heroYazi, 0, 0);
        hero.add(fotografAlani("hasta-karsilama.jpg", 235), 1, 0);

        // Kimlik, sağlık ve randevu alanları ayrı bölümler halinde düzenlenir.
        GridPane kimlik = formIzgarasi();
        kimlik.add(formAlani("Ad *", ad), 0, 0);
        kimlik.add(formAlani("Soyad *", soyad), 1, 0);
        kimlik.add(formAlani("T.C. Kimlik Numarası *", tc), 0, 1);
        kimlik.add(formAlani("Doğum Tarihi *", dogum), 1, 1);
        kimlik.add(formAlani("Cinsiyet", cinsiyet), 0, 2);
        kimlik.add(formAlani("Telefon Numarası", telefon), 1, 2);
        kimlik.add(formAlani("E-posta (isteğe bağlı)", eposta), 0, 3, 2, 1);

        GridPane saglik = formIzgarasi();
        saglik.add(formAlani("Kan Grubu", kan), 0, 0);
        saglik.add(formAlani("Sigorta Türü", sigorta), 1, 0);
        saglik.add(formAlani("Alerjiler (isteğe bağlı)", alerji), 0, 1);
        saglik.add(formAlani("Kronik Rahatsızlıklar (isteğe bağlı)", kronik), 1, 1);

        GridPane randevuAlan = formIzgarasi();
        randevuAlan.add(formAlani("Bölüm *", bolum), 0, 0);
        randevuAlan.add(formAlani("Sorumlu Doktor *", doktor), 1, 0);
        randevuAlan.add(formAlani(yeniKayit ? "Randevu Tarihi *" : "Randevu Tarihi", randevu), 0, 1);
        randevuAlan.add(formAlani(yeniKayit ? "Randevu Saati *" : "Randevu Saati", saat), 1, 1);
        randevuAlan.add(formAlani("Hasta Durumu", durum), 0, 2);
        randevuAlan.add(formAlani("Ödenecek Ücret (otomatik)", ucret), 1, 2);
        Label tarifeNotu = new Label(yeniKayit
                ? "Örnek muayene tarifesi uygulanır. Sigorta indirimi henüz doğrulanmadığı için hesaplanmaz."
                : "Mevcut tutar korunur; bölüm değişirse örnek muayene tarifesi uygulanır.");
        tarifeNotu.setWrapText(true);
        tarifeNotu.setStyle("-fx-font-size:12px;-fx-text-fill:#61747F;");
        randevuAlan.add(tarifeNotu, 0, 3, 2, 1);

        // İsteğe bağlı yatış formu: hasta kaydı yapılmadan yatağı rezerve etmez.
        Integer mevcutYatisYatagi = hastaYatakNo(hastaNo);
        CheckBox yatisIstegi = new CheckBox("Bu hasta için yatış kaydı oluştur");
        yatisIstegi.setStyle("-fx-font-weight:bold;-fx-text-fill:" + NAVY + ";-fx-font-size:14px;");
        ComboBox<Integer> yatisYatak = bosYatakSecici();
        TextField yatisGun = yatisGunAlani(null);
        Label yatisCikis = new Label("Tahmini çıkış: —");
        yatisCikis.setStyle("-fx-text-fill:#087A61;-fx-font-weight:bold;");
        yatisCikis.setWrapText(true);
        GridPane yatisAlanlari = formIzgarasi();
        yatisAlanlari.add(formAlani("Boş Yatak *", yatisYatak), 0, 0);
        yatisAlanlari.add(formAlani("Planlanan Yatış Süresi (gün) *", yatisGun), 1, 0);
        yatisAlanlari.add(yatisCikis, 0, 1, 2, 1);
        yatisAlanlari.visibleProperty().bind(yatisIstegi.selectedProperty());
        yatisAlanlari.managedProperty().bind(yatisAlanlari.visibleProperty());
        Label yatisAciklama = new Label();
        yatisAciklama.setWrapText(true);
        yatisAciklama.setStyle("-fx-text-fill:#557283;-fx-font-size:13px;");
        if (mevcutYatisYatagi != null) {
            yatisAciklama.setText("Aktif yatış: Yatak " + mevcutYatisYatagi
                    + ". Yatış süresi Hasta Bilgileri bölümünden düzenlenebilir.");
            yatisIstegi.setVisible(false);
            yatisIstegi.setManaged(false);
        } else if (ortakHastane == null || ortakDosya == null || veriOkumaHatasi) {
            yatisAciklama.setText("Yatak ataması için ortak hastane bağlantısı gereklidir.");
            yatisIstegi.setDisable(true);
        } else if (yatisYatak.getItems().isEmpty()) {
            yatisAciklama.setText("Şu anda uygun boş yatak bulunmuyor. Ayaktan hasta kaydı yapabilirsiniz.");
            yatisIstegi.setDisable(true);
        } else {
            yatisAciklama.setText("Uygun boş yatak: " + yatisYatak.getItems().size()
                    + " • Ayaktan kayıt için bu seçeneği işaretlemeyiniz.");
        }
        yatisGun.textProperty().addListener((o, a, b) -> {
            Integer gun = yatisGunOku(yatisGun);
            yatisCikis.setText("Tahmini çıkış: " + (gun == null ? "—" : LocalDate.now().plusDays(gun).format(TARIH)));
        });
        VBox yatisForm = new VBox(12, yatisAciklama, yatisIstegi, yatisAlanlari);
        yatisForm.setPadding(new Insets(15));
        yatisForm.setStyle("-fx-background-color:#F1F8F6;-fx-background-radius:10;"
                + "-fx-border-color:#D7E8E4;-fx-border-radius:10;");

        Label hata = new Label();
        hata.setWrapText(true);
        hata.setStyle("-fx-text-fill:#B94B4B;-fx-font-weight:bold;");
        Button kaydet = buton(yeniKayit ? "Hasta Kaydını Oluştur" : "Bilgileri Güncelle", TEAL);
        kaydet.setGraphic(ikon("file", 19, "#FFFFFF"));
        kaydet.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(kaydet, Priority.ALWAYS);
        Button vazgec = buton("Vazgeç", NAVY);
        vazgec.setOnAction(e -> hastaSayfasinaDon());
        HBox butonlar = new HBox(12, kaydet, vazgec);

        VBox form = new VBox(17, ikonluBaslik("user", "Kimlik ve İletişim Bilgileri"),
                new Separator(), kimlik, ikonluBaslik("shield", "Sağlık ve Sigorta Bilgileri"),
                new Separator(), saglik,
                ikonluBaslik("file", "Başvuru Nedeni ve Şikayetler"), new Separator(),
                formAlani("Hastanın şikayetleri (isteğe bağlı)", sikayet), sikayetNotu,
                ikonluBaslik("calendar", "Hastane ve Randevu Bilgileri"),
                new Separator(), randevuAlan,
                ikonluBaslik("bed", "Yatış Bilgileri"), new Separator(), yatisForm, hata, butonlar);
        form.setPadding(new Insets(24));
        form.setMinWidth(0);
        form.setStyle("-fx-background-color:white;-fx-background-radius:15;"
                + "-fx-border-color:#E1E5E3;-fx-border-radius:15;");

        // Sağdaki özet, girilen bilgiler değiştikçe güncellenir.
        Label ozetAd = ozetDeger("Hasta: —");
        Label ozetBolum = ozetDeger("Bölüm: —");
        Label ozetDoktor = ozetDeger("Doktor: —");
        Label ozetRandevu = ozetDeger("Randevu: —");
        Label ozetYatis = ozetDeger("Yatış: Yok");
        if (mevcutYatisYatagi != null) ozetYatis.setText("Yatış: Yatak " + mevcutYatisYatagi);
        Label ozetUcret = ozetDeger("Ödenecek Ücret: —");
        ozetUcret.setStyle("-fx-text-fill:#C5F1E9;-fx-font-size:17px;-fx-font-weight:bold;");
        Label ozetBaslik = new Label("Kayıt Özeti");
        ozetBaslik.setStyle("-fx-text-fill:white;-fx-font-size:23px;-fx-font-family:Georgia;-fx-font-weight:bold;");
        HBox ozetUst = new HBox(10, ikon("file", 28, "#FFFFFF"), ozetBaslik);
        ozetUst.setAlignment(Pos.CENTER_LEFT);
        VBox ozet = new VBox(14, ozetUst, new Separator(),
                ozetDeger("Hasta No: " + hastaNoGoster(hastaNo)), ozetDeger("Kayıt Tarihi: " +
                (yeniKayit ? LocalDate.now() : eski.kayitTarihi).format(TARIH)),
                ozetAd, ozetBolum, ozetDoktor, ozetRandevu, ozetYatis, new Separator(), ozetUcret);
        ozet.setPadding(new Insets(21));
        ozet.setStyle("-fx-background-color:" + NAVY + ";-fx-background-radius:14;");
        Runnable yatisOzetGuncelle = () -> {
            if (mevcutYatisYatagi != null) {
                ozetYatis.setText("Yatış: Yatak " + mevcutYatisYatagi);
            } else if (!yatisIstegi.isSelected()) {
                ozetYatis.setText("Yatış: Yok");
            } else {
                Integer yatak = yatisYatak.getValue(), gun = yatisGunOku(yatisGun);
                ozetYatis.setText("Yatış: " + (yatak == null ? "Yatak seçilmedi" : "Yatak " + yatak)
                        + (gun == null ? "" : " • " + gun + " gün"));
            }
        };
        yatisIstegi.selectedProperty().addListener((o, a, b) -> yatisOzetGuncelle.run());
        yatisYatak.valueProperty().addListener((o, a, b) -> yatisOzetGuncelle.run());
        yatisGun.textProperty().addListener((o, a, b) -> yatisOzetGuncelle.run());
        yatisOzetGuncelle.run();
        Runnable ozetGuncelle = () -> {
            ozetAd.setText("Hasta: " + (ad.getText() + " " + soyad.getText()).strip());
            ozetBolum.setText("Bölüm: " + degerVeyaBos(bolum.getValue()));
            ozetDoktor.setText("Doktor: " + degerVeyaBos(doktor.getValue()));
            ozetRandevu.setText("Randevu: " + (randevu.getValue() == null ? "—"
                    : randevu.getValue().format(TARIH) + " • " + degerVeyaBos(saat.getValue())));
            Integer miktar = kayitUcreti(eski, bolum.getValue());
            ozetUcret.setText("Ödenecek Ücret: " + (miktar == null ? "—" : para(miktar)));
        };
        ad.textProperty().addListener((o, a, b) -> ozetGuncelle.run());
        soyad.textProperty().addListener((o, a, b) -> ozetGuncelle.run());
        bolum.valueProperty().addListener((o, a, b) -> ozetGuncelle.run());
        doktor.valueProperty().addListener((o, a, b) -> ozetGuncelle.run());
        randevu.valueProperty().addListener((o, a, b) -> ozetGuncelle.run());
        saat.valueProperty().addListener((o, a, b) -> ozetGuncelle.run());
        ozetGuncelle.run();

        // Sabit doktor fotoğrafı yerine seçilen doktora ait dinamik profil kartı.
        VBox doktorKart = new VBox(10);
        doktorKart.setPadding(new Insets(18));
        doktorKart.setStyle("-fx-background-color:white;-fx-background-radius:14;"
                + "-fx-border-color:#E1E5E3;-fx-border-radius:14;");
        Runnable doktorKartYenile = () -> doktorKartiniGuncelle(doktorKart,
                doktor.getValue(), bolum.getValue());
        doktor.valueProperty().addListener((o, a, b) -> doktorKartYenile.run());
        bolum.valueProperty().addListener((o, a, b) -> doktorKartYenile.run());
        doktorKartYenile.run();
        VBox yan = new VBox(16, doktorKart, ozet);
        yan.setMinWidth(0);
        GridPane govde = ikiSutun(67, 33, 20);
        govde.add(form, 0, 0);
        govde.add(yan, 1, 0);
        GridPane.setValignment(form, javafx.geometry.VPos.TOP);
        GridPane.setValignment(yan, javafx.geometry.VPos.TOP);
        GridPane.setFillHeight(form, false);
        GridPane.setFillHeight(yan, false);
        icerik.getChildren().addAll(geri, hero, govde);
        sayfa.getChildren().add(icerik);

        // Kayıt tıklanınca önce doğrulama, sonra onay penceresi açılır.
        // İptal edilirse hasta listesine hiçbir kayıt eklenmez.
        kaydet.setOnAction(e -> {
            hata.setText("");
            if (ad.getText().isBlank() || soyad.getText().isBlank()
                    || (yeniKayit && dogum.getValue() == null)
                    || (dogum.getValue() != null && (dogum.getValue().isAfter(LocalDate.now())
                    || java.time.Period.between(dogum.getValue(), LocalDate.now()).getYears() > 120))
                    || bolum.getValue() == null
                    || doktor.getValue() == null) {
                hata.setText("Zorunlu kimlik, bölüm ve doktor bilgilerini doldurunuz.");
                return;
            }
            String kimlikNo = tc.getText().strip();
            if ((yeniKayit && !Hastane.gecerliHastaKimligi(kimlikNo))
                    || (!kimlikNo.isEmpty() && !kimlikNo.matches("[0-9]{11}"))) {
                hata.setText("T.C. kimlik numarası 11 rakamdan oluşmalıdır.");
                return;
            }
            if (Hastane.gecerliHastaKimligi(kimlikNo) && (hastalar.stream().anyMatch(h ->
                    !h.hastaNo.equals(hastaNo) && h.tcNo.equals(kimlikNo))
                    || (ortakHastane != null && ortakHastane.hastaKimlikAra(kimlikNo) != null
                    && !hastaNo.equalsIgnoreCase(ortakHastane.hastaKimlikAra(kimlikNo).getHastaNo())))) {
                hata.setText("Bu kimlik numarasıyla daha önce hasta kaydı yapılmış.");
                return;
            }
            LocalDate tarih = randevu.getValue();
            String zaman = saat.getValue();
            // Geçmiş randevuyu değiştirmeden hasta bilgilerinin güncellenmesine izin ver.
            boolean ayniRandevu = !yeniKayit && Objects.equals(tarih, eski.randevuTarihi)
                    && Objects.equals(zaman == null ? "" : zaman, eski.randevuSaati)
                    && Objects.equals(doktor.getValue(), eski.doktor);
            // Geçmişte atanmış doktor yalnızca mevcut randevu değişmiyorsa korunabilir.
            boolean eskiAtama = ayniRandevu && Objects.equals(bolum.getValue(), eskiBolum);
            if (ortakPersonel != null && !eskiAtama) {
                ortakKlinikleriYenile();
                if (!klinikler.getOrDefault(bolum.getValue(), List.of()).contains(doktor.getValue())) {
                    hata.setText("Güncel kadrodan bir bölüm ve doktor seçiniz.");
                    return;
                }
            }
            if ((yeniKayit || tarih != null || zaman != null)
                    && (tarih == null || zaman == null || (!ayniRandevu && tarih.isBefore(LocalDate.now())))) {
                hata.setText("Takvimden geçerli bir tarih ve uygun randevu saati seçiniz.");
                return;
            }
            if (randevuDoluMu(doktor.getValue(), tarih, zaman, hastaNo)) {
                hata.setText("Bu doktorun seçilen tarih ve saatte randevusu var.");
                saatleriYenile.run();
                return;
            }
            // Tutarı ekrandan okumuyoruz; merkezi tarifeden veya mevcut kayıttan alıyoruz.
            Integer miktar = kayitUcreti(eski, bolum.getValue());
            if (miktar == null) {
                hata.setText("Seçilen bölümün muayene tarifesi bulunamadı.");
                return;
            }
            HastaKart taslak = new HastaKart(ad.getText().strip() + " " + soyad.getText().strip(),
                    hastaNo, bolum.getValue(), durum.getValue(),
                    dogum.getValue() == null ? "" : dogum.getValue().format(TARIH),
                    telefon.getText().strip(), doktor.getValue(), kan.getValue(), cinsiyet.getValue(),
                    sigorta.getValue(), zaman == null ? "" : zaman, tarih,
                    yeniKayit ? LocalDate.now() : eski.kayitTarihi, miktar,
                    kimlikNo, eposta.getText().strip(), sikayet.getText().strip());

            YeniYatisTalebi yatistalebi = null;
            if (yatisIstegi.isSelected()) {
                Integer yatak = yatisYatak.getValue(), gun = yatisGunOku(yatisGun);
                if (ortakHastane == null || ortakDosya == null || yatak == null || gun == null) {
                    hata.setText("Yatış için boş yatak ve geçerli yatış süresi (1–999 gün) seçiniz.");
                    return;
                }
                if (hastaYatakNo(hastaNo) != null || yatak < 1 || yatak > ortakHastane.getYatakKapasitesi()
                        || ortakHastane.getYatakDurumu(yatak) != Hastane.YatakDurumu.BOS) {
                    yatisYatak.getItems().setAll(musaitYataklar());
                    yatisYatak.setValue(null);
                    hata.setText("Seçilen yatak artık uygun değil. Başka bir boş yatak seçiniz.");
                    return;
                }
                yatistalebi = new YeniYatisTalebi(yatak, gun);
            }

            // Onaylanmadan önce kayıt veya yatak ataması yapılmaz.
            if (!randevuOzeti(taslak, yatistalebi)) return;

            // Son kez çakışma kontrolü: onay anında da slot boş olmalıdır.
            if (randevuDoluMu(taslak.doktor, taslak.randevuTarihi, taslak.randevuSaati, hastaNo)) {
                hata.setText("Bu randevu artık uygun değil. Başka saat seçiniz.");
                saatleriYenile.run();
                return;
            }
            if (!kaliciIslem(() -> {
                if (yeniKayit) {
                    hastalar.add(taslak);
                    yeniHastaNo++;
                } else {
                    hastalar.set(hastalar.indexOf(eski), taslak);
                    // Kabul, eski randevuya aittir; doktor/tarih/saat değişirse sıfırlanır.
                    if (!ayniRandevu) hastaKabulleri.remove(hastaNo);
                }
                saglikNotlari.put(hastaNo, new SaglikNotu(alerji.getText(), kronik.getText(),
                        oncekiNot.ilac, oncekiNot.not));
            }, hastaNo, ad.getText().strip(), soyad.getText().strip(), yatistalebi)) {
                hata.setText("Kayıt dosyasına yazılamadı; bilgiler değiştirilmedi.");
                return;
            }
            hastaKaynagi = HastaKaynagi.TUM;
            arama.clear();
            filtre.setValue(TUMU);
            seciliHasta = taslak;
            if (yatistalebi != null) acikYatisHastaNo = hastaNo;
            verileriYenile();
            hastaSayfasinaDon();
            Platform.runLater(() -> alanaKaydir(hastalarBolumu));
        });
        setContent(sayfa);
        setVvalue(0);
    }

    // Yeni hastada veya bölüm değişiminde merkezi tarife kullanılır.
    // Sıradan güncellemede mevcut borç silinmez/yeniden hesaplanmaz.
    // Uzmanlık adlarını eski ücret tablosunun eş anlamlı bölüm adlarıyla birleştir.
    private static String klinikAdi(String alan) {
        if (alan == null) return "";
        return switch (alan.strip()) {
            case "İç Hastalıkları" -> "Dahiliye";
            case "Ortopedi ve Travmatoloji" -> "Ortopedi";
            case "Fizik Tedavi ve Rehabilitasyon" -> "Fizik Tedavi";
            case "Çocuk Sağlığı", "Çocuk Sağlığı ve Hastalıkları" -> "Pediatri";
            case "Beyin ve Sinir Cerrahisi" -> "Beyin Cerrahisi";
            case "Kadın Hastalıkları ve Doğum" -> "Kadın Hastalıkları";
            case "Acil Tıp" -> "Acil Servis";
            default -> alan.strip();
        };
    }

    // Aynı PersonelPaneli nesnesinden her form açılışında güncel kadroyu oku.
    // Hasta geçmişi veya eski demo kayıtları yeni doktor seçeneklerine karışmaz.
    private void ortakKlinikleriYenile() {
        if (ortakPersonel == null) return;
        klinikler.clear();
        ortakDoktorlar.clear();
        java.text.Collator siralama = java.text.Collator.getInstance(Locale.forLanguageTag("tr-TR"));
        List<Doktor> doktorlar = ortakPersonel.getKayitlar().stream()
                .filter(Doktor.class::isInstance).map(Doktor.class::cast)
                .sorted((a, b) -> siralama.compare(a.getAdSoyad(), b.getAdSoyad())).toList();
        Map<String, Long> isimSayilari = doktorlar.stream().collect(
                java.util.stream.Collectors.groupingBy(Doktor::getAdSoyad,
                        java.util.stream.Collectors.counting()));
        Map<String, List<String>> bolumler = new java.util.TreeMap<>(siralama);
        for (Doktor doktor : doktorlar) {
            String bolum = klinikAdi(doktor.getUzmanlikAlani());
            if (bolum.isBlank()) bolum = klinikAdi(doktor.getDepartman());
            if (bolum.isBlank()) continue;
            // Unvan değişse de eski randevu adlarıyla uyumlu sabit Dr. öneki.
            String ad = "Dr. " + doktor.getAdSoyad();
            if (isimSayilari.get(doktor.getAdSoyad()) > 1)
                ad += " (" + doktor.getPersonelNo() + ")";
            bolumler.computeIfAbsent(bolum, x -> new ArrayList<>()).add(ad);
            ortakDoktorlar.put(ad, doktor);
        }
        klinikler.putAll(bolumler);
    }

    private Integer kayitUcreti(HastaKart eski, String bolum) {
        if (bolum == null) return null;
        if (eski != null && klinikAdi(bolum).equals(klinikAdi(eski.bolum))) {
            Hasta ortak = ortakHastane == null ? null : ortakHastane.hastaAra(eski.hastaNo);
            if (ortak == null || ortak.getHastaYonetimBilgileri().containsKey("ucret"))
                return eski.odenecekUcret;
        }
        // Yeni uzmanlıklar için tek kurgusal proje tarifesi; eski borçlar değişmez.
        Integer tarife = MUAYENE_TARIFESI.get(klinikAdi(bolum));
        if (tarife != null) return tarife;
        return ortakPersonel != null && klinikler.containsKey(bolum)
                ? VARSAYILAN_DEMO_MUAYENE_UCRETI : null;
    }

    // Doktor paneli tamamlandığında onun gerçek fotoğraf dosyasını bu metotla tanımla.
    // Örneğin: doktorFotografiTanimla("Dr. Emre Aksoy", "emre.jpg");
    // Var olmayan dosya atanırsa yanlış kişinin fotoğrafını göstermiyoruz.
    public void doktorFotografiTanimla(String doktorAdi, String dosyaAdi) {
        if (doktorAdi == null || doktorAdi.isBlank()) return;
        if (dosyaAdi == null || dosyaAdi.isBlank()
                || getClass().getResource("/images/" + dosyaAdi) == null) {
            doktorFotograflari.remove(doktorAdi);
        } else {
            doktorFotograflari.put(doktorAdi, dosyaAdi);
        }
    }

    // Seçili doktorun adı, uzmanlık alanı ve varsa doğrulanmış proje fotoğrafı.
    private void doktorKartiniGuncelle(VBox kart, String doktorAdi, String bolum) {
        Label baslik = bolumBasligi("Sorumlu Doktor");
        String dosya = doktorFotograflari.get(doktorAdi);
        String ad = doktorAdi == null ? "Doktor seçiniz" : doktorAdi;
        String alt = doktorAdi == null ? "Bölüm ve doktor seçtiğinizde bilgiler güncellenir."
                : degerVeyaBos(bolum);
        Label isim = new Label(ad);
        isim.setWrapText(true);
        isim.setStyle("-fx-text-fill:" + NAVY + ";-fx-font-size:18px;-fx-font-weight:bold;");
        Label brans = new Label(alt);
        brans.setWrapText(true);
        brans.setStyle("-fx-text-fill:#61747F;");
        VBox bilgi = new VBox(5, isim, brans);
        bilgi.setMinWidth(0);
        Doktor ortakDoktor = ortakDoktorlar.get(doktorAdi);
        javafx.scene.image.Image ortakFoto = ortakDoktor == null || ortakPersonel == null
                ? null : ortakPersonel.getPersonelFotografi(ortakDoktor);
        if (ortakFoto != null && !ortakFoto.isError()) {
            javafx.scene.image.ImageView gorunum = new javafx.scene.image.ImageView(ortakFoto);
            gorunum.setPreserveRatio(true);
            gorunum.setFitWidth(200);
            gorunum.setFitHeight(220);
            StackPane foto = new StackPane(gorunum);
            foto.setStyle("-fx-background-color:#EAF5F3;-fx-background-radius:12;");
            kart.getChildren().setAll(baslik, foto, bilgi);
        } else if (dosya != null) {
            kart.getChildren().setAll(baslik, fotografAlani(dosya, 220), bilgi);
        } else {
            StackPane avatar = new StackPane(ikon("stethoscope", 35, TEAL));
            avatar.setMinSize(64, 64);
            avatar.setMaxSize(64, 64);
            avatar.setStyle("-fx-background-color:#DDF3EF;-fx-background-radius:80;");
            HBox profil = new HBox(13, avatar, bilgi);
            profil.setAlignment(Pos.CENTER_LEFT);
            kart.getChildren().setAll(baslik, profil);
        }
    }

    // Aynı doktor + aynı gün + aynı saat üçlüsünde başka bir hasta varsa doludur.
    // Güncellenen hastanın kendi eski randevusu çakışma olarak sayılmaz.
    private boolean randevuDoluMu(String doktor, LocalDate tarih, String saat, String haricHastaNo) {
        if (doktor == null || tarih == null || saat == null || saat.isBlank()) return false;
        return hastalar.stream().anyMatch(h -> !h.hastaNo.equals(haricHastaNo)
                && doktor.equalsIgnoreCase(h.doktor)
                && tarih.equals(h.randevuTarihi) && saat.equals(h.randevuSaati));
    }

    // Küçük, uygulamanın renkleriyle uyumlu randevu onay penceresi.
    private boolean randevuOzeti(HastaKart h, YeniYatisTalebi yatis) {
        Dialog<ButtonType> dialog = new Dialog<>();
        if (getScene() != null && getScene().getWindow() != null)
            dialog.initOwner(getScene().getWindow());
        dialog.setTitle("DC MEDICA | Randevu Özeti");
        DialogPane pencere = dialog.getDialogPane();
        pencere.setPrefWidth(470);
        pencere.setStyle("-fx-background-color:" + CREAM + ";-fx-font-family:System;");
        ButtonType onay = new ButtonType("Onaylıyorum", ButtonBar.ButtonData.OK_DONE);
        ButtonType iptal = new ButtonType("İptal", ButtonBar.ButtonData.CANCEL_CLOSE);
        pencere.getButtonTypes().setAll(iptal, onay);

        Label baslik = new Label("Randevu Özeti");
        baslik.setStyle("-fx-font-size:24px;-fx-text-fill:white;-fx-font-weight:bold;");
        HBox ust = new HBox(12, ikon("calendar", 28, "#FFFFFF"), baslik);
        ust.setAlignment(Pos.CENTER_LEFT);
        ust.setPadding(new Insets(17));
        ust.setStyle("-fx-background-color:" + NAVY + ";-fx-background-radius:12;");
        VBox bilgiler = new VBox(14, ikonluBilgi("user", "Hasta", h.adSoyad),
                ikonluBilgi("layers", "Bölüm", h.bolum),
                ikonluBilgi("stethoscope", "Sorumlu Doktor", h.doktor),
                ikonluBilgi("calendar", "Randevu Tarihi",
                        h.randevuTarihi == null ? "Randevu yok" : h.randevuTarihi.format(TARIH)),
                ikonluBilgi("clock", "Randevu Saati", degerVeyaBos(h.randevuSaati)),
                ikonluBilgi("coins", "Ödenecek Ücret (örnek)", para(h.odenecekUcret)));
        if (yatis != null) {
            bilgiler.getChildren().addAll(new Separator(), bolumBasligi("Yatış Planı"),
                    ikonluBilgi("bed", "Yatak No", String.valueOf(yatis.yatakNo())),
                    ikonluBilgi("clock", "Planlanan Süre", yatis.gun() + " gün"),
                    ikonluBilgi("calendar", "Tahmini Çıkış", LocalDate.now().plusDays(yatis.gun()).format(TARIH)));
        }
        // Uzun şikayetler küçük onay penceresinde kaydırılabilir; formdaki metin korunur.
        if (!h.sikayet.isBlank()) {
            Label sikayetMetni = new Label(h.sikayet);
            sikayetMetni.setWrapText(true);
            sikayetMetni.setMaxWidth(Double.MAX_VALUE);
            ScrollPane sikayetOzet = new ScrollPane(sikayetMetni);
            sikayetOzet.setFitToWidth(true);
            sikayetOzet.setHbarPolicy(ScrollBarPolicy.NEVER);
            sikayetOzet.setPrefHeight(75);
            sikayetOzet.setStyle("-fx-background-color:transparent;");
            bilgiler.getChildren().addAll(bolumBasligi("Doktor İçin Ön Bilgi"), sikayetOzet);
        }
        bilgiler.setPadding(new Insets(19));
        bilgiler.setStyle("-fx-background-color:white;-fx-background-radius:12;"
                + "-fx-border-color:#D9E6E3;-fx-border-radius:12;");
        Label aciklama = new Label("Bilgileri kontrol edip kaydı onaylayabilirsiniz.");
        aciklama.setWrapText(true);
        aciklama.setStyle("-fx-text-fill:#61747F;");
        Node bilgilerGovde = bilgiler;
        if (yatis != null) {
            ScrollPane kaydir = new ScrollPane(bilgiler);
            kaydir.setFitToWidth(true);
            kaydir.setHbarPolicy(ScrollBarPolicy.NEVER);
            kaydir.setPrefViewportHeight(Math.min(410, javafx.stage.Screen.getPrimary().getVisualBounds().getHeight() * 0.56));
            kaydir.setStyle("-fx-background-color:transparent;-fx-background:transparent;");
            bilgilerGovde = kaydir;
        }
        VBox alan = new VBox(12, ust, bilgilerGovde, aciklama);
        alan.setPadding(new Insets(10));
        pencere.setContent(alan);
        Button onayButonu = (Button) pencere.lookupButton(onay);
        onayButonu.setGraphic(ikon("shield", 18, "#FFFFFF"));
        onayButonu.setStyle("-fx-background-color:" + TEAL + ";-fx-text-fill:white;"
                + "-fx-font-weight:bold;-fx-background-radius:8;-fx-padding:11 22;");
        Button iptalButonu = (Button) pencere.lookupButton(iptal);
        iptalButonu.setStyle("-fx-background-color:white;-fx-border-color:" + NAVY
                + ";-fx-border-radius:8;-fx-background-radius:8;-fx-text-fill:" + NAVY + ";-fx-padding:11 22;");
        return dialog.showAndWait().orElse(iptal) == onay;
    }

    // Form bileşenlerinin ortak tasarımı; tekrar eden CSS azaltılır.
    private TextField yeniAlan(String metin, String ipucu) {
        TextField alan = new TextField(metin);
        alan.setPromptText(ipucu);
        alan.setMaxWidth(Double.MAX_VALUE);
        alan.setPrefHeight(42);
        alan.setStyle("-fx-background-color:white;-fx-border-color:#D6DEDF;"
                + "-fx-border-radius:8;-fx-background-radius:8;-fx-padding:10;");
        return alan;
    }

    private ComboBox<String> secici(List<String> degerler, String secili) {
        ComboBox<String> alan = new ComboBox<>();
        alan.getItems().addAll(degerler);
        alan.setValue(secili);
        alan.setPromptText("Seçiniz");
        alan.setMaxWidth(Double.MAX_VALUE);
        alan.setPrefHeight(42);
        alan.setStyle("-fx-background-color:white;-fx-border-color:#D6DEDF;"
                + "-fx-border-radius:8;-fx-background-radius:8;");
        return alan;
    }

    private DatePicker tarihSecici(LocalDate deger) {
        DatePicker alan = new DatePicker(deger);
        // Tarih doğrudan takvimden seçilir; yanlış biçimde yazma önlenir.
        alan.setEditable(false);
        alan.setPromptText("Tarih seçiniz");
        alan.setMaxWidth(Double.MAX_VALUE);
        alan.setPrefHeight(42);
        alan.setConverter(new StringConverter<LocalDate>() {
            @Override public String toString(LocalDate t) { return t == null ? "" : t.format(TARIH); }
            @Override public LocalDate fromString(String t) {
                return t == null || t.isBlank() ? null : LocalDate.parse(t, TARIH);
            }
        });
        alan.setStyle("-fx-background-color:white;-fx-border-color:#D6DEDF;"
                + "-fx-border-radius:8;-fx-background-radius:8;");
        return alan;
    }

    private GridPane formIzgarasi() {
        GridPane g = ikiSutun(50, 50, 15);
        g.setVgap(15);
        return g;
    }

    private VBox formAlani(String ad, Node kontrol) {
        Label etiket = new Label(ad);
        etiket.setWrapText(true);
        etiket.setStyle("-fx-font-weight:bold;-fx-text-fill:" + NAVY + ";");
        VBox kutu = new VBox(6, etiket, kontrol);
        kutu.setMinWidth(0);
        return kutu;
    }

    private Label ozetDeger(String metin) {
        Label l = new Label(metin);
        l.setWrapText(true);
        l.setStyle("-fx-text-fill:#FFFFFF;-fx-font-size:14px;");
        return l;
    }

    private String degerVeyaBos(String s) { return s == null || s.isBlank() ? "—" : s; }

    private void hastaSayfasinaDon() {
        setContent(anaAlan);
        setVvalue(0);
    }

    // Silme yalnızca açık kullanıcı onayından sonra gerçekleşir.
    // Gerçek hastane sisteminde arşivleme politikası ortak veri katmanında yönetilmelidir.
    private void hastaSil(HastaKart hasta) {
        if (hastaYatakNo(hasta.hastaNo) != null) {
            bilgiPenceresi(Alert.AlertType.WARNING, "Hasta silinemez",
                    "Bu hastanın aktif yatak ataması bulunuyor. Önce Hastane Yönetimi bölümünde yatış kaydını sonlandırın.");
            return;
        }
        if (ortakHastane != null && acilKaydiVar.test(hasta.hastaNo)) {
            bilgiPenceresi(Alert.AlertType.WARNING, "Hasta silinemez",
                    "Bu hastanın acil servis geçmişi bulunuyor. Geçmiş kayıtlarını korumak için silme engellendi.");
            return;
        }
        Dialog<ButtonType> dialog = new Dialog<>();
        if (getScene() != null && getScene().getWindow() != null)
            dialog.initOwner(getScene().getWindow());
        dialog.setTitle("DC MEDICA | Hasta Kaydını Sil");
        DialogPane pencere = dialog.getDialogPane();
        pencere.setPrefWidth(480);
        pencere.setStyle("-fx-background-color:" + CREAM + ";-fx-font-family:System;");

        ButtonType vazgec = new ButtonType("Vazgeç", ButtonBar.ButtonData.CANCEL_CLOSE);
        ButtonType sil = new ButtonType("Hasta Kaydını Sil", ButtonBar.ButtonData.OK_DONE);
        pencere.getButtonTypes().setAll(vazgec, sil);

        Label baslik = new Label("Hasta Kaydını Sil");
        baslik.setStyle("-fx-text-fill:white;-fx-font-size:24px;-fx-font-weight:bold;");
        HBox ust = new HBox(12, ikon("trash", 28, "#FFFFFF"), baslik);
        ust.setAlignment(Pos.CENTER_LEFT);
        ust.setPadding(new Insets(18));
        ust.setStyle("-fx-background-color:" + NAVY + ";-fx-background-radius:12;");

        VBox hastaBilgisi = new VBox(12,
                ikonluBilgi("user", "Hasta", hasta.adSoyad),
                ikonluBilgi("file", "Hasta Numarası", hastaNoGoster(hasta.hastaNo)),
                ikonluBilgi("layers", "Bölüm", hasta.bolum),
                ikonluBilgi("calendar", "Randevu", hasta.randevusuVar()
                        ? hasta.randevuTarihi.format(TARIH) + " • " + hasta.randevuSaati : "Yok"));
        hastaBilgisi.setPadding(new Insets(18));
        hastaBilgisi.setStyle("-fx-background-color:white;-fx-background-radius:12;"
                + "-fx-border-color:#D9E6E3;-fx-border-radius:12;");

        Label uyariBaslik = new Label("Bu işlem geri alınamaz.");
        uyariBaslik.setStyle("-fx-text-fill:#A53E3E;-fx-font-weight:bold;-fx-font-size:15px;");
        Label uyariMetin = new Label("Örnek hasta kaydı, randevusu, şikayetleri, sağlık notları "
                + "ve tedavi geçmişi ile kabul kaydı bu panelden kaldırılacak. Randevu saati yeniden boş olacak.");
        uyariMetin.setWrapText(true);
        uyariMetin.setStyle("-fx-text-fill:#944747;");
        VBox uyari = new VBox(6, uyariBaslik, uyariMetin);
        uyari.setPadding(new Insets(14));
        uyari.setStyle("-fx-background-color:#FCEDED;-fx-background-radius:10;"
                + "-fx-border-color:#EBCBCB;-fx-border-radius:10;");
        VBox alan = new VBox(13, ust, hastaBilgisi, uyari);
        alan.setPadding(new Insets(10));
        pencere.setContent(alan);

        Button silButonu = (Button) pencere.lookupButton(sil);
        silButonu.setGraphic(ikon("trash", 18, "#FFFFFF"));
        silButonu.setStyle("-fx-background-color:#B94B4B;-fx-text-fill:white;"
                + "-fx-font-weight:bold;-fx-background-radius:8;-fx-padding:11 20;");
        silButonu.setDefaultButton(false); // Enter yanlışlıkla silmeyi tetiklemesin.
        Button vazgecButonu = (Button) pencere.lookupButton(vazgec);
        vazgecButonu.setDefaultButton(true);
        vazgecButonu.setStyle("-fx-background-color:white;-fx-border-color:" + NAVY
                + ";-fx-border-radius:8;-fx-background-radius:8;-fx-text-fill:" + NAVY
                + ";-fx-padding:11 22;");
        dialog.setOnShown(e -> vazgecButonu.requestFocus());

        // İptal veya pencereyi kapatma durumunda hiçbir veri değişmez.
        if (dialog.showAndWait().orElse(vazgec) != sil) return;
        if (kaliciIslem(() -> {
            hastalar.remove(hasta);
            tedaviler.remove(hasta.hastaNo);
            saglikNotlari.remove(hasta.hastaNo);
            hastaKabulleri.remove(hasta.hastaNo);
        })) {
            seciliHasta = null;
            verileriYenile();
        }
    }

    // Alerji notu boşsa veya bilinmiyorsa kırmızı uyarı verilmez.
    // Bu, alerjisi olmadığı anlamına gelmez; beyan edilen bilgi gösterilir.
    private VBox alerjiKarti(HastaKart hasta) {
        VBox kart = new VBox(8);
        alerjiKartiniYenile(hasta, kart);
        return kart;
    }

    private void alerjiKartiniYenile(HastaKart hasta, VBox kart) {
        String alerji = saglikNotlari.getOrDefault(hasta.hastaNo,
                new SaglikNotu("", "", "", "")).alerji.strip();
        boolean bildirildi = !List.of("", "yok", "alerji yok", "alerjisi yok",
                        "bilinmiyor", "belirtilmedi", "hayır", "hayir", "-")
                .contains(alerji.toLowerCase(TR));
        kart.getChildren().clear();
        kart.setVisible(bildirildi);
        kart.setManaged(bildirildi);
        if (!bildirildi) return;
        Label baslik = new Label("ALERJİ UYARISI");
        baslik.setStyle("-fx-font-weight:bold;-fx-text-fill:#A53E3E;-fx-font-size:15px;");
        Label icerik = new Label(alerji);
        icerik.setWrapText(true);
        icerik.setStyle("-fx-text-fill:#A53E3E;-fx-font-size:14px;");
        HBox ust = new HBox(8, ikon("warning", 23, "#B94B4B"), baslik);
        ust.setAlignment(Pos.CENTER_LEFT);
        kart.getChildren().addAll(ust, icerik);
        kart.setPadding(new Insets(14));
        kart.setStyle("-fx-background-color:#FCEDED;-fx-border-color:#EBCBCB;"
                + "-fx-background-radius:10;-fx-border-radius:10;");
    }

    // Hasta kabulü, hastanın randevu günü geldiğinin kaydedilmesidir.
    // Doktor muayenesi veya tedavinin başladığı anlamına gelmez.
    private VBox kabulVeBelgeKarti(HastaKart hasta) {
        LocalDateTime kabul = hastaKabulleri.get(hasta.hastaNo);
        Label etiket = new Label(kabul != null ? "Hasta kabul edildi • "
                + kabul.format(DateTimeFormatter.ofPattern("dd.MM.uuuu HH:mm"))
                : hasta.bugunRandevusuVar() ? "Hasta henüz kabul edilmedi"
                : hasta.randevusuVar() ? "Kabul yalnızca randevu günü yapılabilir."
                : "Hasta için randevu bulunmuyor.");
        etiket.setWrapText(true);
        etiket.setStyle("-fx-font-weight:bold;-fx-text-fill:" + (kabul != null ? TEAL : NAVY) + ";");
        Button kabulButonu = buton(kabul == null ? "Hasta Kabulü" : "Kabulü Geri Al", TEAL);
        kabulButonu.setGraphic(ikon(kabul == null ? "check" : "left", 19, "#FFFFFF"));
        kabulButonu.setMaxWidth(Double.MAX_VALUE);
        kabulButonu.setDisable(kabul == null && (!hasta.bugunRandevusuVar()
                || DURUMLAR.get(3).equals(hasta.durum)));
        kabulButonu.setOnAction(e -> hastaKabulIslemi(hasta));
        Button pdf = buton("Randevu Belgesi (PDF)", NAVY);
        pdf.setGraphic(ikon("download", 19, "#FFFFFF"));
        pdf.setMaxWidth(Double.MAX_VALUE);
        pdf.setDisable(!hasta.randevusuVar());
        pdf.setOnAction(e -> randevuPdfKaydet(hasta));
        VBox kutu = new VBox(11, ikonluBaslik("calendar", "Hasta Kabul ve Belge"),
                etiket, kabulButonu, pdf);
        kutu.setPadding(new Insets(15));
        kutu.setStyle("-fx-background-color:#F7FAF9;-fx-border-color:#D7E5E3;"
                + "-fx-border-radius:12;-fx-background-radius:12;");
        return kutu;
    }

    private void hastaKabulIslemi(HastaKart hasta) {
        boolean geriAl = hastaKabulleri.containsKey(hasta.hastaNo);
        if (!geriAl && (!hasta.bugunRandevusuVar() || DURUMLAR.get(3).equals(hasta.durum))) return;
        Dialog<ButtonType> dialog = new Dialog<>();
        if (getScene() != null && getScene().getWindow() != null)
            dialog.initOwner(getScene().getWindow());
        dialog.setTitle("DC MEDICA | Hasta Kabul");
        DialogPane pencere = dialog.getDialogPane();
        pencere.setPrefWidth(450);
        pencere.setStyle("-fx-background-color:" + CREAM + ";");
        ButtonType onay = new ButtonType(geriAl ? "Kabulü Geri Al" : "Kabulü Onayla",
                ButtonBar.ButtonData.OK_DONE);
        ButtonType iptal = new ButtonType("Vazgeç", ButtonBar.ButtonData.CANCEL_CLOSE);
        pencere.getButtonTypes().setAll(iptal, onay);
        Label baslik = new Label(geriAl ? "Kabulü Geri Al" : "Hasta Kabul İşlemi");
        baslik.setStyle("-fx-text-fill:white;-fx-font-size:23px;-fx-font-weight:bold;");
        HBox ust = new HBox(12, ikon("check", 26, "#FFFFFF"), baslik);
        ust.setAlignment(Pos.CENTER_LEFT);
        ust.setPadding(new Insets(16));
        ust.setStyle("-fx-background-color:" + NAVY + ";-fx-background-radius:10;");
        Label aciklama = new Label(geriAl ? "Hastanın kabul durumu sıfırlanacak. Randevusu korunur."
                : "Hastanın hastaneye geldiğini onaylayınız. Kabul saati otomatik kaydedilir.");
        aciklama.setWrapText(true);
        VBox icerik = new VBox(14, ust,
                ikonluBilgi("user", "Hasta", hasta.adSoyad + " • " + hastaNoGoster(hasta.hastaNo)),
                ikonluBilgi("stethoscope", "Doktor", hasta.doktor),
                ikonluBilgi("calendar", "Randevu", hasta.randevuTarihi.format(TARIH)
                        + " • " + hasta.randevuSaati), aciklama);
        icerik.setPadding(new Insets(14));
        pencere.setContent(icerik);
        pencere.lookupButton(onay).setStyle("-fx-background-color:" + TEAL
                + ";-fx-text-fill:white;-fx-font-weight:bold;-fx-background-radius:8;-fx-padding:10 20;");
        pencere.lookupButton(iptal).setStyle("-fx-background-color:white;-fx-border-color:" + NAVY
                + ";-fx-text-fill:" + NAVY + ";-fx-border-radius:8;-fx-background-radius:8;-fx-padding:10 20;");
        if (dialog.showAndWait().orElse(iptal) != onay) return;
        if (!geriAl && !hasta.bugunRandevusuVar()) return;
        if (kaliciIslem(() -> {
            if (geriAl) hastaKabulleri.remove(hasta.hastaNo);
            else hastaKabulleri.put(hasta.hastaNo, LocalDateTime.now());
        })) verileriYenile();
    }

    // -------------------- PDF RANDEVU BELGESİ --------------------
    // Java'nın standart masaüstü kütüphanesiyle Türkçe karakterli, tek sayfalı PDF.
    // Ek Maven bağımlılığı gerektirmez. Belge şikayet, TC ve tıbbi notları içermez.
    private void randevuPdfKaydet(HastaKart hasta) {
        if (!hasta.randevusuVar()) return;
        FileChooser secici = new FileChooser();
        secici.setTitle("Randevu Belgesini Kaydet");
        secici.getExtensionFilters().add(new FileChooser.ExtensionFilter("PDF Belgesi", "*.pdf"));
        secici.setInitialFileName("DC_MEDICA_" + hastaNoGoster(hasta.hastaNo) + "_Randevu.pdf");
        java.io.File dosya = secici.showSaveDialog(getScene() == null ? null : getScene().getWindow());
        if (dosya == null) return;
        Path hedef = dosya.toPath();
        if (!hedef.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".pdf")) {
            hedef = hedef.resolveSibling(hedef.getFileName() + ".pdf");
            if (Files.exists(hedef)) {
                if (!temaliOnay("Dosyanın Üzerine Yaz",
                        "Bu PDF zaten var. Dosyayı değiştirmek istiyor musunuz?",
                        "file", null, "Üzerine Yaz")) return;
            }
        }
        try {
            byte[] belge = randevuPdfOlustur(hasta);
            atomikYaz(hedef, belge);
            bilgiPenceresi(Alert.AlertType.INFORMATION, "PDF kaydedildi", hedef.toString());
        } catch (IOException | RuntimeException ex) {
            bilgiPenceresi(Alert.AlertType.ERROR, "PDF kaydedilemedi",
                    "Dosya oluşturulamadı. Başka bir konum seçip yeniden deneyiniz.");
        }
    }

    private byte[] randevuPdfOlustur(HastaKart hasta) throws IOException {
        final int genislik = 1240, yukseklik = 1754; // Yaklaşık 150 dpi A4
        BufferedImage resim = new BufferedImage(genislik, yukseklik, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = resim.createGraphics();
        try {
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g.setColor(java.awt.Color.decode("#F8F6F2"));
            g.fillRect(0, 0, genislik, yukseklik);
            g.setColor(java.awt.Color.decode(NAVY));
            g.fillRoundRect(65, 65, 1110, 275, 28, 28);
            g.setColor(java.awt.Color.decode(TEAL));
            g.fillRoundRect(95, 100, 64, 64, 12, 12);
            g.setColor(java.awt.Color.WHITE);
            g.fillRect(122, 112, 10, 40);
            g.fillRect(107, 127, 40, 10);
            g.setFont(new java.awt.Font("SansSerif", java.awt.Font.BOLD, 38));
            g.drawString("DC MEDICA", 180, 147);
            g.setFont(new java.awt.Font("Serif", java.awt.Font.BOLD, 60));
            g.drawString("Randevu Belgesi", 95, 250);
            g.setFont(new java.awt.Font("SansSerif", java.awt.Font.PLAIN, 26));
            g.drawString("Randevu bilgilerinizi ve başvuru detaylarınızı saklayınız.", 95, 303);

            g.setColor(java.awt.Color.WHITE);
            g.fillRoundRect(65, 380, 1110, 960, 28, 28);
            String[][] satirlar = {
                    {"Hasta", hasta.adSoyad}, {"Hasta Numarası", hastaNoGoster(hasta.hastaNo)},
                    {"Bölüm", hasta.bolum}, {"Sorumlu Doktor", hasta.doktor},
                    {"Randevu Tarihi", hasta.randevuTarihi.format(TARIH)},
                    {"Randevu Saati", hasta.randevuSaati},
                    {"Kabul Durumu", hastaKabulleri.containsKey(hasta.hastaNo) ? "Kabul edildi" : "Kabul bekleniyor"},
                    {"Ödenecek Ücret (örnek)", para(hasta.odenecekUcret)}
            };
            int y = 430;
            for (String[] satir : satirlar) {
                g.setColor(java.awt.Color.decode("#61747F"));
                g.setFont(new java.awt.Font("SansSerif", java.awt.Font.PLAIN, 25));
                g.drawString(satir[0], 105, y);
                g.setColor(java.awt.Color.decode(NAVY));
                g.setFont(new java.awt.Font("SansSerif", java.awt.Font.BOLD, 36));
                // Uzun adlar PDF dışına taşmasın; font gerektiğinde küçülür.
                pdfMetinCiz(g, satir[1], 105, y + 45, 1015);
                g.setColor(java.awt.Color.decode("#E1E5E3"));
                g.drawLine(105, y + 70, 1135, y + 70);
                y += 110;
            }
            g.setColor(java.awt.Color.decode(TEAL));
            g.fillRoundRect(65, 1370, 1110, 145, 24, 24);
            g.setColor(java.awt.Color.WHITE);
            g.setFont(new java.awt.Font("SansSerif", java.awt.Font.BOLD, 31));
            g.drawString("Randevuya gelirken", 105, 1420);
            g.setFont(new java.awt.Font("SansSerif", java.awt.Font.PLAIN, 26));
            g.drawString("Kimliğinizi yanınızda bulundurunuz.", 105, 1470);
            g.setColor(java.awt.Color.decode("#61747F"));
            g.setFont(new java.awt.Font("SansSerif", java.awt.Font.PLAIN, 23));
            g.drawString("Oluşturulma: " + LocalDateTime.now().format(
                    DateTimeFormatter.ofPattern("dd.MM.uuuu HH:mm")), 65, 1600);
            g.drawString("Öğrenci projesi • Örnek belge • Fatura veya ödeme makbuzu değildir.", 65, 1645);
        } finally { g.dispose(); }
        ByteArrayOutputStream jpeg = new ByteArrayOutputStream();
        if (!ImageIO.write(resim, "jpg", jpeg)) throw new IOException("JPEG oluşturulamadı.");
        return tekSayfaPdf(jpeg.toByteArray(), genislik, yukseklik);
    }

    private static void pdfMetinCiz(Graphics2D g, String metin, int x, int y, int maxGenislik) {
        while (g.getFontMetrics().stringWidth(metin) > maxGenislik && g.getFont().getSize() > 16)
            g.setFont(g.getFont().deriveFont((float) g.getFont().getSize() - 1));
        if (g.getFontMetrics().stringWidth(metin) > maxGenislik) {
            while (!metin.isEmpty() && g.getFontMetrics().stringWidth(metin + "…") > maxGenislik)
                metin = metin.substring(0, metin.offsetByCodePoints(metin.length(), -1));
            metin += "…";
        }
        g.drawString(metin, x, y);
    }

    // PDF nesneleri ve xref tablosu gerçek byte konumlarıyla oluşturulur.
    private static byte[] tekSayfaPdf(byte[] jpeg, int w, int h) throws IOException {
        ByteArrayOutputStream pdf = new ByteArrayOutputStream();
        List<Integer> adres = new ArrayList<>();
        pdfYaz(pdf, "%PDF-1.4\n");
        adres.add(pdf.size());
        pdfYaz(pdf, "1 0 obj\n<< /Type /Catalog /Pages 2 0 R >>\nendobj\n");
        adres.add(pdf.size());
        pdfYaz(pdf, "2 0 obj\n<< /Type /Pages /Kids [3 0 R] /Count 1 >>\nendobj\n");
        adres.add(pdf.size());
        pdfYaz(pdf, "3 0 obj\n<< /Type /Page /Parent 2 0 R /MediaBox [0 0 595 842] "
                + "/Resources << /XObject << /Im0 4 0 R >> >> /Contents 5 0 R >>\nendobj\n");
        adres.add(pdf.size());
        pdfYaz(pdf, "4 0 obj\n<< /Type /XObject /Subtype /Image /Width " + w
                + " /Height " + h + " /ColorSpace /DeviceRGB /BitsPerComponent 8"
                + " /Filter /DCTDecode /Length " + jpeg.length + " >>\nstream\n");
        pdf.write(jpeg);
        pdfYaz(pdf, "\nendstream\nendobj\n");
        adres.add(pdf.size());
        String icerik = "q\n595 0 0 842 0 0 cm\n/Im0 Do\nQ\n";
        pdfYaz(pdf, "5 0 obj\n<< /Length " + icerik.length() + " >>\nstream\n"
                + icerik + "endstream\nendobj\n");
        int xref = pdf.size();
        pdfYaz(pdf, "xref\n0 6\n0000000000 65535 f \n");
        for (int konum : adres) pdfYaz(pdf, String.format(Locale.ROOT, "%010d 00000 n \n", konum));
        pdfYaz(pdf, "trailer\n<< /Size 6 /Root 1 0 R >>\nstartxref\n" + xref + "\n%%EOF\n");
        return pdf.toByteArray();
    }

    private static void pdfYaz(ByteArrayOutputStream pdf, String metin) throws IOException {
        pdf.write(metin.getBytes(StandardCharsets.US_ASCII));
    }

    // -------------------- YEREL DOSYA KALICILIĞI --------------------
    // Properties, Unicode metinleri ve çok satırlı notları kaçış karakterleriyle saklar.
    // Geçici dosya + taşıma, yarım yazılmış bir dosyanın mevcut kaydı bozmasını önler.
    private static void atomikYaz(Path hedef, byte[] veri) throws IOException {
        Path konum = hedef.toAbsolutePath();
        Files.createDirectories(konum.getParent());
        Path gecici = Files.createTempFile(konum.getParent(), ".dc-medica-", ".tmp");
        try {
            Files.write(gecici, veri);
            try {
                Files.move(gecici, konum, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(gecici, konum, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally { Files.deleteIfExists(gecici); }
    }

    // Bir değişiklik kaydedilemezse bütün ilgili bellek verileri geri alınır.
    private boolean kaliciIslem(Runnable islem) {
        return kaliciIslem(islem, null, null, null);
    }

    private boolean kaliciIslem(Runnable islem, String formNo, String formAd, String formSoyad) {
        return kaliciIslem(islem, formNo, formAd, formSoyad, null);
    }

    private boolean kaliciIslem(Runnable islem, String formNo, String formAd, String formSoyad,
                                YeniYatisTalebi yatis) {
        if (veriOkumaHatasi) {
            bilgiPenceresi(Alert.AlertType.ERROR, "Kayıtlar korunuyor", "Veri dosyası okunamadığı için yazma engellendi.");
            return false;
        }
        List<HastaKart> eskiHastalar = new ArrayList<>(hastalar);
        Map<String, SaglikNotu> eskiNotlar = new HashMap<>(saglikNotlari);
        Map<String, List<Tedavi>> eskiTedaviler = new HashMap<>(tedaviler);
        Map<String, LocalDateTime> eskiKabuller = new HashMap<>(hastaKabulleri);
        int eskiNo = yeniHastaNo;
        try {
            islem.run();
            if (ortakHastane == null) {
                if (yatis != null) throw new IOException("Yatış için ortak hastane bağlantısı gerekli.");
                kayitlariYaz();
            } else ortakDegisiklikleriKaydet(eskiHastalar, eskiNotlar, eskiTedaviler,
                    eskiKabuller, formNo, formAd, formSoyad, yatis);
            return true;
        } catch (IOException | RuntimeException ex) {
            hastalar.clear(); hastalar.addAll(eskiHastalar);
            saglikNotlari.clear(); saglikNotlari.putAll(eskiNotlar);
            tedaviler.clear(); tedaviler.putAll(eskiTedaviler);
            hastaKabulleri.clear(); hastaKabulleri.putAll(eskiKabuller);
            yeniHastaNo = eskiNo;
            bilgiPenceresi(Alert.AlertType.ERROR, "Kayıt işlemi tamamlanamadı",
                    "Değişiklikler geri alındı. Dosya erişimini kontrol edin veya uygulamayı yeniden açın.");
            return false;
        }
    }

    // Ortak Hasta nesnesinin geri alınabilir durumu. Acil kayıtları bu nesneye
    // referans tuttuğundan güncellemede Hasta nesnesi değiştirilmez.
    private record OrtakHastaAnlik(Hasta hasta, String ad, String soyad,
                                   String tc, String telefon, int yas, String kan,
                                   String sikayet, Map<String, String> ek) {
        static OrtakHastaAnlik al(Hasta h) {
            return new OrtakHastaAnlik(h, h.getAd(), h.getSoyad(), h.getTcNo(),
                    h.getTelefon(), h.getYas(), h.getKanGrubu(), h.getHastalikBilgisi(),
                    h.getHastaYonetimBilgileri());
        }
        void geriAl() {
            hasta.setAd(ad); hasta.setSoyad(soyad); hasta.setTcNo(tc);
            hasta.setTelefon(telefon); hasta.setYas(yas); hasta.setKanGrubu(kan);
            hasta.setHastalikBilgisi(sikayet); hasta.setHastaYonetimBilgileri(ek);
        }
    }

    private static String bos(String metin) { return Objects.toString(metin, ""); }

    private static String kanGoster(String kan) {
        String k = bos(kan).strip();
        if (k.matches("(A|B|AB|0|O)[+-]"))
            return k.substring(0, k.length() - 1).replace("O", "0")
                    + " Rh" + k.substring(k.length() - 1);
        return k.isBlank() ? "Belirtilmedi" : k;
    }

    private static String paylasilanKan(String kan) {
        return bos(kan).replace(" Rh", "");
    }

    private HastaKart ortakHastaKarti(Hasta h) {
        Map<String, String> m = h.getHastaYonetimBilgileri();
        String tarih = m.getOrDefault("randevuTarihi", "");
        String tc = Hastane.gecerliHastaKimligi(h.getTcNo()) ? h.getTcNo().strip() : "";
        return new HastaKart(h.getAdSoyad(), h.getHastaNo(),
                m.getOrDefault("bolum", "Belirtilmedi"),
                m.getOrDefault("durum", "Belirtilmedi"),
                m.getOrDefault("dogum", ""), bos(h.getTelefon()),
                m.getOrDefault("doktor", "Atanmamış"), kanGoster(h.getKanGrubu()),
                m.getOrDefault("cinsiyet", "Belirtilmedi"),
                m.getOrDefault("sigorta", "Yok"),
                m.getOrDefault("randevuSaati", ""),
                tarih.isBlank() ? null : LocalDate.parse(tarih),
                h.getKayitTarihi().toLocalDate(),
                Integer.parseInt(m.getOrDefault("ucret", "0")), tc,
                m.getOrDefault("eposta", ""), bos(h.getHastalikBilgisi()));
    }

    private void ortakHastalariOku() {
        hastalar.clear();
        saglikNotlari.clear();
        tedaviler.clear();
        hastaKabulleri.clear();
        for (Hasta h : ortakHastane.getHastalar()) {
            HastaKart k = ortakHastaKarti(h);
            hastalar.add(k);
            Map<String, String> m = h.getHastaYonetimBilgileri();
            saglikNotlari.put(k.hastaNo, new SaglikNotu(m.getOrDefault("alerji", ""),
                    m.getOrDefault("kronik", ""), m.getOrDefault("ilac", ""), m.getOrDefault("not", "")));
            String kabul = m.getOrDefault("kabul", "");
            if (!kabul.isBlank()) hastaKabulleri.put(k.hastaNo, LocalDateTime.parse(kabul));
            List<Tedavi> gecmis = new ArrayList<>();
            int adet = Integer.parseInt(m.getOrDefault("tedaviSayisi", "0"));
            for (int i = 0; i < adet; i++) {
                String on = "tedavi." + i + ".";
                gecmis.add(new Tedavi(LocalDate.parse(m.get(on + "tarih")),
                        m.get(on + "islem"), m.get(on + "doktor")));
            }
            tedaviler.put(k.hastaNo, gecmis);
            if (k.hastaNo.matches("HM-[0-9]+")) {
                yeniHastaNo = Math.max(yeniHastaNo, Math.addExact(
                        Integer.parseInt(k.hastaNo.substring(3)), 1));
            }
            if (ortakPersonel == null && !k.bolum.equals("Belirtilmedi") && !k.doktor.equals("Atanmamış")) {
                List<String> doktorlar = klinikler.computeIfAbsent(k.bolum, x -> new ArrayList<>());
                if (!doktorlar.contains(k.doktor)) doktorlar.add(k.doktor);
            }
        }
        while (ortakHastane.hastaAra("HM-" + yeniHastaNo) != null) yeniHastaNo++;
    }

    private Map<String, String> ortakEkBilgi(HastaKart k, Hasta h, boolean ucretVar) {
        Map<String, String> m = new LinkedHashMap<>(h.getHastaYonetimBilgileri());
        m.put("bolum", k.bolum); m.put("durum", k.durum); m.put("dogum", k.dogumTarihi);
        m.put("doktor", k.doktor); m.put("cinsiyet", k.cinsiyet); m.put("sigorta", k.sigorta);
        m.put("randevuSaati", k.randevuSaati);
        m.put("randevuTarihi", k.randevuTarihi == null ? "" : k.randevuTarihi.toString());
        if (ucretVar) m.put("ucret", Integer.toString(k.odenecekUcret));
        else m.remove("ucret");
        m.put("eposta", k.eposta);
        SaglikNotu n = saglikNotlari.getOrDefault(k.hastaNo, new SaglikNotu("", "", "", ""));
        m.put("alerji", n.alerji); m.put("kronik", n.kronik);
        m.put("ilac", n.ilac); m.put("not", n.not);
        LocalDateTime kabul = hastaKabulleri.get(k.hastaNo);
        m.put("kabul", kabul == null ? "" : kabul.toString());
        m.keySet().removeIf(x -> x.startsWith("tedavi."));
        List<Tedavi> gecmis = tedaviler.getOrDefault(k.hastaNo, List.of());
        m.put("tedaviSayisi", Integer.toString(gecmis.size()));
        for (int i = 0; i < gecmis.size(); i++) {
            Tedavi t = gecmis.get(i); String on = "tedavi." + i + ".";
            m.put(on + "tarih", t.tarih.toString());
            m.put(on + "islem", t.islem); m.put(on + "doktor", t.doktor);
        }
        return m;
    }

    private Hasta ortakYeniHasta(HastaKart k, String ad, String soyad) {
        String[] isim = k.adSoyad.split(" (?=[^ ]+$)", 2);
        if (ad == null) ad = isim[0];
        if (soyad == null) soyad = isim.length > 1 ? isim[1] : "";
        int yas = k.dogumTarihi.isBlank() ? 0 : java.time.Period.between(
                LocalDate.parse(k.dogumTarihi, TARIH), LocalDate.now()).getYears();
        return new Hasta(ad, soyad, k.tcNo, k.telefon, k.hastaNo, yas,
                paylasilanKan(k.kanGrubu), k.sikayet, k.kayitTarihi.atStartOfDay());
    }

    // Eski bağımsız kayıt dosyasını bir kez birleştir; dosya hiçbir zaman silinmez.
    // Kimlik eşleşmesi varsa ortak numara korunur. Çelişkili numara sessizce ezilmez.
    private void ortakVeriyeGec() {
        if (ortakHastane.isHastaYonetimAktarildi() || !Files.exists(veriDosyasi)) return;
        kayitlariYukle();
        if (veriOkumaHatasi) return;
        List<Hasta> once = ortakHastane.getHastalar();
        List<OrtakHastaAnlik> anlik = once.stream().map(OrtakHastaAnlik::al).toList();
        try {
            java.util.Set<String> eskiKimlikler = new java.util.HashSet<>();
            for (HastaKart k : hastalar) {
                if (Hastane.gecerliHastaKimligi(k.tcNo) && !eskiKimlikler.add(k.tcNo.strip()))
                    throw new IOException("Eski kayıt dosyasında tekrarlanan kimlik numarası var.");
                Hasta no = ortakHastane.hastaAra(k.hastaNo);
                Hasta kimlik = ortakHastane.hastaKimlikAra(k.tcNo);
                if (no != null && kimlik != null && no != kimlik)
                    throw new IOException("Eski hasta numarası ve kimlik farklı kayıtlarla eşleşiyor.");
                if (no != null && Hastane.gecerliHastaKimligi(k.tcNo)
                        && Hastane.gecerliHastaKimligi(no.getTcNo())
                        && !k.tcNo.equals(no.getTcNo().strip()))
                    throw new IOException("Hasta numarası çakışması: " + k.hastaNo);
                if (no != null && (!Hastane.gecerliHastaKimligi(k.tcNo)
                        || !Hastane.gecerliHastaKimligi(no.getTcNo()))
                        && !k.adSoyad.strip().equalsIgnoreCase(no.getAdSoyad().strip()))
                    throw new IOException("Kimliği doğrulanamayan hasta numarası çakışması: " + k.hastaNo);
                Hasta h = no != null ? no : kimlik;
                if (h == null) {
                    h = ortakYeniHasta(k, null, null);
                    ortakHastane.hastaEkle(h);
                }
                // Ortak kimlik bilgileri daha önce girilmişse onları ezme.
                if (h.getHastaYonetimBilgileri().isEmpty()) {
                    h.setHastaYonetimBilgileri(ortakEkBilgi(k, h, true));
                    if (bos(h.getHastalikBilgisi()).isBlank()) h.setHastalikBilgisi(k.sikayet);
                }
            }
            ortakHastane.setHastaYonetimAktarildi(true);
            ortakDosya.kaydet(ortakHastane);
        } catch (IOException | RuntimeException ex) {
            anlik.forEach(OrtakHastaAnlik::geriAl);
            ortakHastane.hastaListesiniGeriYukle(once);
            ortakHastane.setHastaYonetimAktarildi(false);
            veriOkumaHatasi = true;
            System.err.println("Hasta Yönetimi aktarımı gerçekleştirilemedi: " + ex.getMessage());
        }
    }

    private void ortakDegisiklikleriKaydet(List<HastaKart> eski,
                                           Map<String, SaglikNotu> eskiNot, Map<String, List<Tedavi>> eskiGecmis,
                                           Map<String, LocalDateTime> eskiKabul, String formNo, String formAd, String formSoyad,
                                           YeniYatisTalebi yatis) throws IOException {
        List<Hasta> once = ortakHastane.getHastalar();
        List<OrtakHastaAnlik> anlik = once.stream().map(OrtakHastaAnlik::al).toList();
        Hastane yatakYedegi = null;
        if (yatis != null) {
            yatakYedegi = new Hastane(ortakHastane.getHastaneAdi(), ortakHastane.getAdres(),
                    ortakHastane.getTelefon(), ortakHastane.getYatakKapasitesi());
            yatakYedegi.verileriAktar(ortakHastane);
        }
        try {
            Map<String, HastaKart> eskiKartlar = new HashMap<>();
            for (HastaKart k : eski) eskiKartlar.put(k.hastaNo, k);
            for (HastaKart k : eski) {
                if (hastalar.stream().noneMatch(n -> n.hastaNo.equals(k.hastaNo))) {
                    if (acilKaydiVar.test(k.hastaNo))
                        throw new IOException("Acil servis geçmişi bulunan hasta silinemez.");
                    if (!ortakHastane.hastaSil(k.hastaNo))
                        throw new IOException("Hasta kaydı başka bir işlemde değiştirilmiş.");
                }
            }
            for (HastaKart k : hastalar) {
                HastaKart old = eskiKartlar.get(k.hastaNo);
                boolean temelDegisti = !Objects.equals(old, k);
                boolean ekDegisti = !Objects.equals(eskiNot.get(k.hastaNo), saglikNotlari.get(k.hastaNo))
                        || !Objects.equals(eskiGecmis.get(k.hastaNo), tedaviler.get(k.hastaNo))
                        || !Objects.equals(eskiKabul.get(k.hastaNo), hastaKabulleri.get(k.hastaNo));
                boolean form = k.hastaNo.equals(formNo);
                if (!temelDegisti && !ekDegisti && !form) continue;
                Hasta h = ortakHastane.hastaAra(k.hastaNo);
                if (old == null) {
                    if (h != null) throw new IOException("Hasta numarası zaten kullanılıyor.");
                    h = ortakYeniHasta(k, form ? formAd : null, form ? formSoyad : null);
                    ortakHastane.hastaEkle(h);
                } else if (h == null) {
                    throw new IOException("Hasta ortak sistemde bulunamadı.");
                } else if (form) {
                    Hasta ayni = ortakHastane.hastaKimlikAra(k.tcNo);
                    if (ayni != null && ayni != h) throw new IOException("Bu kimlik numarası zaten kayıtlı.");
                    h.setAd(formAd); h.setSoyad(formSoyad);
                    h.setTcNo(k.tcNo); h.setTelefon(k.telefon);
                    if (!k.dogumTarihi.isBlank()) h.setYas(java.time.Period.between(
                            LocalDate.parse(k.dogumTarihi, TARIH), LocalDate.now()).getYears());
                    h.setKanGrubu(paylasilanKan(k.kanGrubu));
                    h.setHastalikBilgisi(k.sikayet);
                }
                boolean ucretVar = form || old == null
                        || h.getHastaYonetimBilgileri().containsKey("ucret");
                h.setHastaYonetimBilgileri(ortakEkBilgi(k, h, ucretVar));
            }
            if (yatis != null) {
                Hasta h = ortakHastane.hastaAra(formNo);
                if (h == null || yatis.gun() < 1 || yatis.gun() > 999)
                    throw new IOException("Hasta veya yatış süresi geçersiz.");
                // Hasta artık ortak listede. Bed assignment validates capacity, availability and duplicates.
                ortakHastane.yatakAta(yatis.yatakNo(), formNo);
                LocalDateTime baslangic = ortakHastane.getAktifYatisZamani(formNo)
                        .orElseThrow(() -> new IOException("Yatış başlangıcı kaydedilemedi."));
                Map<String, String> ek = new LinkedHashMap<>(h.getHastaYonetimBilgileri());
                ek.put(YATIS_PLAN_BASLANGIC, baslangic.toString());
                ek.put(YATIS_PLAN_GUN, Integer.toString(yatis.gun()));
                h.setHastaYonetimBilgileri(ek);
            }
            // Hasta, ödeme meta verileri ve yatış tek ortak dosya kaydında.
            ortakDosya.kaydet(ortakHastane);
        } catch (IOException | RuntimeException ex) {
            anlik.forEach(OrtakHastaAnlik::geriAl);
            if (yatakYedegi != null) ortakHastane.verileriAktar(yatakYedegi);
            else ortakHastane.hastaListesiniGeriYukle(once);
            throw ex;
        }
    }

    private void kayitlariYaz() throws IOException {
        // Başka bir panel kopyası dosyayı değiştirmişse eski verilerle üzerine yazma.
        byte[] diskteki = Files.exists(veriDosyasi) ? Files.readAllBytes(veriDosyasi) : null;
        if (!Arrays.equals(sonOkunanDosya, diskteki))
            throw new IOException("Veri başka bir oturumda değiştirildi.");
        Properties p = new Properties();
        p.setProperty("format", "1");
        p.setProperty("sonrakiNo", Integer.toString(yeniHastaNo));
        p.setProperty("hastaSayisi", Integer.toString(hastalar.size()));
        for (int i = 0; i < hastalar.size(); i++) {
            HastaKart h = hastalar.get(i);
            String k = "hasta." + i + ".";
            String[] degerler = {h.adSoyad, h.hastaNo, h.bolum, h.durum, h.dogumTarihi,
                    h.telefon, h.doktor, h.kanGrubu, h.cinsiyet, h.sigorta, h.randevuSaati,
                    h.randevuTarihi == null ? "" : h.randevuTarihi.toString(), h.kayitTarihi.toString(),
                    Integer.toString(h.odenecekUcret), h.tcNo, h.eposta, h.sikayet};
            for (int j = 0; j < degerler.length; j++) p.setProperty(k + j, degerler[j]);
            SaglikNotu n = saglikNotlari.getOrDefault(h.hastaNo, new SaglikNotu("", "", "", ""));
            p.setProperty(k + "alerji", n.alerji);
            p.setProperty(k + "kronik", n.kronik);
            p.setProperty(k + "ilac", n.ilac);
            p.setProperty(k + "not", n.not);
            LocalDateTime kabul = hastaKabulleri.get(h.hastaNo);
            p.setProperty(k + "kabul", kabul == null ? "" : kabul.toString());
            List<Tedavi> liste = tedaviler.getOrDefault(h.hastaNo, List.of());
            p.setProperty(k + "tedaviSayisi", Integer.toString(liste.size()));
            for (int j = 0; j < liste.size(); j++) {
                Tedavi t = liste.get(j);
                String tk = k + "tedavi." + j + ".";
                p.setProperty(tk + "tarih", t.tarih.toString());
                p.setProperty(tk + "islem", t.islem);
                p.setProperty(tk + "doktor", t.doktor);
            }
        }
        ByteArrayOutputStream cikti = new ByteArrayOutputStream();
        p.store(cikti, "DC MEDICA - yalnizca kurgusal ogrenci projesi verileri");
        byte[] veri = cikti.toByteArray();
        atomikYaz(veriDosyasi, veri);
        sonOkunanDosya = veri;
    }

    // Önce tüm dosya doğrulanır; bozuk ya da eksik dosya asla örnek verilerle ezilmez.
    private void kayitlariYukle() {
        try {
            if (Files.notExists(veriDosyasi)) return;
            byte[] veri = Files.readAllBytes(veriDosyasi);
            Properties p = new Properties();
            p.load(new ByteArrayInputStream(veri));
            if (!"1".equals(p.getProperty("format"))) throw new IOException("Dosya biçimi tanınmadı.");
            int adet = sayiOku(p, "hastaSayisi", 0, 100000);
            int sonraki = sayiOku(p, "sonrakiNo", 10440, Integer.MAX_VALUE - 1);
            List<HastaKart> liste = new ArrayList<>();
            Map<String, SaglikNotu> notlar = new HashMap<>();
            Map<String, List<Tedavi>> gecmis = new HashMap<>();
            Map<String, LocalDateTime> kabuller = new HashMap<>();
            for (int i = 0; i < adet; i++) {
                String k = "hasta." + i + ".";
                String[] d = new String[17];
                for (int j = 0; j < d.length; j++) d[j] = zorunluOku(p, k + j);
                LocalDate tarih = d[11].isEmpty() ? null : LocalDate.parse(d[11]);
                HastaKart h = new HastaKart(d[0], d[1], d[2], d[3], d[4], d[5], d[6],
                        d[7], d[8], d[9], d[10], tarih, LocalDate.parse(d[12]),
                        Integer.parseInt(d[13]), d[14], d[15], d[16]);
                if (!h.hastaNo.matches("HM-[0-9]+") || !DURUMLAR.contains(h.durum)
                        || h.odenecekUcret < 0 || liste.stream().anyMatch(x -> x.hastaNo.equals(h.hastaNo))
                        || (tarih == null) != h.randevuSaati.isBlank())
                    throw new IOException("Geçersiz hasta kaydı.");
                LocalDate.parse(h.dogumTarihi, TARIH);
                if (h.randevusuVar()) LocalTime.parse(h.randevuSaati);
                liste.add(h);
                sonraki = Math.max(sonraki, Math.addExact(Integer.parseInt(h.hastaNo.substring(3)), 1));
                notlar.put(h.hastaNo, new SaglikNotu(zorunluOku(p, k + "alerji"),
                        zorunluOku(p, k + "kronik"), zorunluOku(p, k + "ilac"), zorunluOku(p, k + "not")));
                String kabul = zorunluOku(p, k + "kabul");
                if (!kabul.isEmpty()) {
                    LocalDateTime kabulZamani = LocalDateTime.parse(kabul);
                    if (!h.randevusuVar() || !kabulZamani.toLocalDate().equals(tarih))
                        throw new IOException("Geçersiz kabul kaydı.");
                    kabuller.put(h.hastaNo, kabulZamani);
                }
                List<Tedavi> kayitlar = new ArrayList<>();
                int tAdet = sayiOku(p, k + "tedaviSayisi", 0, 10000);
                for (int j = 0; j < tAdet; j++) {
                    String tk = k + "tedavi." + j + ".";
                    kayitlar.add(new Tedavi(LocalDate.parse(zorunluOku(p, tk + "tarih")),
                            zorunluOku(p, tk + "islem"), zorunluOku(p, tk + "doktor")));
                }
                gecmis.put(h.hastaNo, kayitlar);
            }
            hastalar.clear(); hastalar.addAll(liste);
            saglikNotlari.clear(); saglikNotlari.putAll(notlar);
            tedaviler.clear(); tedaviler.putAll(gecmis);
            hastaKabulleri.clear(); hastaKabulleri.putAll(kabuller);
            // Örnek doktor listesi korunur; eklenen farklı doktorlar da yüklenir.
            for (HastaKart h : liste) {
                List<String> doktorlar = klinikler.computeIfAbsent(h.bolum, x -> new ArrayList<>());
                if (!doktorlar.contains(h.doktor)) doktorlar.add(h.doktor);
            }
            yeniHastaNo = sonraki;
            sonOkunanDosya = veri;
        } catch (IOException | RuntimeException e) {
            veriOkumaHatasi = true;
        }
    }

    private static String zorunluOku(Properties p, String anahtar) throws IOException {
        String deger = p.getProperty(anahtar);
        if (deger == null) throw new IOException("Eksik kayıt alanı: " + anahtar);
        return deger;
    }

    private static int sayiOku(Properties p, String anahtar, int min, int max) throws IOException {
        int sayi = Integer.parseInt(zorunluOku(p, anahtar));
        if (sayi < min || sayi > max) throw new IOException("Geçersiz sayısal alan.");
        return sayi;
    }

    // Ortak pencere tasarımı: mevcut DC MEDICA renkleri ve kart düzeni.
    private HBox temaliPencereBasligi(String baslik, String sembol, String vurgu) {
        Label yazi = new Label(baslik);
        yazi.setWrapText(true);
        yazi.setStyle("-fx-text-fill:white;-fx-font-size:23px;-fx-font-weight:bold;");
        Label marka = new Label("DC MEDICA");
        marka.setStyle("-fx-text-fill:#B9D8E2;-fx-font-size:12px;-fx-font-weight:bold;");
        VBox metin = new VBox(4, marka, yazi);
        metin.setMinWidth(0);
        HBox.setHgrow(metin, Priority.ALWAYS);
        StackPane ikonAlan = new StackPane(ikon(sembol, 28, "#FFFFFF"));
        ikonAlan.setMinSize(48, 48);
        ikonAlan.setStyle("-fx-background-color:" + vurgu + ";-fx-background-radius:12;");
        HBox ust = new HBox(13, ikonAlan, metin);
        ust.setAlignment(Pos.CENTER_LEFT);
        ust.setPadding(new Insets(16));
        ust.setStyle("-fx-background-color:" + NAVY + ";-fx-background-radius:12;");
        return ust;
    }

    private void temaliPencereStili(Dialog<?> dialog, ButtonType birincil, String vurgu) {
        DialogPane pane = dialog.getDialogPane();
        pane.setStyle("-fx-background-color:" + CREAM + ";-fx-font-size:14px;"
                + "-fx-padding:12;");
        pane.setPrefWidth(Math.min(510, javafx.stage.Screen.getPrimary().getVisualBounds().getWidth() * 0.90));
        for (ButtonType tip : pane.getButtonTypes()) {
            Node dugme = pane.lookupButton(tip);
            if (dugme == null) continue;
            dugme.setStyle(tip == birincil
                    ? "-fx-background-color:" + vurgu + ";-fx-text-fill:white;-fx-font-weight:bold;"
                    + "-fx-padding:11 23;-fx-background-radius:8;-fx-cursor:hand;"
                    : "-fx-background-color:white;-fx-border-color:#C9DAD9;-fx-text-fill:" + NAVY
                    + ";-fx-font-weight:bold;-fx-padding:11 23;-fx-border-radius:8;"
                    + "-fx-background-radius:8;-fx-cursor:hand;");
        }
    }

    private VBox temaliPencereGovdesi(String aciklama, Node ekBilgi) {
        VBox govde = new VBox(14);
        govde.setPadding(new Insets(18));
        govde.setStyle("-fx-background-color:white;-fx-background-radius:12;"
                + "-fx-border-color:#DCE7E4;-fx-border-radius:12;");
        if (aciklama != null && !aciklama.isBlank()) {
            Label metin = new Label(aciklama);
            metin.setWrapText(true);
            metin.setMaxWidth(Double.MAX_VALUE);
            metin.setStyle("-fx-text-fill:#415B6B;-fx-font-size:14px;");
            if (aciklama.length() > 260) {
                ScrollPane kaydir = new ScrollPane(metin);
                kaydir.setFitToWidth(true);
                kaydir.setHbarPolicy(ScrollBarPolicy.NEVER);
                kaydir.setPrefViewportHeight(145);
                kaydir.setStyle("-fx-background-color:transparent;-fx-background:transparent;");
                govde.getChildren().add(kaydir);
            } else govde.getChildren().add(metin);
        }
        if (ekBilgi != null) govde.getChildren().add(ekBilgi);
        return govde;
    }

    private boolean temaliOnay(String baslik, String aciklama, String sembol, Node ekBilgi,
                               String onayMetni) {
        Dialog<ButtonType> dialog = new Dialog<>();
        if (getScene() != null && getScene().getWindow() != null)
            dialog.initOwner(getScene().getWindow());
        dialog.setTitle("DC MEDICA | " + baslik);
        ButtonType onay = new ButtonType(onayMetni, ButtonBar.ButtonData.OK_DONE);
        ButtonType vazgec = new ButtonType("Vazgeç", ButtonBar.ButtonData.CANCEL_CLOSE);
        dialog.getDialogPane().getButtonTypes().setAll(vazgec, onay);
        dialog.getDialogPane().setContent(new VBox(12,
                temaliPencereBasligi(baslik, sembol, TEAL),
                temaliPencereGovdesi(aciklama, ekBilgi)));
        temaliPencereStili(dialog, onay, TEAL);
        return dialog.showAndWait().orElse(vazgec) == onay;
    }

    private void bilgiPenceresi(Alert.AlertType tur, String baslik, String metin) {
        Dialog<ButtonType> dialog = new Dialog<>();
        if (getScene() != null && getScene().getWindow() != null)
            dialog.initOwner(getScene().getWindow());
        dialog.setTitle("DC MEDICA | " + baslik);
        String renk = tur == Alert.AlertType.ERROR ? "#A84949"
                : tur == Alert.AlertType.WARNING ? "#B28743" : TEAL;
        String sembol = tur == Alert.AlertType.ERROR || tur == Alert.AlertType.WARNING
                ? "warning" : "check";
        ButtonType tamam = new ButtonType("Tamam", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().setAll(tamam);
        dialog.getDialogPane().setContent(new VBox(12,
                temaliPencereBasligi(baslik, sembol, renk),
                temaliPencereGovdesi(metin, null)));
        temaliPencereStili(dialog, tamam, renk);
        dialog.showAndWait();
    }

    private void sevkIslemleri() {
        Dialog<ButtonType> dialog = new Dialog<>();
        if (getScene() != null && getScene().getWindow() != null) dialog.initOwner(getScene().getWindow());
        dialog.setTitle("DC MEDICA | Sevk İşlemleri");
        List<AcilKayit> kayitlar = ortakAcilServis == null ? List.of() : ortakAcilServis.getKayitlar().stream()
                .filter(k -> "SEVK".equals(k.getCikisSonucu())).toList();
        TextField ara = new TextField();
        ara.setPromptText("Hasta adı, numarası, klinik veya doktor ara");
        TableView<AcilKayit> tablo = new TableView<>();
        sevkSutunu(tablo, "Hasta", k -> k.getHasta().getAdSoyad());
        sevkSutunu(tablo, "Hasta No", k -> k.getHasta().getHastaNo());
        sevkSutunu(tablo, "Klinik / Kurum", AcilKayit::getSevkHedefi);
        sevkSutunu(tablo, "Doktor", AcilKayit::getSevkDoktorAdi);
        sevkSutunu(tablo, "Sevk Tarihi", k -> k.getSevkZamani() == null ? "Bilinmiyor" : k.getSevkZamani().format(java.time.format.DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm")));
        sevkSutunu(tablo, "Durum", k -> k.getSevkDoktorNo() == null ? "Sevk edildi" : "Muayene kaydı oluşturuldu");
        tablo.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        tablo.setPrefSize(900, 360);
        tablo.setPlaceholder(new Label("Sevk kaydı bulunamadı."));
        Label detay = new Label("Ayrıntı için bir hasta seçiniz.");
        detay.setWrapText(true);
        tablo.getSelectionModel().selectedItemProperty().addListener((o, a, k) -> {
            detay.setText(k == null ? "Ayrıntı için bir hasta seçiniz." : "Hasta: " + k.getHasta().getAdSoyad()
                    + " | Acil başvuru şikayeti: " + k.getSikayet() + " | Kayıt: " + k.getKayitNo());
        });
        Runnable yenile = () -> {
            String q = ara.getText().toLowerCase(TR).trim();
            tablo.getItems().setAll(kayitlar.stream().filter(k -> (k.getHasta().getAdSoyad() + " " + k.getHasta().getHastaNo()
                    + " " + k.getSevkHedefi() + " " + k.getSevkDoktorAdi()).toLowerCase(TR).contains(q)).toList());
        };
        ara.textProperty().addListener((o,a,b) -> yenile.run());
        yenile.run();
        ButtonType kapat = new ButtonType("Kapat", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().setAll(kapat);
        dialog.getDialogPane().setContent(new VBox(12, temaliPencereBasligi("Sevk İşlemleri", "file", TEAL),
                new Label("Toplam sevk: " + kayitlar.size()), ara, tablo, detay));
        temaliPencereStili(dialog, kapat, TEAL);
        dialog.getDialogPane().setPrefWidth(980);
        dialog.showAndWait();
    }

    private void sevkSutunu(TableView<AcilKayit> tablo, String baslik, java.util.function.Function<AcilKayit,String> deger) {
        TableColumn<AcilKayit,String> sutun = new TableColumn<>(baslik);
        sutun.setCellValueFactory(c -> new javafx.beans.property.ReadOnlyStringWrapper(java.util.Objects.toString(deger.apply(c.getValue()), "—")));
        tablo.getColumns().add(sutun);
    }

    private void randevuYonetimi() {
        if (hastalar.isEmpty()) return;
        Dialog<ButtonType> dialog = new Dialog<>();
        if (getScene() != null && getScene().getWindow() != null)
            dialog.initOwner(getScene().getWindow());
        dialog.setTitle("DC MEDICA | Randevu Yönetimi");
        ComboBox<HastaKart> hastaSec = new ComboBox<>();
        hastaSec.getItems().setAll(hastalar);
        hastaSec.setValue(seciliHasta == null ? hastalar.get(0) : seciliHasta);
        hastaSec.setMaxWidth(Double.MAX_VALUE);
        hastaSec.setPrefHeight(43);
        hastaSec.setStyle("-fx-background-color:#F7FAF9;-fx-border-color:#D7E5E3;"
                + "-fx-background-radius:8;-fx-border-radius:8;");
        ButtonType ilerle = new ButtonType("Randevuyu Düzenle", ButtonBar.ButtonData.OK_DONE);
        ButtonType vazgec = new ButtonType("Vazgeç", ButtonBar.ButtonData.CANCEL_CLOSE);
        dialog.getDialogPane().getButtonTypes().setAll(vazgec, ilerle);
        dialog.getDialogPane().setContent(new VBox(12,
                temaliPencereBasligi("Randevu Yönetimi", "calendar", TEAL),
                temaliPencereGovdesi("Randevusunu düzenlemek istediğiniz hastayı seçin.", hastaSec)));
        temaliPencereStili(dialog, ilerle, TEAL);
        dialog.getDialogPane().lookupButton(ilerle).disableProperty().bind(hastaSec.valueProperty().isNull());
        if (dialog.showAndWait().orElse(vazgec) == ilerle && hastaSec.getValue() != null)
            hastaFormu(hastaSec.getValue());
    }

    private void verileriYenile() {
        istatistikYenile();
        kartlariYenile();
        listeyiYenile();
    }

    private StackPane fotografAlani(String dosyaAdi, double yukseklik) {
        StackPane alan = new StackPane();
        alan.setMinWidth(0);
        alan.setPrefWidth(0);
        alan.setMinHeight(yukseklik);
        alan.setPrefHeight(yukseklik);
        URL resim = getClass().getResource("/images/" + dosyaAdi);
        String stil = "-fx-background-color:#CBDDDA;-fx-background-radius:12;"
                + "-fx-background-size:cover;-fx-background-position:"
                + (dosyaAdi.equals("hasta-karsilama.jpg")
                ? "center 90%" : "center center") + ";"
                + "-fx-background-repeat:no-repeat;";
        if (resim != null) {
            stil += "-fx-background-image:url('" + resim.toExternalForm() + "');";
        }
        alan.setStyle(stil);

        if (dosyaAdi.equals("hasta-karsilama.jpg") && resim != null) {
            alan.setStyle("-fx-background-color:#CBDDDA;"
                    + "-fx-background-radius:14;");

            javafx.scene.image.Image gorsel =
                    new javafx.scene.image.Image(resim.toExternalForm());

            javafx.scene.image.ImageView gorunum =
                    new javafx.scene.image.ImageView(gorsel);

            gorunum.setManaged(false);
            gorunum.setPreserveRatio(false);
            gorunum.setSmooth(true);

            Runnable kadrajiAyarla = () -> {
                double w = alan.getWidth();
                double h = alan.getHeight();

                if (w <= 0 || h <= 0 ||
                        gorsel.getWidth() <= 0 || gorsel.getHeight() <= 0)
                    return;

                double oran = w / h;

                double cw = Math.min(gorsel.getWidth(),
                        gorsel.getHeight() * oran);

                double ch = Math.min(gorsel.getHeight(),
                        gorsel.getWidth() / oran);

                double x = (gorsel.getWidth() - cw) / 2;
                double y = (gorsel.getHeight() - ch) * 0.50;

                gorunum.setViewport(
                        new javafx.geometry.Rectangle2D(x, y, cw, ch));

                gorunum.setFitWidth(w);
                gorunum.setFitHeight(h);
            };

            alan.widthProperty().addListener(
                    (obs, eskiDeger, yeniDeger) -> kadrajiAyarla.run());

            alan.heightProperty().addListener(
                    (obs, eskiDeger, yeniDeger) -> kadrajiAyarla.run());

            alan.getChildren().add(gorunum);
            kadrajiAyarla.run();
        }

        Rectangle kesim = new Rectangle();
        kesim.widthProperty().bind(alan.widthProperty());
        kesim.heightProperty().bind(alan.heightProperty());
        kesim.setArcWidth(24);
        kesim.setArcHeight(24);
        alan.setClip(kesim);
        return alan;
    }

    private StackPane gorselKart(String metin, String dosya, Runnable islem) {
        StackPane kart = fotografAlani(dosya, 195);
        Label yazi = new Label(metin);
        yazi.setWrapText(true);
        yazi.setMinWidth(0);
        yazi.setMaxWidth(Double.MAX_VALUE);
        yazi.setStyle("-fx-text-fill:white;-fx-font-size:15px;-fx-font-weight:bold;");
        HBox.setHgrow(yazi, Priority.ALWAYS);
        HBox altSerit = new HBox(8, yazi, ikon("right", 18, "#FFFFFF"));
        altSerit.setAlignment(Pos.CENTER_LEFT);
        altSerit.setPadding(new Insets(12));
        altSerit.setPrefHeight(60);
        altSerit.setMaxHeight(Region.USE_PREF_SIZE);
        altSerit.setMaxWidth(Double.MAX_VALUE);
        altSerit.setStyle("-fx-background-color:rgba(16,43,66,0.90);");
        kart.getChildren().add(altSerit);
        StackPane.setAlignment(altSerit, Pos.BOTTOM_CENTER);
        kart.setCursor(Cursor.HAND);
        kart.setMinWidth(0);
        kart.setOnMouseClicked(e -> islem.run());
        HBox.setHgrow(kart, Priority.ALWAYS);
        return kart;
    }

    // Ortak vektör ikonları. 24x24 koordinat sisteminde çizilir.
    // JavaFX SVGPath kullanıldığı için macOS/Windows fontlarına bağlı değildir.
    private Pane ikon(String ad, double boyut, String renk) {
        String cizim = switch (ad) {
            case "users" -> "M9 10 C6.8 10 5 8.2 5 6 C5 3.8 6.8 2 9 2 C11.2 2 13 3.8 13 6 C13 8.2 11.2 10 9 10 Z M2 21 V18 C2 14.5 4.7 12 9 12 C13.3 12 16 14.5 16 18 V21 M16 3 C19 3 21 5 21 7 C21 9 19.5 11 17 11 M18 13 C21 14 22 16 22 19 V21";
            case "user" -> "M12 11 C9.2 11 7 8.8 7 6 C7 3.2 9.2 1.8 12 1.8 C14.8 1.8 17 3.2 17 6 C17 8.8 14.8 11 12 11 Z M3 22 V19 C3 15 6.8 13 12 13 C17.2 13 21 15 21 19 V22 Z";
            case "calendar" -> "M5 4 H19 Q21 4 21 6 V20 Q21 22 19 22 H5 Q3 22 3 20 V6 Q3 4 5 4 Z M7 2 V7 M17 2 V7 M3 10 H21 M7 14 H8 M12 14 H13 M17 14 H18 M7 18 H8 M12 18 H13 M17 18 H18";
            case "stethoscope" -> "M4 2 H7 M4 2 V8 C4 12 7 14 10 14 C13 14 16 12 16 8 V2 H13 M10 14 V17 C10 20 12 22 15 22 C18 22 20 20 20 17 V13 M20 13 C18.3 13 17 11.7 17 10 C17 8.3 18.3 7 20 7 C21.7 7 23 8.3 23 10 C23 11.7 21.7 13 20 13 Z";
            case "ambulance" -> "M2 6 H15 V17 H2 Z M15 10 H19 L22 13 V17 H15 M4 17 A2 2 0 1 0 8 17 M16 17 A2 2 0 1 0 20 17 M8 8 V14 M5 11 H11";
            case "bed" -> "M2 4 V21 M2 15 H22 V21 M2 18 H22 M8 15 V9 H18 Q22 9 22 13 V15 M5 12 C3.9 12 3 11.1 3 10 C3 8.9 3.9 8 5 8 C6.1 8 7 8.9 7 10 C7 11.1 6.1 12 5 12 Z";
            case "phone" -> "M6 3 L9 7 L7 10 C8.5 13 11 15.5 14 17 L17 15 L21 18 L20 21 C11 22 2 13 3 4 Z";
            case "drop" -> "M12 2 C9 7 4 12 4 15 C4 19.5 7.7 22 12 22 C16.3 22 20 19.5 20 15 C20 12 15 7 12 2 Z M8 16 Q8 18 10 19";
            case "layers" -> "M12 2 L22 7 L12 12 L2 7 Z M2 12 L12 17 L22 12 M2 17 L12 22 L22 17";
            case "shield" -> "M12 2 L21 6 V12 C21 17 17 21 12 23 C7 21 3 17 3 12 V6 Z M7 12 L10 15 L17 8";
            case "file" -> "M5 2 H14 L20 8 V22 H5 Z M14 2 V8 H20 M8 12 H17 M8 16 H17 M8 19 H13";
            case "clock" -> "M12 2 C6.5 2 2 6.5 2 12 C2 17.5 6.5 22 12 22 C17.5 22 22 17.5 22 12 C22 6.5 17.5 2 12 2 Z M12 6 V12 L16 15";
            case "flask" -> "M9 2 H15 M10 2 V9 L3 20 Q2 22 5 22 H19 Q22 22 21 20 L14 9 V2 M7 15 H17 M9 18 H10 M14 19 H15";
            case "coins" -> "M3 5 C3 2 21 2 21 5 C21 8 3 8 3 5 Z M3 5 V10 C3 13 21 13 21 10 V5 M3 10 V15 C3 18 21 18 21 15 V10 M3 15 V20 C3 23 21 23 21 20 V15";
            case "edit" -> "M4 20 L5 15 L17 3 L21 7 L9 19 Z M14 6 L18 10 M3 22 H21";
            case "warning" -> "M12 3 L22 21 H2 Z M12 9 V14 M12 18 H12.1";
            case "check" -> "M4 12 L9 17 L20 6";
            case "download" -> "M12 3 V15 M7 10 L12 15 L17 10 M4 16 V21 H20 V16";
            case "trash" -> "M3 6 H21 M9 6 V3 H15 V6 M5 6 L6 21 H18 L19 6 M10 10 V17 M14 10 V17";
            case "plus" -> "M12 4 V20 M4 12 H20";
            case "left" -> "M15 5 L8 12 L15 19";
            case "right" -> "M9 5 L16 12 L9 19";
            case "down" -> "M5 9 L12 16 L19 9";
            case "up" -> "M5 15 L12 8 L19 15";
            case "dot" -> "M12 5 C8 5 5 8 5 12 C5 16 8 19 12 19 C16 19 19 16 19 12 C19 8 16 5 12 5 Z";
            default -> "M5 5 H19 V19 H5 Z";
        };
        SVGPath yol = new SVGPath();
        yol.setContent(cizim);
        yol.setFill(Color.TRANSPARENT);
        yol.setStroke(Color.web(renk));
        yol.setStrokeWidth(1.85);
        yol.setStrokeLineCap(StrokeLineCap.ROUND);
        yol.setStrokeLineJoin(StrokeLineJoin.ROUND);
        Group grup = new Group(yol);
        grup.getTransforms().add(new Scale(boyut / 24.0, boyut / 24.0, 0, 0));
        grup.setManaged(false);
        Pane alan = new Pane(grup);
        alan.setMinSize(boyut, boyut);
        alan.setPrefSize(boyut, boyut);
        alan.setMaxSize(boyut, boyut);
        alan.setMouseTransparent(true);
        return alan;
    }

    private HBox ikonluBaslik(String ikonAdi, String metin) {
        HBox satir = new HBox(10, ikon(ikonAdi, 30, NAVY), baslik(metin));
        satir.setAlignment(Pos.CENTER_LEFT);
        return satir;
    }

    private HBox ikonluBilgi(String ikonAdi, String etiket, String deger) {
        VBox bilgi = bilgiSatiri(etiket, deger);
        bilgi.setMinWidth(0);
        HBox.setHgrow(bilgi, Priority.ALWAYS);
        HBox satir = new HBox(10, ikon(ikonAdi, 22, TEAL), bilgi);
        satir.setAlignment(Pos.CENTER_LEFT);
        return satir;
    }

    private Label baslik(String metin) {
        Label label = new Label(metin);
        label.setFont(Font.font("Georgia", 29));
        label.setStyle("-fx-text-fill:" + NAVY + ";-fx-font-weight:bold;");
        return label;
    }

    private Label bolumBasligi(String metin) {
        Label label = new Label(metin);
        label.setStyle("-fx-text-fill:" + NAVY + ";-fx-font-size:17px;-fx-font-weight:bold;");
        return label;
    }

    private Label avatar(String isim, int boyut) {
        StringBuilder harfler = new StringBuilder();
        for (String kelime : isim.split(" ")) {
            if (!kelime.isEmpty()) harfler.append(kelime.charAt(0));
        }
        Label label = new Label(harfler.toString());
        label.setMinSize(boyut, boyut);
        label.setMaxSize(boyut, boyut);
        label.setAlignment(Pos.CENTER);
        label.setStyle("-fx-background-color:" + NAVY + ";-fx-background-radius:100;"
                + "-fx-text-fill:white;-fx-font-size:21px;-fx-font-weight:bold;");
        return label;
    }

    private Label durumEtiketi(String durum) {
        String renk = switch (durum) {
            case "Tedavisi Devam Ediyor" -> "#C5E9D5";
            case "Kontrol Randevusu" -> "#D5E5FC";
            case "Takipte" -> "#FBE5AF";
            default -> "#E3E5E8";
        };
        Label label = new Label(durum);
        label.setWrapText(true);
        label.setStyle("-fx-background-color:" + renk + ";-fx-background-radius:20;"
                + "-fx-padding:6 12;-fx-font-size:11px;-fx-text-fill:" + NAVY + ";");
        return label;
    }

    private Button buton(String metin, String renk) {
        Button button = new Button(metin);
        button.setStyle("-fx-background-color:" + renk + ";-fx-text-fill:white;"
                + "-fx-background-radius:9;-fx-font-size:14px;-fx-font-weight:bold;"
                + "-fx-padding:12 23;-fx-cursor:hand;");
        return button;
    }


    // Yatak kaydı Zeynep'in ortak Hastane modelinden okunur; ayrı liste oluşturulmaz.
    private Integer hastaYatakNo(String hastaNo) {
        if (ortakHastane == null || hastaNo == null) return null;
        for (int i = 1; i <= ortakHastane.getYatakKapasitesi(); i++) {
            if (hastaNo.equalsIgnoreCase(ortakHastane.yataktakiHasta(i))) return i;
        }
        return null;
    }

    private long yatanHastaSayisi() {
        return hastalar.stream().filter(h -> hastaYatakNo(h.hastaNo) != null).count();
    }

    private List<Integer> musaitYataklar() {
        List<Integer> boslar = new ArrayList<>();
        if (ortakHastane == null) return boslar;
        for (int i = 1; i <= ortakHastane.getYatakKapasitesi(); i++) {
            if (ortakHastane.getYatakDurumu(i) == Hastane.YatakDurumu.BOS) boslar.add(i);
        }
        return boslar;
    }

    private Label yatisRozeti(String metin, boolean aktif) {
        String renk = aktif ? "#087A61" : "#687987";
        Label rozet = new Label(metin);
        rozet.setGraphic(ikon("bed", 13, renk));
        rozet.setStyle("-fx-background-color:" + (aktif ? "#DDF3E9" : "#E9EEF1")
                + ";-fx-text-fill:" + renk
                + ";-fx-background-radius:16;-fx-padding:5 9;-fx-font-size:11px;-fx-font-weight:bold;");
        return rozet;
    }

    // Sağlık Notları gibi kapanabilir, hastaya özel yatış alanı.
    private VBox hastaYatisAcKapat(HastaKart hasta) {
        VBox govde = hastaYatisKarti(hasta);
        govde.setVisible(hasta.hastaNo.equals(acikYatisHastaNo));
        govde.managedProperty().bind(govde.visibleProperty());
        Button acKapat = buton("", NAVY);
        acKapat.setMaxWidth(Double.MAX_VALUE);
        Label metin = new Label("Yatış Bilgileri");
        metin.setStyle("-fx-text-fill:white;-fx-font-size:16px;-fx-font-weight:bold;");
        Region ara = new Region();
        HBox.setHgrow(ara, Priority.ALWAYS);
        StackPane ok = new StackPane(ikon(govde.isVisible() ? "up" : "down", 20, "#FFFFFF"));
        HBox grafik = new HBox(10, ikon("bed", 22, "#FFFFFF"), metin, ara, ok);
        grafik.setAlignment(Pos.CENTER_LEFT);
        grafik.prefWidthProperty().bind(acKapat.widthProperty().subtract(46));
        acKapat.setGraphic(grafik);
        acKapat.setContentDisplay(ContentDisplay.GRAPHIC_ONLY);
        acKapat.setAccessibleText("Yatış Bilgileri");
        acKapat.setOnAction(e -> {
            boolean acik = !govde.isVisible();
            govde.setVisible(acik);
            acikYatisHastaNo = acik ? hasta.hastaNo : null;
            ok.getChildren().setAll(ikon(acik ? "up" : "down", 20, "#FFFFFF"));
        });
        return new VBox(8, acKapat, govde);
    }

    private record YeniYatisTalebi(int yatakNo, int gun) {}

    private ComboBox<Integer> bosYatakSecici() {
        ComboBox<Integer> secici = new ComboBox<>();
        secici.getItems().setAll(musaitYataklar());
        secici.setPromptText(secici.getItems().isEmpty() ? "Boş yatak bulunmuyor" : "Boş yatak seçiniz");
        secici.setMaxWidth(Double.MAX_VALUE);
        secici.setMinWidth(0);
        secici.setPrefHeight(42);
        secici.setStyle("-fx-background-color:#F7FAF9;-fx-background-radius:8;"
                + "-fx-border-color:#D7E5E3;-fx-border-radius:8;-fx-font-size:14px;");
        secici.setConverter(new StringConverter<Integer>() {
            @Override public String toString(Integer deger) {
                return deger == null ? "" : "Yatak " + String.format("%02d", deger);
            }
            @Override public Integer fromString(String metin) { return null; }
        });
        return secici;
    }

    // Yatış planı hasta metadata alanında ve ilgili yatışın başlangıcına bağlı saklanır.
    private static final String YATIS_PLAN_BASLANGIC = "yatis.plan.baslangic";
    private static final String YATIS_PLAN_GUN = "yatis.plan.gun";

    private Integer planlananYatisGunu(HastaKart hasta, LocalDateTime yatis) {
        if (ortakHastane == null || yatis == null) return null;
        Hasta ortak = ortakHastane.hastaAra(hasta.hastaNo);
        if (ortak == null) return null;
        Map<String, String> ek = ortak.getHastaYonetimBilgileri();
        if (!yatis.toString().equals(ek.get(YATIS_PLAN_BASLANGIC))) return null;
        try {
            int gun = Integer.parseInt(ek.getOrDefault(YATIS_PLAN_GUN, ""));
            return gun >= 1 && gun <= 999 ? gun : null;
        } catch (NumberFormatException ex) { return null; }
    }

    private TextField yatisGunAlani(Integer deger) {
        TextField alan = yeniAlan(deger == null ? "" : deger.toString(), "Örn. 3");
        alan.setTextFormatter(new TextFormatter<String>(c ->
                c.getControlNewText().matches("[0-9]{0,3}") ? c : null));
        alan.setPrefHeight(42);
        return alan;
    }

    private Integer yatisGunOku(TextField alan) {
        try {
            int gun = Integer.parseInt(alan.getText());
            return gun >= 1 && gun <= 999 ? gun : null;
        } catch (NumberFormatException ex) { return null; }
    }

    private VBox yatisOzetKutusu(String baslik, String deger, String sembol) {
        Label etiket = new Label(baslik);
        etiket.setWrapText(true);
        etiket.setStyle("-fx-text-fill:#557283;-fx-font-size:12px;-fx-font-weight:bold;");
        Label metin = new Label(deger);
        metin.setWrapText(true);
        metin.setStyle("-fx-text-fill:" + NAVY + ";-fx-font-size:15px;-fx-font-weight:bold;");
        HBox ust = new HBox(6, ikon(sembol, 17, TEAL), etiket);
        ust.setAlignment(Pos.CENTER_LEFT);
        VBox kutu = new VBox(8, ust, metin);
        kutu.setMinWidth(0);
        kutu.setMaxWidth(Double.MAX_VALUE);
        kutu.setPadding(new Insets(12));
        kutu.setStyle("-fx-background-color:#F1F8F6;-fx-background-radius:9;"
                + "-fx-border-color:#D7E8E4;-fx-border-radius:9;");
        return kutu;
    }

    // Sadece bilgi ve boş yatak atama: transfer, bakım, taburcu Zeynep'in ekranında.
    private VBox hastaYatisKarti(HastaKart hasta) {
        VBox kart = new VBox(13);
        kart.setPadding(new Insets(15));
        kart.setStyle("-fx-background-color:white;-fx-background-radius:12;"
                + "-fx-border-color:#168B8B #DCE7E4 #DCE7E4 #DCE7E4;"
                + "-fx-border-width:3 1 1 1;-fx-border-radius:12;");
        Integer no = hastaYatakNo(hasta.hastaNo);
        HBox baslikSatiri = new HBox(10, ikon("bed", 23, TEAL), bolumBasligi("Yatış Bilgileri"));
        baslikSatiri.setAlignment(Pos.CENTER_LEFT);
        Region bosluk = new Region();
        HBox.setHgrow(bosluk, Priority.ALWAYS);
        baslikSatiri.getChildren().addAll(bosluk, yatisRozeti(no == null ? "Yatak atanmadı" : "Yatış aktif", no != null));
        kart.getChildren().add(baslikSatiri);
        if (ortakHastane == null || ortakDosya == null) {
            Label bilgi = new Label("Ortak hastane bağlantısı ana uygulamada kullanılabilir.");
            bilgi.setWrapText(true);
            kart.getChildren().add(bilgi);
            return kart;
        }

        DateTimeFormatter format = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm");
        if (no != null) {
            LocalDateTime baslangic = ortakHastane.getAktifYatisZamani(hasta.hastaNo).orElse(null);
            Integer gun = planlananYatisGunu(hasta, baslangic);
            LocalDateTime tahminiCikis = baslangic == null || gun == null ? null : baslangic.plusDays(gun);
            long gecen = baslangic == null ? 0 : Math.max(0, java.time.Duration.between(baslangic, LocalDateTime.now()).toDays());
            long kalan = gun == null ? 0 : Math.max(0, (long) gun - gecen);
            GridPane ozet = ikiSutun(50, 50, 10);
            ozet.setVgap(10);
            ozet.add(yatisOzetKutusu("Yatak No", String.format("%02d", no) + " • Dolu", "bed"), 0, 0);
            ozet.add(yatisOzetKutusu("Yatış Zamanı", baslangic == null ? "Belirtilmedi" : baslangic.format(format), "calendar"), 1, 0);
            ozet.add(yatisOzetKutusu("Planlanan Süre", gun == null ? "Belirtilmedi" : gun + " gün", "clock"), 0, 1);
            ozet.add(yatisOzetKutusu("Tahmini Çıkış", tahminiCikis == null ? "Belirtilmedi" : tahminiCikis.format(format), "calendar"), 1, 1);
            ozet.add(yatisOzetKutusu("Geçen Süre", baslangic == null ? "Belirtilmedi" : gecen + " gün", "clock"), 0, 2);
            ozet.add(yatisOzetKutusu("Kalan Planlı Süre", gun == null ? "Belirtilmedi" : kalan + " gün", "clock"), 1, 2);
            kart.getChildren().add(ozet);
            if (tahminiCikis != null && !LocalDateTime.now().isBefore(tahminiCikis)) {
                Label uyari = new Label("Planlanan süre doldu. Yatış kaydı otomatik kapatılmaz.");
                uyari.setWrapText(true);
                uyari.setStyle("-fx-text-fill:#94651B;-fx-font-weight:bold;-fx-background-color:#FFF3DA;"
                        + "-fx-padding:9 12;-fx-background-radius:8;");
                kart.getChildren().add(uyari);
            }
            Button duzenle = buton(gun == null ? "Yatış Süresi Belirle" : "Yatış Süresini Düzenle", TEAL);
            duzenle.setGraphic(ikon("edit", 18, "#FFFFFF"));
            duzenle.setMaxWidth(Double.MAX_VALUE);
            duzenle.setDisable(veriOkumaHatasi || baslangic == null);
            duzenle.setOnAction(e -> yatisPlaniniDuzenle(hasta, baslangic, gun));
            kart.getChildren().add(duzenle);
            if (baslangic == null) {
                Label bilgi = new Label("Yatış başlangıç zamanı ortak kayıtta bulunmadığı için süre düzenlenemiyor.");
                bilgi.setWrapText(true);
                bilgi.setStyle("-fx-text-fill:#687987;");
                kart.getChildren().add(bilgi);
            }
            return kart;
        }

        List<Integer> boslar = musaitYataklar();
        Label uygun = new Label(boslar.size() + " boş yatak");
        uygun.setStyle("-fx-text-fill:#087A61;-fx-font-size:13px;-fx-font-weight:bold;"
                + "-fx-background-color:#E6F5ED;-fx-padding:8 12;-fx-background-radius:8;");
        Label secimBaslik = new Label("Boş yatak seç");
        secimBaslik.setStyle("-fx-text-fill:" + NAVY + ";-fx-font-weight:bold;");
        ComboBox<Integer> secim = new ComboBox<>();
        secim.getItems().setAll(boslar);
        secim.setPromptText(boslar.isEmpty() ? "Boş yatak bulunmuyor" : "Yatak numarası seçiniz");
        secim.setMaxWidth(Double.MAX_VALUE);
        secim.setMinWidth(0);
        secim.setPrefHeight(42);
        secim.setStyle("-fx-background-color:#F7FAF9;-fx-background-radius:8;"
                + "-fx-border-color:#D7E5E3;-fx-border-radius:8;-fx-font-size:14px;");
        secim.setConverter(new StringConverter<Integer>() {
            @Override public String toString(Integer deger) {
                return deger == null ? "" : "Yatak " + String.format("%02d", deger);
            }
            @Override public Integer fromString(String metin) { return null; }
        });
        secimBaslik.setLabelFor(secim);
        secim.setDisable(boslar.isEmpty() || veriOkumaHatasi);
        TextField gunAlani = yatisGunAlani(null);
        gunAlani.setDisable(secim.isDisabled());
        Label gunBaslik = new Label("Planlanan yatış süresi (gün)");
        gunBaslik.setStyle("-fx-text-fill:" + NAVY + ";-fx-font-weight:bold;");
        gunBaslik.setLabelFor(gunAlani);
        Label tahmini = new Label("Tahmini çıkış: —");
        tahmini.setWrapText(true);
        tahmini.setStyle("-fx-text-fill:#557283;-fx-font-size:13px;");
        gunAlani.textProperty().addListener((obs, eski, yeni) -> {
            Integer gun = yatisGunOku(gunAlani);
            tahmini.setText("Tahmini çıkış: " + (gun == null ? "—" : LocalDate.now().plusDays(gun).format(TARIH)));
        });
        Button ata = buton("Yatak Ata ve Yatış Planını Kaydet", TEAL);
        ata.setGraphic(ikon("bed", 18, "#FFFFFF"));
        ata.setMaxWidth(Double.MAX_VALUE);
        ata.disableProperty().bind(javafx.beans.binding.Bindings.createBooleanBinding(
                () -> secim.getValue() == null || secim.isDisabled() || yatisGunOku(gunAlani) == null,
                secim.valueProperty(), secim.disableProperty(), gunAlani.textProperty()));
        ata.setOnAction(e -> {
            Integer hedef = secim.getValue(), gun = yatisGunOku(gunAlani);
            if (hedef == null || gun == null) return;
            if (hastaYatakNo(hasta.hastaNo) != null
                    || hedef < 1 || hedef > ortakHastane.getYatakKapasitesi()
                    || ortakHastane.getYatakDurumu(hedef) != Hastane.YatakDurumu.BOS) {
                bilgiPenceresi(Alert.AlertType.WARNING, "Yatak durumu değişti",
                        "Güncel yatak listesinden tekrar seçim yapınız.");
                verileriYenile();
                return;
            }
            VBox ozet = new VBox(12,
                    ikonluBilgi("user", "Hasta", hasta.adSoyad + " • " + hastaNoGoster(hasta.hastaNo)),
                    ikonluBilgi("bed", "Seçilen Yatak", String.format("%02d", hedef)),
                    ikonluBilgi("clock", "Planlanan Süre", gun + " gün"),
                    ikonluBilgi("calendar", "Tahmini Çıkış", LocalDate.now().plusDays(gun).format(TARIH)));
            if (!temaliOnay("Yatış Planı Onayı", "Hasta ve yatak bilgilerini kontrol edin.", "bed", ozet, "Yatışı Kaydet")) return;
            if (yatisPlaniniKaydet(hasta, hedef, gun, null)) verileriYenile();
        });
        kart.getChildren().addAll(uygun, secimBaslik, secim, gunBaslik, gunAlani, tahmini, ata);
        return kart;
    }

    private void yatisPlaniniDuzenle(HastaKart hasta, LocalDateTime baslangic, Integer onceki) {
        if (baslangic == null || hastaYatakNo(hasta.hastaNo) == null) return;
        TextField gun = yatisGunAlani(onceki);
        Label etiket = new Label("Planlanan yatış süresi (gün)");
        etiket.setStyle("-fx-text-fill:" + NAVY + ";-fx-font-weight:bold;");
        etiket.setLabelFor(gun);
        Label cikis = new Label();
        cikis.setWrapText(true);
        cikis.setStyle("-fx-text-fill:#087A61;-fx-font-weight:bold;");
        Runnable yenile = () -> {
            Integer deger = yatisGunOku(gun);
            cikis.setText("Tahmini çıkış: " + (deger == null ? "—"
                    : baslangic.plusDays(deger).format(DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm"))));
        };
        gun.textProperty().addListener((o, a, b) -> yenile.run()); yenile.run();
        VBox bilgiler = new VBox(12, ikonluBilgi("user", "Hasta", hasta.adSoyad), etiket, gun, cikis);
        Dialog<ButtonType> dialog = new Dialog<>();
        if (getScene() != null && getScene().getWindow() != null) dialog.initOwner(getScene().getWindow());
        dialog.setTitle("DC MEDICA | Yatış Süresi");
        ButtonType kaydet = new ButtonType("Planı Kaydet", ButtonBar.ButtonData.OK_DONE);
        ButtonType vazgec = new ButtonType("Vazgeç", ButtonBar.ButtonData.CANCEL_CLOSE);
        dialog.getDialogPane().getButtonTypes().setAll(vazgec, kaydet);
        dialog.getDialogPane().setContent(new VBox(12,
                temaliPencereBasligi("Yatış Süresini Düzenle", "clock", TEAL),
                temaliPencereGovdesi("Toplam planlanan süreyi yatış başlangıcından itibaren girin.", bilgiler)));
        temaliPencereStili(dialog, kaydet, TEAL);
        dialog.getDialogPane().lookupButton(kaydet).disableProperty().bind(
                javafx.beans.binding.Bindings.createBooleanBinding(() -> yatisGunOku(gun) == null, gun.textProperty()));
        if (dialog.showAndWait().orElse(vazgec) == kaydet) {
            Integer deger = yatisGunOku(gun);
            if (deger != null && yatisPlaniniKaydet(hasta, null, deger, baslangic)) verileriYenile();
        }
    }

    // Yeni atama ile süreyi birlikte kaydeder. Plan değişikliğinde yatak durumuna dokunmaz.
    private boolean yatisPlaniniKaydet(HastaKart hasta, Integer yeniYatak, int gun, LocalDateTime beklenenBaslangic) {
        if (veriOkumaHatasi || ortakHastane == null || ortakDosya == null || gun < 1 || gun > 999) return false;
        Hasta ortak = ortakHastane.hastaAra(hasta.hastaNo);
        if (ortak == null) return false;
        Map<String, String> eskiEk = new LinkedHashMap<>(ortak.getHastaYonetimBilgileri());
        Hastane yedek = new Hastane(ortakHastane.getHastaneAdi(), ortakHastane.getAdres(),
                ortakHastane.getTelefon(), ortakHastane.getYatakKapasitesi());
        yedek.verileriAktar(ortakHastane);
        try {
            if (yeniYatak != null) ortakHastane.yatakAta(yeniYatak, hasta.hastaNo);
            LocalDateTime baslangic = ortakHastane.getAktifYatisZamani(hasta.hastaNo)
                    .orElseThrow(() -> new IllegalStateException("Aktif yatış kaydı bulunamadı."));
            if (yeniYatak == null && !baslangic.equals(beklenenBaslangic))
                throw new IllegalStateException("Yatış kaydı değişti. Hasta bilgilerini yenileyin.");
            Map<String, String> yeniEk = new LinkedHashMap<>(eskiEk);
            yeniEk.put(YATIS_PLAN_BASLANGIC, baslangic.toString());
            yeniEk.put(YATIS_PLAN_GUN, Integer.toString(gun));
            ortak.setHastaYonetimBilgileri(yeniEk);
            ortakDosya.kaydet(ortakHastane);
            return true;
        } catch (IOException | RuntimeException ex) {
            ortak.setHastaYonetimBilgileri(eskiEk);
            ortakHastane.verileriAktar(yedek);
            bilgiPenceresi(Alert.AlertType.ERROR, "Yatış planı kaydedilemedi",
                    ex.getMessage() == null ? "İşlem geri alındı." : ex.getMessage());
            return false;
        }
    }


    // Sadece kurgu/sunum verilerine uygulanan, kalıcı ve tek seferlik zenginleştirme.
    private static final String SUNUM_60 = "dcmedica.sunum60.v1";
    private static final List<String> ILK_HASTA_ADLARI = List.of(
            "Elif Demir", "Murat Kaya", "Zeynep Yıldız", "Ahmet Yılmaz", "Selin Arslan",
            "Deniz Acar", "Ece Şahin", "Burak Çetin", "Fatma Ersoy", "Kerem Aksoy", "Nisa Bulut", "Mehmet Toprak");

    private boolean sunumHastasiMi(Hasta h) {
        String no = h.getHastaNo();
        if (no == null) return false;
        if (no.toUpperCase(Locale.ROOT).startsWith("DEMO-")) return true;
        if (no.matches("HM-104(2[89]|3[0-9])")) {
            int i = Integer.parseInt(no.substring(3)) - 10428;
            return i >= 0 && i < ILK_HASTA_ADLARI.size()
                    && ILK_HASTA_ADLARI.get(i).equalsIgnoreCase(h.getAdSoyad());
        }
        return "1".equals(h.getHastaYonetimBilgileri().get(SUNUM_60));
    }

    private boolean bosBilgi(String deger) {
        return deger == null || deger.isBlank() || "Belirtilmedi".equalsIgnoreCase(deger)
                || "Atanmamış".equalsIgnoreCase(deger);
    }

    private void eksikBilgiyiDoldur(Map<String, String> ek, String anahtar, String deger) {
        if (bosBilgi(ek.get(anahtar))) ek.put(anahtar, deger);
    }

    private String randevuAnahtari(String doktor, LocalDate tarih, String saat) {
        return doktor.strip().toLowerCase(TR) + "|" + tarih + "|" + saat;
    }

    private void sunumVerileriniTamamla() {
        List<Hasta> once = ortakHastane.getHastalar();
        // Gerçek veya tanımlanmamış veri kümelerine otomatik örnek yazılmaz.
        if (once.stream().noneMatch(this::sunumHastasiMi)
                || once.stream().anyMatch(h -> "1".equals(h.getHastaYonetimBilgileri().get(SUNUM_60)))) return;
        Hastane yedek = new Hastane(ortakHastane.getHastaneAdi(), ortakHastane.getAdres(),
                ortakHastane.getTelefon(), ortakHastane.getYatakKapasitesi());
        yedek.verileriAktar(ortakHastane);
        Map<Hasta, Map<String, String>> eskiEkler = new LinkedHashMap<>();
        for (Hasta h : once) eskiEkler.put(h, new LinkedHashMap<>(h.getHastaYonetimBilgileri()));
        java.util.Random rastgele = new java.util.Random(60122026L);
        LocalDate bugun = LocalDate.now();

        try {
            List<String> kadin = List.of("Ada", "Aslı", "Buse", "Ceren", "Derya", "Eylül", "Gizem",
                    "İpek", "Lara", "Mina", "Naz", "Seda", "Sude", "Yağmur", "Yasemin");
            List<String> erkek = List.of("Arda", "Barış", "Berk", "Can", "Efe", "Emir", "Emre",
                    "Eray", "Kaan", "Mert", "Okan", "Onur", "Tolga", "Umut", "Yiğit");
            List<String> soyadlar = List.of("Akın", "Aydın", "Bal", "Çelik", "Doğan", "Ergin", "Güneş",
                    "Kara", "Koç", "Kurt", "Özkan", "Polat", "Sarı", "Taş", "Yalçın");
            List<String> kanlar = List.of("A+", "A-", "B+", "B-", "AB+", "AB-", "0+", "0-");
            java.util.Set<String> isimler = new java.util.HashSet<>();
            for (Hasta h : once) isimler.add(h.getAdSoyad().toLowerCase(TR));
            List<Hasta> sunumcular = new ArrayList<>();
            for (Hasta h : once) if (sunumHastasiMi(h)) sunumcular.add(h);
            java.util.Set<Hasta> yeniHastalar = new java.util.HashSet<>();
            int numara = yeniHastaNo;
            int sayac = 0;
            while (ortakHastane.getToplamHastaSayisi() < 60) {
                boolean k = sayac % 2 == 0;
                List<String> adlar = k ? kadin : erkek;
                String ad, soyad;
                do {
                    ad = adlar.get(rastgele.nextInt(adlar.size()));
                    soyad = soyadlar.get(rastgele.nextInt(soyadlar.size()));
                } while (!isimler.add((ad + " " + soyad).toLowerCase(TR)));
                while (ortakHastane.hastaAra("HM-" + numara) != null) numara++;
                int yas = 19 + rastgele.nextInt(63);
                LocalDate dogum = bugun.minusYears(yas);
                LocalDateTime kayit = bugun.minusDays(rastgele.nextInt(25)).atTime(9, 0);
                // Gerçek kimlik/iletişim bilgisi üretilmez. Sıfır kimlik modelde geçersiz yer tutucudur.
                Hasta h = new Hasta(ad, soyad, "00000000000", "", "HM-" + numara++, yas,
                        kanlar.get(rastgele.nextInt(kanlar.size())), "Kontrol muayenesi", kayit);
                Map<String, String> ek = new LinkedHashMap<>();
                ek.put("dogum", dogum.format(TARIH));
                ek.put("cinsiyet", k ? "Kadın" : "Erkek");
                ek.put("sigorta", List.of("SGK", "Özel Sağlık Sigortası", "Yok").get(rastgele.nextInt(3)));
                ek.put(SUNUM_60, "1");
                h.setHastaYonetimBilgileri(ek);
                ortakHastane.hastaEkle(h);
                sunumcular.add(h);
                yeniHastalar.add(h);
                sayac++;
            }
            List<String> bolumler = klinikler.keySet().stream()
                    .filter(b -> !b.equalsIgnoreCase("Acil Servis"))
                    .filter(b -> klinikler.getOrDefault(b, List.of()).stream()
                            .anyMatch(d -> ortakPersonel != null && ortakDoktorlar.containsKey(d)
                                    && ortakDoktorlar.get(d).isMusait()))
                    .toList();
            List<String> durumlar = List.of(DURUMLAR.get(0), DURUMLAR.get(1), DURUMLAR.get(2));
            java.util.Set<String> doluSaatler = new java.util.HashSet<>();
            for (Hasta h : ortakHastane.getHastalar()) {
                Map<String, String> ek = h.getHastaYonetimBilgileri();
                String d = ek.get("doktor"), t = ek.get("randevuTarihi"), s = ek.get("randevuSaati");
                if (!bosBilgi(d) && !bosBilgi(t) && !bosBilgi(s)) {
                    doluSaatler.add(randevuAnahtari(d, LocalDate.parse(t), s));
                }
            }
            java.util.Collections.shuffle(sunumcular, rastgele);
            int verilenRandevu = 0;
            for (Hasta h : sunumcular) {
                Map<String, String> ek = new LinkedHashMap<>(h.getHastaYonetimBilgileri());
                ek.put(SUNUM_60, "1");
                if ("Polen (örnek kayıt)".equals(ek.get("alerji"))) ek.put("alerji", "Polen");
                boolean acil = acilKaydiVar.test(h.getHastaNo());
                boolean taburcu = DURUMLAR.get(3).equals(ek.get("durum"));
                if (!acil && !taburcu && !bolumler.isEmpty()) {
                    String bolum = klinikAdi(ek.get("bolum"));
                    if (!bolumler.contains(bolum) && bosBilgi(ek.get("bolum"))) {
                        bolum = bolumler.get(rastgele.nextInt(bolumler.size()));
                        ek.put("bolum", bolum);
                    }
                    String doktor = ek.get("doktor");
                    List<String> uygun = klinikler.getOrDefault(bolum, List.of()).stream()
                            .filter(d -> ortakDoktorlar.containsKey(d) && ortakDoktorlar.get(d).isMusait())
                            .toList();
                    if (!uygun.isEmpty() && bosBilgi(doktor)) {
                        doktor = uygun.get(rastgele.nextInt(uygun.size()));
                        ek.put("doktor", doktor);
                    }
                    boolean randevuYok = bosBilgi(ek.get("randevuTarihi")) && bosBilgi(ek.get("randevuSaati"));
                    // Tamamlanmış randevular, belirlenmiş doktor ve ücretler korunur.
                    if (randevuYok && uygun.contains(doktor)
                            && (!yeniHastalar.contains(h) || rastgele.nextInt(5) != 0)) {
                        for (int deneme = 0; deneme < 450; deneme++) {
                            LocalDate tarih = bugun.plusDays(verilenRandevu < 6 && deneme < 30
                                    ? 0 : rastgele.nextInt(15));
                            String saat = LocalTime.of(8, 0).plusMinutes(15L * rastgele.nextInt(40))
                                    .format(DateTimeFormatter.ofPattern("HH:mm"));
                            if (doluSaatler.add(randevuAnahtari(doktor, tarih, saat))) {
                                ek.put("randevuTarihi", tarih.toString());
                                ek.put("randevuSaati", saat);
                                verilenRandevu++;
                                break;
                            }
                        }
                    }
                    eksikBilgiyiDoldur(ek, "durum", durumlar.get(rastgele.nextInt(durumlar.size())));
                }
                if (!bosBilgi(ek.get("bolum"))) {
                    int ucret = MUAYENE_TARIFESI.getOrDefault(klinikAdi(ek.get("bolum")), VARSAYILAN_DEMO_MUAYENE_UCRETI);
                    ek.putIfAbsent("ucret", String.valueOf(ucret));
                }
                h.setHastaYonetimBilgileri(ek);
            }
            // Yatışların yalnızca ortak modelde gerçekten boş yataklara atanması.
            int hedef = Math.min(10, ortakHastane.getYatakKapasitesi());
            List<Integer> boslar = musaitYataklar();
            java.util.Collections.shuffle(boslar, rastgele);
            for (Hasta h : sunumcular) {
                Map<String, String> ek = new LinkedHashMap<>(h.getHastaYonetimBilgileri());
                Integer yatak = hastaYatakNo(h.getHastaNo());
                if (yatak == null && ortakHastane.getDoluYatakSayisi() < hedef && !boslar.isEmpty()
                        && !acilKaydiVar.test(h.getHastaNo())
                        && !DURUMLAR.get(3).equals(ek.get("durum"))
                        && !bosBilgi(ek.get("doktor"))) {
                    ortakHastane.yatakAta(boslar.remove(0), h.getHastaNo());
                    ek.put("durum", DURUMLAR.get(0));
                }
                LocalDateTime yatis = ortakHastane.getAktifYatisZamani(h.getHastaNo()).orElse(null);
                if (yatis != null && !yatis.toString().equals(ek.get(YATIS_PLAN_BASLANGIC))) {
                    ek.put(YATIS_PLAN_BASLANGIC, yatis.toString());
                    ek.put(YATIS_PLAN_GUN, Integer.toString(2 + rastgele.nextInt(6)));
                }
                h.setHastaYonetimBilgileri(ek);
            }
            // Mevcut ve yeni kayıtlar, tarihçe, ücret ve yatış verileri ortak dosyada bir kez saklanır.
            ortakHastalariOku();
            ortakDosya.kaydet(ortakHastane);
        } catch (IOException | RuntimeException ex) {
            // Yeni hastalar, atanan yataklar ve düzenlenen metadata birlikte geri alınır.
            eskiEkler.forEach(Hasta::setHastaYonetimBilgileri);
            ortakHastane.verileriAktar(yedek);
            ortakHastalariOku();
            Platform.runLater(() -> bilgiPenceresi(Alert.AlertType.ERROR, "Hasta verileri hazırlanamadı",
                    "Önceki kayıtlar korundu. " + Objects.toString(ex.getMessage(), "")));
        }
    }

}
