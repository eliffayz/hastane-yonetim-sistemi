package org.example;

import javafx.beans.property.SimpleStringProperty;
import javafx.geometry.Insets;
import javafx.event.ActionEvent;
import javafx.geometry.Pos;
import javafx.geometry.Rectangle2D;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.shape.Rectangle;
import javafx.util.StringConverter;
import org.kordamp.ikonli.javafx.FontIcon;

import java.net.URL;
import java.time.format.DateTimeFormatter;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.function.Function;

public class AcilServisView extends VBox {

    private final AcilServis servis;
    private final List<Hasta> hastalar;
    private final Hastane ortakHastane;
    private final ComboBox<Hasta> hastaSecimi = new ComboBox<>();
    private final TextArea sikayetAlani = new TextArea();
    private final ComboBox<AcilKayit.Oncelik> oncelikSecimi = new ComboBox<>();
    private final TextField doktorAlani = new TextField();
    private final TextField aramaAlani = new TextField();
    private final ComboBox<String> durumFiltresi = new ComboBox<>();
    private final ComboBox<String> oncelikFiltresi = new ComboBox<>();
    private final Label uygunHastaBilgisi = new Label();
    private final Label kirmiziBekleyen = new Label();
    private final Label sariBekleyen = new Label();
    private final Label yesilBekleyen = new Label();
    private final TableView<AcilKayit> tablo = new TableView<>();

    private final Label toplamSayisi = new Label("0");
    private final Label bekleyenSayisi = new Label("0");
    private final Label tedaviSayisi = new Label("0");
    private final Label tamamlananSayisi = new Label("0");
    private final Label iptalSayisi = new Label("0");

    private final Label secimBilgisi = new Label("İşlem yapmak için bir kayıt seçin.");
    private final Label bildirim = new Label();
    private final Button doktorAta = new Button("Doktor Ata");
    private final Button baslat = new Button("Tedaviyi Başlat");
    private final Button tamamla = new Button("Tedaviyi Tamamla");
    private final Button iptal = new Button("Kaydı İptal Et");
    // ACIL_V41_SECIM
    private final Button secimiTemizle = new Button("Seçimi Temizle");
    private final Button detay = new Button("Hasta Detayı ve Geçmiş");
    private final Button guncelle = new Button("Kaydı Güncelle");
    private final Button taburcu = new Button("Taburcu Et");
    private final Button sevk = new Button("Sevk Kaydı");

    public AcilServisView(AcilServis servis, List<Hasta> hastalar) {
        this(servis, hastalar, null);
    }

    // Ortak hastane ile açıldığında liste her işlemde güncel kaynaktan okunur.
    public AcilServisView(AcilServis servis, Hastane hastane) {
        this(servis, Objects.requireNonNull(hastane).getHastalar(), hastane);
    }

    private AcilServisView(AcilServis servis, List<Hasta> hastalar, Hastane hastane) {
        this.servis = Objects.requireNonNull(servis);
        this.hastalar = Objects.requireNonNull(hastalar);
        this.ortakHastane = hastane;
        getStyleClass().add("acil-view");
        URL css = getClass().getResource("/css/acil-servis.css");
        if (css != null) {
            getStylesheets().add(css.toExternalForm());
        }
        ekranOlustur();
        secimKisayollariniKur();
        ekranGuncelle();
    }

    // Önceki menü bağlantılarıyla uyumluluk korunur.
    public AcilServisView(AcilServis servis, List<Hasta> hastalar, boolean sunumModu) {
        this(servis, hastalar);
    }

    private List<Hasta> guncelHastalar() {
        return ortakHastane != null ? ortakHastane.getHastalar() : hastalar;
    }

    private void hastayiKaydet(Hasta hasta) {
        if (ortakHastane != null) {
            ortakHastane.hastaEkle(hasta);
        } else {
            hastalar.add(hasta);
        }
    }

    private void ekranOlustur() {
        VBox icerik = new VBox(18);
        icerik.getStyleClass().add("acil-icerik");

        GridPane istatistikler = new GridPane();
        istatistikler.setHgap(12);
        istatistikler.setVgap(10);

        for (int i = 0; i < 5; i++) {
            ColumnConstraints sutun = new ColumnConstraints();
            sutun.setPercentWidth(20);
            sutun.setHgrow(Priority.ALWAYS);
            istatistikler.getColumnConstraints().add(sutun);
        }

        istatistikler.add(kartOlustur("Toplam kayıt", toplamSayisi, "fas-clipboard-list"), 0, 0);
        istatistikler.add(kartOlustur("Bekleyen hasta", bekleyenSayisi, "fas-clock"), 1, 0);
        istatistikler.add(kartOlustur("Tedavide", tedaviSayisi, "fas-stethoscope"), 2, 0);
        istatistikler.add(kartOlustur("Tamamlanan", tamamlananSayisi, "fas-check-circle"), 3, 0);
        istatistikler.add(kartOlustur("İptal edilen", iptalSayisi, "fas-times-circle"), 4, 0);

        VBox form = kayitPaneliOlustur();
        VBox sag = new VBox(14, tabloPaneliOlustur(), islemPaneliOlustur());
        sag.setMinWidth(0);

        HBox yatay = new HBox(16);
        VBox dikey = new VBox(16);
        StackPane yerlesim = new StackPane();

        // Küçük pencere boyutlarında iki paneli alt alta yerleştir.
        Runnable boyutlandir = () -> {
            boolean dar = yerlesim.getWidth() > 0 && yerlesim.getWidth() < 820;
            if (dar && yerlesim.getChildren().contains(dikey)) return;
            if (!dar && yerlesim.getChildren().contains(yatay)) return;
            yatay.getChildren().clear();
            dikey.getChildren().clear();
            if (dar) {
                form.setPrefWidth(Region.USE_COMPUTED_SIZE);
                dikey.getChildren().setAll(form, sag);
                yerlesim.getChildren().setAll(dikey);
            } else {
                form.setPrefWidth(285);
                HBox.setHgrow(sag, Priority.ALWAYS);
                yatay.getChildren().setAll(form, sag);
                yerlesim.getChildren().setAll(yatay);
            }
        };
        yerlesim.widthProperty().addListener((obs, eski, yeni) -> boyutlandir.run());
        boyutlandir.run();

        icerik.getChildren().addAll(ustPanelOlustur(), istatistikler, yerlesim);

        ScrollPane kaydirma = new ScrollPane(icerik);
        kaydirma.getStyleClass().add("acil-scroll");
        kaydirma.setFitToWidth(true);
        kaydirma.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        VBox.setVgrow(kaydirma, Priority.ALWAYS);
        getChildren().add(kaydirma);
    }

