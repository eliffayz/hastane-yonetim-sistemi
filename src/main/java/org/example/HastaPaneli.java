package org.example;

import javafx.beans.property.SimpleStringProperty;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;

import java.util.Locale;
import java.util.function.Function;

public class HastaPaneli extends BorderPane {

    private final Hastane hastane;

    private final TableView<Hasta> hastaTablosu = new TableView<>();

    private final TextField hastaNo = new TextField();
    private final TextField ad = new TextField();
    private final TextField soyad = new TextField();
    private final TextField tcNo = new TextField();
    private final TextField telefon = new TextField();
    private final TextField yas = new TextField();

    private final ComboBox<String> kanGrubu = new ComboBox<>();
    private final TextArea hastalikBilgisi = new TextArea();
    private final TextField aramaAlani = new TextField();

    private final Label toplamHasta = new Label();
    private final Label durumMesaji = new Label();

    public HastaPaneli(Hastane hastane) {
        this.hastane = hastane;
        ekranOlustur();
        hastalariListele();
    }

    private void ekranOlustur() {

        setPadding(new Insets(25));
        setStyle("-fx-background-color: #f1f5f9;");

        Label baslik = new Label("Hasta Yönetimi");
        baslik.setStyle(
                "-fx-font-size: 30px;" +
                        "-fx-font-weight: bold;" +
                        "-fx-text-fill: #123456;"
        );

        Label altBaslik = new Label(
                "Hasta kayıtlarını oluşturun, görüntüleyin ve yönetin."
        );

        toplamHasta.setStyle(
                "-fx-font-size: 22px;" +
                        "-fx-font-weight: bold;" +
                        "-fx-text-fill: #087E8B;"
        );

        VBox ustPanel = new VBox(10,
                baslik, altBaslik, toplamHasta);

        ustPanel.setPadding(new Insets(0, 0, 20, 0));

        setTop(ustPanel);

        // Hasta kayıt formu

        kanGrubu.getItems().addAll(
                "A Rh+", "A Rh-",
                "B Rh+", "B Rh-",
                "AB Rh+", "AB Rh-",
                "0 Rh+", "0 Rh-"
        );

        kanGrubu.setPromptText("Kan grubu seçiniz");
        kanGrubu.setMaxWidth(Double.MAX_VALUE);

        hastalikBilgisi.setPromptText("Hasta açıklaması");
        hastalikBilgisi.setPrefRowCount(3);
        hastalikBilgisi.setWrapText(true);

        GridPane form = new GridPane();
        form.setHgap(12);
        form.setVgap(12);

        form.addRow(0, new Label("Hasta No"), hastaNo);
        form.addRow(1, new Label("Ad"), ad);
        form.addRow(2, new Label("Soyad"), soyad);
        form.addRow(3, new Label("TC Kimlik No"), tcNo);
        form.addRow(4, new Label("Telefon"), telefon);
        form.addRow(5, new Label("Yaş"), yas);
        form.addRow(6, new Label("Kan Grubu"), kanGrubu);
        form.addRow(7, new Label("Hastalık Bilgisi"), hastalikBilgisi);

        Button ekle = butonOlustur("Hasta Ekle", "#087E8B");
        Button guncelle = butonOlustur("Güncelle", "#2463A4");
        Button sil = butonOlustur("Sil", "#DC3545");
        Button temizle = butonOlustur("Temizle", "#64748B");

        ekle.setOnAction(e -> hastaEkle());
        guncelle.setOnAction(e -> hastaGuncelle());
        sil.setOnAction(e -> hastaSil());
        temizle.setOnAction(e -> formuTemizle());

        FlowPane butonlar = new FlowPane(10, 10);
        butonlar.getChildren().addAll(
                ekle, guncelle, sil, temizle
        );

        Label formBaslik = new Label("Hasta Kayıt Bilgileri");
        formBaslik.setStyle(
                "-fx-font-size: 20px; -fx-font-weight: bold;"
        );

        durumMesaji.setWrapText(true);

        VBox formPaneli = new VBox(
                18, formBaslik, form, butonlar, durumMesaji
        );

        formPaneli.setPrefWidth(360);
        formPaneli.setPadding(new Insets(20));
        formPaneli.setStyle(
                "-fx-background-color: white;" +
                        "-fx-background-radius: 16;"
        );

        // Hasta listesi

        sutunEkle("Hasta No", Hasta::getHastaNo);
        sutunEkle("Ad Soyad", Hasta::getAdSoyad);
        sutunEkle("Telefon", Hasta::getTelefon);
        sutunEkle("Yaş", h -> String.valueOf(h.getYas()));
        sutunEkle("Kan Grubu", Hasta::getKanGrubu);
        sutunEkle("Hastalık", Hasta::getHastalikBilgisi);

        hastaTablosu.setColumnResizePolicy(
                TableView.CONSTRAINED_RESIZE_POLICY
        );

        hastaTablosu.setPlaceholder(
                new Label("Henüz hasta kaydı bulunmuyor.")
        );

        hastaTablosu.getSelectionModel()
                .selectedItemProperty()
                .addListener((obs, eski, yeni) -> {
                    if (yeni != null) {
                        hastaBilgileriniGoster(yeni);
                    }
                });

        aramaAlani.setPromptText("Hasta adı veya numarası ile ara...");

        aramaAlani.textProperty().addListener(
                (obs, eski, yeni) -> hastaAra()
        );

        Label listeBaslik = new Label("Kayıtlı Hastalar");
        listeBaslik.setStyle(
                "-fx-font-size: 20px; -fx-font-weight: bold;"
        );

        VBox listePaneli = new VBox(
                15, listeBaslik, aramaAlani, hastaTablosu
        );

        listePaneli.setPadding(new Insets(20));
        listePaneli.setStyle(
                "-fx-background-color: white;" +
                        "-fx-background-radius: 16;"
        );

        VBox.setVgrow(hastaTablosu, Priority.ALWAYS);
        HBox.setHgrow(listePaneli, Priority.ALWAYS);

        HBox icerik = new HBox(20, listePaneli, formPaneli);
        icerik.setAlignment(Pos.TOP_CENTER);

        setCenter(icerik);
    }

