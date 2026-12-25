package org.example;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.geometry.Rectangle2D;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;
import javafx.scene.shape.Rectangle;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.*;
import javafx.scene.Node;

import java.io.IOException;
import java.time.LocalTime;
import java.time.LocalDate;
import java.time.ZoneId;
import java.nio.file.Files;
import java.time.format.DateTimeFormatter;

public class HastaneView extends VBox {

    private final Hastane hastane;
    private final PersonelPaneli personelPaneli;

    private final Label doktorSayisi = new Label();
    private final Label personelSayisi = new Label();
    private final Label musaitDoktorSayisi = new Label();
    private final Label aktifMuayeneSayisi = new Label();

    private final FlowPane birimListesi = new FlowPane(10, 10);
    private final VBox akilliUyariListesi = new VBox(10);
    private final DosyaYonetimi dosyaYonetimi;
    private final Runnable raporYenileme;

    private final TextField adAlani = new TextField();
    private final TextField adresAlani = new TextField();
    private final TextField telefonAlani = new TextField();
    private final TextField kapasiteAlani = new TextField();

    private final Label hastaSayisi = new Label();
    private final Label yatakSayisi = new Label();
    private final Label dosyaDurumu = new Label();
    private final Label bugunkuKayit = new Label();
    private final Label sonKayit = new Label();
    private final Label durumMesaji = new Label();
    private final Label hastaneBasligi = new Label();

    private final ListView<String> islemGecmisi =
            new ListView<>();
    // Yatak yönetimi paneli
    private final GridPane yatakIzgarasi = new GridPane();
    private int yatakSutunSayisi = 8;
    // Kat filtreleme
    private final ComboBox<String> katSecimi = new ComboBox<>();
    private final ComboBox<String> yatakDurumSecimi = new ComboBox<>();
    private final Label yatakFiltreSonucu = new Label();
    private final Label toplamYatakEtiketi = new Label();
    private final Label doluYatakEtiketi = new Label();
    private final Label bosYatakEtiketi = new Label();
    private final Label dolulukOraniEtiketi = new Label();

    public HastaneView(Hastane hastane,
                       DosyaYonetimi dosyaYonetimi,
                       Runnable raporYenileme) {

        this(hastane, dosyaYonetimi, raporYenileme, null);
    }

    public HastaneView(Hastane hastane,
                       DosyaYonetimi dosyaYonetimi,
                       Runnable raporYenileme,
                       PersonelPaneli personelPaneli) {

        this.hastane = hastane;
        this.dosyaYonetimi = dosyaYonetimi;
        this.raporYenileme = raporYenileme;
        this.personelPaneli = personelPaneli;

        setSpacing(14);
        setPadding(new Insets(16));
        setMinWidth(0);
        setFillWidth(true);
        setStyle("-fx-background-color: #F8F6F2;");

        ekranOlustur();
        bilgileriYenile();
    }

    private static final String LACIVERT = "#103653";
    private static final String ALTIN = "#B18B45";

    private void ekranOlustur() {
        StackPane banner = ustBanner();

        GridPane istatistikler = new GridPane();
        istatistikler.setHgap(12);
        istatistikler.setVgap(12);

        List<HBox> kartlar = List.of(
                istatistikKarti("Toplam Hasta", hastaSayisi,
                        "users", "#0099C2"),
                istatistikKarti("Yatak Kapasitesi", yatakSayisi,
                        "bed", "#0076A8"),
                istatistikKarti("Bugünkü Kayıt", bugunkuKayit,
                        "clipboard", "#009E6F"),
                istatistikKarti("Veri Durumu", dosyaDurumu,
                        "database", "#E3A200")
        );

        istatistikYerlesimi(istatistikler, kartlar);

        widthProperty().addListener((o, a, b) ->
                istatistikYerlesimi(istatistikler, kartlar)
        );

        GridPane yonetimAlani = new GridPane();
        VBox bilgiler = hastaneBilgileriKarti();
        VBox veri = dosyaIslemleriKarti();

        // Pencere daraldığında kartlar alt alta geçer.

        ikiPanel(yonetimAlani, bilgiler, veri, 54, true);
        widthProperty().addListener((obs, eski, yeni) -> {
            boolean eskiGenis = eski.doubleValue() >= 820;
            boolean yeniGenis = yeni.doubleValue() >= 820;
            if (eski.doubleValue() == 0 || eskiGenis != yeniGenis) {

                ikiPanel(yonetimAlani, bilgiler, veri, 54, yeniGenis);
            }
        });

        VBox gecmisKarti = islemGecmisiKarti();
        durumMesaji.setWrapText(true);
        durumMesaji.setMaxWidth(Double.MAX_VALUE);
        durumMesaji.setVisible(false);
        durumMesaji.setManaged(false);

        getChildren().addAll(
                banner,
                bolumBasligi("Hastane Genel Durumu", "hospital"),
                istatistikler,
                hastaneUyariKarti(),
                operasyonYonetimiKarti(),
                yonetimAlani,
                birimYonetimiKarti(),
                yatakYonetimiKarti(),
                durumMesaji,
                gecmisKarti
        );
    }

    // Bağımsız yönetim modülleri kendi verilerini saklar; içerik bu sayfada açılır.
    private VBox operasyonYonetimiKarti() {
        VBox kart=new VBox(12);
        kartTasarimi(kart);
        VBox icerik=new VBox();
        icerik.setFillWidth(true);
        icerik.setMinWidth(0);

        ToggleGroup grup=new ToggleGroup();
        FlowPane menu=new FlowPane(8,8);
        String[] adlar={"Stok ve Malzeme","Cihaz ve Ekipman","Hasta Memnuniyeti"};
        List<ToggleButton> dugmeler=new java.util.ArrayList<>();
        for(int i=0;i<adlar.length;i++){
            final int secim=i;
            ToggleButton b=new ToggleButton(adlar[i]);
            b.setToggleGroup(grup);
            b.setCursor(javafx.scene.Cursor.HAND);
            b.setPadding(new Insets(10,18,10,18));
            b.selectedProperty().addListener((o,eski,yeni)->operasyonMenuStili(b));
            b.setOnAction(e->{
                b.setSelected(true);
                operasyonIceriginiGoster(icerik,secim);
            });
            operasyonMenuStili(b);
            dugmeler.add(b);
            menu.getChildren().add(b);
        }
        kart.getChildren().addAll(bolumBasligi("Hastane Operasyonları","clipboard"),menu,icerik);
        dugmeler.getFirst().setSelected(true);
        operasyonIceriginiGoster(icerik,0);
        return kart;
    }

    private void operasyonMenuStili(ToggleButton b){
        b.setStyle(b.isSelected()
                ? "-fx-background-color:#007EA5;-fx-text-fill:white;-fx-font-weight:bold;-fx-background-radius:9;"
                : "-fx-background-color:#F1F7FA;-fx-text-fill:#103653;-fx-font-weight:bold;-fx-background-radius:9;-fx-border-color:#D6E7EE;-fx-border-radius:9;");
    }

    private void operasyonIceriginiGoster(VBox icerik,int secim){
        var birimler=new java.util.LinkedHashSet<String>();
        for(int kat=1;kat<=katSayisi();kat++)birimler.add(birimAdi(kat));
        birimler.addAll(List.of("Acil Servis","Poliklinikler","Laboratuvar","Ameliyathane"));
        var liste=List.copyOf(birimler);
        var dosya=dosyaYonetimi.getDosyaYolu();
        try{
            VBox ekran=switch(secim){
                case 0 -> StokView.olustur(dosya.resolveSibling("stok.properties"),liste);
                case 1 -> CihazView.olustur(dosya.resolveSibling("cihazlar.properties"),liste);
                case 2 -> MemnuniyetView.olustur(dosya.resolveSibling("memnuniyet.properties"),hastane::getHastalar,liste);
                default -> throw new IllegalArgumentException("Bilinmeyen yönetim bölümü.");
            };
            // Dış hastane ScrollPane'i içerikle birlikte kayar, tablolar yeterli yüksekliği korur.
            ekran.setMinWidth(0);
            ekran.setMinHeight(680);
            ekran.setPrefHeight(740);
            ekran.setMaxWidth(Double.MAX_VALUE);
            ekran.setStyle("-fx-background-color:#F2F7FA;-fx-background-radius:12;");
            icerik.getChildren().setAll(ekran);
        }catch(IOException ex){
            Label sorun=new Label("Yönetim verisi açılamadı: "+ex.getMessage());
            sorun.setWrapText(true);
            sorun.setStyle("-fx-text-fill:#B83232;");
            Button yeniden=buton("Yeniden dene");
            yeniden.setOnAction(e->operasyonIceriginiGoster(icerik,secim));
            icerik.getChildren().setAll(sorun,yeniden);
        }
    }

    private VBox birimYonetimiKarti() {

        VBox kart = new VBox(15);
        kartTasarimi(kart);

        Label aciklama = new Label(
                "Hastanenin klinik ve servis bazındaki kapasite durumunu takip edin."
        );
        aciklama.setWrapText(true);
        aciklama.setStyle(
                "-fx-text-fill: #60788B; -fx-font-size: 13px;"
        );

        kart.getChildren().addAll(
                bolumBasligi("Hastane Birimleri", "hospital"),
                aciklama, birimListesi
        );
        birimKartlariniYenile();
        return kart;
    }


    private Image birimGorseli;

    private StackPane birimKapak(int kat, int dolu, int toplam) {

        StackPane kapak = new StackPane();

        kapak.setMinHeight(145);
        kapak.setPrefHeight(145);
        kapak.setMaxHeight(145);

        kapak.setStyle(
                "-fx-background-color: #103653;"
        );

        Rectangle clip = new Rectangle();

        clip.widthProperty().bind(kapak.widthProperty());
        clip.heightProperty().bind(kapak.heightProperty());
        clip.setArcWidth(20);
        clip.setArcHeight(20);

        kapak.setClip(clip);

        if (birimGorseli == null) {

            var url = getClass().getResource(
                    "/images/hastane-birimler.png"
            );

            if (url != null) {
                birimGorseli = new Image(url.toExternalForm());
            }
        }

        if (birimGorseli != null
                && !birimGorseli.isError()
                && birimGorseli.getWidth() > 0) {

            ImageView resim = new ImageView(birimGorseli);

            resim.setManaged(false);
            resim.setSmooth(true);

            int parca = (kat - 1) % 4;

            Runnable kirp = () -> {

                double w = kapak.getWidth();
                double h = kapak.getHeight();

                if (w <= 0 || h <= 0) {
                    return;
                }

                double pw = birimGorseli.getWidth() / 2;
                double ph = birimGorseli.getHeight() / 2;

                double px = (parca % 2) * pw;
                double py = (parca / 2) * ph;

                double oran = Math.max(
                        w / (pw - 2),
                        h / (ph - 2)
                );

                double sw = w / oran;
                double sh = h / oran;

                resim.setViewport(new Rectangle2D(
                        px + (pw - sw) / 2,
                        py + (ph - sh) / 2,
                        sw, sh
                ));

                resim.setFitWidth(w);
                resim.setFitHeight(h);
                resim.relocate(0, 0);
            };

            kapak.widthProperty().addListener(
                    (o, a, b) -> kirp.run()
            );

            kapak.heightProperty().addListener(
                    (o, a, b) -> kirp.run()
            );

            kapak.getChildren().add(resim);

            kirp.run();
        }

        Region perde = new Region();

        perde.setStyle(
                "-fx-background-color: linear-gradient(to bottom,"
                + "rgba(5,43,66,0.05),"
                + "rgba(5,43,66,0.82));"
        );

        kapak.getChildren().add(perde);

        Label isim = new Label(birimAdi(kat) + " →");

        isim.setWrapText(true);
        isim.setStyle(
                "-fx-font-size: 20px;"
                + "-fx-font-weight: bold;"
                + "-fx-text-fill: white;"
        );

        Label alt = new Label(
                kat + ". Kat  |  " + dolu
                + "/" + toplam + " dolu yatak"
        );

        alt.setStyle(
                "-fx-font-size: 12px;"
                + "-fx-text-fill: #D8EDF6;"
        );

        VBox metin = new VBox(5, isim, alt);
        metin.setPadding(new Insets(15));

        metin.setMaxHeight(Region.USE_PREF_SIZE);
        kapak.getChildren().add(metin);

        StackPane.setAlignment(metin, Pos.BOTTOM_LEFT);

        return kapak;
    }