    private HBox ustPanelOlustur() {
        Label kategori = new Label("DC MEDİCA  /  ACİL SERVİS");
        kategori.getStyleClass().add("acil-hero-kategori");

        Label baslik = new Label("Acil Servis Yönetimi");
        baslik.getStyleClass().add("acil-hero-baslik");
        baslik.setWrapText(true);

        Label altBaslik = new Label(
                "Hasta kabulü, öncelik sırası ve tedavi süreçlerini tek ekrandan yönetin.");
        altBaslik.getStyleClass().add("acil-hero-aciklama");
        altBaslik.setWrapText(true);

        VBox metin = new VBox(9, kategori, baslik, altBaslik);
        metin.setAlignment(Pos.CENTER_LEFT);
        metin.setMinWidth(0);
        HBox.setHgrow(metin, Priority.ALWAYS);

        StackPane gorsel = new StackPane();
        gorsel.getStyleClass().add("acil-hero-gorsel");
        gorsel.setPrefSize(430, 184);
        gorsel.setMinSize(180, 150);
        gorsel.setMaxSize(430, 184);

        URL dosya = getClass().getResource("/images/acil-ambulans.png");
        if (dosya != null) {
            Image resim = new Image(dosya.toExternalForm());
            if (!resim.isError() && resim.getWidth() > 0) {
                ImageView gorunum = new ImageView(resim);
                gorunum.setSmooth(true);

                // Görseli esnetmeden, ayrılan alana kırparak yerleştir.
                Runnable kirp = () -> {
                    double w = Math.max(1, gorsel.getWidth());
                    double h = Math.max(1, gorsel.getHeight());
                    double oran = w / h;
                    double rw = resim.getWidth();
                    double rh = resim.getHeight();
                    double vw = Math.min(rw, rh * oran);
                    double vh = Math.min(rh, rw / oran);
                    gorunum.setViewport(new Rectangle2D(
                            (rw - vw) / 2, (rh - vh) / 2, vw, vh));
                    gorunum.setFitWidth(w);
                    gorunum.setFitHeight(h);
                };

                Rectangle sinir = new Rectangle();
                sinir.widthProperty().bind(gorsel.widthProperty());
                sinir.heightProperty().bind(gorsel.heightProperty());
                sinir.setArcWidth(24);
                sinir.setArcHeight(24);
                gorsel.setClip(sinir);
                gorsel.widthProperty().addListener((o, e, y) -> kirp.run());
                gorsel.heightProperty().addListener((o, e, y) -> kirp.run());
                gorsel.getChildren().add(gorunum);
                // İlk yerleşimde görselin gerçek boyutu kullanılacak.
            }
        }

        if (gorsel.getChildren().isEmpty()) {
            gorsel.getChildren().add(ikon("fas-ambulance", 70, "#FFFFFF"));
        }

        HBox panel = new HBox(24, metin, gorsel);
        panel.setAlignment(Pos.CENTER_LEFT);
        panel.getStyleClass().add("acil-hero");

        // Dar ekranlarda fotoğrafı gizle, başlığı okunabilir bırak.
        panel.widthProperty().addListener((o, e, y) -> {
            boolean goster = y.doubleValue() >= 560;
            gorsel.setVisible(goster);
            gorsel.setManaged(goster);
        });

        return panel;
    }

    private Node ikon(String kod, int boyut, String renk) {
        try {
            FontIcon ikon = new FontIcon(kod);
            ikon.setIconSize(boyut);
            ikon.setIconColor(Color.web(renk));
            return ikon;
        } catch (RuntimeException hata) {
            Label yedek = new Label("+");
            yedek.setStyle("-fx-text-fill: " + renk + "; -fx-font-size: " + boyut + "px;");
            return yedek;
        }
    }

    private VBox kartOlustur(String baslik, Label deger, String ikonKodu) {
        Label etiket = new Label(baslik);
        etiket.getStyleClass().add("acil-kpi-baslik");
        etiket.setWrapText(true);
        deger.getStyleClass().add("acil-kpi-deger");

        StackPane ikonKutusu = new StackPane(ikon(ikonKodu, 18, "#0076A8"));
        ikonKutusu.getStyleClass().add("acil-ikon-kutusu");
        ikonKutusu.setMinSize(36, 36);
        ikonKutusu.setMaxSize(36, 36);

        Region bosluk = new Region();
        HBox.setHgrow(bosluk, Priority.ALWAYS);
        HBox ust = new HBox(5, etiket, bosluk, ikonKutusu);
        ust.setAlignment(Pos.CENTER_LEFT);

        VBox kart = new VBox(6, ust, deger);
        kart.getStyleClass().addAll("card", "acil-kpi");
        kart.setMinWidth(0);
        kart.setMaxWidth(Double.MAX_VALUE);
        return kart;
    }

    private HBox panelBasligi(String baslik, String ikonKodu) {
        Label etiket = new Label(baslik);
        etiket.getStyleClass().add("acil-panel-baslik");
        etiket.setWrapText(true);
        HBox satir = new HBox(9, ikon(ikonKodu, 18, "#0076A8"), etiket);
        satir.setAlignment(Pos.CENTER_LEFT);
        return satir;
    }