    private void sutunEkle(
            String baslik,
            Function<Hasta, String> deger
    ) {

        TableColumn<Hasta, String> sutun =
                new TableColumn<>(baslik);

        sutun.setCellValueFactory(
                veri -> new SimpleStringProperty(
                        deger.apply(veri.getValue())
                )
        );

        hastaTablosu.getColumns().add(sutun);
    }

    private Button butonOlustur(String yazi, String renk) {

        Button buton = new Button(yazi);

        buton.setStyle(
                "-fx-background-color: " + renk + ";" +
                        "-fx-text-fill: white;" +
                        "-fx-font-weight: bold;" +
                        "-fx-background-radius: 8;" +
                        "-fx-padding: 10 15;" +
                        "-fx-cursor: hand;"
        );

        return buton;
    }

    private Hasta formdanHastaOlustur() {

        if (ad.getText().isBlank()
                || soyad.getText().isBlank()
                || hastaNo.getText().isBlank()
                || tcNo.getText().isBlank()
                || kanGrubu.getValue() == null) {

            throw new IllegalArgumentException(
                    "Zorunlu alanları doldurunuz."
            );
        }

        if (!tcNo.getText().trim().matches("[0-9]{11}")) {
            throw new IllegalArgumentException(
                    "TC Kimlik No 11 rakamdan oluşmalıdır."
            );
        }

        return new Hasta(
                ad.getText().trim(),
                soyad.getText().trim(),
                tcNo.getText().trim(),
                telefon.getText().trim(),
                hastaNo.getText().trim(),
                Integer.parseInt(yas.getText().trim()),
                kanGrubu.getValue(),
                hastalikBilgisi.getText().trim()
        );
    }

    private void hastaEkle() {

        try {

            Hasta yeniHasta = formdanHastaOlustur();

            hastane.hastaEkle(yeniHasta);

            hastalariListele();
            formuTemizle();

            mesajGoster("Hasta başarıyla kaydedildi.", true);

        } catch (Exception hata) {
            mesajGoster(hata.getMessage(), false);
        }
    }