    private VBox birimDurumKutusu(
            String baslik, int sayi, String renk) {

        Label etiket = new Label(baslik);
        etiket.setWrapText(true);
        etiket.setStyle(
                "-fx-font-size: 12px;" +
                        "-fx-text-fill: #557283;"
        );

        Label deger = new Label(String.valueOf(sayi));

        deger.setStyle(
                "-fx-font-size: 27px;" +
                        "-fx-font-weight: bold;" +
                        "-fx-text-fill: " + renk + ";"
        );

        VBox kutu = new VBox(5, deger, etiket);

        kutu.setMinWidth(0);
        kutu.setMaxWidth(Double.MAX_VALUE);
        kutu.setPadding(new Insets(12));

        kutu.setStyle(
                "-fx-background-color: " + renk + "0D;" +
                        "-fx-background-radius: 12;"
        );

        return kutu;
    }

    private void birimKartlariniYenile() {

        birimListesi.getChildren().clear();

        for (int kat = 1; kat <= katSayisi(); kat++) {

            final int secilenKat = kat;

            int bas = (kat - 1) * 50 + 1;
            int bit = Math.min(
                    kat * 50, hastane.getYatakKapasitesi()
            );

            int toplam = bit - bas + 1;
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

            int bos = toplam - dolu - temizlik - bakim;

            double oran = toplam == 0
                    ? 0 : dolu * 100.0 / toplam;

            VBox kart = new VBox(10);

            kart.setPrefWidth(290);
            kart.setMinWidth(260);
            kart.setMaxWidth(360);
            kart.setPadding(new Insets(10));

            kart.setStyle(
                    "-fx-background-color: white;" +
                            "-fx-background-radius: 13;" +
                            "-fx-border-color: #DCE7EE;" +
                            "-fx-border-radius: 13;" +
                            "-fx-cursor: hand;" +
                            "-fx-effect: dropshadow(gaussian, rgba(16,54,83,0.10), 10, 0, 0, 3);"
            );
            StackPane kapak = birimKapak(
                    kat, dolu, toplam
            );


            GridPane durumKutulari = new GridPane();

            durumKutulari.setHgap(8);
            durumKutulari.setVgap(8);

            durumKutulari.getColumnConstraints().addAll(
                    sutun(50), sutun(50)
            );

            durumKutulari.add(
                    birimDurumKutusu("Dolu Yatak", dolu, "#103653"),
                    0, 0
            );

            durumKutulari.add(
                    birimDurumKutusu("Boş Yatak", bos, "#16805D"),
                    1, 0
            );

            durumKutulari.add(
                    birimDurumKutusu("Temizlikte", temizlik, "#B18B45"),
                    0, 1
            );

            durumKutulari.add(
                    birimDurumKutusu("Bakımda", bakim, "#60788B"),
                    1, 1
            );

            ProgressBar ilerleme = new ProgressBar(oran / 100.0);

            ilerleme.setMaxWidth(Double.MAX_VALUE);
            ilerleme.setPrefHeight(9);
            ilerleme.setStyle("-fx-accent: #168B8B;");
            Label doluluk = new Label(String.format(
                    java.util.Locale.forLanguageTag("tr-TR"),
                    "Doluluk Oranı: %%%.1f", oran
            ));

            doluluk.setStyle(
                    "-fx-font-size: 13px;" +
                            "-fx-font-weight: bold;" +
                            "-fx-text-fill: #103653;"
            );

            Button detayButonu = buton("Birim Detaylarını Gör");
            detayButonu.setMaxWidth(Double.MAX_VALUE);

            detayButonu.setOnAction(
                    e -> birimDetayPenceresi(secilenKat)
            );

            detayButonu.setOnMouseClicked(e -> e.consume());

            VBox detay = new VBox(
                    12,
                    durumKutulari,
                    doluluk,
                    ilerleme,
                    detayButonu
            );

            detay.setPadding(new Insets(4, 6, 6, 6));

            kart.getChildren().addAll(kapak, detay);


            kart.setOnMouseClicked(
                    e -> birimDetayPenceresi(secilenKat)
            );

            birimListesi.getChildren().add(kart);
        }
    }


    private VBox hastaneUyariKarti() {

        VBox kart = new VBox(12);

        kartTasarimi(kart);

        kart.getChildren().addAll(
                bolumBasligi("Akıllı Hastane Uyarıları", "clipboard"),
                akilliUyariListesi
        );

        return kart;
    }

    private void uyariSatiri(
            String baslik, String detay,
            String zemin, String renk, String ikon) {

        StackPane simge = new StackPane(
                ikonCiz(ikon, renk)
        );

        simge.setMinSize(38, 38);
        simge.setMaxSize(38, 38);

        Label ana = new Label(baslik);

        ana.setStyle(
                "-fx-font-weight: bold;"
                + "-fx-font-size: 14px;"
                + "-fx-text-fill: " + renk + ";"
        );

        ana.setWrapText(true);

        Label alt = new Label(detay);

        alt.setWrapText(true);

        alt.setStyle(
                "-fx-font-size: 12px;"
                + "-fx-text-fill: #60788B;"
        );

        VBox bilgi = new VBox(4, ana, alt);

        HBox.setHgrow(bilgi, Priority.ALWAYS);

        HBox satir = new HBox(12, simge, bilgi);

        satir.setAlignment(Pos.CENTER_LEFT);
        satir.setPadding(new Insets(12));

        satir.setStyle(
                "-fx-background-color: " + zemin + ";"
                + "-fx-background-radius: 10;"
        );

        akilliUyariListesi.getChildren().add(satir);
    }

    private void hastaneUyarilariniYenile() {

        akilliUyariListesi.getChildren().clear();

        for (int kat = 1; kat <= katSayisi(); kat++) {

            int bas = (kat - 1) * 50 + 1;
            int son = Math.min(kat * 50, hastane.getYatakKapasitesi());

            int toplam = son - bas + 1;
            int dolu = 0;
            int bos = 0;

            for (int i = bas; i <= son; i++) {

                var durum = hastane.getYatakDurumu(i);

                if (durum == Hastane.YatakDurumu.DOLU) {
                    dolu++;
                }

                if (durum == Hastane.YatakDurumu.BOS) {
                    bos++;
                }
            }

            double oran = toplam == 0
                    ? 0 : dolu * 100.0 / toplam;

            if (bos == 0 && toplam > 0) {

                uyariSatiri(
                        birimAdi(kat) + " servisinde hazır yatak yok.",
                        "Yeni yatış için uygun yatak kontrolü gerekiyor.",
                        "#FCE8E8", "#B83232", "bed"
                );

            } else if (oran >= 85) {

                uyariSatiri(
                        birimAdi(kat) + " doluluk uyarısı",
                        String.format(
                                java.util.Locale.forLanguageTag("tr-TR"),
                                "Doluluk oranı %%%.1f. Hazır yatak: %d",
                                oran, bos
                        ),
                        "#FFF3CF", "#9D7409", "bed"
                );
            }
        }

        int temizlik = hastane.getTemizlikYatakSayisi();
        int bakim = hastane.getBakimYatakSayisi();

        if (temizlik > 0) {

            uyariSatiri(
                    temizlik + " yatak temizlik bekliyor.",
                    "Temizlik tamamlandığında yataklar kullanıma açılabilir.",
                    "#FFF3CF", "#9D7409", "clipboard"
            );
        }

        if (bakim > 0) {

            uyariSatiri(
                    bakim + " yatak bakımda.",
                    "Bu yataklara hasta atanamaz.",
                    "#E7ECF1", "#60788B", "bed"
            );
        }

        try {

            if (dosyaYonetimi.dosyaVarMi()) {

                var sonKayit = Files.getLastModifiedTime(
                        dosyaYonetimi.getDosyaYolu()
                ).toInstant();

                long saat = java.time.Duration.between(
                        sonKayit, java.time.Instant.now()
                ).toHours();

                if (saat >= 24) {
                    uyariSatiri(
                            "Veri kayıt hatırlatması",
                            "Son kayıt dosyası 24 saatten eski.",
                            "#E5F1F8", "#0076A8", "database"
                    );
                }

            } else {

                uyariSatiri(
                        "Kayıt dosyası henüz oluşturulmamış.",
                        "Verilerinizi kaydetmeyi unutmayın.",
                        "#E5F1F8", "#0076A8", "database"
                );
            }

        } catch (IOException hata) {

            uyariSatiri(
                    "Veri dosyası kontrol edilemedi.",
                    "Dosya durumunu kontrol edin.",
                    "#FFF3CF", "#9D7409", "database"
            );
        }

        if (akilliUyariListesi.getChildren().isEmpty()) {

            uyariSatiri(
                    "Aktif uyarı bulunmuyor.",
                    "Tanımlı kapasite ve kayıt uyarıları normal.",
                    "#E5F4EC", "#16805D", "clipboard"
            );
        }
    }

    private String yatisSuresi(String hastaNo) {

        return hastane.getAktifYatisZamani(hastaNo)
                .map(zaman -> {

                    long dakika = Math.max(0,
                            java.time.Duration.between(
                                    zaman,
                                    java.time.LocalDateTime.now()
                            ).toMinutes()
                    );

                    long gun = dakika / 1440;
                    long saat = (dakika % 1440) / 60;
                    long dk = dakika % 60;

                    return gun > 0
                            ? gun + " gün " + saat + " saat"
                            : saat + " saat " + dk + " dakika";

                }).orElse("Bilinmiyor");
    }

    private String yatisBilgisi(String hastaNo) {

        return hastane.getAktifYatisZamani(hastaNo)
                .map(zaman -> "Yatış: "
                        + zaman.format(DateTimeFormatter.ofPattern(
                                "dd.MM.yyyy HH:mm"))
                        + "\nYatış süresi: " + yatisSuresi(hastaNo))
                .orElse("Yatış başlangıcı: Geçmiş kayıt bulunamadı");
    }