    private VBox kayitPaneliOlustur() {
        hastaSecimi.setPromptText("Hasta seçiniz");
        hastaSecimi.setMaxWidth(Double.MAX_VALUE);
        hastaSecimi.setConverter(new StringConverter<Hasta>() {
            @Override
            public String toString(Hasta hasta) {
                return hasta == null ? "" :
                        hasta.getHastaNo() + " · " + hasta.getAdSoyad();
            }
            @Override
            public Hasta fromString(String metin) { return null; }
        });

        Button yeniHasta = new Button("Yeni Hasta Ekle");
        yeniHasta.setGraphic(ikon("fas-user-plus", 15, "#0076A8"));
        yeniHasta.getStyleClass().add("acil-secondary");
        yeniHasta.setMaxWidth(Double.MAX_VALUE);
        yeniHasta.setOnAction(e -> yeniHastaEkle());

        uygunHastaBilgisi.getStyleClass().add("acil-yardim");
        uygunHastaBilgisi.setWrapText(true);

        sikayetAlani.setPromptText("Hastanın şikâyetini yazın...");
        sikayetAlani.setWrapText(true);
        sikayetAlani.setPrefRowCount(3);

        oncelikSecimi.getItems().setAll(AcilKayit.Oncelik.values());
        oncelikSecimi.setPromptText("Öncelik seçiniz");
        oncelikSecimi.setMaxWidth(Double.MAX_VALUE);
        oncelikSecimi.setConverter(new StringConverter<AcilKayit.Oncelik>() {
            @Override
            public String toString(AcilKayit.Oncelik deger) {
                return deger == null ? "" : oncelikMetni(deger);
            }
            @Override
            public AcilKayit.Oncelik fromString(String metin) { return null; }
        });

        Button kaydet = new Button("Acil Kaydı Oluştur");
        kaydet.setGraphic(ikon("fas-user-plus", 15, "#FFFFFF"));
        kaydet.getStyleClass().addAll("primary-button", "acil-primary");
        kaydet.setMaxWidth(Double.MAX_VALUE);
        kaydet.setOnAction(e -> kayitOlustur());

        Button temizle = new Button("Formu Temizle");
        temizle.getStyleClass().add("acil-secondary");
        temizle.setMaxWidth(Double.MAX_VALUE);
        temizle.setOnAction(e -> formTemizle());

        FlowPane oncelikler = new FlowPane(6, 6,
                rozet("Kırmızı", "kirmizi"),
                rozet("Sarı", "sari"),
                rozet("Yeşil", "yesil"));

        Label aciklama = new Label("Önceliği yetkili kullanıcı belirler.");
        aciklama.getStyleClass().add("acil-yardim");
        aciklama.setWrapText(true);

        VBox panel = new VBox(11,
                panelBasligi("Yeni Acil Hasta Kaydı", "fas-user-plus"),
                alanBasligi("Kayıtlı hasta"), hastaSecimi, yeniHasta,
                uygunHastaBilgisi, new Separator(),
                alanBasligi("Hasta şikâyeti"), sikayetAlani,
                alanBasligi("Öncelik seviyesi"), oncelikSecimi,
                oncelikler, aciklama, kaydet, temizle
        );
        panel.setMinWidth(240);
        panel.getStyleClass().addAll("card", "acil-panel");
        return panel;
    }

    private Label alanBasligi(String metin) {
        Label l = new Label(metin);
        l.getStyleClass().add("acil-alan-baslik");
        return l;
    }

    private VBox tabloPaneliOlustur() {
        aramaAlani.setPromptText("Hasta veya kayıt numarası ara...");
        durumFiltresi.getItems().addAll(
                "Tümü", "Bekliyor", "Tedavide", "Tamamlandı", "İptal");
        durumFiltresi.setValue("Tümü");
        durumFiltresi.setMinWidth(115);
        oncelikFiltresi.getItems().addAll("Tüm öncelikler", "Kırmızı", "Sarı", "Yeşil");
        oncelikFiltresi.setValue("Tüm öncelikler");
        oncelikFiltresi.setMinWidth(125);
        aramaAlani.setMinWidth(100);
        HBox filtreler = new HBox(8, aramaAlani, durumFiltresi, oncelikFiltresi);
        filtreler.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(aramaAlani, Priority.ALWAYS);

        aramaAlani.textProperty().addListener((o, e, y) -> tabloGuncelle());
        durumFiltresi.valueProperty().addListener((o, e, y) -> tabloGuncelle());
        oncelikFiltresi.valueProperty().addListener((o, e, y) -> tabloGuncelle());

        tablo.getColumns().add(sutunOlustur("Kayıt No", AcilKayit::getKayitNo, 90));
        tablo.getColumns().add(sutunOlustur("Hasta", k -> k.getHasta().getAdSoyad(), 145));
        tablo.getColumns().add(sutunOlustur("Kabul", k ->
                k.getKayitZamani().format(DateTimeFormatter.ofPattern("HH:mm")), 65));
        tablo.getColumns().add(sutunOlustur("Şikâyet", AcilKayit::getSikayet, 160));

        TableColumn<AcilKayit, String> oncelik = sutunOlustur(
                "Öncelik", k -> oncelikMetni(k.getOncelik()), 95);
        oncelik.setCellFactory(c -> new TableCell<>() {
            @Override
            protected void updateItem(String metin, boolean bos) {
                super.updateItem(metin, bos);
                setText(null);
                setGraphic(null);
                if (!bos && metin != null) {
                    String renk = switch (metin) {
                        case "Kırmızı" -> "kirmizi";
                        case "Sarı" -> "sari";
                        default -> "yesil";
                    };
                    setGraphic(rozet(metin, renk));
                }
            }
        });
        tablo.getColumns().add(oncelik);

        tablo.getColumns().add(sutunOlustur("Doktor",
                k -> k.getDoktorNo() == null ? "Atanmadı" : k.getDoktorNo(), 105));

        TableColumn<AcilKayit, String> durum = sutunOlustur(
                "Durum", this::kayitDurumMetni, 118);
        durum.setCellFactory(c -> new TableCell<>() {
            @Override
            protected void updateItem(String metin, boolean bos) {
                super.updateItem(metin, bos);
                setText(null);
                setGraphic(null);
                if (!bos && metin != null) {
                    String renk = switch (metin) {
                        case "Bekliyor" -> "sari";
                        case "Tedavide" -> "mavi";
                        case "Tamamlandı", "Taburcu" -> "yesil";
                        case "Sevk edildi" -> "mavi";
                        default -> "gri";
                    };
                    setGraphic(rozet(metin, renk));
                }
            }
        });
        tablo.getColumns().add(durum);

        tablo.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        tablo.setPrefHeight(360);
        tablo.setMinHeight(220);
        tablo.setMinWidth(0);
        tablo.setPlaceholder(bosTabloOlustur());
        tablo.getSelectionModel().selectedItemProperty().addListener((o, eski, yeni) -> {
            doktorAlani.clear();
            bildirim.setVisible(false);
            bildirim.setManaged(false);
            islemDurumuGuncelle();
        });
        secimiTemizle.getStyleClass().add("acil-secondary");
        secimiTemizle.setFocusTraversable(true);
        secimiTemizle.setOnAction(e -> tabloSeciminiTemizle());
        secimiTemizle.setTooltip(new Tooltip("Hasta seçimini kaldır (Esc)"));
        HBox secimSatiri = new HBox(secimiTemizle);
        secimSatiri.setAlignment(Pos.CENTER_RIGHT);

        kirmiziBekleyen.getStyleClass().addAll("acil-rozet", "acil-rozet-kirmizi");
        sariBekleyen.getStyleClass().addAll("acil-rozet", "acil-rozet-sari");
        yesilBekleyen.getStyleClass().addAll("acil-rozet", "acil-rozet-yesil");
        Label oncelikBasligi = alanBasligi("Bekleyen öncelikleri");
        FlowPane ozet = new FlowPane(8, 6, oncelikBasligi,
                kirmiziBekleyen, sariBekleyen, yesilBekleyen);
        ozet.setAlignment(Pos.CENTER_LEFT);
        VBox panel = new VBox(13,
                panelBasligi("Acil Hasta Kayıtları", "fas-list-alt"),
                ozet, filtreler, tablo, secimSatiri);
        panel.setMinWidth(0);
        panel.getStyleClass().addAll("card", "acil-panel");
        return panel;
    }

