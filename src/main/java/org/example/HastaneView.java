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
    // Kat filtreleme
    private final ComboBox<String> katSecimi = new ComboBox<>();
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
        setStyle("-fx-background-color: #F2F7FA;");

        ekranOlustur();
        bilgileriYenile();
    }

    private static final String LACIVERT = "#103653";
    private static final String ALTIN = "#B18B45";

    private void ekranOlustur() {
        Label baslik = etiket("Hastane Yönetimi", "page-title");
        Label aciklama = etiket("Kurum bilgileri ve veri işlemleri", "subtitle");
        VBox baslikMetni = new VBox(3, baslik, aciklama);
        HBox baslikAlani = new HBox(14, ikonKutu("hospital", true), baslikMetni);
        baslikAlani.setAlignment(Pos.CENTER_LEFT);

        StackPane banner = ustBanner();
        GridPane istatistikler = new GridPane();
        istatistikler.setHgap(12);
        istatistikler.setVgap(12);
        istatistikler.getColumnConstraints().addAll(sutun(50), sutun(50));
        istatistikler.getRowConstraints().addAll(satir(50), satir(50));
        istatistikler.add(istatistikKarti("Toplam Hasta", hastaSayisi, "users", LACIVERT), 0, 0);
        istatistikler.add(istatistikKarti("Yatak Kapasitesi", yatakSayisi, "bed", LACIVERT), 1, 0);
        istatistikler.add(istatistikKarti("Bugünkü Kayıt", bugunkuKayit, "clipboard", LACIVERT), 0, 1);
        istatistikler.add(istatistikKarti("Veri Durumu", dosyaDurumu, "database", LACIVERT), 1, 1);
        istatistikler.setMinHeight(190);

        GridPane ustAlan = new GridPane();
        GridPane yonetimAlani = new GridPane();
        VBox bilgiler = hastaneBilgileriKarti();
        VBox veri = dosyaIslemleriKarti();

        // Pencere daraldığında kartlar alt alta geçer.
        ikiPanel(ustAlan, banner, istatistikler, 53, true);
        ikiPanel(yonetimAlani, bilgiler, veri, 54, true);
        widthProperty().addListener((obs, eski, yeni) -> {
            boolean eskiGenis = eski.doubleValue() >= 820;
            boolean yeniGenis = yeni.doubleValue() >= 820;
            if (eski.doubleValue() == 0 || eskiGenis != yeniGenis) {
                ikiPanel(ustAlan, banner, istatistikler, 53, yeniGenis);
                ikiPanel(yonetimAlani, bilgiler, veri, 54, yeniGenis);
            }
        });

        VBox gecmisKarti = islemGecmisiKarti();
        durumMesaji.setWrapText(true);
        durumMesaji.setMaxWidth(Double.MAX_VALUE);
        durumMesaji.setVisible(false);
        durumMesaji.setManaged(false);

        getChildren().addAll(
                baslikAlani,
                ustAlan,
                yonetimAlani,
                birimYonetimiKarti(),
                yatakYonetimiKarti(),
                durumMesaji,
                gecmisKarti
        );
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

        String[] birimler = {
                "Genel Servis",
                "Dahiliye",
                "Cerrahi Servis",
                "Özel Hasta Odaları"
        };

        String[] aciklamalar = {
                "1. Kat | Genel hasta bakım hizmetleri",
                "2. Kat | Dahiliye ve iç hastalıkları",
                "3. Kat | Cerrahi hasta hizmetleri",
                "4. Kat | Özel hasta odaları"
        };

        birimListesi.getChildren().clear();

        for (int kat = 1; kat <= 4; kat++) {
            final int secilenKat = kat;

            int baslangic = (kat - 1) * 50 + 1;
            int bitis = Math.min(
                    kat * 50,
                    hastane.getYatakKapasitesi()
            );

            if (baslangic > bitis) {
                continue;
            }

            int toplam = bitis - baslangic + 1;
            int dolu = 0;

            for (int i = baslangic; i <= bitis; i++) {
                if (hastane.yataktakiHasta(i) != null) {
                    dolu++;
                }
            }

            int bos = toplam - dolu;

            double oran = toplam == 0
                    ? 0 : dolu * 100.0 / toplam;

            VBox birimKart = new VBox(10);
            birimKart.setPrefWidth(290);
            birimKart.setMinWidth(260);
            birimKart.setMaxWidth(310);
            birimKart.setPadding(new Insets(16));

            birimKart.setStyle(
                    "-fx-background-color: white;"
                            + "-fx-background-radius: 13;"
                            + "-fx-border-color: #DCE7EE;"
                            + "-fx-border-radius: 13;"
            );

            Label isim = new Label(birimler[kat - 1]);
            isim.setStyle(
                    "-fx-font-size: 16px;"
                            + "-fx-font-weight: bold;"
                            + "-fx-text-fill: #103653;"
            );

            Label detay = new Label(aciklamalar[kat - 1]);
            detay.setWrapText(true);
            detay.setStyle(
                    "-fx-font-size: 11px;"
                            + "-fx-text-fill: #60788B;"
            );

            Label kapasite = new Label(
                    "Toplam yatak: " + toplam
            );

            Label doluBilgi = new Label(
                    "Dolu yatak: " + dolu
            );

            Label bosBilgi = new Label(
                    "Boş yatak: " + bos
            );

            Label doluluk = new Label(
                    String.format(
                            java.util.Locale.forLanguageTag("tr-TR"),
                            "Doluluk: %%%.1f",
                            oran
                    )
            );

            for (Label bilgi : List.of(
                    kapasite, doluBilgi, bosBilgi, doluluk
            )) {
                bilgi.setStyle(
                        "-fx-font-size: 12px;"
                                + "-fx-text-fill: #31556B;"
                );
            }

            ProgressBar ilerleme = new ProgressBar(oran / 100.0);
            ilerleme.setPrefHeight(10);
            ilerleme.setMaxWidth(Double.MAX_VALUE);
            ilerleme.setStyle("-fx-accent: #B18B45;");
            ilerleme.setMaxWidth(Double.MAX_VALUE);

            birimKart.getChildren().addAll(
                    isim,
                    detay,
                    new Separator(),
                    kapasite,
                    doluBilgi,
                    bosBilgi,
                    ilerleme,
                    doluluk
            );
            final int secilenBirim = secilenKat - 1;
            final int doluYatak = dolu;
            birimKart.setOnMouseClicked(e -> {

                StringBuilder hastaBilgileri = new StringBuilder();

                for (int yatakNo = baslangic;
                     yatakNo <= bitis;
                     yatakNo++) {

                    String hastaNo = hastane.yataktakiHasta(yatakNo);

                    if (hastaNo != null) {
                        hastaBilgileri.append(
                                        "Yatak ").append(yatakNo)
                                .append(" : ").append(hastaNo)
                                .append("\n");
                    }
                }

                Alert detayPenceresi = new Alert(Alert.AlertType.INFORMATION);

                detayPenceresi.setTitle("Birim Detayları");
                detayPenceresi.setHeaderText(birimler[secilenBirim]);

                detayPenceresi.setContentText(
                        aciklamalar[secilenBirim]
                                + "\n\nToplam yatak: " + toplam
                                + "\nDolu yatak: " + doluYatak
                                + "\nBoş yatak: " + bos
                                + "\nDoluluk: %" + String.format(
                                java.util.Locale.forLanguageTag("tr-TR"),
                                "%.1f", oran)
                                + "\n\nHasta Listesi:\n"
                                + (hastaBilgileri.length() == 0
                                ? "Bu birimde kayıtlı hasta bulunmuyor."
                                : hastaBilgileri.toString())
                );

                detayPenceresi.showAndWait();
            });

            birimKart.setStyle(
                    "-fx-background-color: white;"
                            + "-fx-background-radius: 13;"
                            + "-fx-border-color: #DCE7EE;"
                            + "-fx-border-radius: 13;"
                            + "-fx-cursor: hand;"
            );
            birimListesi.getChildren().add(birimKart);
        }

        kart.getChildren().addAll(
                bolumBasligi("Hastane Birimleri", "hospital"),
                aciklama,
                birimListesi
        );

        return kart;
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
        katSecimi.getItems().setAll(
                "Tüm Katlar",
                "1. Kat",
                "2. Kat",
                "3. Kat",
                "4. Kat"
        );

        katSecimi.setValue("Tüm Katlar");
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
                "Yeşil: Boş yatak     Kırmızı: Dolu yatak"
        );
        bilgi.setStyle(
                "-fx-text-fill: #60788B; -fx-font-size: 12px;"
        );

        ScrollPane kaydirma = new ScrollPane(yatakIzgarasi);
        kaydirma.setFitToWidth(true);
        kaydirma.setPrefViewportHeight(260);

        kart.getChildren().addAll(
                bolumBasligi("Yatak ve Oda Yönetimi", "bed"),
                aciklama,
                katSecimi,
                istatistik,
                bilgi,
                kaydirma
        );

        return kart;
    }

    private VBox yatakIstatistikKutusu(
            String baslik, Label deger, String renk) {

        Label isim = new Label(baslik);
        isim.setStyle(
                "-fx-font-size: 12px;"
                        + "-fx-text-fill: #60788B;"
        );

        deger.setStyle(
                "-fx-font-size: 23px;"
                        + "-fx-font-weight: bold;"
                        + "-fx-text-fill: " + renk + ";"
        );

        VBox kutu = new VBox(7, isim, deger);
        kutu.setPadding(new Insets(13));
        kutu.setAlignment(Pos.CENTER_LEFT);
        kutu.setMaxWidth(Double.MAX_VALUE);
        kutu.setStyle(
                "-fx-background-color: white;"
                        + "-fx-background-radius: 12;"
                        + "-fx-border-color: #DCE7EE;"
                        + "-fx-border-radius: 12;"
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

    private void yataklariYenile() {

        yatakIzgarasi.getChildren().clear();

        int baslangic = 1;
        int bitis = hastane.getYatakKapasitesi();

        String secilenKat = katSecimi.getValue();

        if ("1. Kat".equals(secilenKat)) {
            baslangic = 1;
            bitis = 50;
        } else if ("2. Kat".equals(secilenKat)) {
            baslangic = 51;
            bitis = 100;
        } else if ("3. Kat".equals(secilenKat)) {
            baslangic = 101;
            bitis = 150;
        } else if ("4. Kat".equals(secilenKat)) {
            baslangic = 151;
            bitis = 200;
        }

        bitis = Math.min(bitis, hastane.getYatakKapasitesi());

        for (int i = baslangic; i <= bitis; i++) {

            final int yatakNo = i;

            Button yatak = new Button(String.valueOf(i));
            yatak.setPrefSize(48, 42);

            String hastaNo = hastane.yataktakiHasta(i);

            if (hastaNo == null) {
                yatak.setStyle(
                        "-fx-background-color: #E5F4EC;"
                                + "-fx-text-fill: #16805D;"
                                + "-fx-background-radius: 8;"
                                + "-fx-font-weight: bold;"
                                + "-fx-cursor: hand;"
                );
                yatak.setTooltip(new Tooltip(
                        odaBilgisi(yatakNo) + "\nBoş yatak"
                ));
            } else {
                yatak.setStyle(
                        "-fx-background-color: #FCE8E8;"
                                + "-fx-text-fill: #B83232;"
                                + "-fx-background-radius: 8;"
                                + "-fx-font-weight: bold;"
                                + "-fx-cursor: hand;"
                );
                yatak.setTooltip(new Tooltip(
                        odaBilgisi(yatakNo) + "\nHasta: " + hastaNo
                ));
            }

            yatak.setOnAction(e -> yatakIslemi(yatakNo));

            yatakIzgarasi.add(
                    yatak,
                    (i - baslangic) % 10,
                    (i - baslangic) / 10
            );
        }
        yatakIstatistikleriniYenile();
    }

    private String odaBilgisi(int yatakNo) {

        int kat = (yatakNo - 1) / 50 + 1;
        int oda = ((yatakNo - 1) % 50) / 5 + 1;

        String[] servisler = {
                "Genel Servis",
                "Dahiliye",
                "Cerrahi Servis",
                "Özel Hasta Odaları"
        };

        return kat + ". Kat | "
                + servisler[kat - 1]
                + " | " + (kat * 100 + oda) + ". Oda";
    }


    private void yatakIslemi(int yatakNo) {

        String hastaNo = hastane.yataktakiHasta(yatakNo);

        if (hastaNo == null) {

            TextInputDialog dialog = new TextInputDialog();
            dialog.setTitle("Hasta Yatak Atama");
            dialog.setHeaderText("Yatak No: " + yatakNo);
            dialog.setContentText("Hasta numarasını girin:");

            dialog.showAndWait().ifPresent(no -> {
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

            Alert onay = new Alert(Alert.AlertType.CONFIRMATION);
            onay.setTitle("Dolu Yatak");
            onay.setHeaderText("Yatak No: " + yatakNo);
            onay.setContentText(
                    "Bu yatakta " + hastaNo
                            + " numaralı hasta bulunuyor.\n"
                            + "Yatağı boşaltmak istiyor musunuz?"
            );

            onay.showAndWait().ifPresent(cevap -> {
                if (cevap == ButtonType.OK) {

                    hastane.yatakBosalt(hastaNo);

                    yatakDegisikliginiKaydet(
                            "Yatak başarıyla boşaltıldı."
                    );
                }
            });
        }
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
        banner.setMinHeight(190);
        banner.setPrefHeight(200);
        banner.setMaxHeight(Double.MAX_VALUE);
        banner.setStyle("-fx-background-color: #103653; -fx-background-radius: 16;");
        Rectangle clip = new Rectangle();
        clip.setArcWidth(32);
        clip.setArcHeight(32);
        clip.widthProperty().bind(banner.widthProperty());
        clip.heightProperty().bind(banner.heightProperty());
        banner.setClip(clip);

        var url = getClass().getResource("/images/hastane.png");
        if (url != null) {
            Image image = new Image(url.toExternalForm());
            if (!image.isError() && image.getWidth() > 0) {
                ImageView gorsel = new ImageView(image);
                gorsel.setManaged(false);
                gorsel.setSmooth(true);
                Runnable kirp = () -> {
                    double w = banner.getWidth(), h = banner.getHeight();
                    if (w <= 0 || h <= 0) return;
                    double iw = image.getWidth(), ih = image.getHeight();
                    double oran = Math.max(w / iw, h / ih);
                    double sw = w / oran, sh = h / oran;
                    gorsel.setViewport(new Rectangle2D((iw-sw)/2, (ih-sh)/2, sw, sh));
                    gorsel.setFitWidth(w);
                    gorsel.setFitHeight(h);
                    gorsel.relocate(0, 0);
                };
                banner.widthProperty().addListener((o,a,b) -> kirp.run());
                banner.heightProperty().addListener((o,a,b) -> kirp.run());
                banner.getChildren().add(gorsel);
            }
        }
        Region perde = new Region();
        perde.setStyle("-fx-background-color: linear-gradient(to right, "
                + "rgba(8,47,72,0.98) 0%, rgba(8,47,72,0.90) 28%, "
                + "rgba(8,47,72,0.45) 65%, rgba(8,47,72,0.10) 100%);");
        banner.getChildren().add(perde);

        hastaneBasligi.setStyle("-fx-font-size: 32px; -fx-font-weight: bold; -fx-text-fill: white;");
        hastaneBasligi.setWrapText(true);
        Label alt = new Label("Kurum Yönetim Merkezi");
        alt.setStyle("-fx-font-size: 17px; -fx-text-fill: #F4E7D0;");
        alt.setWrapText(true);
        Region vurgu = new Region();
        vurgu.setMinHeight(3);
        vurgu.setMaxHeight(3);
        vurgu.setMaxWidth(64);
        vurgu.setStyle("-fx-background-color: #E1BE73; -fx-background-radius: 2;");
        VBox metin = new VBox(10, hastaneBasligi, vurgu, alt);
        metin.setAlignment(Pos.CENTER_LEFT);
        metin.setMaxWidth(Double.MAX_VALUE);
        metin.setPadding(new Insets(24, 25, 24, 28));
        banner.getChildren().add(metin);
        StackPane.setAlignment(metin, Pos.CENTER_LEFT);
        return banner;
    }

    private HBox istatistikKarti(String baslik, Label deger, String ikon, String renk) {
        Label etiket = new Label(baslik);
        etiket.setWrapText(true);
        etiket.setStyle("-fx-font-size: 13px; -fx-text-fill: #526B7C;");
        deger.setStyle("-fx-font-size: 28px; -fx-font-weight: bold; -fx-text-fill: " + renk + ";");
        deger.setWrapText(true);
        VBox metin = new VBox(4, etiket, deger);
        metin.setMinWidth(0);
        metin.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(metin, Priority.ALWAYS);
        HBox kart = new HBox(8, ikonKutu(ikon, false), metin);
        kart.setAlignment(Pos.CENTER_LEFT);
        kart.setMinWidth(0);
        kart.setMinHeight(89);
        kart.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);
        kart.getStyleClass().add("card");
        kart.setStyle("-fx-background-color: white; -fx-background-radius: 14;"
                + "-fx-border-radius: 14; -fx-border-color: #DCE7EE; -fx-padding: 13;");
        return kart;
    }

    private void kartTasarimi(VBox kart) {
        kart.getStyleClass().add("card");
        kart.setStyle("-fx-background-color: white; -fx-background-radius: 15;"
                + "-fx-border-color: #DCE7EE; -fx-border-radius: 15; -fx-padding: 15;");
        kart.setMinWidth(0);
        kart.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);
    }

    private HBox bolumBasligi(String metin, String ikon) {
        HBox h = new HBox(10, ikonKutu(ikon, true), kartBasligi(metin));
        
        h.setAlignment(Pos.CENTER_LEFT);
        h.setStyle("-fx-border-color: #B18B45; -fx-border-width: 0 0 1 0; -fx-padding: 0 0 8 0;");
        return h;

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
        
        guncelle.setMaxWidth(240);
        guncelle.setStyle("-fx-background-color: #AD8741; -fx-text-fill: white; -fx-background-radius: 9; -fx-padding: 10 14; -fx-font-weight: bold;");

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

    private void formSatiri(GridPane form, int satir, String baslik, TextField alan) {
        Label etiket = new Label(baslik);
        etiket.setWrapText(true);
        etiket.setStyle("-fx-font-weight: bold; -fx-text-fill: #103653;");
        
        etiket.setLabelFor(alan);
        etiket.setMaxWidth(Double.MAX_VALUE);
        etiket.setStyle("-fx-background-color: #EAF4F9; -fx-text-fill: #103653; -fx-font-weight: bold; -fx-background-radius: 7; -fx-padding: 8 10;");

        alan.setMaxWidth(Double.MAX_VALUE);
        alan.setMinWidth(0);
        alan.setStyle("-fx-background-color: #F9FBFC; -fx-background-radius: 8;"
                + "-fx-border-color: #D4E0E8; -fx-border-radius: 8; -fx-padding: 9 11;");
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

    private HBox islemSatiri(String ikon, String baslik, String aciklama, Button button) {
        Label ad = new Label(baslik);
        ad.setWrapText(true);
        ad.setStyle("-fx-font-weight: bold; -fx-text-fill: #103653;");
        Label alt = new Label(aciklama);
        alt.setWrapText(true);
        alt.setStyle("-fx-font-size: 12px; -fx-text-fill: #60788B;");
        VBox metin = new VBox(3, ad, alt);
        metin.setMinWidth(0);
        HBox.setHgrow(metin, Priority.ALWAYS);
        button.setMinWidth(90);
        button.setMaxWidth(100);
        HBox satir = new HBox(10, ikonKutu(ikon, false), metin, button);
        satir.setAlignment(Pos.CENTER_LEFT);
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