    private String birimHastaAdi(int yatakNo) {

        String hastaNo = hastane.yataktakiHasta(yatakNo);

        if (hastaNo == null) {
            return "—";
        }

        Hasta hasta = hastane.hastaAra(hastaNo);

        return hasta == null ? hastaNo : hasta.getAdSoyad();
    }

    private TableColumn<Integer, String> birimSutunu(
            String baslik,
            java.util.function.Function<Integer, String> deger) {

        TableColumn<Integer, String> sutun =
                new TableColumn<>(baslik);

        sutun.setCellValueFactory(veri ->
                new javafx.beans.property.ReadOnlyStringWrapper(
                        deger.apply(veri.getValue())
                )
        );

        return sutun;
    }

    private void birimDetayPenceresi(int kat) {

        Dialog<ButtonType> dialog = new Dialog<>();

        dialog.setTitle("DC MEDICA | Birim Yönetimi");
        dialog.getDialogPane().setPrefWidth(850);
        dialog.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);

        Label baslik = kartBasligi(
                birimAdi(kat) + " | " + kat + ". Kat"
        );

        Label ozet = new Label();
        ozet.setWrapText(true);
        ozet.setStyle(
                "-fx-background-color: #DCEEF7;"
                + "-fx-background-radius: 10;"
                + "-fx-padding: 15;"
                + "-fx-text-fill: #103653;"
                + "-fx-font-weight: bold;"
        );

        TextField arama = new TextField();
        arama.setPromptText("Hasta, oda veya yatak numarası ara...");
        arama.setPrefWidth(300);

        ComboBox<String> filtre = new ComboBox<>();

        filtre.getItems().setAll(
                "Tüm durumlar",
                "Kullanıma hazır",
                "Dolu",
                "Temizlikte",
                "Bakımda"
        );

        filtre.setValue("Tüm durumlar");

        TableView<Integer> tablo = new TableView<>();

        tablo.setPrefHeight(380);
        tablo.setColumnResizePolicy(
                TableView.CONSTRAINED_RESIZE_POLICY
        );

        tablo.setPlaceholder(
                new Label("Filtreye uygun yatak bulunamadı.")
        );

        var odaSutunu = birimSutunu("Oda", no ->
                String.valueOf(kat * 100 + ((no - 1) % 50) / 5 + 1)
        );

        var yatakSutunu = birimSutunu(
                "Yatak", String::valueOf
        );

        var hastaSutunu = birimSutunu(
                "Hasta Adı", this::birimHastaAdi
        );

        var noSutunu = birimSutunu("Hasta No", no -> {
            String hastaNo = hastane.yataktakiHasta(no);
            return hastaNo == null ? "—" : hastaNo;
        });

        var durumSutunu = birimSutunu("Durum", no ->
                yatakDurumAdi(hastane.getYatakDurumu(no))
        );

        durumSutunu.setCellFactory(col -> new TableCell<Integer, String>() {

            @Override
            protected void updateItem(String durum, boolean empty) {

                super.updateItem(durum, empty);

                if (empty || durum == null) {
                    setText(null);
                    setStyle("");
                    return;
                }

                setText(durum);

                String renk = switch (durum) {
                    case "Dolu" -> "#B83232";
                    case "Temizlikte" -> "#9D7409";
                    case "Bakımda" -> "#60788B";
                    default -> "#16805D";
                };

                setStyle(
                        "-fx-text-fill: " + renk + ";"
                        + "-fx-font-weight: bold;"
                );
            }
        });

        tablo.getColumns().addAll(
                odaSutunu, yatakSutunu,
                hastaSutunu, noSutunu, durumSutunu,
                birimSutunu("Yatış Süresi", no -> {
                    String hastaNo = hastane.yataktakiHasta(no);
                    return hastaNo == null ? "—" : yatisSuresi(hastaNo);
                })
        );

        Label sonuc = new Label();
        sonuc.setStyle("-fx-text-fill: #60788B;");

        Runnable yenile = () -> {

            int ilk = (kat - 1) * 50 + 1;
            int son = Math.min(
                    kat * 50, hastane.getYatakKapasitesi()
            );

            int dolu = 0;
            int bos = 0;
            int temizlik = 0;
            int bakim = 0;

            List<Integer> bulunan =
                    new java.util.ArrayList<>();

            String kelime = arama.getText().trim()
                    .toLowerCase(
                            java.util.Locale.forLanguageTag("tr-TR")
                    );

            for (int i = ilk; i <= son; i++) {

                Hastane.YatakDurumu durum =
                        hastane.getYatakDurumu(i);

                switch (durum) {
                    case BOS -> bos++;
                    case DOLU -> dolu++;
                    case TEMIZLIKTE -> temizlik++;
                    case BAKIMDA -> bakim++;
                }

                String oda = String.valueOf(
                        kat * 100 + ((i - 1) % 50) / 5 + 1
                );

                String metin = (
                        i + " " + oda + " " + birimHastaAdi(i)
                        + " " + java.util.Objects.toString(
                                hastane.yataktakiHasta(i), "")
                ).toLowerCase(
                        java.util.Locale.forLanguageTag("tr-TR")
                );

                if (!metin.contains(kelime)) {
                    continue;
                }

                if (!"Tüm durumlar".equals(filtre.getValue())
                        && !yatakDurumAdi(durum).equals(filtre.getValue())) {
                    continue;
                }

                bulunan.add(i);
            }

            tablo.getItems().setAll(bulunan);
            tablo.refresh();

            ozet.setText(
                    "Toplam: " + Math.max(0, son - ilk + 1)
                    + "     |     Dolu: " + dolu
                    + "     |     Boş: " + bos
                    + "     |     Temizlikte: " + temizlik
                    + "     |     Bakımda: " + bakim
            );

            sonuc.setText(
                    bulunan.size() + " yatak gösteriliyor."
            );
        };

        arama.textProperty().addListener(
                (obs, a, b) -> yenile.run()
        );

        filtre.setOnAction(e -> yenile.run());

        Button yatakYonet = buton("Seçili Yatağı Yönet");

        yatakYonet.disableProperty().bind(
                tablo.getSelectionModel()
                        .selectedItemProperty().isNull()
        );

        yatakYonet.setOnAction(e -> {

            Integer yatakNo =
                    tablo.getSelectionModel().getSelectedItem();

            if (yatakNo != null) {
                yatakIslemi(yatakNo);
                yenile.run();
            }
        });

        Button temizle = ikincilButon("Filtreleri Temizle");

        temizle.setOnAction(e -> {
            arama.clear();
            filtre.setValue("Tüm durumlar");
            yenile.run();
        });

        FlowPane filtreler = new FlowPane(
                10, 10, arama, filtre, temizle
        );

        VBox icerik = new VBox(
                14, baslik, ozet, filtreler,
                sonuc, tablo, yatakYonet
        );

        icerik.setPadding(new Insets(18));

        icerik.setStyle(
                "-fx-background-color: #F2F7FA;"
        );

        dialog.getDialogPane().setContent(icerik);

        yenile.run();

