package org.example;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.*;

import java.io.IOException;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

public class HastaneView extends VBox {

    private final Hastane hastane;
    private final DosyaYonetimi dosyaYonetimi;
    private final Runnable raporYenileme;

    private final TextField adAlani = new TextField();
    private final TextField adresAlani = new TextField();
    private final TextField telefonAlani = new TextField();
    private final TextField kapasiteAlani = new TextField();

    private final Label hastaSayisi = new Label();
    private final Label yatakSayisi = new Label();
    private final Label dosyaDurumu = new Label();
    private final Label durumMesaji = new Label();
    private final Label hastaneBasligi = new Label();

    private final ListView<String> islemGecmisi =
            new ListView<>();

    public HastaneView(Hastane hastane,
                       DosyaYonetimi dosyaYonetimi,
                       Runnable raporYenileme) {

        this.hastane = hastane;
        this.dosyaYonetimi = dosyaYonetimi;
        this.raporYenileme = raporYenileme;

        setSpacing(22);
        setPadding(new Insets(24));
        setFillWidth(true);
        setStyle("-fx-background-color: #F2F7FA;");

        ekranOlustur();
        bilgileriYenile();
    }

    private void ekranOlustur() {

        Label baslik = etiket(
                "Hastane Yönetimi", "page-title");

        Label aciklama = etiket(
                "Kurum bilgilerini ve veri kayıt işlemlerini yönetin.",
                "subtitle");

        VBox baslikAlani = new VBox(6, baslik, aciklama);

        HBox istatistikler = new HBox(16);

        istatistikler.getChildren().addAll(
                istatistikKarti("Toplam Hasta", hastaSayisi),
                istatistikKarti("Yatak Kapasitesi", yatakSayisi),
                istatistikKarti("Dosya Durumu", dosyaDurumu)
        );

        GridPane yonetimAlani = new GridPane();

        yonetimAlani.setHgap(20);
        yonetimAlani.setVgap(20);

        ColumnConstraints sol = new ColumnConstraints();
        sol.setPercentWidth(55);
        sol.setHgrow(Priority.ALWAYS);

        ColumnConstraints sag = new ColumnConstraints();
        sag.setPercentWidth(45);
        sag.setHgrow(Priority.ALWAYS);

        yonetimAlani.getColumnConstraints().addAll(sol, sag);

        yonetimAlani.add(hastaneBilgileriKarti(), 0, 0);
        yonetimAlani.add(dosyaIslemleriKarti(), 1, 0);

        VBox gecmisKarti = new VBox(12);
        gecmisKarti.getStyleClass().add("card");

        islemGecmisi.setPrefHeight(155);
        islemGecmisi.setPlaceholder(
                new Label("Henüz işlem yapılmadı.")
        );

        gecmisKarti.getChildren().addAll(
                kartBasligi("İşlem Geçmişi"),
                islemGecmisi
        );

        durumMesaji.setWrapText(true);

        getChildren().addAll(
                baslikAlani,
                ustBanner(),
                istatistikler,
                yonetimAlani,
                durumMesaji,
                gecmisKarti
        );
    }

    // Hastane tanitim alani
    private HBox ustBanner() {

        hastaneBasligi.getStyleClass().add("hero-title");

        Label metin = etiket(
                "Hastane yönetimi ve veri kayıt merkezi",
                "hero-text"
        );

        metin.setWrapText(true);

        VBox metinAlani = new VBox(12, hastaneBasligi, metin);

        metinAlani.setAlignment(Pos.CENTER_LEFT);

        HBox.setHgrow(metinAlani, Priority.ALWAYS);

        HBox banner = new HBox(20, metinAlani);

        banner.getStyleClass().add("hero");
        banner.setAlignment(Pos.CENTER_LEFT);

        var gorselYolu = getClass().getResource(
                "/images/hastane.png"
        );

        if (gorselYolu != null) {

            ImageView gorsel = new ImageView(
                    new Image(gorselYolu.toExternalForm())
            );

            gorsel.setFitWidth(230);
            gorsel.setFitHeight(140);
            gorsel.setPreserveRatio(true);
            gorsel.setSmooth(true);

            banner.getChildren().add(gorsel);
        }

        return banner;
    }

    // Istatistik kartlari
    private VBox istatistikKarti(String baslik, Label deger) {

        Label baslikEtiketi = etiket(baslik, "card-title");

        deger.getStyleClass().add("card-value");
        deger.setWrapText(true);

        VBox kart = new VBox(12, baslikEtiketi, deger);

        kart.getStyleClass().add("card");
        kart.setMaxWidth(Double.MAX_VALUE);
        kart.setMinWidth(0);
        kart.setPrefWidth(200);

        HBox.setHgrow(kart, Priority.ALWAYS);

        return kart;
    }

    // Hastane bilgileri formu
    private VBox hastaneBilgileriKarti() {

        VBox kart = new VBox(12);
        kart.getStyleClass().add("card");
        kart.setMinWidth(0);

        Button guncelle = buton("Bilgileri Güncelle");

        guncelle.setOnAction(e -> {

            try {

                formuUygula();
                bilgileriYenile();
                raporYenileme.run();

                mesajGoster(
                        "Hastane bilgileri güncellendi.", true
                );

            } catch (IllegalArgumentException hata) {

                mesajGoster(hata.getMessage(), false);
            }
        });

        kart.getChildren().addAll(
                kartBasligi("Hastane Bilgileri"),
                new Label("Hastane Adı"),
                adAlani,
                new Label("Adres"),
                adresAlani,
                new Label("Telefon"),
                telefonAlani,
                new Label("Yatak Kapasitesi"),
                kapasiteAlani,
                guncelle
        );

        return kart;
    }

    // Dosya ve yedekleme islemleri
    private VBox dosyaIslemleriKarti() {

        VBox kart = new VBox(14);

        kart.getStyleClass().add("card");
        kart.setMinWidth(0);

        Label aciklama = etiket(
                "Sistem kayıtlarını kaydedin, yükleyin ve yedekleyin.",
                "subtitle"
        );

        aciklama.setWrapText(true);

        Button kaydet = buton("Verileri Kaydet");
        Button yukle = buton("Verileri Yükle");
        Button yedekle = buton("Yedek Oluştur");

        kaydet.setOnAction(e -> verileriKaydet());
        yukle.setOnAction(e -> verileriYukle());
        yedekle.setOnAction(e -> yedekOlustur());

        Label dosya = etiket(
                "Dosya: " + dosyaYonetimi.getDosyaYolu().getFileName(),
                "subtitle"
        );

        dosya.setWrapText(true);

        kart.getChildren().addAll(
                kartBasligi("Veri ve Yedekleme"),
                aciklama,
                new Separator(),
                kaydet,
                yukle,
                yedekle,
                new Separator(),
                dosya
        );

        return kart;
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
    }

    // Islem mesajlari
    private void mesajGoster(String mesaj, boolean basarili) {

        durumMesaji.setText(mesaj);

        durumMesaji.setStyle(basarili
                ? "-fx-text-fill: #16805D;"
                : "-fx-text-fill: #C62940;"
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
        button.setMaxWidth(Double.MAX_VALUE);
        button.setWrapText(true);

        return button;
    }
}