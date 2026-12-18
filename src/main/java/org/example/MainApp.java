package org.example;

import javafx.application.Application;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Supplier;

public class MainApp extends Application {

    private Stage anaPencere;
    private BorderPane anaDuzen;
    private Label sayfaBasligi;

    // Sistemdeki sayfalari saklayan koleksiyon
    private final Map<String, Supplier<Node>> sayfalar =
            new LinkedHashMap<>();

    @Override
    public void start(Stage stage) {

        anaPencere = stage;
        anaDuzen = new BorderPane();

        sayfalariHazirla();

        anaDuzen.setTop(ustMenuOlustur());
        anaDuzen.setLeft(solMenuOlustur());

        sayfaGoster("Ana Sayfa");

        Scene scene = new Scene(anaDuzen, 1280, 800);

        anaPencere.setTitle("VitaCare - Hastane Yönetim Sistemi");
        anaPencere.setMinWidth(1000);
        anaPencere.setMinHeight(650);
        anaPencere.setScene(scene);
        anaPencere.show();
    }

    // Uygulamadaki sayfalari tanimlar
    private void sayfalariHazirla() {

        sayfaKaydet("Ana Sayfa", this::anaSayfaOlustur);

        sayfaKaydet("Hasta Yönetimi",
                () -> hazirlikSayfasi("Hasta Yönetimi"));

        sayfaKaydet("Doktor ve Personel",
                () -> hazirlikSayfasi("Doktor ve Personel"));

        sayfaKaydet("Acil Servis",
                () -> hazirlikSayfasi("Acil Servis"));

        sayfaKaydet("Hastane ve Raporlar",
                () -> hazirlikSayfasi("Hastane ve Raporlar"));
    }

    // Yeni sayfa eklemek veya mevcut sayfayi baglamak
    public void sayfaKaydet(String isim, Supplier<Node> sayfa) {

        sayfalar.put(isim, sayfa);
    }

    // Ust menu
    private HBox ustMenuOlustur() {

        Label marka = new Label("VitaCare");

        sayfaBasligi = new Label("Ana Sayfa");

        HBox ustMenu = new HBox(40, marka, sayfaBasligi);

        ustMenu.setPadding(new Insets(20));
        ustMenu.setAlignment(Pos.CENTER_LEFT);

        return ustMenu;
    }

    // Sol navigasyon menusu
    private VBox solMenuOlustur() {

        VBox menu = new VBox(12);

        menu.setPadding(new Insets(20));
        menu.setPrefWidth(240);

        for (String sayfaAdi : sayfalar.keySet()) {

            Button buton = menuButonuOlustur(sayfaAdi);

            menu.getChildren().add(buton);
        }

        Button cikisButonu = new Button("Çıkış");

        cikisButonu.setMaxWidth(Double.MAX_VALUE);

        cikisButonu.setOnAction(e -> Platform.exit());

        menu.getChildren().add(cikisButonu);

        return menu;
    }

    // Tekrar kullanilabilir menu butonu
    private Button menuButonuOlustur(String sayfaAdi) {

        Button buton = new Button(sayfaAdi);

        buton.setMaxWidth(Double.MAX_VALUE);
        buton.setPrefHeight(40);

        buton.setOnAction(e -> sayfaGoster(sayfaAdi));

        return buton;
    }

    // Secilen sayfayi ana pencereye yerlestirir
    public void sayfaGoster(String sayfaAdi) {

        try {

            Supplier<Node> sayfa = sayfalar.get(sayfaAdi);

            if (sayfa == null) {
                throw new IllegalArgumentException(
                        "Sayfa bulunamadı!"
                );
            }

            anaDuzen.setCenter(sayfa.get());

            sayfaBasligi.setText(sayfaAdi);

        } catch (RuntimeException e) {

            hataGoster("Sayfa açılamadı: " + e.getMessage());
        }
    }

    // Ana sayfa
    private VBox anaSayfaOlustur() {

        Label baslik = new Label(
                "VitaCare Hastane Yönetim Merkezi"
        );

        Label aciklama = new Label(
                "Yönetim işlemleri için menüden bir bölüm seçiniz."
        );

        VBox anaSayfa = new VBox(20, baslik, aciklama);

        anaSayfa.setAlignment(Pos.CENTER);
        anaSayfa.setPadding(new Insets(30));

        return anaSayfa;
    }

    // Diger uyelerin ekranlari hazirlanana kadar
    // gecici olarak gosterilen sayfa
    private VBox hazirlikSayfasi(String sayfaAdi) {

        Label baslik = new Label(sayfaAdi);

        Label bilgi = new Label(
                "Bu modül entegrasyon aşamasındadır."
        );

        Button geriDon = new Button("Ana Sayfaya Dön");

        geriDon.setOnAction(e -> sayfaGoster("Ana Sayfa"));

        VBox sayfa = new VBox(20, baslik, bilgi, geriDon);

        sayfa.setAlignment(Pos.CENTER);

        return sayfa;
    }

    // Hata yakalama ve kullaniciyi bilgilendirme
    private void hataGoster(String mesaj) {

        Alert alert = new Alert(Alert.AlertType.ERROR);

        alert.setTitle("VitaCare");
        alert.setHeaderText("Bir hata oluştu");
        alert.setContentText(mesaj);

        alert.showAndWait();
    }

    public static void main(String[] args) {

        launch(args);
    }
}