        dialog.showAndWait();
    }

    private VBox yatakYonetimiKarti() {

        VBox kart = new VBox(15);
        kartTasarimi(kart);

        Label aciklama = new Label(
                "Hastanenin yatak kapasitesini ve doluluk durumunu takip edin."
        );
        aciklama.setWrapText(true);
        aciklama.setStyle(
                "-fx-text-fill: #60788B; -fx-font-size: 13px;"
        );
        HBox istatistik = new HBox(12);

        istatistik.getChildren().addAll(
                yatakIstatistikKutusu("Toplam Yatak", toplamYatakEtiketi, LACIVERT),
                yatakIstatistikKutusu("Dolu Yatak", doluYatakEtiketi, "#B83232"),
                yatakIstatistikKutusu("Boş Yatak", bosYatakEtiketi, "#16805D"),
                yatakIstatistikKutusu("Doluluk Oranı", dolulukOraniEtiketi, ALTIN)
        );
        katSecenekleriniYenile();
        yatakDurumSecimi.getItems().setAll(
                "Tüm yataklar", "Boş yataklar", "Dolu yataklar",
                "Temizlikte", "Bakımda"
        );
        yatakDurumSecimi.setValue("Tüm yataklar");
        yatakDurumSecimi.setPrefWidth(180);
        yatakDurumSecimi.setOnAction(e -> yataklariYenile());
        katSecimi.setPrefWidth(180);
        katSecimi.setStyle(
                "-fx-background-radius: 8;"
                        + "-fx-border-radius: 8;"
        );

        katSecimi.setOnAction(e -> yataklariYenile());
        yatakIzgarasi.setHgap(8);
        yatakIzgarasi.setVgap(8);

        yataklariYenile();


        Label bilgi = new Label(
                "Yeşil: Boş   Kırmızı: Dolu   Sarı: Temizlikte   Gri: Bakımda"
        );
        bilgi.setStyle(
                "-fx-text-fill: #60788B; -fx-font-size: 12px;"
        );

        Button gecmisButonu = ikincilButon("Yatak İşlem Geçmişi");
        gecmisButonu.setOnAction(e -> yatakGecmisiPenceresi());

        ScrollPane kaydirma = new ScrollPane(yatakIzgarasi);
        kaydirma.setFitToWidth(true);
        kaydirma.setPrefViewportHeight(350);

        kaydirma.viewportBoundsProperty().addListener((o, a, b) -> {

            int yeniSutun = Math.max(1, Math.min(12,
                    (int) ((b.getWidth() + 8) / 125)));

            if (yeniSutun != yatakSutunSayisi) {
                yatakSutunSayisi = yeniSutun;
                yataklariYenile();
            }
        });

        kart.getChildren().addAll(
                bolumBasligi("Yatak ve Oda Yönetimi", "bed"),
                aciklama,
                new FlowPane(12, 10,
                        katSecimi, yatakDurumSecimi, gecmisButonu),
                istatistik,
                bilgi,
                yatakFiltreSonucu,
                kaydirma
        );

        return kart;
    }


    private String yatakIslemAdi(Hastane.YatakIslemTuru tur) {

        return switch (tur) {
            case YATIS -> "Yatış";
            case TRANSFER -> "Transfer";
            case BOSALTMA -> "Yatak boşaltma";
        };
    }

    private TableColumn<Hastane.YatakIslem, String> gecmisSutunu(
            String baslik,
            java.util.function.Function<Hastane.YatakIslem, String> deger) {

        TableColumn<Hastane.YatakIslem, String> sutun =
                new TableColumn<>(baslik);

        sutun.setCellValueFactory(veri ->
                new javafx.beans.property.ReadOnlyStringWrapper(
                        deger.apply(veri.getValue())
                )
        );

        return sutun;
    }

    private void yatakGecmisiPenceresi() {

        Dialog<ButtonType> dialog = new Dialog<>();

        dialog.setTitle("DC MEDICA | Yatak İşlem Geçmişi");
        dialog.getDialogPane().setPrefWidth(900);
        dialog.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);

        TextField arama = new TextField();
        arama.setPromptText("Hasta adı veya numarası");
        arama.setPrefWidth(230);

        ComboBox<String> tur = new ComboBox<>();

        tur.getItems().addAll(
                "Tüm işlemler",
                "Yatış",
                "Transfer",
                "Yatak boşaltma"
        );

        tur.setValue("Tüm işlemler");

        DatePicker baslangic = new DatePicker();
        baslangic.setPromptText("Başlangıç");

        DatePicker bitis = new DatePicker();
        bitis.setPromptText("Bitiş");

        Label sonuc = new Label();
        sonuc.setStyle("-fx-text-fill: #60788B;");

        TableView<Hastane.YatakIslem> tablo = new TableView<>();

        tablo.setPrefHeight(390);
        tablo.setPlaceholder(
                new Label("İşlem kaydı bulunamadı.")
        );

        tablo.setColumnResizePolicy(
                TableView.CONSTRAINED_RESIZE_POLICY
        );

        DateTimeFormatter format =
                DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm");

        var tarihSutunu = gecmisSutunu(
                "Tarih / Saat",
                k -> k.zaman().format(format)
        );

        tarihSutunu.setSortable(false);

        tablo.getColumns().addAll(
                tarihSutunu,
                gecmisSutunu("Hasta No", Hastane.YatakIslem::hastaNo),
                gecmisSutunu("Hasta Adı", Hastane.YatakIslem::hastaAdi),
                gecmisSutunu("İşlem", k -> yatakIslemAdi(k.tur())),
                gecmisSutunu("Eski Yatak",
                        k -> k.eskiYatak() == 0
                                ? "—" : String.valueOf(k.eskiYatak())),
                gecmisSutunu("Yeni Yatak",
                        k -> k.yeniYatak() == 0
                                ? "—" : String.valueOf(k.yeniYatak()))
        );

        Runnable filtrele = () -> {

            String kelime = arama.getText().trim()
                    .toLowerCase(
                            java.util.Locale.forLanguageTag("tr-TR")
                    );

            LocalDate ilk = baslangic.getValue();
            LocalDate son = bitis.getValue();

            if (ilk != null && son != null && ilk.isAfter(son)) {
                tablo.getItems().clear();
                sonuc.setText("Başlangıç tarihi bitişten sonra olamaz.");
                return;
            }

            List<Hastane.YatakIslem> bulunan =
                    hastane.getYatakGecmisi().stream()

                    .filter(k -> (
                            k.hastaAdi() + " " + k.hastaNo()
                    ).toLowerCase(
                            java.util.Locale.forLanguageTag("tr-TR")
                    ).contains(kelime))

                    .filter(k ->
                            "Tüm işlemler".equals(tur.getValue())
                            || yatakIslemAdi(k.tur()).equals(tur.getValue())
                    )

                    .filter(k -> ilk == null
                            || !k.zaman().toLocalDate().isBefore(ilk))

                    .filter(k -> son == null
                            || !k.zaman().toLocalDate().isAfter(son))

                    .sorted(java.util.Comparator.comparing(
                            Hastane.YatakIslem::zaman
                    ).reversed())

                    .toList();

            tablo.getItems().setAll(bulunan);

            sonuc.setText(
                    bulunan.size() + " işlem kaydı gösteriliyor"
            );
        };

        arama.textProperty().addListener(
                (obs, a, b) -> filtrele.run()
        );

        tur.setOnAction(e -> filtrele.run());
        baslangic.setOnAction(e -> filtrele.run());
        bitis.setOnAction(e -> filtrele.run());

        Button temizle = ikincilButon("Filtreleri Temizle");

        temizle.setOnAction(e -> {
            arama.clear();
            tur.setValue("Tüm işlemler");
            baslangic.setValue(null);
            bitis.setValue(null);
            filtrele.run();
        });

        Label baslik = kartBasligi("Yatış ve Transfer Kayıtları");

        FlowPane filtreler = new FlowPane(10, 10,
                arama, tur, baslangic, bitis, temizle);

        VBox icerik = new VBox(
                14, baslik, filtreler, sonuc, tablo
        );

        icerik.setPadding(new Insets(16));
        icerik.setStyle("-fx-background-color: #F2F7FA;");

        dialog.getDialogPane().setContent(icerik);

        filtrele.run();

        dialog.showAndWait();
    }

    private VBox yatakIstatistikKutusu(
            String baslik, Label deger, String renk) {

        Label isim = new Label(baslik);
        isim.setWrapText(true);

        isim.setStyle(
                "-fx-font-size: 14px;" +
                        "-fx-text-fill: #557283;"
        );

        deger.setStyle(
                "-fx-font-size: 30px;" +
                        "-fx-font-weight: bold;" +
                        "-fx-text-fill: " + renk + ";"
        );

        Label gorunenDeger = ZeynepGorselEfektler.sayac(deger);
        Node degerAlani = gorunenDeger;
        if (deger == dolulukOraniEtiketi) {
            deger.setStyle(deger.getStyle() + "-fx-font-size: 25px;");
            HBox satir = new HBox(6, gorunenDeger,
                    ZeynepGorselEfektler.dolulukHalkasi(deger, renk));
            satir.setAlignment(Pos.CENTER_LEFT);
            HBox.setHgrow(gorunenDeger, Priority.ALWAYS);
            degerAlani = satir;
        }
        VBox kutu = new VBox(6, degerAlani, isim);

        kutu.setPadding(new Insets(18));
        kutu.setAlignment(Pos.CENTER_LEFT);
        kutu.setMinWidth(0);
        kutu.setMaxWidth(Double.MAX_VALUE);

        kutu.setStyle(
                "-fx-background-color: " + renk + "0D;" +
                        "-fx-background-radius: 14;" +
                        "-fx-border-color: " + renk + "30;" +
                        "-fx-border-radius: 14;"
        );

        HBox.setHgrow(kutu, Priority.ALWAYS);

        return kutu;
    }

    private void yatakIstatistikleriniYenile() {

        toplamYatakEtiketi.setText(
                String.valueOf(hastane.getYatakKapasitesi())
        );

        doluYatakEtiketi.setText(
                String.valueOf(hastane.getDoluYatakSayisi())
        );

        bosYatakEtiketi.setText(
                String.valueOf(hastane.getBosYatakSayisi())
        );

        dolulukOraniEtiketi.setText(
                String.format(
                        java.util.Locale.forLanguageTag("tr-TR"),
                        "%%%.1f",
                        hastane.getYatakDolulukOrani()
                )
        );
    }

    private int katSayisi() {
        int kapasite = hastane.getYatakKapasitesi();
        return kapasite == 0 ? 0 : (kapasite - 1) / 50 + 1;
    }

    private String birimAdi(int kat) {
        return switch (kat) {
            case 1 -> "Genel Servis";
            case 2 -> "Dahiliye";
            case 3 -> "Cerrahi Servis";
            case 4 -> "Özel Hasta Odaları";
            default -> "Ek Servis";
        };
    }

    private void katSecenekleriniYenile() {
        var secenekler = new java.util.ArrayList<String>();
        secenekler.add("Tüm Katlar");

        for (int kat = 1; kat <= katSayisi(); kat++) {
            secenekler.add(kat + ". Kat");
        }

        if (!katSecimi.getItems().equals(secenekler)) {
            String onceki = katSecimi.getValue();
            katSecimi.setOnAction(null);
            katSecimi.getItems().setAll(secenekler);
            katSecimi.setValue(
                    secenekler.contains(onceki)
                    ? onceki : "Tüm Katlar"
            );
            katSecimi.setOnAction(e -> yataklariYenile());
        }
    }

    private void yataklariYenile() {
        katSecenekleriniYenile();
        yatakIzgarasi.getChildren().clear();
        yatakIzgarasi.getColumnConstraints().clear();

        for (int i = 0; i < yatakSutunSayisi; i++) {
            yatakIzgarasi.getColumnConstraints().add(
                    sutun(100.0 / yatakSutunSayisi)
            );
        }

        int kat = katSecimi.getSelectionModel().getSelectedIndex();
        int baslangic = kat <= 0 ? 1 : (kat - 1) * 50 + 1;
        int bitis = kat <= 0 ? hastane.getYatakKapasitesi()
                : Math.min(kat * 50, hastane.getYatakKapasitesi());
        int gorunen = 0;
        String durum = yatakDurumSecimi.getValue();

        for (int i = baslangic; i <= bitis; i++) {

            final int yatakNo = i;
            String hastaNo = hastane.yataktakiHasta(i);

            Hastane.YatakDurumu mevcutDurum =
                    hastane.getYatakDurumu(i);

            if ("Boş yataklar".equals(durum)
                    && mevcutDurum != Hastane.YatakDurumu.BOS) continue;

            if ("Dolu yataklar".equals(durum)
                    && mevcutDurum != Hastane.YatakDurumu.DOLU) continue;

            if ("Temizlikte".equals(durum)
                    && mevcutDurum != Hastane.YatakDurumu.TEMIZLIKTE) continue;

            if ("Bakımda".equals(durum)
                    && mevcutDurum != Hastane.YatakDurumu.BAKIMDA) continue;

            Button yatak = new Button(String.valueOf(i));
            yatak.setPrefSize(115, 85);
            yatak.setMinWidth(0);
            yatak.setMaxWidth(Double.MAX_VALUE);
            yatak.setWrapText(true);
            yatak.setTextAlignment(javafx.scene.text.TextAlignment.CENTER);


            String zemin = switch (mevcutDurum) {
                case BOS -> "#E5F4EC";
                case DOLU -> "#FCE8E8";
                case TEMIZLIKTE -> "#FFF3CF";
                case BAKIMDA -> "#E7ECF1";
            };

            String renk = switch (mevcutDurum) {
                case BOS -> "#16805D";
                case DOLU -> "#B83232";
                case TEMIZLIKTE -> "#9D7409";
                case BAKIMDA -> "#60788B";
            };

            yatak.setStyle(
                    "-fx-background-color: " + zemin + ";"
                    + "-fx-text-fill: " + renk + ";"
                    + "-fx-background-radius: 8;"
                    + "-fx-font-weight: bold;"
                    + "-fx-cursor: hand;"
            );

            yatak.setGraphic(ikonCiz("bed", renk));
            yatak.setContentDisplay(ContentDisplay.TOP);
            yatak.setGraphicTextGap(5);

            yatak.setText(
                    "Yatak " + yatakNo + "\n"
                    + (mevcutDurum == Hastane.YatakDurumu.BOS
                            ? "Hazır" : yatakDurumAdi(mevcutDurum))
            );

            Tooltip yatakBilgisi = new Tooltip(
                    odaBilgisi(yatakNo) + "\nYatak " + yatakNo + " · "
                    + yatakDurumAdi(mevcutDurum)
                    + (hastaNo == null || hastaNo.isBlank() ? "" :
                    "\nHasta: " + birimHastaAdi(yatakNo)
                    + " (" + hastaNo + ")\n" + yatisBilgisi(hastaNo)));
            yatakBilgisi.setShowDelay(javafx.util.Duration.millis(220));
            yatakBilgisi.setShowDuration(javafx.util.Duration.seconds(10));
            yatakBilgisi.setStyle("-fx-background-color: #103653; -fx-text-fill: white;"
                    + "-fx-font-size: 13px; -fx-padding: 12; -fx-background-radius: 9;");
            yatak.setTooltip(yatakBilgisi);
            String normalStil = yatak.getStyle();
            yatak.hoverProperty().addListener((obs, eski, yeni) -> yatak.setStyle(
                    normalStil + "-fx-border-radius: 8; -fx-border-width: 1;"
                    + "-fx-border-color: " + (yeni ? renk : "transparent") + ";"));

            yatak.setOnAction(e -> yatakIslemi(yatakNo));

            yatakIzgarasi.add(
                    yatak,
                    gorunen % yatakSutunSayisi,
                    gorunen / yatakSutunSayisi
            );
            gorunen++;
        }

        yatakFiltreSonucu.setText(gorunen == 0
                ? "Bu filtreye uygun yatak bulunamadı."
                : gorunen + " yatak gösteriliyor. "
                + " | Temizlikte: " + hastane.getTemizlikYatakSayisi()
                + " | Bakımda: " + hastane.getBakimYatakSayisi());

        yatakIstatistikleriniYenile();
        birimKartlariniYenile();
        hastaneUyarilariniYenile();
    }

    private String odaBilgisi(int yatakNo) {

        int kat = (yatakNo - 1) / 50 + 1;
        int oda = ((yatakNo - 1) % 50) / 5 + 1;

        return kat + ". Kat | " + birimAdi(kat)
                + " | " + (kat * 100 + oda) + ". Oda";
    }



    private java.util.Optional<String> hastaSecimPenceresi(int yatakNo) {

        Dialog<Hasta> dialog = new Dialog<>();
        dialog.setTitle("DC MEDICA | Hasta Yatak Atama");
        dialog.setHeaderText(
                odaBilgisi(yatakNo) + "\nYatak No: " + yatakNo
        );

        dialog.getDialogPane().setPrefWidth(620);
        dialog.getDialogPane().setStyle(
                "-fx-background-color: #F2F7FA;"
        );

        ButtonType ata = new ButtonType(
                "Hastayı Yatağa Ata",
                ButtonBar.ButtonData.OK_DONE
        );

        dialog.getDialogPane().getButtonTypes().addAll(
                ata, ButtonType.CANCEL
        );

        TextField arama = new TextField();
        arama.setPromptText("Hasta adı, soyadı veya numarası...");
        arama.setPrefHeight(42);
        arama.setStyle(
                "-fx-background-radius: 9;"
                        + "-fx-border-color: #DCE7EE;"
                        + "-fx-border-radius: 9;"
        );

        Label sonuc = new Label();
        sonuc.setStyle(
                "-fx-text-fill: #60788B;"
        );

        java.util.Set<String> atanmisHastalar =
                new java.util.HashSet<>();

        for (int i = 1; i <= hastane.getYatakKapasitesi(); i++) {
            String no = hastane.yataktakiHasta(i);
            if (no != null) {
                atanmisHastalar.add(no);
            }
        }

        List<Hasta> uygunHastalar = hastane.getHastalar()
                .stream()
                .filter(h -> !atanmisHastalar.contains(h.getHastaNo()))
                .toList();

        ListView<Hasta> liste = new ListView<>();
        liste.setPrefHeight(320);
        liste.setPlaceholder(
                new Label("Uygun hasta bulunamadı.")
        );

        liste.setCellFactory(lv -> new ListCell<Hasta>() {
            @Override
            protected void updateItem(Hasta hasta, boolean empty) {
                super.updateItem(hasta, empty);

                if (empty || hasta == null) {
                    setText(null);
                    setGraphic(null);
                    return;
                }

                Label ad = new Label(hasta.getAdSoyad());
                ad.setStyle(
                        "-fx-font-size: 15px;"
                        + "-fx-font-weight: bold;"
                        + "-fx-text-fill: #103653;"
                );

                Label detay = new Label(
                        hasta.getHastaNo()
                        + "  |  " + hasta.getYas() + " yaş"
                        + "  |  Kan grubu: " + hasta.getKanGrubu()
                );

                detay.setStyle("-fx-text-fill: #60788B;");


                VBox bilgiler = new VBox(5, ad, detay);

                bilgiler.setAlignment(Pos.CENTER_LEFT);
                bilgiler.setMinWidth(0);

                HBox.setHgrow(bilgiler, Priority.ALWAYS);

                StackPane profilIkonu = new StackPane(
                        ikonCiz("users", "#087FA5")
                );

                profilIkonu.setMinSize(42, 42);
                profilIkonu.setMaxSize(42, 42);

                profilIkonu.setStyle(
                        "-fx-background-color: #E1F1F7;" +
                                "-fx-background-radius: 50;"
                );

                HBox hastaKarti = new HBox(
                        12, profilIkonu, bilgiler
                );

                hastaKarti.setAlignment(Pos.CENTER_LEFT);
                hastaKarti.setPadding(new Insets(12));

                hastaKarti.setStyle(
                        "-fx-background-color: #F5F9FC;" +
                                "-fx-background-radius: 10;" +
                                "-fx-border-color: #DCE7EE;" +
                                "-fx-border-radius: 10;"
                );

                setText(null);
                setGraphic(hastaKarti);

            }
        });

        Runnable filtrele = () -> {

            String kelime = arama.getText().trim()
                    .toLowerCase(
                        java.util.Locale.forLanguageTag("tr-TR")
                    );

            List<Hasta> bulunanlar = uygunHastalar.stream()
                    .filter(h -> (
                            h.getAdSoyad() + " " + h.getHastaNo()
                    ).toLowerCase(
                        java.util.Locale.forLanguageTag("tr-TR")
                    ).contains(kelime))
                    .toList();

            liste.getItems().setAll(bulunanlar);
            sonuc.setText(
                    bulunanlar.size() + " uygun hasta bulundu"
            );
        };

        arama.textProperty().addListener(
                (obs, eski, yeni) -> filtrele.run()
        );

        filtrele.run();

        Label baslik = new Label("Yatak atanacak hastayı seçin");
        baslik.setStyle(
                "-fx-font-size: 17px;"
                + "-fx-font-weight: bold;"
                + "-fx-text-fill: #103653;"
        );


        Label secilenHasta = new Label(
                "Henüz hasta seçilmedi."
        );

        secilenHasta.setWrapText(true);
        secilenHasta.setMaxWidth(Double.MAX_VALUE);
        secilenHasta.setPadding(new Insets(12));

        secilenHasta.setStyle(
                "-fx-background-color: #E8F6EF;" +
                        "-fx-background-radius: 10;" +
                        "-fx-text-fill: #16805D;" +
                        "-fx-font-weight: bold;"
        );

        liste.getSelectionModel()
                .selectedItemProperty()
                .addListener((obs, eski, yeni) -> {

                    secilenHasta.setText(
                            yeni == null
                                    ? "Henüz hasta seçilmedi."
                                    : "Seçilen hasta: " + yeni.getAdSoyad()
                                    + " | " + yeni.getHastaNo()
                    );
                });

        VBox icerik = new VBox(
                12, baslik, arama, sonuc, liste, secilenHasta
        );


        icerik.setPadding(new Insets(16));
        dialog.getDialogPane().setContent(icerik);

        var ataButonu = dialog.getDialogPane().lookupButton(ata);

        ataButonu.disableProperty().bind(
                liste.getSelectionModel()
                        .selectedItemProperty().isNull()
        );

        ataButonu.setStyle(
                "-fx-background-color: #103653;"
                + "-fx-text-fill: white;"
                + "-fx-font-weight: bold;"
                + "-fx-background-radius: 8;"
        );

        dialog.setResultConverter(button ->
                button == ata
                        ? liste.getSelectionModel().getSelectedItem()
                        : null
        );

        return dialog.showAndWait()
                .map(Hasta::getHastaNo);
    }



    private String yatakDurumAdi(Hastane.YatakDurumu durum) {

        return switch (durum) {
            case BOS -> "Kullanıma hazır";
            case DOLU -> "Dolu";
            case TEMIZLIKTE -> "Temizlikte";
            case BAKIMDA -> "Bakımda";
        };
    }

    private boolean yatakDurumPenceresi(int yatakNo) {

        Hastane.YatakDurumu durum =
                hastane.getYatakDurumu(yatakNo);

        Alert pencere = new Alert(Alert.AlertType.CONFIRMATION);

        pencere.setTitle("DC MEDICA | Yatak Yönetimi");
        pencere.setHeaderText(
                odaBilgisi(yatakNo) + "\nYatak No: " + yatakNo
        );
        pencere.setContentText(
                "Mevcut durum: " + yatakDurumAdi(durum)
        );

        ButtonType ata = new ButtonType("Hasta Ata");
        ButtonType hazir = new ButtonType("Kullanıma Hazır");
        ButtonType temizlik = new ButtonType("Temizliğe Al");
        ButtonType bakim = new ButtonType("Bakıma Al");

        pencere.getButtonTypes().clear();

        if (durum == Hastane.YatakDurumu.BOS) {
            pencere.getButtonTypes().add(ata);
        } else {
            pencere.getButtonTypes().add(hazir);
        }

        if (durum != Hastane.YatakDurumu.TEMIZLIKTE) {
            pencere.getButtonTypes().add(temizlik);
        }

        if (durum != Hastane.YatakDurumu.BAKIMDA) {
            pencere.getButtonTypes().add(bakim);
        }

        pencere.getButtonTypes().add(ButtonType.CANCEL);

        pencere.getDialogPane().setPrefWidth(600);

        pencere.getDialogPane().setStyle(
                "-fx-background-color: #F2F7FA;" +
                        "-fx-font-size: 13px;"
        );

        Map<ButtonType, String> butonRenkleri = Map.of(
                ata, "#103653",
                hazir, "#16805D",
                temizlik, "#B18B45",
                bakim, "#60788B",
                ButtonType.CANCEL, "#526B7C"
        );

        for (ButtonType tur : pencere.getButtonTypes()) {

            Node dugme = pencere.getDialogPane().lookupButton(tur);

            dugme.setStyle(
                    "-fx-background-color: "
                            + butonRenkleri.get(tur) + ";" +
                            "-fx-text-fill: white;" +
                            "-fx-font-weight: bold;" +
                            "-fx-background-radius: 9;" +
                            "-fx-padding: 10 14;"
            );
        }


        ButtonType secim = pencere.showAndWait()
                .orElse(ButtonType.CANCEL);

        if (secim == ata) {
            return true;
        }

        if (secim == ButtonType.CANCEL) {
            return false;
        }

        try {

            Hastane.YatakDurumu yeniDurum =
                    secim == hazir ? Hastane.YatakDurumu.BOS
                    : secim == temizlik ? Hastane.YatakDurumu.TEMIZLIKTE
                    : Hastane.YatakDurumu.BAKIMDA;

            hastane.yatakDurumuDegistir(yatakNo, yeniDurum);

            yatakDegisikliginiKaydet(
                    "Yatak " + yatakNo + ": "
                    + yatakDurumAdi(yeniDurum)
            );

        } catch (IllegalArgumentException hata) {
            mesajGoster(hata.getMessage(), false);
        }

        return false;
    }

    private void yatakIslemi(int yatakNo) {

        String hastaNo = hastane.yataktakiHasta(yatakNo);

        if (hastaNo == null) {

            if (!yatakDurumPenceresi(yatakNo)) {
                return;
            }

            hastaSecimPenceresi(yatakNo).ifPresent(no -> {
                try {
                    hastane.yatakAta(yatakNo, no.trim());

                    yatakDegisikliginiKaydet(
                            "Hasta yatağa başarıyla atandı."
                    );

                } catch (IllegalArgumentException hata) {
                    mesajGoster(hata.getMessage(), false);
                }
            });

        } else {

            Hasta hasta = hastane.hastaAra(hastaNo);

            Alert pencere = new Alert(Alert.AlertType.CONFIRMATION);

            pencere.setTitle("DC MEDICA | Yatak Detayı");
            pencere.setHeaderText(
                    odaBilgisi(yatakNo) + "\nYatak No: " + yatakNo
            );

            pencere.setContentText(
                    "Hasta: " + (hasta == null
                            ? hastaNo : hasta.getAdSoyad())
                    + "\nHasta No: " + hastaNo
                    + (hasta == null ? "" :
                            "\nYaş: " + hasta.getYas()
                            + "\nKan grubu: " + hasta.getKanGrubu())
                    + "\n\n" + yatisBilgisi(hastaNo)
            );

            ButtonType transfer = new ButtonType("Yatak Transferi");
            ButtonType bosalt = new ButtonType("Yatağı Boşalt");

            pencere.getButtonTypes().setAll(
                    transfer, bosalt, ButtonType.CANCEL
            );
            pencere.setGraphic(null);

            pencere.getDialogPane().setPrefWidth(550);

            pencere.getDialogPane().setStyle(
                    "-fx-background-color: #F8F6F2;" +
                            "-fx-font-size: 14px;"
            );

            Node transferButonu =
                    pencere.getDialogPane().lookupButton(transfer);

            transferButonu.setStyle(
                    "-fx-background-color: #103653;" +
                            "-fx-text-fill: white;" +
                            "-fx-background-radius: 9;" +
                            "-fx-padding: 12 16;" +
                            "-fx-font-weight: bold;"
            );

            Node bosaltButonu =
                    pencere.getDialogPane().lookupButton(bosalt);

            bosaltButonu.setStyle(
                    "-fx-background-color: #B83232;" +
                            "-fx-text-fill: white;" +
                            "-fx-background-radius: 9;" +
                            "-fx-padding: 12 16;" +
                            "-fx-font-weight: bold;"
            );

            Button kapatButonu = (Button)
                    pencere.getDialogPane().lookupButton(ButtonType.CANCEL);

            kapatButonu.setText("Kapat");

            kapatButonu.setStyle(
                    "-fx-background-color: #60788B;" +
                            "-fx-text-fill: white;" +
                            "-fx-background-radius: 9;" +
                            "-fx-padding: 12 16;"
            );

            pencere.showAndWait().ifPresent(cevap -> {

                if (cevap == transfer) {
                    yatakTransferPenceresi(yatakNo);

                } else if (cevap == bosalt) {

                    Alert onay = new Alert(
                            Alert.AlertType.CONFIRMATION
                    );

                    onay.setTitle("Yatak Boşaltma");
                    onay.setHeaderText(
                            "Yatak " + yatakNo + " boşaltılsın mı?"
                    );
                    onay.setContentText(
                            "Hastanın sistemdeki kaydı silinmeyecektir."
                    );

                    if (onay.showAndWait().orElse(ButtonType.CANCEL)
                            == ButtonType.OK) {

                        hastane.yatakBosalt(hastaNo);

                        yatakDegisikliginiKaydet(
                                "Yatak başarıyla boşaltıldı."
                        );
                    }
                }
            });
        }
    }

    private void yatakTransferPenceresi(int mevcutYatak) {

        var uygunYataklar =
                new java.util.LinkedHashMap<String, Integer>();

        for (int i = 1; i <= hastane.getYatakKapasitesi(); i++) {

            if (hastane.getYatakDurumu(i) == Hastane.YatakDurumu.BOS) {

                uygunYataklar.put(
                        odaBilgisi(i) + " | Yatak " + i,
                        i
                );
            }
        }

        if (uygunYataklar.isEmpty()) {

            Alert bilgi = new Alert(
                    Alert.AlertType.INFORMATION
            );

            bilgi.setHeaderText("Boş yatak bulunamadı.");
            bilgi.showAndWait();
            return;
        }


        Dialog<String> dialog = new Dialog<>();

        dialog.setTitle("DC MEDICA | Hasta Transferi");
        dialog.setHeaderText(
                "Hasta: " + birimHastaAdi(mevcutYatak)
        );

        dialog.getDialogPane().setPrefWidth(620);
        dialog.getDialogPane().setStyle(
                "-fx-background-color: #F2F7FA;"
        );

        ButtonType onay = new ButtonType(
                "Transferi Onayla",
                ButtonBar.ButtonData.OK_DONE
        );

        dialog.getDialogPane().getButtonTypes().addAll(
                onay, ButtonType.CANCEL
        );

        Label mevcut = new Label(
                "Mevcut Yatak: " + mevcutYatak + "\n"
                        + odaBilgisi(mevcutYatak)
        );

        mevcut.setWrapText(true);
        mevcut.setMaxWidth(Double.MAX_VALUE);
        mevcut.setPadding(new Insets(14));

        mevcut.setStyle(
                "-fx-background-color: #E1EDF5;" +
                        "-fx-background-radius: 10;" +
                        "-fx-font-weight: bold;" +
                        "-fx-text-fill: #103653;"
        );

        Label hedef = new Label("Henüz hedef yatak seçilmedi.");

        hedef.setWrapText(true);
        hedef.setMaxWidth(Double.MAX_VALUE);
        hedef.setPadding(new Insets(14));

        hedef.setStyle(
                "-fx-background-color: #E8F6EF;" +
                        "-fx-background-radius: 10;" +
                        "-fx-text-fill: #16805D;" +
                        "-fx-font-weight: bold;"
        );

        TextField arama = new TextField();

        arama.setPromptText("Kat, oda veya yatak numarası ara...");
        arama.setPrefHeight(42);

        ListView<String> liste = new ListView<>();

        liste.setPrefHeight(280);
        liste.getItems().setAll(uygunYataklar.keySet());

        liste.setPlaceholder(
                new Label("Aramaya uygun boş yatak bulunamadı.")
        );

        arama.textProperty().addListener((obs, eski, yeni) -> {

            String kelime = yeni.toLowerCase(
                    java.util.Locale.forLanguageTag("tr-TR")
            ).trim();

            liste.getSelectionModel().clearSelection();

            liste.getItems().setAll(
                    uygunYataklar.keySet().stream()
                            .filter(y -> y.toLowerCase(
                                    java.util.Locale.forLanguageTag("tr-TR")
                            ).contains(kelime))
                            .toList()
            );
        });

        liste.getSelectionModel()
                .selectedItemProperty()
                .addListener((obs, eski, yeni) -> {

                    hedef.setText(
                            yeni == null
                                    ? "Henüz hedef yatak seçilmedi."
                                    : "Hedef Yatak: " + yeni
                    );
                });

        VBox icerik = new VBox(
                12, mevcut, arama, liste, hedef
        );

        icerik.setPadding(new Insets(16));

        dialog.getDialogPane().setContent(icerik);

        var onayButonu = dialog.getDialogPane().lookupButton(onay);

        onayButonu.disableProperty().bind(
                liste.getSelectionModel()
                        .selectedItemProperty().isNull()
        );

        onayButonu.setStyle(
                "-fx-background-color: #103653;" +
                        "-fx-text-fill: white;" +
                        "-fx-font-weight: bold;" +
                        "-fx-background-radius: 9;" +
                        "-fx-padding: 10 15;"
        );

        dialog.setResultConverter(button ->
                button == onay
                        ? liste.getSelectionModel().getSelectedItem()
                        : null
        );


        dialog.showAndWait().ifPresent(secim -> {

            try {
                int hedefYatak = uygunYataklar.get(secim);

                hastane.yatakTransferEt(
                        mevcutYatak, hedefYatak
                );

                yatakDegisikliginiKaydet(
                        "Hasta " + mevcutYatak
                        + " numaralı yataktan "
                        + hedefYatak
                        + " numaralı yatağa transfer edildi."
                );

            } catch (IllegalArgumentException hata) {
                mesajGoster(hata.getMessage(), false);
            }
        });
    }

    private void yatakDegisikliginiKaydet(String basariMesaji) {

        try {
            dosyaYonetimi.kaydet(hastane);

            yataklariYenile();
            raporYenileme.run();

            mesajGoster(basariMesaji, true);

        } catch (IOException hata) {

            yataklariYenile();

            mesajGoster(
                    "Yatak değişti ancak dosyaya kaydedilemedi: "
                            + hata.getMessage(),
                    false
            );
        }
    }


    private ColumnConstraints sutun(double yuzde) {
        ColumnConstraints c = new ColumnConstraints();
        c.setPercentWidth(yuzde);
        c.setMinWidth(0);
        c.setHgrow(Priority.ALWAYS);
        c.setFillWidth(true);
        return c;
    }

    private RowConstraints satir(double yuzde) {
        RowConstraints r = new RowConstraints();
        r.setPercentHeight(yuzde);
        r.setVgrow(Priority.ALWAYS);
        r.setFillHeight(true);
        return r;
    }

    private void ikiPanel(GridPane alan, Region sol, Region sag,
                         double solYuzde, boolean genis) {
        alan.getChildren().clear();
        alan.getColumnConstraints().clear();
        alan.setHgap(14);
        alan.setVgap(14);
        alan.getColumnConstraints().add(sutun(genis ? solYuzde : 100));
        if (genis) alan.getColumnConstraints().add(sutun(100 - solYuzde));
        alan.add(sol, 0, 0);
        alan.add(sag, genis ? 1 : 0, genis ? 0 : 1);
        GridPane.setFillWidth(sol, true);
        GridPane.setFillWidth(sag, true);
        GridPane.setFillHeight(sol, true);
        GridPane.setFillHeight(sag, true);
    }

    // Mevcut hastane görselini kullanır; dosya yoksa lacivert zemin kalır.

    private StackPane ustBanner() {

        StackPane banner = new StackPane();
        banner.setMinWidth(0);
        banner.setMinHeight(185);
        banner.setPrefHeight(210);
        banner.setMaxHeight(220);

        banner.setStyle(
                "-fx-background-color: #06364C;" +
                        "-fx-background-radius: 18;"
        );

        Rectangle clip = new Rectangle();
        clip.setArcWidth(30);
        clip.setArcHeight(30);
        clip.widthProperty().bind(banner.widthProperty());
        clip.heightProperty().bind(banner.heightProperty());
        banner.setClip(clip);

        HBox tasarim = new HBox();
        tasarim.setFillHeight(true);

        VBox sol = new VBox(13);
        sol.setAlignment(Pos.CENTER_LEFT);
        sol.setPadding(new Insets(24, 20, 24, 30));
        sol.setStyle("-fx-background-color: #06364C;");

        Label kurum = hastaneBasligi;
        kurum.setStyle(
                "-fx-font-size: 14px;" +
                        "-fx-font-weight: bold;" +
                        "-fx-text-fill: #8FD7E5;"
        );

        Label baslik = new Label("Hastane Yönetimi");
        baslik.setWrapText(true);
        baslik.setStyle(
                "-fx-font-size: 31px;" +
                        "-fx-font-weight: bold;" +
                        "-fx-text-fill: white;"
        );

        Label aciklama = new Label(
                "Kurum, servis ve yatak yönetimi"
        );
        aciklama.setWrapText(true);
        aciklama.setStyle(
                "-fx-font-size: 14px;" +
                        "-fx-text-fill: #D6EBF4;"
        );

        sol.getChildren().addAll(kurum, baslik, aciklama);

        StackPane sag = new StackPane();
        sag.setMinWidth(0);
        sag.setStyle("-fx-background-color: #0B526E;");

        var url = getClass().getResource("/images/hastane.png");

        if (url != null) {
            Image image = new Image(url.toExternalForm());

            if (!image.isError() && image.getWidth() > 0) {

                ImageView gorsel = new ImageView(image);
                gorsel.setManaged(false);
                gorsel.setSmooth(true);

                Runnable kirp = () -> {
                    double w = sag.getWidth();
                    double h = sag.getHeight();

                    if (w <= 0 || h <= 0) return;

                    double iw = image.getWidth();
                    double ih = image.getHeight();

                    double oran = Math.max(w / iw, h / ih);
                    double sw = w / oran;
                    double sh = h / oran;

                    gorsel.setViewport(new Rectangle2D(
                            (iw - sw) / 2,
                            (ih - sh) / 2,
                            sw, sh
                    ));

                    gorsel.setFitWidth(w);
                    gorsel.setFitHeight(h);
                    gorsel.relocate(0, 0);
                };

                sag.widthProperty().addListener((o,a,b) -> kirp.run());
                sag.heightProperty().addListener((o,a,b) -> kirp.run());

                sag.getChildren().add(gorsel);
                kirp.run();
            }
        }

        HBox.setHgrow(sol, Priority.SOMETIMES);
        HBox.setHgrow(sag, Priority.ALWAYS);

        sol.prefWidthProperty().bind(banner.widthProperty().multiply(0.39));
        sag.prefWidthProperty().bind(banner.widthProperty().multiply(0.61));

        tasarim.getChildren().addAll(sol, sag);
        banner.getChildren().add(tasarim);

        return banner;
    }


    private void istatistikYerlesimi(
            GridPane alan, List<HBox> kartlar) {

        int sutunSayisi = getWidth() <= 0 || getWidth() >= 920
                ? 4 : getWidth() >= 480 ? 2 : 1;

        if (alan.getColumnConstraints().size() == sutunSayisi
                && !alan.getChildren().isEmpty()) {
            return;
        }

        alan.getChildren().clear();
        alan.getColumnConstraints().clear();

        for (int i = 0; i < sutunSayisi; i++) {
            alan.getColumnConstraints().add(
                    sutun(100.0 / sutunSayisi)
            );
        }

        for (int i = 0; i < kartlar.size(); i++) {
            alan.add(kartlar.get(i),
                    i % sutunSayisi, i / sutunSayisi);
        }
    }


    private HBox istatistikKarti(
            String baslik, Label deger, String ikon, String renk) {

        Label etiket = new Label(baslik);
        etiket.setWrapText(true);
        etiket.setStyle(
                "-fx-font-size: 14px;" +
                        "-fx-text-fill: #557283;"
        );
        deger.setWrapText(true);
        deger.setStyle(
                "-fx-font-size: 32px;" +
                        "-fx-font-weight: bold;" +
                        "-fx-text-fill: #06364C;"
        );

        StackPane ikonAlani = new StackPane(
                ikonCiz(ikon, renk)
        );

        ikonAlani.setMinSize(44, 44);
        ikonAlani.setPrefSize(44, 44);
        ikonAlani.setMaxSize(44, 44);

        ikonAlani.setStyle(
                "-fx-background-color: " + renk + "18;" +
                        "-fx-background-radius: 50;"
        );

        VBox icerik = new VBox(4, ZeynepGorselEfektler.sayac(deger), etiket);
        icerik.setMinWidth(0);
        icerik.setAlignment(Pos.CENTER_LEFT);

        Region bosluk = new Region();
        HBox.setHgrow(bosluk, Priority.ALWAYS);

        HBox kart = new HBox(
                10, icerik, bosluk, ikonAlani
        );

        kart.setAlignment(Pos.CENTER_LEFT);
        kart.setMinWidth(0);
        kart.setMinHeight(110);
        kart.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);

        kart.setStyle(
                "-fx-background-color: white;" +
                        "-fx-background-radius: 14;" +
                        "-fx-border-color: " + renk + " #E2E9E8 #E2E9E8 #E2E9E8;" +
                        "-fx-border-width: 3 1 1 1;" +
                        "-fx-border-radius: 14;" +
                        "-fx-padding: 16;" +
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
        kart.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);
    }
    private HBox bolumBasligi(String metin, String ikon) {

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
    // Hastane bilgileri formu ve eski güncelleme işlevi.
    private VBox hastaneBilgileriKarti() {
        VBox kart = new VBox(10);
        kartTasarimi(kart);
        GridPane form = new GridPane();
        form.setHgap(12);
        form.setVgap(8);
        form.getColumnConstraints().addAll(sutun(33), sutun(67));
        formSatiri(form, 0, "Hastane Adı", adAlani);
        formSatiri(form, 1, "Telefon", telefonAlani);
        formSatiri(form, 2, "Adres", adresAlani);
        formSatiri(form, 3, "Yatak Kapasitesi", kapasiteAlani);
        Button guncelle = buton("Bilgileri Güncelle");
        guncelle.setGraphic(ikonCiz("edit", "#FFFFFF"));

        guncelle.setMaxWidth(Double.MAX_VALUE);
        guncelle.setPrefHeight(42);

        guncelle.setStyle(
                "-fx-background-color: #087FA5;" +
                        "-fx-text-fill: white;" +
                        "-fx-background-radius: 10;" +
                        "-fx-font-weight: bold;" +
                        "-fx-cursor: hand;"
        );

        guncelle.setOnAction(e -> {
            try {
                formuUygula();
                bilgileriYenile();
                raporYenileme.run();
                mesajGoster("Hastane bilgileri güncellendi. Kalıcı kayıt için Verileri Kaydet düğmesini kullanın.", true);
            } catch (IllegalArgumentException hata) {
                mesajGoster(hata.getMessage(), false);
            }
        });
        kart.getChildren().addAll(bolumBasligi("Hastane Bilgileri", "info"), form, guncelle);
        return kart;
    }


    private void formSatiri(
            GridPane form, int satir,
            String baslik, TextField alan) {

        Label etiket = new Label(baslik);

        etiket.setWrapText(true);
        etiket.setLabelFor(alan);
        etiket.setMaxWidth(Double.MAX_VALUE);

        etiket.setStyle(
                "-fx-font-size: 13px;" +
                        "-fx-font-weight: bold;" +
                        "-fx-text-fill: #31556B;"
        );

        alan.setMaxWidth(Double.MAX_VALUE);
        alan.setMinWidth(0);
        alan.setPrefHeight(42);

        alan.setStyle(
                "-fx-background-color: #F5F9FC;" +
                        "-fx-background-radius: 10;" +
                        "-fx-border-color: #DCE7EE;" +
                        "-fx-border-radius: 10;" +
                        "-fx-font-size: 13px;" +
                        "-fx-padding: 10 12;"
        );

        form.add(etiket, 0, satir);
        form.add(alan, 1, satir);
    }


    private VBox dosyaIslemleriKarti() {
        VBox kart = new VBox(10);
        kartTasarimi(kart);
        Button kaydet = buton("Kaydet");
        Button yukle = ikincilButon("Yükle");
        Button yedekle = ikincilButon("Yedekle");
        kaydet.setOnAction(e -> verileriKaydet());
        yukle.setOnAction(e -> verileriYukle());
        yedekle.setOnAction(e -> yedekOlustur());
        sonKayit.setWrapText(true);
        sonKayit.setStyle("-fx-text-fill: #103653; -fx-font-weight: bold; -fx-font-size: 12px;");
        HBox zaman = new HBox(9, ikonCiz("clock", ALTIN), sonKayit);
        zaman.setAlignment(Pos.CENTER_LEFT);
        Label dosya = etiket("Dosya: " + dosyaYonetimi.getDosyaYolu().getFileName(), "subtitle");
        dosya.setWrapText(true);
        dosya.setStyle("-fx-font-size: 12px; -fx-text-fill: #60788B;");
        kart.getChildren().addAll(
                bolumBasligi("Veri ve Yedekleme", "database"),
                islemSatiri("save", "Verileri Kaydet", "Güncel kayıtları dosyaya yaz.", kaydet),
                new Separator(),
                islemSatiri("upload", "Verileri Yükle", "Son kaydedilen verileri aç.", yukle),
                new Separator(),
                islemSatiri("database", "Yedek Oluştur", "Son kayıt dosyasını yedekle.", yedekle),
                new Separator(), zaman, dosya
        );
        return kart;
    }


    private HBox islemSatiri(
            String ikon, String baslik,
            String aciklama, Button button) {

        Label ad = new Label(baslik);
        ad.setWrapText(true);

        ad.setStyle(
                "-fx-font-size: 14px;" +
                        "-fx-font-weight: bold;" +
                        "-fx-text-fill: #103653;"
        );

        Label alt = new Label(aciklama);

        alt.setWrapText(true);
        alt.setStyle(
                "-fx-font-size: 12px;" +
                        "-fx-text-fill: #60788B;"
        );

        VBox metin = new VBox(5, ad, alt);

        metin.setMinWidth(0);
        metin.setAlignment(Pos.CENTER_LEFT);

        HBox.setHgrow(metin, Priority.ALWAYS);

        button.setMinWidth(85);
        button.setMaxWidth(100);
        button.setPrefHeight(36);

        HBox satir = new HBox(
                12, ikonKutu(ikon, false), metin, button
        );

        satir.setAlignment(Pos.CENTER_LEFT);
        satir.setPadding(new Insets(12));

        satir.setStyle(
                "-fx-background-color: #F5F9FC;" +
                        "-fx-background-radius: 12;" +
                        "-fx-border-color: #E4EDF3;" +
                        "-fx-border-radius: 12;"
        );

        return satir;
    }


    private Button ikincilButon(String metin) {
        Button b = buton(metin);
        b.setStyle("-fx-background-color: white; -fx-border-color: #B18B45;"
                + "-fx-border-radius: 9; -fx-background-radius: 9; -fx-text-fill: #79591C;"
                + "-fx-padding: 9 13; -fx-font-weight: bold; -fx-cursor: hand;");
        return b;
    }

    private VBox islemGecmisiKarti() {
        VBox kart = new VBox(10);
        kartTasarimi(kart);
        islemGecmisi.setPrefHeight(176);
        islemGecmisi.setPlaceholder(new Label("Henüz işlem yapılmadı."));
        islemGecmisi.setStyle("-fx-background-color: white; -fx-border-color: transparent;");
        islemGecmisi.setCellFactory(liste -> new ListCell<String>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                setText(null);
                setPadding(new Insets(5, 8, 5, 8));
                if (empty || item == null) {
                    setGraphic(null);
                    setStyle("-fx-background-color: transparent;");
                    return;
                }
                String[] parca = item.split(" — ", 2);
                Label saat = new Label(parca[0]);
                saat.setMinWidth(76);
                saat.setAlignment(Pos.CENTER);
                saat.setStyle("-fx-background-color: #F3EAD7; -fx-background-radius: 12;"
                        + "-fx-padding: 5 9; -fx-text-fill: #79591C; -fx-font-weight: bold;");
                Label mesaj = new Label(parca.length == 2 ? parca[1] : item);
                mesaj.setWrapText(true);
                mesaj.setMinWidth(0);
                mesaj.setStyle("-fx-text-fill: #103653;");
                HBox.setHgrow(mesaj, Priority.ALWAYS);
                javafx.scene.shape.Circle nokta = new javafx.scene.shape.Circle(4, Color.web(ALTIN));
                HBox h = new HBox(14, nokta, saat, mesaj);
                h.setAlignment(Pos.CENTER_LEFT);
                setGraphic(h);
                setStyle("-fx-background-color: " + (isSelected() ? "#EAF4F9" : "#FFFFFF")
                        + "; -fx-border-color: #EEF3F6; -fx-border-width: 0 0 1 0;");
            }
        });
        kart.getChildren().addAll(bolumBasligi("İşlem Geçmişi", "clock"), islemGecmisi);
        return kart;
    }

    // Harici ikon kütüphanesi gerekmez; küçük çizgisel ikonlar JavaFX Canvas ile çizilir.
    private StackPane ikonKutu(String tur, boolean altin) {
        StackPane kutu = new StackPane(ikonCiz(tur, altin ? ALTIN : LACIVERT));
        kutu.setMinSize(42, 42);
        kutu.setPrefSize(42, 42);
        kutu.setMaxSize(42, 42);
        kutu.setStyle("-fx-background-color: " + (altin ? "#F6EEDC" : "#EAF4F9")
                + "; -fx-background-radius: 10;");
        return kutu;
    }

    private Canvas ikonCiz(String tur, String renk) {
        Canvas canvas = new Canvas(25, 25);
        GraphicsContext g = canvas.getGraphicsContext2D();
        g.setStroke(Color.web(renk));
        g.setLineWidth(1.8);
        g.setLineCap(javafx.scene.shape.StrokeLineCap.ROUND);
        g.setLineJoin(javafx.scene.shape.StrokeLineJoin.ROUND);
        switch (tur) {
            case "users" -> {
                g.strokeOval(7,3,8,8); g.strokeArc(3,12,16,13,0,180, javafx.scene.shape.ArcType.OPEN);
                g.strokeArc(16,5,6,7,-80,200, javafx.scene.shape.ArcType.OPEN);
                g.strokeArc(17,13,7,12,-10,100, javafx.scene.shape.ArcType.OPEN);
            }
            case "bed" -> {
                g.strokeLine(3,5,3,21); g.strokeLine(22,12,22,21);
                g.strokeLine(3,17,22,17); g.strokeRoundRect(6,8,7,6,2,2);
                g.strokeRoundRect(13,10,9,7,2,2);
            }
            case "clipboard" -> {
                g.strokeRoundRect(5,5,16,17,3,3); g.strokeRoundRect(9,2,8,5,2,2);
                g.strokeLine(9,14,12,17); g.strokeLine(12,17,17,11);
            }
            case "database" -> {
                g.strokeOval(4,3,17,7); g.strokeLine(4,6.5,4,19);
                g.strokeLine(21,6.5,21,19);
                g.strokeArc(4,10,17,7,180,180,javafx.scene.shape.ArcType.OPEN);
                g.strokeArc(4,15.5,17,7,180,180,javafx.scene.shape.ArcType.OPEN);
            }
            case "save" -> {
                g.strokeRoundRect(4,3,17,19,3,3);
                g.strokeRect(8,3,9,7); g.strokeRect(8,15,9,7);
            }
            case "upload" -> {
                g.strokeLine(12.5,3,12.5,16); g.strokeLine(7,9,12.5,3);
                g.strokeLine(18,9,12.5,3); g.strokeLine(4,15,4,21);
                g.strokeLine(4,21,21,21); g.strokeLine(21,21,21,15);
            }
            case "clock" -> {
                g.strokeOval(3,3,19,19); g.strokeLine(12.5,7,12.5,13);
                g.strokeLine(12.5,13,17,15);
            }
            case "edit" -> {
                g.strokePolygon(new double[]{4,7,19,22,10},new double[]{21,15,3,6,18},5);
                g.strokeLine(16,6,19,9);
            }
            case "info" -> {
                g.strokeOval(3,3,19,19); g.strokeLine(12.5,11,12.5,17);
                g.strokeOval(12,7,1,1);
            }
            default -> {
                g.strokeRect(4,9,5,13); g.strokeRect(9,3,9,19);
                g.strokeRect(18,12,4,10); g.strokeLine(12,7,15,7);
                g.strokeLine(13.5,5.5,13.5,8.5);
                g.strokeLine(12,12,15,12); g.strokeLine(12,16,15,16);
            }
        }
        return canvas;
    }

    // Form bilgilerini nesneye aktar
    private void formuUygula() {

        int kapasite;

        try {

            kapasite = Integer.parseInt(
                    kapasiteAlani.getText().trim()
            );

        } catch (NumberFormatException e) {

            throw new IllegalArgumentException(
                    "Yatak kapasitesi sayı olmalıdır."
            );
        }

        if (kapasite < 0) {

            throw new IllegalArgumentException(
                    "Yatak kapasitesi negatif olamaz."
            );
        }

        hastane.bilgiGuncelle(
                adAlani.getText().trim(),
                adresAlani.getText().trim(),
                telefonAlani.getText().trim(),
                kapasite
        );
    }

    // Verileri kaydet
    private void verileriKaydet() {

        try {

            formuUygula();

            dosyaYonetimi.kaydet(hastane);

            bilgileriYenile();
            raporYenileme.run();

            mesajGoster(
                    "Veriler başarıyla kaydedildi.", true
            );

        } catch (IOException | IllegalArgumentException e) {

            mesajGoster(
                    "Kayıt hatası: " + e.getMessage(), false
            );
        }
    }

    // Verileri yukle
    private void verileriYukle() {

        Alert onay = new Alert(
                Alert.AlertType.CONFIRMATION
        );

        onay.setTitle("Verileri Yükle");

        onay.setHeaderText(
                "Mevcut bilgiler kayıtlı verilerle değiştirilecek."
        );

        onay.setContentText(
                "Devam etmek istiyor musunuz?"
        );

        if (onay.showAndWait().orElse(ButtonType.CANCEL)
                != ButtonType.OK) {

            return;
        }

        try {

            Hastane yuklenen = dosyaYonetimi.yukle();

            hastane.verileriAktar(yuklenen);

            bilgileriYenile();
            raporYenileme.run();

            mesajGoster(
                    "Veriler başarıyla yüklendi.", true
            );

        } catch (IOException | IllegalArgumentException e) {

            mesajGoster(
                    "Yükleme hatası: " + e.getMessage(), false
            );
        }
    }

    // Yedek olustur
    private void yedekOlustur() {

        try {

            var yedek = dosyaYonetimi.yedekOlustur();

            mesajGoster(
                    "Son kayıt yedeklendi: " + yedek.getFileName(),
                    true
            );

        } catch (IOException e) {

            mesajGoster(
                    "Yedekleme hatası: " + e.getMessage(), false
            );
        }
    }

    // Ekrandaki bilgileri yenile
    public void bilgileriYenile() {

        adAlani.setText(hastane.getHastaneAdi());
        adresAlani.setText(hastane.getAdres());
        telefonAlani.setText(hastane.getTelefon());

        kapasiteAlani.setText(
                String.valueOf(hastane.getYatakKapasitesi())
        );

        hastaneBasligi.setText(hastane.getHastaneAdi());

        hastaSayisi.setText(
                String.valueOf(hastane.getToplamHastaSayisi())
        );

        yatakSayisi.setText(
                String.valueOf(hastane.getYatakKapasitesi())
        );

        dosyaDurumu.setText(
                dosyaYonetimi.dosyaVarMi()
                        ? "Mevcut" : "Kayıt yok"
        );

        LocalDate bugun = LocalDate.now();
        long bugunEklenen = hastane.getHastalar().stream()
                .filter(hasta -> hasta.getKayitTarihi() != null
                        && hasta.getKayitTarihi().toLocalDate().equals(bugun))
                .count();
        bugunkuKayit.setText(String.valueOf(bugunEklenen));
        dosyaDurumu.setStyle("-fx-font-size: 28px; -fx-font-weight: bold; -fx-text-fill: "
                + (dosyaYonetimi.dosyaVarMi() ? "#16805D" : "#A06B22") + ";");
        sonKayitGuncelle();
        yataklariYenile();
    }

    private void sonKayitGuncelle() {
        try {
            if (!dosyaYonetimi.dosyaVarMi()) {
                sonKayit.setText("Son dosya değişikliği: kayıt yok");
                return;
            }
            var zaman = Files.getLastModifiedTime(dosyaYonetimi.getDosyaYolu())
                    .toInstant().atZone(ZoneId.systemDefault());
            sonKayit.setText("Son dosya değişikliği: " + zaman.format(
                    DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm")));
        } catch (IOException e) {
            sonKayit.setText("Son dosya değişikliği: okunamadı");
        }
    }

    // Islem mesajlari
    private void mesajGoster(String mesaj, boolean basarili) {

        durumMesaji.setText(mesaj);
        durumMesaji.setVisible(true);
        durumMesaji.setManaged(true);
        durumMesaji.setStyle(basarili
                ? "-fx-text-fill: #16805D; -fx-background-color: #E7F5EF; -fx-padding: 12; -fx-background-radius: 10;"
                : "-fx-text-fill: #C62940; -fx-background-color: #FFF0F1; -fx-padding: 12; -fx-background-radius: 10;"
        );

        String saat = LocalTime.now().format(
                DateTimeFormatter.ofPattern("HH:mm:ss")
        );

        islemGecmisi.getItems().add(
                0, saat + " — " + mesaj
        );
    }

    private Label etiket(String metin, String stil) {

        Label label = new Label(metin);

        label.getStyleClass().add(stil);

        return label;
    }

    private Label kartBasligi(String metin) {

        Label label = new Label(metin);

        label.setStyle(
                "-fx-font-size: 20px;"
                        + "-fx-font-weight: bold;"
                        + "-fx-text-fill: #103653;"
        );

        return label;
    }

    private Button buton(String metin) {

        Button button = new Button(metin);

        button.getStyleClass().add("primary-button");
        button.setStyle("-fx-background-color: #103653; -fx-text-fill: white;"
                + "-fx-font-weight: bold; -fx-background-radius: 9; -fx-padding: 9 14;"
                + "-fx-cursor: hand;");
        button.setMaxWidth(Double.MAX_VALUE);
        button.setWrapText(true);

        return button;
    }
}