    private VBox bosTabloOlustur() {
        StackPane simge = new StackPane(ikon("fas-clipboard-list", 26, "#0076A8"));
        simge.getStyleClass().add("acil-bos-ikon");
        simge.setMinSize(56, 56);
        simge.setMaxSize(56, 56);
        Label bosBaslik = new Label("Gösterilecek kayıt yok");
        bosBaslik.getStyleClass().add("acil-panel-baslik");
        Label bosAciklama = new Label(
                "Yeni bir acil hasta kaydı oluşturun veya filtreleri kontrol edin.");
        bosAciklama.getStyleClass().add("acil-yardim");
        bosAciklama.setWrapText(true);
        bosAciklama.setMaxWidth(280);
        bosAciklama.setTextAlignment(javafx.scene.text.TextAlignment.CENTER);
        VBox alan = new VBox(8, simge, bosBaslik, bosAciklama);
        alan.setAlignment(Pos.CENTER);
        return alan;
    }

    private Label rozet(String metin, String renk) {
        Label etiket = new Label(metin);
        etiket.getStyleClass().addAll("acil-rozet", "acil-rozet-" + renk);
        return etiket;
    }

    private String oncelikMetni(AcilKayit.Oncelik oncelik) {
        return switch (oncelik) {
            case KIRMIZI -> "Kırmızı";
            case SARI -> "Sarı";
            case YESIL -> "Yeşil";
        };
    }

    private String durumMetni(AcilKayit.Durum durum) {
        return switch (durum) {
            case BEKLIYOR -> "Bekliyor";
            case TEDAVIDE -> "Tedavide";
            case TAMAMLANDI -> "Tamamlandı";
            case IPTAL -> "İptal";
        };
    }

    private String kayitDurumMetni(AcilKayit kayit) {
        if ("TABURCU".equals(kayit.getCikisSonucu())) return "Taburcu";
        if ("SEVK".equals(kayit.getCikisSonucu())) return "Sevk edildi";
        return durumMetni(kayit.getDurum());
    }

    private TableColumn<AcilKayit, String> sutunOlustur(
            String baslik, Function<AcilKayit, String> deger, int genislik) {
        TableColumn<AcilKayit, String> sutun = new TableColumn<>(baslik);
        sutun.setPrefWidth(genislik);
        sutun.setCellValueFactory(v ->
                new SimpleStringProperty(deger.apply(v.getValue())));
        return sutun;
    }