    private void hastaGuncelle() {

        Hasta secilen = hastaTablosu
                .getSelectionModel()
                .getSelectedItem();

        if (secilen == null) {
            mesajGoster("Önce bir hasta seçiniz.", false);
            return;
        }

        try {

            Hasta yeniBilgiler = formdanHastaOlustur();

            secilen.setAd(yeniBilgiler.getAd());
            secilen.setSoyad(yeniBilgiler.getSoyad());
            secilen.setTcNo(yeniBilgiler.getTcNo());
            secilen.setTelefon(yeniBilgiler.getTelefon());
            secilen.setYas(yeniBilgiler.getYas());
            secilen.setKanGrubu(yeniBilgiler.getKanGrubu());
            secilen.setHastalikBilgisi(
                    yeniBilgiler.getHastalikBilgisi()
            );

            hastalariListele();
            formuTemizle();

            mesajGoster("Hasta bilgileri güncellendi.", true);

        } catch (Exception hata) {
            mesajGoster(hata.getMessage(), false);
        }
    }

    private void hastaSil() {

        Hasta secilen = hastaTablosu
                .getSelectionModel()
                .getSelectedItem();

        if (secilen == null) {
            mesajGoster("Silmek için hasta seçiniz.", false);
            return;
        }

        Alert onay = new Alert(
                Alert.AlertType.CONFIRMATION
        );

        onay.setTitle("Hasta Silme");
        onay.setHeaderText(
                secilen.getAdSoyad() + " silinsin mi?"
        );

        onay.showAndWait().ifPresent(cevap -> {

            if (cevap == ButtonType.OK) {

                if (hastane.hastaSil(secilen.getHastaNo())) {
                    hastalariListele();
                    formuTemizle();
                    mesajGoster("Hasta kaydı silindi.", true);
                } else {
                    mesajGoster("Hasta kaydı bulunamadı.", false);
                }
            }
        });
    }

    private void hastaAra() {

        Locale turkce = Locale.forLanguageTag("tr");

        String aranan = aramaAlani.getText()
                .trim().toLowerCase(turkce);

        hastaTablosu.getItems().setAll(
                hastane.getHastalar().stream()
                        .filter(hasta ->
                                hasta.getAdSoyad()
                                        .toLowerCase(turkce)
                                        .contains(aranan)
                                        || hasta.getHastaNo()
                                        .toLowerCase(turkce)
                                        .contains(aranan)
                        )
                        .toList()
        );
    }

    public void hastalariListele() {

        hastaAra();

        toplamHasta.setText(
                "Toplam Kayıtlı Hasta: "
                        + hastane.getToplamHastaSayisi()
        );

        hastaTablosu.refresh();
    }

    private void hastaBilgileriniGoster(Hasta hasta) {

        hastaNo.setText(hasta.getHastaNo());
        hastaNo.setEditable(false);

        ad.setText(hasta.getAd());
        soyad.setText(hasta.getSoyad());
        tcNo.setText(hasta.getTcNo());
        telefon.setText(hasta.getTelefon());
        yas.setText(String.valueOf(hasta.getYas()));

        kanGrubu.setValue(hasta.getKanGrubu());
        hastalikBilgisi.setText(hasta.getHastalikBilgisi());
    }

    private void formuTemizle() {

        hastaTablosu.getSelectionModel().clearSelection();

        hastaNo.clear();
        hastaNo.setEditable(true);

        ad.clear();
        soyad.clear();
        tcNo.clear();
        telefon.clear();
        yas.clear();
        kanGrubu.setValue(null);
        hastalikBilgisi.clear();

        durumMesaji.setText("");
    }

    private void mesajGoster(String mesaj, boolean basarili) {

        durumMesaji.setText(mesaj);

        durumMesaji.setStyle(
                "-fx-text-fill: "
                        + (basarili ? "#15803D" : "#DC2626")
                        + "; -fx-font-weight: bold;"
        );
    }
}