    private VBox islemPaneliOlustur() {
        secimBilgisi.getStyleClass().add("acil-secim");
        secimBilgisi.setWrapText(true);
        doktorAlani.setPromptText("Doktor numarası");
        doktorAlani.setPrefWidth(150);

        doktorAta.getStyleClass().addAll("primary-button", "acil-primary");
        baslat.getStyleClass().addAll("primary-button", "acil-primary");
        tamamla.getStyleClass().addAll("primary-button", "acil-primary");
        iptal.getStyleClass().add("acil-secondary");
        detay.getStyleClass().add("acil-secondary");
        guncelle.getStyleClass().add("acil-secondary");
        taburcu.getStyleClass().addAll("primary-button", "acil-primary");
        sevk.getStyleClass().add("acil-secondary");
        detay.setGraphic(ikon("fas-id-card", 14, "#0076A8"));
        guncelle.setGraphic(ikon("fas-edit", 14, "#0076A8"));
        detay.setOnAction(e -> detayGoster());
        guncelle.setOnAction(e -> kayitDuzenle());
        taburcu.setOnAction(e -> taburcuOnayi());
        sevk.setOnAction(e -> sevkPenceresi());

        doktorAta.setOnAction(e -> islemYap(
                () -> {
                    servis.doktorAta(seciliKayit().getKayitNo(),
                            doktorAlani.getText().trim());
                    doktorAlani.clear();
                },
                "Doktor ataması tamamlandı."));
        baslat.setOnAction(e -> islemYap(
                () -> servis.tedaviBaslat(seciliKayit().getKayitNo()),
                "Tedavi süreci başlatıldı."));
        tamamla.setOnAction(e -> islemYap(
                () -> servis.tedaviTamamla(seciliKayit().getKayitNo()),
                "Tedavi kaydı tamamlandı."));
        iptal.setOnAction(e -> {
            AcilKayit kayit = tablo.getSelectionModel().getSelectedItem();
            if (kayit == null) return;
            Alert onay = new Alert(Alert.AlertType.CONFIRMATION);
            onay.setTitle("DC MEDİCA");
            onay.setHeaderText("Acil kaydı iptal et");
            onay.setContentText(kayit.getKayitNo() + " numaralı kaydı iptal etmek istiyor musunuz?");
            if (onay.showAndWait().orElse(ButtonType.CANCEL) == ButtonType.OK) {
                islemYap(() -> servis.kayitIptalEt(kayit.getKayitNo()), "Kayıt iptal edildi.");
            }
        });

        FlowPane kayitIslemleri = new FlowPane(8, 8, detay, guncelle, iptal);
        kayitIslemleri.setAlignment(Pos.CENTER_LEFT);
        FlowPane islemler = new FlowPane(8, 8,
                doktorAlani, doktorAta, baslat, tamamla);
        islemler.setAlignment(Pos.CENTER_LEFT);
        FlowPane cikisIslemleri = new FlowPane(8, 8, taburcu, sevk);
        cikisIslemleri.setAlignment(Pos.CENTER_LEFT);

        bildirim.getStyleClass().add("acil-bildirim");
        bildirim.setWrapText(true);
        bildirim.setVisible(false);
        bildirim.setManaged(false);

        VBox panel = new VBox(10,
                panelBasligi("Hasta İşlemleri", "fas-stethoscope"),
                secimBilgisi, kayitIslemleri, new Separator(),
                alanBasligi("Doktor ve tedavi işlemleri"), islemler,
                alanBasligi("Çıkış ve yönlendirme"), cikisIslemleri, bildirim);
        panel.getStyleClass().addAll("card", "acil-panel");
        return panel;
    }

    private void iletisimPenceresiStil(Dialog<?> pencere) {
        if (getScene() != null && getScene().getWindow() != null) {
            pencere.initOwner(getScene().getWindow());
        }
        pencere.getDialogPane().getStyleClass().add("acil-view");
        URL css = getClass().getResource("/css/acil-servis.css");
        if (css != null) pencere.getDialogPane().getStylesheets().add(css.toExternalForm());
    }

    private void detayGoster() {
        AcilKayit k = seciliKayit();
        Hasta h = k.getHasta();
        Dialog<Void> pencere = new Dialog<>();
        pencere.setTitle("DC MEDİCA | Hasta Detayı");
        pencere.setHeaderText(h.getAdSoyad() + " · " + k.getKayitNo());
        iletisimPenceresiStil(pencere);
        pencere.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);

        GridPane bilgiler = new GridPane();
        bilgiler.setHgap(20);
        bilgiler.setVgap(10);
        detaySatiri(bilgiler, 0, "Hasta numarası", h.getHastaNo());
        detaySatiri(bilgiler, 1, "Yaş / Kan grubu", h.getYas() + " / " + h.getKanGrubu());
        detaySatiri(bilgiler, 2, "Kabul zamanı", k.getKayitZamani()
                .format(DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm")));
        detaySatiri(bilgiler, 3, "Şikâyet", k.getSikayet());
        detaySatiri(bilgiler, 4, "Öncelik", oncelikMetni(k.getOncelik()));
        detaySatiri(bilgiler, 5, "Doktor", k.getDoktorNo() == null ? "Atanmadı" : k.getDoktorNo());
        detaySatiri(bilgiler, 6, "Durum", kayitDurumMetni(k));
        if (k.getSevkHedefi() != null) {
            detaySatiri(bilgiler, 7, "Sevk hedefi", k.getSevkHedefi());
        }

        Label gecmisBasligi = new Label("İşlem Geçmişi");
        gecmisBasligi.getStyleClass().add("acil-panel-baslik");
        ListView<String> gecmis = new ListView<>();
        gecmis.getItems().setAll(k.getIslemGecmisi());
        gecmis.setPrefHeight(180);
        gecmis.setPlaceholder(new Label("İşlem geçmişi bulunmuyor."));

        VBox icerik = new VBox(14, bilgiler, new Separator(), gecmisBasligi, gecmis);
        icerik.setPadding(new Insets(15, 8, 8, 8));
        ScrollPane kaydirma = new ScrollPane(icerik);
        kaydirma.setFitToWidth(true);
        kaydirma.setPrefViewportWidth(510);
        kaydirma.setPrefViewportHeight(430);
        pencere.getDialogPane().setContent(kaydirma);
        pencere.showAndWait();
    }

    private void detaySatiri(GridPane grid, int satir, String baslik, String deger) {
        Label etiket = alanBasligi(baslik);
        Label icerik = new Label(deger == null ? "Belirtilmedi" : deger);
        icerik.getStyleClass().add("acil-detay-deger");
        icerik.setWrapText(true);
        icerik.setMaxWidth(330);
        grid.addRow(satir, etiket, icerik);
    }

    private void kayitDuzenle() {
        AcilKayit k = seciliKayit();
        Dialog<ButtonType> pencere = new Dialog<>();
        pencere.setTitle("DC MEDİCA | Kayıt Düzenleme");
        pencere.setHeaderText(k.getKayitNo() + " · " + k.getHasta().getAdSoyad());
        iletisimPenceresiStil(pencere);

        TextArea sikayet = new TextArea(k.getSikayet());
        sikayet.setWrapText(true);
        sikayet.setPrefRowCount(4);
        ComboBox<AcilKayit.Oncelik> oncelik = new ComboBox<>();
        oncelik.getItems().setAll(AcilKayit.Oncelik.values());
        oncelik.setValue(k.getOncelik());
        oncelik.setMaxWidth(Double.MAX_VALUE);
        oncelik.setConverter(new StringConverter<AcilKayit.Oncelik>() {
            @Override
            public String toString(AcilKayit.Oncelik o) {
                return o == null ? "" : oncelikMetni(o);
            }
            @Override
            public AcilKayit.Oncelik fromString(String metin) { return null; }
        });
        Label hata = new Label();
        hata.getStyleClass().add("acil-form-hata");
        hata.setWrapText(true);
        Label bilgi = new Label("Öncelik değişikliği yetkili personelin kararını kaydeder.");
        bilgi.getStyleClass().add("acil-yardim");
        bilgi.setWrapText(true);

        VBox alan = new VBox(10, alanBasligi("Hasta şikâyeti"), sikayet,
                alanBasligi("Öncelik seviyesi"), oncelik, bilgi, hata);
        alan.setPadding(new Insets(14));
        alan.setPrefWidth(440);
        pencere.getDialogPane().setContent(alan);

        ButtonType kaydet = new ButtonType("Değişiklikleri Kaydet", ButtonBar.ButtonData.OK_DONE);
        pencere.getDialogPane().getButtonTypes().addAll(kaydet, ButtonType.CANCEL);
        Node dugme = pencere.getDialogPane().lookupButton(kaydet);
        dugme.getStyleClass().addAll("primary-button", "acil-primary");
        dugme.addEventFilter(ActionEvent.ACTION, olay -> {
            if (sikayet.getText().isBlank() || oncelik.getValue() == null) {
                hata.setText("Şikâyet ve öncelik alanlarını doldurunuz.");
                olay.consume();
            }
        });

        if (pencere.showAndWait().orElse(ButtonType.CANCEL) == kaydet) {
            islemYap(() -> servis.kayitGuncelle(k.getKayitNo(),
                    sikayet.getText().trim(), oncelik.getValue()), "Acil kayıt güncellendi.");
        }
    }

    private void taburcuOnayi() {
        AcilKayit k = seciliKayit();
        Alert onay = new Alert(Alert.AlertType.CONFIRMATION);
        onay.setTitle("DC MEDİCA");
        onay.setHeaderText("Taburcu kaydını tamamla");
        onay.setContentText(k.getHasta().getAdSoyad() + " için taburcu işlemi kaydedilsin mi?");
        if (onay.showAndWait().orElse(ButtonType.CANCEL) == ButtonType.OK) {
            islemYap(() -> servis.taburcuEt(k.getKayitNo()), "Taburcu kaydı tamamlandı.");
        }
    }

    private void sevkPenceresi() {
        AcilKayit k = seciliKayit();
        TextInputDialog pencere = new TextInputDialog();
        pencere.setTitle("DC MEDİCA | Sevk Kaydı");
        pencere.setHeaderText(k.getHasta().getAdSoyad() + " için sevk bilgisi");
        pencere.setContentText("Sevk edilen birim veya kurum:");
        iletisimPenceresiStil(pencere);
        Node tamam = pencere.getDialogPane().lookupButton(ButtonType.OK);
        tamam.addEventFilter(ActionEvent.ACTION, e -> {
            if (pencere.getEditor().getText().isBlank()) {
                pencere.getEditor().setPromptText("Birim veya kurum yazınız");
                e.consume();
            }
        });
        pencere.showAndWait().ifPresent(hedef -> islemYap(
                () -> servis.sevkEt(k.getKayitNo(), hedef.trim()), "Sevk kaydı tamamlandı."));
    }

    private void kayitOlustur() {
        islemYap(() -> {
            servis.kayitEkle(yeniKayitNo(), hastaSecimi.getValue(),
                    sikayetAlani.getText(), oncelikSecimi.getValue());
            formTemizle();
        }, "Yeni acil hasta kaydı oluşturuldu.");
    }

    private String yeniKayitNo() {
        int sayi = servis.getToplamKayitSayisi() + 1;
        while (true) {
            String numara = String.format("AC-%03d", sayi);
            if (servis.getKayitlar().stream()
                    .noneMatch(k -> k.getKayitNo().equals(numara))) {
                return numara;
            }
            sayi++;
        }
    }

    private AcilKayit seciliKayit() {
        AcilKayit kayit = tablo.getSelectionModel().getSelectedItem();
        if (kayit == null)
            throw new IllegalStateException("Lütfen tablodan bir hasta seçiniz!");
        return kayit;
    }

    private void formTemizle() {
        hastaSecimi.getSelectionModel().clearSelection();
        hastaSecimi.setValue(null);
        sikayetAlani.clear();
        oncelikSecimi.getSelectionModel().clearSelection();
        oncelikSecimi.setValue(null);
    }

    // Aktif acil kaydı olmayan hastalar kayıt formunda seçilebilir.
    private void uygunHastalariGuncelle() {
        Hasta secili = hastaSecimi.getValue();
        Set<String> aktifHastaNolari = servis.getKayitlar().stream()
                .filter(k -> k.getDurum() == AcilKayit.Durum.BEKLIYOR
                        || k.getDurum() == AcilKayit.Durum.TEDAVIDE)
                .map(k -> k.getHasta().getHastaNo())
                .collect(Collectors.toSet());
        List<Hasta> uygunlar = guncelHastalar().stream()
                .filter(h -> !aktifHastaNolari.contains(h.getHastaNo()))
                .toList();

        hastaSecimi.getItems().setAll(uygunlar);
        if (secili != null && uygunlar.contains(secili)) {
            hastaSecimi.setValue(secili);
        } else {
            hastaSecimi.setValue(null);
        }
        uygunHastaBilgisi.setText(uygunlar.size()
                + " hasta yeni acil kayda uygun. Listede olmayan hastayı ekleyebilirsiniz.");
    }

    // Hasta kayıt ekranı: yeni hastanın kişisel bilgileri ve otomatik hasta numarası.
    private void yeniHastaEkle() {
        Dialog<Hasta> pencere = new Dialog<>();
        pencere.setTitle("DC MEDİCA | Yeni Hasta");
        pencere.setHeaderText("Yeni hasta bilgilerini giriniz");
        if (getScene() != null && getScene().getWindow() != null) {
            pencere.initOwner(getScene().getWindow());
        }
        ButtonType olustur = new ButtonType("Hasta Oluştur", ButtonBar.ButtonData.OK_DONE);
        pencere.getDialogPane().getButtonTypes().addAll(olustur, ButtonType.CANCEL);
        pencere.getDialogPane().getStyleClass().add("acil-view");
        URL css = getClass().getResource("/css/acil-servis.css");
        if (css != null) pencere.getDialogPane().getStylesheets().add(css.toExternalForm());

        TextField ad = new TextField();
        TextField soyad = new TextField();
        TextField tc = new TextField();
        TextField telefon = new TextField();
        TextField yas = new TextField();
        ComboBox<String> kan = new ComboBox<>();
        kan.getItems().addAll("A+", "A-", "B+", "B-", "AB+", "AB-", "0+", "0-", "Bilinmiyor");
        kan.setMaxWidth(Double.MAX_VALUE);

        ad.setPromptText("Ad");
        soyad.setPromptText("Soyad");
        tc.setPromptText("11 haneli T.C. kimlik numarası");
        telefon.setPromptText("Telefon numarası");
        yas.setPromptText("Yaş");
        kan.setPromptText("Kan grubu");

        GridPane alanlar = new GridPane();
        alanlar.setHgap(12);
        alanlar.setVgap(10);
        ColumnConstraints etiketSutunu = new ColumnConstraints();
        etiketSutunu.setMinWidth(110);
        ColumnConstraints girdiSutunu = new ColumnConstraints();
        girdiSutunu.setHgrow(Priority.ALWAYS);
        alanlar.getColumnConstraints().addAll(etiketSutunu, girdiSutunu);

        alanlar.addRow(0, alanBasligi("Ad"), ad);
        alanlar.addRow(1, alanBasligi("Soyad"), soyad);
        alanlar.addRow(2, alanBasligi("T.C. kimlik no"), tc);
        alanlar.addRow(3, alanBasligi("Telefon"), telefon);
        alanlar.addRow(4, alanBasligi("Yaş"), yas);
        alanlar.addRow(5, alanBasligi("Kan grubu"), kan);

        Label yardim = new Label("Hasta oluşturulduktan sonra acil kayıt formunda otomatik seçilir.");
        yardim.getStyleClass().add("acil-yardim");
        yardim.setWrapText(true);
        Label hata = new Label();
        hata.getStyleClass().add("acil-form-hata");
        hata.setWrapText(true);

        VBox icerik = new VBox(12, alanlar, yardim, hata);
        icerik.setPadding(new Insets(16, 8, 12, 8));
        icerik.setPrefWidth(460);
        pencere.getDialogPane().setContent(icerik);

        final Hasta[] sonuc = new Hasta[1];
        Node onayDugmesi = pencere.getDialogPane().lookupButton(olustur);
        onayDugmesi.getStyleClass().addAll("primary-button", "acil-primary");
        onayDugmesi.addEventFilter(ActionEvent.ACTION, olay -> {
            try {
                String a = ad.getText().trim();
                String s = soyad.getText().trim();
                String kimlik = tc.getText().trim();
                String tel = telefon.getText().replaceAll("[\\s()-]", "");
                if (a.isBlank() || s.isBlank()) {
                    throw new IllegalArgumentException("Ad ve soyad boş olamaz.");
                }
                if (!kimlik.matches("[0-9]{11}")) {
                    throw new IllegalArgumentException("T.C. kimlik numarası 11 rakam olmalıdır.");
                }
                if (!tel.matches("[0-9]{10,11}")) {
                    throw new IllegalArgumentException("Telefon numarası 10 veya 11 rakam olmalıdır.");
                }
                if (guncelHastalar().stream().anyMatch(h -> kimlik.equals(h.getTcNo()))) {
                    throw new IllegalArgumentException("Bu kimlik numarasına ait hasta zaten kayıtlı.");
                }
                int hastaYasi;
                try {
                    hastaYasi = Integer.parseInt(yas.getText().trim());
                } catch (NumberFormatException ex) {
                    throw new IllegalArgumentException("Yaş tam sayı olarak girilmelidir.");
                }
                if (hastaYasi < 0 || hastaYasi > 120) {
                    throw new IllegalArgumentException("Yaş 0-120 arasında olmalıdır.");
                }
                if (kan.getValue() == null) {
                    throw new IllegalArgumentException("Kan grubu seçiniz.");
                }
                sonuc[0] = new Hasta(a, s, kimlik, tel,
                        yeniHastaNo(), hastaYasi, kan.getValue(), "Belirtilmedi");
                // Yeni hastayı ortak hastane kaydına ekle.
                hastayiKaydet(sonuc[0]);
            } catch (UnsupportedOperationException ex) {
                hata.setText("Hasta listesi düzenlemeye kapalı. Ortak hasta listesi bağlantısını kontrol edin.");
                olay.consume();
            } catch (RuntimeException ex) {
                hata.setText(ex.getMessage());
                olay.consume();
            }
        });

        pencere.setResultConverter(secim -> secim == olustur ? sonuc[0] : null);
        pencere.showAndWait().ifPresent(hasta -> {
            uygunHastalariGuncelle();
            hastaSecimi.setValue(hasta);
            sikayetAlani.requestFocus();
        });
    }

    private String yeniHastaNo() {
        int sayi = guncelHastalar().size() + 1;
        while (true) {
            String no = String.format("H%03d", sayi);
            boolean var = guncelHastalar().stream().anyMatch(h -> no.equals(h.getHastaNo()))
                    || servis.getKayitlar().stream().anyMatch(k -> no.equals(k.getHasta().getHastaNo()));
            if (!var) return no;
            sayi++;
        }
    }

    private void ekranGuncelle() {
        toplamSayisi.setText(String.valueOf(servis.getToplamKayitSayisi()));
        bekleyenSayisi.setText(String.valueOf(servis.getBekleyenHastaSayisi()));
        tedaviSayisi.setText(String.valueOf(servis.getTedavidekiHastaSayisi()));
        tamamlananSayisi.setText(String.valueOf(servis.getTamamlananHastaSayisi()));
        iptalSayisi.setText(String.valueOf(servis.getIptalKayitSayisi()));
        List<AcilKayit> bekleyenler = servis.bekleyenHastalar();
        kirmiziBekleyen.setText("Kırmızı  " + bekleyenler.stream()
                .filter(k -> k.getOncelik() == AcilKayit.Oncelik.KIRMIZI).count());
        sariBekleyen.setText("Sarı  " + bekleyenler.stream()
                .filter(k -> k.getOncelik() == AcilKayit.Oncelik.SARI).count());
        yesilBekleyen.setText("Yeşil  " + bekleyenler.stream()
                .filter(k -> k.getOncelik() == AcilKayit.Oncelik.YESIL).count());
        uygunHastalariGuncelle();
        tabloGuncelle();
        islemDurumuGuncelle();
    }

    private void tabloGuncelle() {
        AcilKayit eskiSecim = tablo.getSelectionModel().getSelectedItem();
        String arama = aramaAlani.getText().trim().toLowerCase(Locale.ROOT);
        String filtre = durumFiltresi.getValue();
        String oncelikF = oncelikFiltresi.getValue();

        List<AcilKayit> sonuc = servis.getKayitlar().stream()
                .filter(k -> filtre == null || filtre.equals("Tümü")
                        || durumMetni(k.getDurum()).equals(filtre))
                .filter(k -> oncelikF == null || oncelikF.equals("Tüm öncelikler")
                        || oncelikMetni(k.getOncelik()).equals(oncelikF))
                .filter(k -> k.getKayitNo().toLowerCase(Locale.ROOT).contains(arama)
                        || k.getHasta().getHastaNo().toLowerCase(Locale.ROOT).contains(arama)
                        || k.getHasta().getAdSoyad().toLowerCase(Locale.ROOT).contains(arama)
                        || k.getSikayet().toLowerCase(Locale.ROOT).contains(arama))
                .sorted(Comparator.comparing(AcilKayit::getDurum)
                        .thenComparing(AcilKayit::getOncelik)
                        .thenComparing(AcilKayit::getKayitZamani))
                .toList();
        tablo.getItems().setAll(sonuc);
        if (eskiSecim != null && sonuc.contains(eskiSecim)) {
            tablo.getSelectionModel().select(eskiSecim);
        } else {
            tablo.getSelectionModel().clearSelection();
            tablo.getFocusModel().focus(-1);
        }
        islemDurumuGuncelle();
    }

    private void tabloSeciminiTemizle() {
        if (tablo.getSelectionModel().getSelectedItem() == null) return;
        tablo.getSelectionModel().clearSelection();
        tablo.getFocusModel().focus(-1);
        doktorAlani.clear();
        bildirim.setVisible(false);
        bildirim.setManaged(false);
        islemDurumuGuncelle();
    }

    private void secimKisayollariniKur() {
        addEventFilter(javafx.scene.input.KeyEvent.KEY_PRESSED, e -> {
            if (e.getCode() == javafx.scene.input.KeyCode.ESCAPE
                    && tablo.getSelectionModel().getSelectedItem() != null) {
                // Açık seçim menülerinde Esc, önce menüyü kapatsın.
                if (hastaSecimi.isShowing() || oncelikSecimi.isShowing()
                        || durumFiltresi.isShowing() || oncelikFiltresi.isShowing()) return;
                tabloSeciminiTemizle();
                e.consume();
            }
        });
        addEventFilter(javafx.scene.input.MouseEvent.MOUSE_CLICKED, e -> {
            if (e.getButton() != javafx.scene.input.MouseButton.PRIMARY
                    || tablo.getSelectionModel().getSelectedItem() == null
                    || !(e.getTarget() instanceof Node)) return;
            Node n = (Node) e.getTarget();
            while (n != null && n != this) {
                if (n instanceof TableRow<?>) {
                    if (((TableRow<?>) n).isEmpty()) tabloSeciminiTemizle();
                    return; // Dolu hasta satırı normal seçilebilir.
                }
                if (n instanceof TableView<?> || n instanceof ButtonBase
                        || n instanceof TextInputControl || n instanceof ComboBoxBase<?>
                        || n instanceof ScrollBar) return;
                n = n.getParent();
            }
            if (n == this) tabloSeciminiTemizle(); // Etkileşimsiz boş alan.
        });
    }

    private void islemDurumuGuncelle() {
        AcilKayit k = tablo.getSelectionModel().getSelectedItem();
        boolean bekliyor = k != null && k.getDurum() == AcilKayit.Durum.BEKLIYOR;
        boolean tedavide = k != null && k.getDurum() == AcilKayit.Durum.TEDAVIDE;

        doktorAlani.setDisable(!bekliyor && !tedavide);
        doktorAta.setDisable(!bekliyor && !tedavide);
        baslat.setDisable(!bekliyor || k.getDoktorNo() == null);
        tamamla.setDisable(!tedavide);
        iptal.setDisable(!bekliyor);
        detay.setDisable(k == null);
        secimiTemizle.setDisable(k == null);
        guncelle.setDisable(!bekliyor && !tedavide);
        boolean tamamlandi = k != null && k.getDurum() == AcilKayit.Durum.TAMAMLANDI;
        boolean cikisYok = k != null && k.getCikisSonucu() == null;
        taburcu.setDisable(!tamamlandi || !cikisYok);
        sevk.setDisable((!tedavide && !tamamlandi) || !cikisYok);

        secimBilgisi.setText(k == null ? "İşlem yapmak için tablodan bir kayıt seçin."
                : k.getKayitNo() + " · " + k.getHasta().getAdSoyad()
                + " · Hasta no: " + k.getHasta().getHastaNo()
                + " · " + kayitDurumMetni(k)
                + " · " + k.getKayitZamani().format(DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm")));
    }

    private void islemYap(Runnable islem, String mesaj) {
        try {
            islem.run();
            ekranGuncelle();
            bildirim.setText(mesaj);
            bildirim.setManaged(true);
            bildirim.setVisible(true);
        } catch (RuntimeException hata) {
            Alert uyari = new Alert(Alert.AlertType.WARNING);
            uyari.setTitle("DC MEDİCA");
            uyari.setHeaderText("İşlem gerçekleştirilemedi");
            uyari.setContentText(hata.getMessage());
            uyari.showAndWait();
        }
    }
}

