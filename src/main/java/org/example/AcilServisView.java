
package org.example;

import javafx.beans.property.SimpleStringProperty;
import javafx.geometry.Insets;
import javafx.event.ActionEvent;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.*;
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
    private final java.util.function.Supplier<List<Hasta>> hastaKaynagi;
    private final java.util.function.Consumer<Hasta> hastaKaydedici;
    private final TextField hastaArama = new TextField();
    private final ComboBox<Hasta> hastaSecimi = new ComboBox<>();
    private final Button hastaSecimDugmesi = new Button("Hasta seçiniz");
    private final javafx.stage.Popup hastaSecimPopup = new javafx.stage.Popup();
    private final ListView<Hasta> hastaSonuclari = new ListView<>();
    private final Label hastaSonucSayisi = new Label();
    private final TextArea sikayetAlani = new TextArea();
    private final ComboBox<AcilKayit.Oncelik> oncelikSecimi = new ComboBox<>();
    // Ortak personel paneline geçildiğinde kaynak bu kayıt tipi üzerinden bağlanabilir.
    public record DoktorBilgisi(String no, String adSoyad, String brans, boolean musait) {}
    private final ComboBox<String> bransSecimi = new ComboBox<>();
    private final ComboBox<DoktorBilgisi> doktorAlani = new ComboBox<>();
    private final Label doktorOneri = new Label();
    private final Label doktorKaynakBilgisi = new Label();
    private final List<DoktorBilgisi> baslangicDoktorlari = ornekDoktorlariOku();
    private java.util.function.Supplier<List<DoktorBilgisi>> doktorKaynagi = () -> baslangicDoktorlari;
    private AcilKayit doktorIcinSeciliKayit;
    private boolean doktorDegisiklikModu;
    private final Button doktorDegisiklikAc = new Button("Başka Doktor Seç");
    private boolean doktorListeGuncelleniyor;
    private boolean ortakDoktorKaynagi;
    private final TextField aramaAlani = new TextField();
    private final ComboBox<String> durumFiltresi = new ComboBox<>();
    private final ComboBox<String> oncelikFiltresi = new ComboBox<>();
    private final Label uygunHastaBilgisi = new Label();
    private final Label formBildirim = new Label();
    // ACIL_V5_TASARIM: ekrandaki dinamik göstergeler.
    private final Button kirmiziFiltre = new Button();
    private final Button sariFiltre = new Button();
    private final Button yesilFiltre = new Button();
    private final GridPane triajGrafik = new GridPane();
    private final Label[][] triajDegerleri = new Label[3][4];
    private final String[] triajRenkleri = {"#E51C47", "#B58200", "#16935A"};
    private final String[] triajAcikRenkleri = {"#FFF0F3", "#FFF5DA", "#E8F8F0"};
    private final Label taburcuSayisi = new Label("0");
    private final Label sevkSayisi = new Label("0");
    // ACIL_V52: görsel son düzenleme ve canlı bekleme süreleri.
    private final HBox surecSatiri = new HBox(12);
    private final VBox surecPaneli = new VBox(14);
    private final Label surecHasta = new Label();
    private final Label kirmiziAlanSayisi = new Label();
    private final Label sariAlanSayisi = new Label();
    private final Label yesilAlanSayisi = new Label();
    private final VBox sonIslemler = new VBox(9);
    private final javafx.animation.Timeline beklemeSaati = new javafx.animation.Timeline(
            new javafx.animation.KeyFrame(javafx.util.Duration.seconds(30), e -> beklemeYenile()));
    // ACIL_V55: doktor ataması hatırlatmaları ve daha ferah hasta alanları.
    private static final long DOKTOR_ATAMA_HATIRLATMA_DK = 5;
    private final Label atamaUyariBaslik = new Label();
    private final Label atamaUyariOzet = new Label();
    private final VBox atamaUyariListe = new VBox(8);
    private final Button atamaUyariAc = new Button("Bekleyenleri göster");
    private ScrollPane sayfaKaydirma;
    private final Label nobetciMetni = new Label();
    private VBox nobetciPaneli() {
        nobetciMetni.setWrapText(true);
        VBox kutu = new VBox(8, bolumBasligi("Nöbetçi Doktorlar"), nobetciMetni);
        kutu.setStyle("-fx-background-color: white; -fx-padding: 16; -fx-background-radius: 12; -fx-border-color: #B18B45; -fx-border-radius: 12;");
        nobetciMetni.setStyle("-fx-text-fill: #103653; -fx-font-size: 14px;");
        return kutu;
    }
    private void nobetciYenile() {
        String metin = servis.nobetciDoktorlar().stream()
                .map(d -> d.getAdSoyad() + " · " + (d.isMusait() ? "Müsait" : "Meşgul"))
                .collect(java.util.stream.Collectors.joining("\n"));
        nobetciMetni.setText(metin.isEmpty() ? "Nöbet vardiyasında acil doktoru bulunmuyor." : metin);
    }
    private VBox sayfaIcerik;
    private final TableView<AcilKayit> tablo = new TableView<>();

    private final Label toplamSayisi = new Label("0");
    private final Label bekleyenSayisi = new Label("0");
    private final Label tedaviSayisi = new Label("0");
    private final Label tamamlananSayisi = new Label("0");
    private final Label iptalSayisi = new Label("0");

    private final Label secimBilgisi = new Label("İşlem yapmak için bir kayıt seçin.");
    private final Label bildirim = new Label();
    private final Button doktorAta = new Button("Doktor Ata");
    private final Button doktorSeciminiIptal = new Button("Doktor Seçimini İptal Et");
    private final Button doktorAtamasiniKaldir = new Button("Doktor Atamasını Kaldır");
    private final Button doktorDegistir = new Button("Doktor Değiştir");
    private final Button baslat = new Button("Tedaviyi Başlat");
    private final Button tamamla = new Button("Tedaviyi Tamamla");
    private final Button iptal = new Button("Kaydı İptal Et");
    // ACIL_V41_SECIM
    private final Button secimiTemizle = new Button("Seçimi Temizle");
    private final Button detay = new Button("Hasta Detayı ve Geçmiş");
    private final Button guncelle = new Button("Kaydı Güncelle");
    private final Button taburcu = new Button("Taburcu Et");
    private final Button sevk = new Button("Sevk Kaydı");

    private Runnable kaliciKaydet = () -> {};

    public void setKaliciKaydet(Runnable kaydet) {
        this.kaliciKaydet = Objects.requireNonNull(kaydet);
    }

    public AcilServisView(AcilServis servis, List<Hasta> hastalar) {
        this(servis, () -> hastalar, hasta -> hastalar.add(hasta));
    }

    public AcilServisView(AcilServis servis,
                          java.util.function.Supplier<List<Hasta>> hastaKaynagi,
                          java.util.function.Consumer<Hasta> hastaKaydedici) {
        this.servis = Objects.requireNonNull(servis);
        this.hastaKaynagi = Objects.requireNonNull(hastaKaynagi);
        this.hastaKaydedici = Objects.requireNonNull(hastaKaydedici);
        getStyleClass().add("acil-view");
        URL css = getClass().getResource("/css/acil-servis.css");
        if (css != null) {
            getStylesheets().add(css.toExternalForm());
        }
        ekranOlustur();
        secimKisayollariniKur();
        ekranGuncelle();
        // Ekran sahneden ayrıldığında zamanlayıcı durur, arka planda gereksiz çalışmaz.
        beklemeSaati.setCycleCount(javafx.animation.Animation.INDEFINITE);
        sceneProperty().addListener((obs, eski, yeni) -> {
            if (yeni == null) { beklemeSaati.stop(); girisEfektiDurdur(); }
            else { ekranGuncelle(); beklemeSaati.play(); girisEfektiBaslat(); }
        });
    }

    // Önceki menü bağlantılarıyla uyumluluk korunur.
    public AcilServisView(AcilServis servis, List<Hasta> hastalar, boolean sunumModu) {
        this(servis, hastalar);
    }

    // Ana ekranı birbirinden bağımsız bölümlere ayırıyoruz.
    // ScrollPane tüm sayfayı kaydırır; tablo da kendi kayıtları içinde kaydırılabilir.
    private void ekranOlustur() {
        sayfaIcerik = new VBox(24);
        sayfaIcerik.getStyleClass().add("acil-icerik");

        GridPane istatistikler = new GridPane();
        istatistikler.setHgap(12);
        istatistikler.setVgap(12);
        for (int i = 0; i < 5; i++) {
            ColumnConstraints sutun = new ColumnConstraints();
            sutun.setPercentWidth(20);
            sutun.setHgrow(Priority.ALWAYS);
            istatistikler.getColumnConstraints().add(sutun);
        }
        String[] basliklar = {"Toplam kayıt", "Bekleyen hasta", "Tedavide", "Tamamlanan", "İptal edilen"};
        Label[] sayilar = {toplamSayisi, bekleyenSayisi, tedaviSayisi, tamamlananSayisi, iptalSayisi};
        String[] ikonlar = {"fas-clipboard-list", "fas-clock", "fas-stethoscope", "fas-check-circle", "fas-times-circle"};
        String[] renkler = {"mavi", "sari", "mavi", "yesil", "kirmizi"};
        for (int i = 0; i < 5; i++) {
            VBox kart = kartOlustur(basliklar[i], sayilar[i], ikonlar[i]);
            kart.getStyleClass().add("acil-kpi-" + renkler[i]);
            istatistikler.add(kart, i, 0);
        }

        VBox form = kayitPaneliOlustur();
        VBox liste = tabloPaneliOlustur();
        // Tablo artık form nedeniyle daralmaz. Dar ekranda kendi yatay çubuğu kullanılır.
        form.setMaxWidth(Double.MAX_VALUE);
        liste.setMinWidth(0);
        VBox yerlesim = new VBox(18, liste, form);
        yerlesim.setFillWidth(true);

        sayfaIcerik.getChildren().addAll(ustPanelOlustur(), bolumBasligi("Acil Hasta Kayıtları"),
                istatistikler, nobetciPaneli(), doktorUyariPaneli(), triajPaneliOlustur(), yerlesim,
                islemPaneliOlustur(), bolumBasligi("Acil Servis Hareketleri"), hareketPaneliOlustur(),
                bolumBasligi("Triaj Alanları"), triajFotoKartlari(),
                bolumBasligi("Çıkış ve Yönlendirme"), cikisKartlariOlustur());

        sayfaKaydirma = new ScrollPane(sayfaIcerik);
        sayfaKaydirma.getStyleClass().add("acil-scroll");
        sayfaKaydirma.setFitToWidth(true);
        sayfaKaydirma.setFocusTraversable(false);
        sayfaKaydirma.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        sayfaKaydirma.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        VBox.setVgrow(sayfaKaydirma, Priority.ALWAYS);
        getChildren().add(sayfaKaydirma);
    }

    // ACIL_V62: Sunum amaçlı EKG animasyonu, gerçek hasta ölçümü değildir.
    private javafx.scene.canvas.Canvas girisEkg;
    private javafx.animation.AnimationTimer girisAnimasyonu;
    private SirenOynatici siren;

    // Ses, JavaFX animasyonundan ayrı ve tamponlu bir iş parçacığında oynar.
    private final class SirenOynatici implements Runnable {
        private volatile boolean durdu;
        private volatile javax.sound.sampled.SourceDataLine hat;

        void durdur() {
            durdu = true;
            var h = hat;
            if (h != null) { h.stop(); h.flush(); h.close(); }
        }

        @Override public void run() {
            try (var raw = getClass().getResourceAsStream("/audio/acil-siren.wav")) {
                if (raw == null || durdu) return;
                try (var audio = javax.sound.sampled.AudioSystem.getAudioInputStream(
                        new java.io.BufferedInputStream(raw))) {
                    var format = audio.getFormat();
                    byte[] veri = audio.readAllBytes();
                    if (durdu) return;
                    try (var h = javax.sound.sampled.AudioSystem.getSourceDataLine(format)) {
                        h.open(format, (int) (format.getFrameRate() * format.getFrameSize() / 4));
                        hat = h;
                        if (durdu) return;
                        int parca = 4096 - (4096 % format.getFrameSize());
                        // İlk parça hazırlanır; sonra hat başlatılır.
                        int konum = h.write(veri, 0, Math.min(parca, veri.length));
                        if (durdu) return;
                        h.start();
                        while (!durdu && konum < veri.length) {
                            int yazilan = h.write(veri, konum, Math.min(parca, veri.length - konum));
                            if (yazilan <= 0) break;
                            konum += yazilan;
                        }
                        if (!durdu) h.drain();
                    } finally { hat = null; }
                }
            } catch (Exception ex) {
                if (!durdu) System.err.println("Acil servis sesi: " + ex.getMessage());
            }
        }
    }
    private final javafx.animation.PauseTransition girisSure =
            new javafx.animation.PauseTransition(javafx.util.Duration.seconds(6));

    private double ekgTepe(double p, double merkez, double genislik) {
        double fark = (p - merkez) / genislik;
        return Math.exp(-0.5 * fark * fark);
    }

    // Her atışın yüksekliği değişir; P, QRS ve T benzeri kesintisiz dalga.
    private double ekgDalga(double zaman) {
        double atis = zaman / 0.82;
        double n = Math.floor(atis);
        double p = atis - n;
        double genlik = 0.86 + 0.16 * Math.sin(n * 1.71)
                + 0.10 * Math.cos(n * 0.83);
        return genlik * (3.2 * ekgTepe(p, 0.17, 0.045)
                - 4.5 * ekgTepe(p, 0.34, 0.018)
                + 24 * ekgTepe(p, 0.39, 0.018)
                - 9 * ekgTepe(p, 0.44, 0.026)
                + 6 * ekgTepe(p, 0.65, 0.075));
    }

    private void ekgCiz(double saniye) {
        if (girisEkg == null) return;
        var g = girisEkg.getGraphicsContext2D();
        double w = girisEkg.getWidth(), h = girisEkg.getHeight();
        g.clearRect(0, 0, w, h);
        g.setStroke(Color.web("#5CE4E9"));
        g.setLineWidth(2.2);
        g.setLineCap(javafx.scene.shape.StrokeLineCap.ROUND);
        g.setLineJoin(javafx.scene.shape.StrokeLineJoin.ROUND);
        g.beginPath();
        for (int x = 0; x <= (int) w; x++) {
            double y = 31 - ekgDalga(saniye - (1 - x / w) * 2.15);
            if (x == 0) g.moveTo(x, y); else g.lineTo(x, y);
        }
        g.stroke();
    }

    private void girisEfektiBaslat() {
        girisEfektiDurdur();
        if (girisEkg == null || getScene() == null) return;
        siren = new SirenOynatici();
        Thread sesThread = new Thread(siren, "acil-siren");
        sesThread.setDaemon(true);
        sesThread.start();
        girisAnimasyonu = new javafx.animation.AnimationTimer() {
            private long baslangic = -1;
            @Override public void handle(long simdi) {
                if (baslangic < 0) baslangic = simdi;
                ekgCiz((simdi - baslangic) / 1_000_000_000.0);
            }
        };
        girisAnimasyonu.start();
        girisSure.setOnFinished(e -> {
            if (girisAnimasyonu != null) { girisAnimasyonu.stop(); girisAnimasyonu = null; }
        });
        girisSure.playFromStart();
    }

    private void girisEfektiDurdur() {
        girisSure.stop();
        if (girisAnimasyonu != null) { girisAnimasyonu.stop(); girisAnimasyonu = null; }
        if (siren != null) { siren.durdur(); siren = null; }
        // Son çizgi ekranda sabit kalır; yeni girişte hareket yeniden başlar.
    }

    // Banner bir fotoğraf ve gerçek JavaFX metinlerinden oluşur.
    // Yazılar resmin içine gömülü değildir, böylece okunaklı kalır.
    private StackPane ustPanelOlustur() {
        StackPane panel = new StackPane();
        panel.getStyleClass().add("acil-v5-hero");
        panel.setMinHeight(270);
        panel.setPrefHeight(300);
        panel.setMaxHeight(320);
        panel.setMaxWidth(Double.MAX_VALUE);
        // Tek panoramik fotoğraf: metin ve ambulans arasında sert birleştirme çizgisi yok.
        Region foto = new Region();
        foto.getStyleClass().add("acil-v52-hero-foto");
        foto.setMouseTransparent(true);
        Region golge = new Region();
        golge.getStyleClass().add("acil-v5-hero-golge");
        golge.setMouseTransparent(true);
        Label kategori = new Label("DC MEDICA");
        kategori.getStyleClass().add("acil-hero-kategori");
        Label baslik = new Label("Acil Servis Yönetimi");
        baslik.getStyleClass().add("acil-hero-baslik");
        baslik.setWrapText(true);
        Label alt = new Label("Hasta kabulü, triaj ve tedavi süreçleri");
        alt.getStyleClass().add("acil-hero-aciklama");
        alt.setWrapText(true);
        // Dekoratif EKG çizgisi, bir hastanın gerçek ölçümü değildir.
        javafx.scene.canvas.Canvas ekg = new javafx.scene.canvas.Canvas(285, 48);
        ekg.setMouseTransparent(true);
        girisEkg = ekg;
        ekgCiz(0);
        VBox metin = new VBox(12, kategori, baslik, alt, ekg);
        metin.getStyleClass().add("acil-v5-hero-metin");
        metin.setAlignment(Pos.CENTER_LEFT);
        metin.setMaxWidth(460);
        StackPane.setAlignment(metin, Pos.CENTER_LEFT);
        panel.getChildren().addAll(foto, golge, metin);
        Rectangle clip = new Rectangle();
        clip.widthProperty().bind(panel.widthProperty());
        clip.heightProperty().bind(panel.heightProperty());
        clip.setArcWidth(22); clip.setArcHeight(22);
        panel.setClip(clip);
        return panel;
    }

    private HBox bolumBasligi(String metin) {
        Region cizgi = new Region();
        cizgi.getStyleClass().add("acil-v5-baslik-cizgi");
        cizgi.setMinSize(5, 28); cizgi.setMaxSize(5, 28);
        Label baslik = new Label(metin);
        baslik.getStyleClass().add("acil-v5-bolum-baslik");
        baslik.setWrapText(true);
        HBox satir = new HBox(12, cizgi, baslik);
        satir.setAlignment(Pos.CENTER_LEFT);
        return satir;
    }

    // Her renk düğmesi, bekleyen kayıtları o önceliğe göre filtreler.
    // Grafiğin altındaki renk şeridinin genişliği gerçek hasta sayılarına bağlıdır.
    private VBox triajPaneliOlustur() {
        Label baslik = new Label("Öncelik Dağılımı (Triaj)");
        baslik.getStyleClass().add("acil-v51-triaj-baslik");

        Button[] dugmeler = {kirmiziFiltre, sariFiltre, yesilFiltre};
        String[] adlar = {"Kırmızı", "Sarı", "Yeşil"};

        triajGrafik.setHgap(14);

        for (int i = 0; i < 3; i++) {
            Button b = dugmeler[i];
            String ad = adlar[i];
            String renk = triajRenkleri[i];
            String acik = triajAcikRenkleri[i];

            Region serit = new Region();
            serit.setMinHeight(5);
            serit.setStyle("-fx-background-color:" + renk
                    + "; -fx-background-radius:12 12 0 0;");

            StackPane kalp = new StackPane(
                    ikon("fas-heartbeat", 24, renk));
            kalp.setMinSize(42,42);
            kalp.setMaxSize(42,42);
            kalp.setStyle("-fx-background-color:" + acik
                    + "; -fx-background-radius:10;");

            Label adEtiketi = triajYazi(ad + " Alan", 16, renk, true);
            HBox ust = new HBox(10, kalp, adEtiketi);
            ust.setAlignment(Pos.CENTER_LEFT);

            triajDegerleri[i][0] = triajYazi("0", 32, renk, true);

            VBox toplam = new VBox(1,
                    triajDegerleri[i][0],
                    triajYazi("Aktif hasta", 12, "#557283", false));

            triajDegerleri[i][1] = triajYazi("0", 14, "#103653", true);
            triajDegerleri[i][2] = triajYazi("0", 14, "#103653", true);
            triajDegerleri[i][3] = triajYazi("0", 14, "#103653", true);

            Label yonlendir = triajYazi(
                    "Hastaları görüntüle  →", 13, renk, true);

            yonlendir.setMaxWidth(Double.MAX_VALUE);
            yonlendir.setAlignment(Pos.CENTER);
            yonlendir.setPadding(new Insets(9));

            yonlendir.setStyle(yonlendir.getStyle()
                    + "-fx-background-color:" + acik
                    + "; -fx-background-radius:8;");

            VBox icerik = new VBox(12,
                    ust,
                    toplam,
                    new Separator(),
                    triajDurumSatiri("Bekliyor", "fas-clock",
                            "#B78114", triajDegerleri[i][1]),
                    triajDurumSatiri("Tedavide", "fas-stethoscope",
                            "#187DA7", triajDegerleri[i][2]),
                    triajDurumSatiri("Tamamlandı", "fas-check-circle",
                            "#21946A", triajDegerleri[i][3]),
                    yonlendir);

            icerik.setPadding(new Insets(14));

            VBox kart = new VBox(serit, icerik);

            kart.prefWidthProperty().bind(
                    javafx.beans.binding.Bindings.max(
                            0, b.widthProperty().subtract(4)));

            b.setGraphic(kart);
            b.setContentDisplay(ContentDisplay.GRAPHIC_ONLY);
            b.setAlignment(Pos.CENTER);
            b.setMinWidth(0);
            b.setMaxWidth(Double.MAX_VALUE);
            b.setMinHeight(Region.USE_PREF_SIZE);
            b.setCursor(javafx.scene.Cursor.HAND);
            b.setAccessibleText(ad + " Alan hastalarını görüntüle");
            b.setOnAction(e -> triajFiltrele(ad));

            triajKartStili(b, renk, false);

            ColumnConstraints c = new ColumnConstraints();
            c.setPercentWidth(100.0 / 3);
            c.setHgrow(Priority.ALWAYS);

            triajGrafik.getColumnConstraints().add(c);
            triajGrafik.add(b, i, 0);
        }

        Label kapsam = triajYazi(
                "Aktif = bekleyen + tedavide | Tamamlanan: tüm kayıtlar",
                12, "#557283", false);

        kapsam.setWrapText(true);

        VBox panel = new VBox(14, baslik, triajGrafik, kapsam);
        panel.getStyleClass().add("acil-v51-triaj");

        return panel;
    }

    private Label triajYazi(String metin, int boyut,
                            String renk, boolean kalin) {
        Label l = new Label(metin);
        l.setStyle("-fx-font-size:" + boyut
                + "px; -fx-text-fill:" + renk
                + "; -fx-font-weight:"
                + (kalin ? "bold" : "normal") + ";");
        return l;
    }

    private HBox triajDurumSatiri(String ad, String simge,
                                 String renk, Label deger) {
        Region bos = new Region();
        HBox.setHgrow(bos, Priority.ALWAYS);

        HBox satir = new HBox(8,
                ikon(simge, 15, renk),
                triajYazi(ad, 13, "#36566B", false),
                bos, deger);

        satir.setAlignment(Pos.CENTER_LEFT);
        return satir;
    }

    private void triajKartStili(Button b, String renk, boolean secili) {
        b.setStyle("-fx-background-color:white;"
                + "-fx-background-radius:12;"
                + "-fx-border-radius:12;"
                + "-fx-padding:0;"
                + "-fx-border-width:2;"
                + "-fx-border-color:"
                + (secili ? renk : "#D9E8EF") + ";");
    }

    // Aynı filtreye ikinci kez basıldığında tüm kayıtlar tekrar gösterilir.
    private void triajFiltrele(String renk) {
        boolean ayni = "Tümü".equals(durumFiltresi.getValue()) && renk.equals(oncelikFiltresi.getValue());
        durumFiltresi.setValue("Tümü");
        oncelikFiltresi.setValue(ayni ? "Tüm öncelikler" : renk);
    }

    // Bölümler hasta sayısı oranında genişler; küçük/boş gruplar okunabilsin diye
    // görsel segmentin asgari genişliğini koruyoruz. Sayılar her zaman gerçek kayıtlardan.
    private void triajGrafikGuncelle() {
        Label[] kartlar = {
            kirmiziAlanSayisi, sariAlanSayisi, yesilAlanSayisi
        };

        AcilKayit.Oncelik[] renkler = {
            AcilKayit.Oncelik.KIRMIZI,
            AcilKayit.Oncelik.SARI,
            AcilKayit.Oncelik.YESIL
        };

        for (int i = 0; i < 3; i++) {
            AcilKayit.Oncelik renk = renkler[i];

            List<AcilKayit> grup = servis.getKayitlar().stream()
                    .filter(k -> k.getOncelik() == renk).toList();

            long bekleyen = grup.stream()
                    .filter(k -> k.getDurum()
                            == AcilKayit.Durum.BEKLIYOR).count();

            long tedavi = grup.stream()
                    .filter(k -> k.getDurum()
                            == AcilKayit.Durum.TEDAVIDE).count();

            long tamam = grup.stream()
                    .filter(k -> k.getDurum()
                            == AcilKayit.Durum.TAMAMLANDI).count();

            triajDegerleri[i][0].setText(
                    String.valueOf(bekleyen + tedavi));

            triajDegerleri[i][1].setText(String.valueOf(bekleyen));
            triajDegerleri[i][2].setText(String.valueOf(tedavi));
            triajDegerleri[i][3].setText(String.valueOf(tamam));

            kartlar[i].setText(bekleyen + " bekleyen · "
                    + tedavi + " tedavide · "
                    + tamam + " tamamlanan");
        }
    }

    // Fotoğraf kartı klinik sınıflandırma yapmaz; yalnızca mevcut önceliğe göre listeyi filtreler.
    private HBox triajFotoKartlari() {
        Button k = fotoKart("Kırmızı Alan", "acil-foto-triaj-kirmizi", kirmiziAlanSayisi,
                () -> triajKartTikla("Kırmızı"));
        Button s = fotoKart("Sarı Alan", "acil-foto-triaj-sari", sariAlanSayisi,
                () -> triajKartTikla("Sarı"));
        Button y = fotoKart("Yeşil Alan", "acil-foto-triaj-yesil", yesilAlanSayisi,
                () -> triajKartTikla("Yeşil"));
        HBox satir = new HBox(16, k,s,y);
        for (Button b : new Button[]{k,s,y}) HBox.setHgrow(b, Priority.ALWAYS);
        return satir;
    }

    private void triajKartTikla(String renk) {
        aramaAlani.clear();
        durumFiltresi.setValue("Tümü");
        oncelikFiltresi.setValue(renk);
        tabloGuncelle();
        tabloyaKaydir();
    }

    private void tabloyaKaydir() {
        if (sayfaKaydirma != null && tablo.getScene() != null) {
            double y = sayfaIcerik.sceneToLocal(tablo.localToScene(0,0)).getY();
            double alan = sayfaIcerik.getHeight() - sayfaKaydirma.getViewportBounds().getHeight();
            if (alan > 0) sayfaKaydirma.setVvalue(Math.max(0, Math.min(1, (y-80)/alan)));
        }
    }

    private VBox hareketPaneliOlustur() {
        VBox panel = new VBox(12, sonIslemler);
        panel.getStyleClass().addAll("acil-panel", "acil-v51-hareket");
        return panel;
    }

    // Mevcut kayıtların tarihli işlem geçmişlerini birleştirip en son altı hareketi gösterir.
    // Bu gösterge yalnızca bellekteki kayıtları kullanır; ayrı bir bildirim sistemi değildir.
    private record Hareket(java.time.LocalDateTime zaman, String ad, String no, String islem) {}
    private void hareketleriGuncelle() {
        sonIslemler.getChildren().clear();
        java.util.List<Hareket> hareketler = new java.util.ArrayList<>();
        DateTimeFormatter bicim = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm:ss");
        for (AcilKayit k : servis.getKayitlar()) {
            for (String satir : k.getIslemGecmisi()) {
                int ayrac = satir.indexOf(" · ");
                if (ayrac < 0) continue;
                try {
                    java.time.LocalDateTime tarih = java.time.LocalDateTime.parse(satir.substring(0, ayrac), bicim);
                    hareketler.add(new Hareket(tarih, k.getHasta().getAdSoyad(), k.getKayitNo(), satir.substring(ayrac+3)));
                } catch (java.time.format.DateTimeParseException e) {
                    // Eski biçimli kayıtların ekranı bozmasını önleriz.
                }
            }
        }
        hareketler.sort(Comparator.comparing(Hareket::zaman).reversed());
        if (hareketler.isEmpty()) sonIslemler.getChildren().add(new Label("Henüz işlem kaydı bulunmuyor."));
        hareketler.stream().limit(6).forEach(h -> {
            Label islem = new Label(h.islem()); islem.setWrapText(true);
            islem.getStyleClass().add("acil-v51-hareket-baslik");
            Label kisi = new Label(h.ad() + " · " + h.no());
            kisi.getStyleClass().add("acil-yardim");
            VBox metin = new VBox(4, islem, kisi);
            HBox.setHgrow(metin, Priority.ALWAYS);
            Label saat = new Label(h.zaman().format(DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm")));
            saat.getStyleClass().add("acil-yardim");
            StackPane simge = new StackPane(ikon("fas-clipboard-check", 19, "#0076A8"));
            simge.getStyleClass().add("acil-v51-hareket-ikon");
            simge.setMinSize(42,42); simge.setMaxSize(42,42);
            HBox satir = new HBox(12, simge, metin, saat);
            satir.setAlignment(Pos.CENTER_LEFT);
            satir.getStyleClass().add("acil-v51-hareket-satir");
            sonIslemler.getChildren().add(satir);
        });
    }

    // Bekleme süresini sadece BEKLIYOR durumunda gösteriyoruz.
    private VBox doktorUyariPaneli() {
        atamaUyariBaslik.getStyleClass().add("acil-v53-uyari-baslik");
        atamaUyariOzet.getStyleClass().add("acil-yardim");
        atamaUyariOzet.setWrapText(true);
        VBox metin = new VBox(5, atamaUyariBaslik, atamaUyariOzet);
        HBox.setHgrow(metin, Priority.ALWAYS);
        atamaUyariAc.getStyleClass().add("acil-secondary");
        atamaUyariAc.setOnAction(e -> {
            boolean acik = !atamaUyariListe.isVisible();
            atamaUyariListe.setVisible(acik); atamaUyariListe.setManaged(acik);
            atamaUyariAc.setText(acik ? "Listeyi gizle" : "Bekleyenleri göster");
        });
        HBox ust = new HBox(12, ikon("fas-bell", 23, "#A96505"), metin, atamaUyariAc);
        ust.setAlignment(Pos.CENTER_LEFT);
        atamaUyariListe.setVisible(false); atamaUyariListe.setManaged(false);
        VBox kart = new VBox(12, ust, atamaUyariListe);
        kart.getStyleClass().add("acil-v53-uyari");
        return kart;
    }

    // Bu eşik proje içi idari hatırlatmadır; tıbbi öncelik veya tanı belirlemez.
    private void doktorUyarilariniGuncelle() {
        List<AcilKayit> bekleyen = servis.getKayitlar().stream()
                .filter(k -> k.getDurum() == AcilKayit.Durum.BEKLIYOR)
                .sorted(Comparator.comparing(AcilKayit::getKayitZamani)).toList();

        long atanmayan = bekleyen.stream()
                .filter(k -> !doktorAtanmis(k)).count();

        long geciken = bekleyen.stream()
                .filter(k -> !doktorAtanmis(k))
                .filter(k -> java.time.Duration.between(
                    k.getKayitZamani(), java.time.LocalDateTime.now())
                    .toMinutes() >= DOKTOR_ATAMA_HATIRLATMA_DK).count();

        atamaUyariBaslik.setText("Bekleyen Hasta Takibi");

        atamaUyariOzet.setText("Toplam bekleyen: " + bekleyen.size()
                + "  |  Doktor atanan: " + (bekleyen.size() - atanmayan)
                + "  |  Doktor atanmayan: " + atanmayan + "\n"
                + (bekleyen.isEmpty() ? "Bekleyen hasta bulunmuyor."
                : atanmayan == 0 ? "Bekleyen tüm hastalara doktor atanmış."
                : geciken == 0 ? "5 dakikayı aşan atanmamış kayıt yok."
                : geciken + " kayıt en az 5 dakikadır doktor ataması bekliyor."));

        atamaUyariAc.setDisable(false);
        atamaUyariListe.getChildren().clear();

        if (bekleyen.isEmpty()) {
            atamaUyariListe.getChildren().add(
                    new Label("Bekleyen hasta bulunmuyor."));
        }
        for (AcilKayit k : bekleyen) {
            Label hasta = new Label(k.getHasta().getAdSoyad()
                    + " · " + k.getKayitNo()
                    + " · " + (doktorAtanmis(k)
                    ? "Doktor: " + doktorIsmi(k.getDoktorNo())
                    : "Doktor atanmamış"));
            hasta.getStyleClass().add("acil-v53-gecmis-olay"); hasta.setWrapText(true);
            HBox.setHgrow(hasta, Priority.ALWAYS);
            Button incele = new Button("Kaydı aç");
            incele.getStyleClass().add("acil-secondary");
            incele.setOnAction(e -> {
                aramaAlani.clear();
                durumFiltresi.setValue("Tümü");
                oncelikFiltresi.setValue("Tüm öncelikler");
                tablo.getSelectionModel().select(k);
                tablo.scrollTo(k);
                tabloyaKaydir();
            });
            HBox satir = new HBox(10, hasta, rozet(beklemeMetni(k), "sari"), incele);
            satir.setAlignment(Pos.CENTER_LEFT);
            satir.getStyleClass().add("acil-v53-gecmis-satir");
            atamaUyariListe.getChildren().add(satir);
        }
    }

    private String beklemeMetni(AcilKayit k) {
        if (k.getDurum() != AcilKayit.Durum.BEKLIYOR) return "—";
        long dk = Math.max(0, java.time.Duration.between(k.getKayitZamani(),
                java.time.LocalDateTime.now()).toMinutes());
        return dk >= 60 ? (dk/60) + " sa " + (dk%60) + " dk" : dk + " dk";
    }
    private void beklemeYenile() {
        nobetciYenile();
        if (!toplamSayisi.getText().equals(String.valueOf(servis.getToplamKayitSayisi()))
                || !bekleyenSayisi.getText().equals(String.valueOf(servis.getBekleyenHastaSayisi()))
                || !tedaviSayisi.getText().equals(String.valueOf(servis.getTedavidekiHastaSayisi()))
                || !tamamlananSayisi.getText().equals(String.valueOf(servis.getTamamlananHastaSayisi()))
                || !iptalSayisi.getText().equals(String.valueOf(servis.getIptalKayitSayisi()))) ekranGuncelle();
        tablo.refresh(); doktorUyarilariniGuncelle();
        if (doktorIcinSeciliKayit != null && !doktorAlani.isShowing() && !bransSecimi.isShowing())
            doktorSecenekleriniGuncelle();
        baslat.setDisable(!tedaviyeUygun(tablo.getSelectionModel().getSelectedItem()));
    }


    // Fotoğraflı kartlar gerçek işlemleri çağırır, sadece dekorasyon değildir.
    private HBox cikisKartlariOlustur() {
        Button b1 = fotoKart("Taburcu İşlemleri", "acil-foto-taburcu", taburcuSayisi,
                () -> cikisKartTikla(taburcu, "Tedavisi tamamlanmış, çıkış bekleyen hastalar."));
        Button b2 = fotoKart("Sevk İşlemleri", "acil-foto-sevk", sevkSayisi,
                () -> cikisKartTikla(sevk, "Sevk işlemine uygun hastalar."));
        Button b3 = fotoKart("İşlem Geçmişi", "acil-foto-gecmis", new Label("Hasta ara ve geçmişi görüntüle"),
                () -> cikisKartTikla(detay, "Tüm hasta kayıtları ve işlem geçmişleri."));
        HBox satir = new HBox(16, b1, b2, b3);
        for (Button b : new Button[]{b1,b2,b3}) HBox.setHgrow(b, Priority.ALWAYS);
        return satir;
    }

    private Button fotoKart(String baslik, String css, Label alt, Runnable islem) {
        Button b = new Button();
        b.getStyleClass().addAll("acil-foto-kart", css);
        b.setStyle("-fx-background-radius: 0; -fx-border-radius: 0;");
        b.setContentDisplay(ContentDisplay.GRAPHIC_ONLY);
        b.setAccessibleText(baslik);
        b.setMinHeight(210);
        b.setPrefHeight(230);
        b.setMaxWidth(Double.MAX_VALUE);
        b.setMinWidth(0);
        b.setPrefWidth(260);
        Label ad = new Label(baslik + "   →");
        ad.setWrapText(true);
        ad.getStyleClass().add("acil-foto-baslik");
        alt.getStyleClass().add("acil-foto-alt");
        alt.setWrapText(true);
        VBox yazi = new VBox(5, ad, alt);
        yazi.getStyleClass().add("acil-foto-yazi");
        yazi.setStyle("-fx-background-radius: 0; -fx-border-radius: 0;");
        yazi.setAlignment(Pos.BOTTOM_LEFT);
        yazi.prefWidthProperty().bind(b.widthProperty().subtract(4));
        b.setGraphic(yazi);
        b.setOnAction(e -> islem.run());
        return b;
    }

    private boolean kartIslemUygun(AcilKayit k, Button hedef) {
        if (hedef == detay) return true;
        if (k.getCikisSonucu() != null) return false;
        return k.getDurum() == AcilKayit.Durum.TAMAMLANDI
                || (hedef == sevk && k.getDurum() == AcilKayit.Durum.TEDAVIDE);
    }

    private void cikisKartTikla(Button hedef, String mesaj) {
        double konum = kaydirmaKonumu();
        Dialog<AcilKayit> d = new Dialog<>();
        String baslik = hedef == taburcu ? "Taburcu İşlemleri" : hedef == sevk ? "Sevk İşlemleri" : "İşlem Geçmişi";
        d.setTitle("DC MEDICA | " + baslik);
        iletisimPenceresiStil(d);
        Label ad = new Label(baslik);
        ad.setStyle("-fx-font-size: 24px; -fx-font-weight: bold; -fx-text-fill: #B91C1C;");
        Label marka = new Label("DC MEDICA | Acil Servis");
        Label bilgi = new Label(mesaj); bilgi.setWrapText(true);
        TextField ara = new TextField(); ara.setPromptText("Hasta adı, kayıt no veya şikâyet ara...");
        Label sayi = new Label();
        ListView<AcilKayit> liste = new ListView<>();
        liste.setPrefHeight(310);
        liste.setPlaceholder(new Label("Uygun hasta kaydı bulunamadı."));
        liste.setCellFactory(v -> new ListCell<AcilKayit>() {
            @Override protected void updateItem(AcilKayit k, boolean bos) {
                super.updateItem(k, bos); setText(null); setGraphic(null);
                if (bos || k == null) return;
                Label isim = new Label(k.getHasta().getAdSoyad());
                isim.setStyle("-fx-font-weight: bold; -fx-font-size: 15px; -fx-text-fill: #172B4D;");
                Label alt = new Label(k.getKayitNo() + " · " + k.getSikayet()); alt.setWrapText(true);
                Label durum = new Label(kayitDurumMetni(k));
                durum.setStyle("-fx-text-fill: #B91C1C; -fx-font-weight: bold;");
                VBox metin = new VBox(4, isim, alt, durum);
                HBox satir = new HBox(12, ikon("fas-user", 22, "#B91C1C"), metin);
                satir.setAlignment(Pos.CENTER_LEFT); satir.setPadding(new Insets(10));
                satir.setStyle("-fx-background-color: #F8FAFC; -fx-background-radius: 8;");
                setGraphic(satir);
            }
        });
        Runnable yenile = () -> {
            String q = ara.getText().trim().toLowerCase(Locale.forLanguageTag("tr"));
            liste.getItems().setAll(servis.getKayitlar().stream().filter(k -> kartIslemUygun(k, hedef))
                    .filter(k -> (k.getHasta().getAdSoyad() + " " + k.getKayitNo() + " " + k.getSikayet())
                            .toLowerCase(Locale.forLanguageTag("tr")).contains(q)).toList());
            sayi.setText(liste.getItems().size() + " uygun kayıt");
        };
        ara.textProperty().addListener((o,e,y) -> yenile.run()); yenile.run();
        VBox alan = new VBox(12, ad, marka, new Separator(), bilgi, ara, sayi, liste);
        alan.setPadding(new Insets(16));
        d.getDialogPane().setContent(alan);
        ButtonType kabul = new ButtonType("İşleme Devam Et", ButtonBar.ButtonData.OK_DONE);
        ButtonType vazgec = new ButtonType("Vazgeç", ButtonBar.ButtonData.CANCEL_CLOSE);
        d.getDialogPane().getButtonTypes().setAll(vazgec, kabul);
        esitDialogButonlari(d.getDialogPane(), kabul, vazgec, "#B91C1C");
        d.getDialogPane().lookupButton(kabul).disableProperty().bind(liste.getSelectionModel().selectedItemProperty().isNull());
        d.setResultConverter(t -> t == kabul ? liste.getSelectionModel().getSelectedItem() : null);
        d.showAndWait().ifPresent(k -> {
            if (!kartIslemUygun(k, hedef)) return;
            if (!tablo.getItems().contains(k)) {
                aramaAlani.clear(); durumFiltresi.setValue("Tümü"); oncelikFiltresi.setValue("Tüm öncelikler");
                tabloGuncelle();
            }
            tablo.getSelectionModel().select(k);
            islemDurumuGuncelle();
            if (!hedef.isDisabled()) hedef.fire();
        });
        kaydirmaKoru(konum);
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

    // Gösterişli ancak okunaklı KPI: solda yuvarlak simge, sağda gerçek sayaç.
    // İstatistik kartlarının her birinde gerçek sayaç ve tek, küçük simge bulunur.
    private VBox kartOlustur(String baslik, Label deger, String ikonKodu) {
        Label etiket = new Label(baslik);
        etiket.getStyleClass().add("acil-kpi-baslik");
        etiket.setWrapText(true);
        deger.getStyleClass().add("acil-kpi-deger");
        String renk = baslik.contains("Bekleyen") ? "#AF7908" : baslik.contains("Tamamlanan") ? "#16865A" :
                baslik.contains("İptal") ? "#C92D44" : "#0076A8";
        StackPane ikonKutusu = new StackPane(ikon(ikonKodu, 22, renk));
        ikonKutusu.getStyleClass().add("acil-v52-kpi-ikon");
        ikonKutusu.setMinSize(39,39); ikonKutusu.setMaxSize(39,39);
        VBox degerler = new VBox(3, deger, etiket);
        degerler.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(degerler, Priority.ALWAYS);
        HBox ust = new HBox(8, degerler, ikonKutusu);
        ust.setAlignment(Pos.CENTER_LEFT);
        VBox kart = new VBox(ust);
        kart.setAlignment(Pos.CENTER_LEFT);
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

    // Yeni başvurunun form elemanlarını oluşturur; kaydetme işlemini servis sınıfına bırakır.
    private VBox kayitPaneliOlustur() {
        hastaSeciciKur();

        Button yeniHasta = new Button("Yeni Hasta Ekle");
        yeniHasta.setGraphic(ikon("fas-user-plus", 15, "#0076A8"));
        yeniHasta.getStyleClass().add("acil-secondary");
        yeniHasta.setMaxWidth(Double.MAX_VALUE);
        yeniHasta.setOnAction(e -> yeniHastaEkle());
        yeniHasta.disableProperty().bind(
                hastaSecimi.valueProperty().isNotNull());

        Label secimNotu = new Label();
        secimNotu.getStyleClass().add("acil-yardim");
        secimNotu.setWrapText(true);

        secimNotu.textProperty().bind(
                javafx.beans.binding.Bindings.when(
                    hastaSecimi.valueProperty().isNotNull())
                .then("Kayıtlı hasta seçili. Yeni hasta eklemek için Temizle butonunu kullanın.")
                .otherwise("Hasta listede yoksa yeni hasta oluşturabilirsiniz."));

        uygunHastaBilgisi.getStyleClass().add("acil-yardim");
        uygunHastaBilgisi.setWrapText(true);
        formBildirim.getStyleClass().add("acil-bildirim");
        formBildirim.setWrapText(true);
        formBildirim.setVisible(false);
        formBildirim.setManaged(false);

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

        // Renkli seçenekler ComboBox modelini günceller; kayıt mantığı değişmez.
        ToggleGroup grup = new ToggleGroup();
        HBox oncelikler = new HBox(7);
        for (AcilKayit.Oncelik o : AcilKayit.Oncelik.values()) {
            ToggleButton dugme = new ToggleButton(oncelikMetni(o));
            dugme.getStyleClass().addAll("acil-oncelik-sec", "acil-oncelik-" + o.name().toLowerCase(Locale.ROOT));
            dugme.setUserData(o);
            dugme.setToggleGroup(grup);
            dugme.setMaxWidth(Double.MAX_VALUE);
            HBox.setHgrow(dugme, Priority.ALWAYS);
            oncelikler.getChildren().add(dugme);
        }
        grup.selectedToggleProperty().addListener((obs, eski, yeni) ->
                oncelikSecimi.setValue(yeni == null ? null : (AcilKayit.Oncelik) yeni.getUserData()));
        oncelikSecimi.valueProperty().addListener((obs, eski, yeni) -> {
            if (yeni == null) grup.selectToggle(null);
            else for (Toggle t : grup.getToggles()) if (t.getUserData() == yeni) grup.selectToggle(t);
        });

        Label aciklama = new Label("Önceliği yetkili kullanıcı belirler.");
        aciklama.getStyleClass().add("acil-yardim");
        aciklama.setWrapText(true);

        sikayetAlani.setPrefRowCount(4);
        VBox hastaBolumu = new VBox(9, alanBasligi("Kayıtlı hasta"), hastaSecimDugmesi,
                yeniHasta, secimNotu, uygunHastaBilgisi);
        hastaBolumu.getStyleClass().add("acil-v53-form-grup");
        Label klinikOnerisi = new Label();
        klinikOnerisi.setWrapText(true);
        klinikOnerisi.getStyleClass().add("acil-yardim");
        klinikOnerisi.textProperty().bind(javafx.beans.binding.Bindings.createStringBinding(
                () -> klinikOneriMetni(sikayetAlani.getText()), sikayetAlani.textProperty()));
        VBox sikayetBolumu = new VBox(9, alanBasligi("Hasta şikâyeti"), sikayetAlani, turkceKlavye(sikayetAlani), klinikOnerisi);
        sikayetBolumu.getStyleClass().add("acil-v53-form-grup");
        VBox oncelikBolumu = new VBox(9, alanBasligi("Öncelik seviyesi"), oncelikler, aciklama);
        oncelikBolumu.getStyleClass().add("acil-v53-form-grup");
        HBox islemler = new HBox(10, temizle, kaydet);
        islemler.setMaxWidth(500);
        HBox.setHgrow(kaydet, Priority.ALWAYS);
        temizle.setText("Temizle");
        kaydet.setMinWidth(0);
        temizle.setMinWidth(75);
        // Geniş sayfada form alanları üç sütuna yayılır; dar sayfada alt alta.
        FlowPane formAlanlari = new FlowPane(12, 12, hastaBolumu, sikayetBolumu, oncelikBolumu);
        for (VBox grupKutusu : List.of(hastaBolumu, sikayetBolumu, oncelikBolumu)) {
            grupKutusu.setMinWidth(0);
            grupKutusu.prefWidthProperty().bind(javafx.beans.binding.Bindings.createDoubleBinding(
                    () -> formAlanlari.getWidth() >= 1050
                            ? (formAlanlari.getWidth() - 26) / 3
                            : Math.max(260, formAlanlari.getWidth() - 2), formAlanlari.widthProperty()));
        }
        VBox panel = new VBox(16,
                panelBasligi("Yeni Acil Hasta Kaydı", "fas-user-plus"),
                formAlanlari, islemler, formBildirim);
        panel.setMinWidth(0);
        panel.getStyleClass().add("acil-v5-form");
        panel.getStyleClass().addAll("card", "acil-panel");
        return panel;
    }

    private void hastaSeciciKur() {
        hastaSecimDugmesi.getStyleClass().add("acil-secondary");
        hastaSecimDugmesi.setMaxWidth(Double.MAX_VALUE);
        hastaSecimDugmesi.setMinHeight(42);
        hastaSecimDugmesi.setAlignment(Pos.CENTER_LEFT);
        hastaSecimDugmesi.setWrapText(true);
        hastaSecimDugmesi.setGraphic(ikon("fas-chevron-down", 13, "#B18B45"));
        hastaSecimDugmesi.setContentDisplay(ContentDisplay.RIGHT);
        hastaSecimi.valueProperty().addListener((obs, eski, yeni) ->
                hastaSecimDugmesi.setText(yeni == null ? "Hasta seçiniz" :
                        yeni.getAdSoyad() + " · " + hastaNoGoster(yeni)));
        hastaArama.setPromptText("Ad, soyad veya hasta numarası ara...");
        hastaArama.setMaxWidth(Double.MAX_VALUE);
        hastaArama.textProperty().addListener((obs, eski, yeni) -> hastaSonuclariniGuncelle());
        hastaSonucSayisi.setStyle("-fx-text-fill:#557283; -fx-font-size:12px;");
        hastaSonuclari.setPrefHeight(250);
        hastaSonuclari.setPlaceholder(new Label("Hasta bulunamadı."));
        hastaSonuclari.setCellFactory(l -> new ListCell<Hasta>() {
            @Override protected void updateItem(Hasta h, boolean bos) {
                super.updateItem(h, bos);
                setText(null); setGraphic(null);
                if (bos || h == null) return;
                Label ad = triajYazi(h.getAdSoyad(), 14, "#103653", true);
                Label alt = triajYazi(hastaNoGoster(h) + " · " + h.getYas() + " yaş", 12, "#557283", false);
                VBox metin = new VBox(3, ad, alt);
                if (servis.aktifHastaKaydiVar(h))
                    metin.getChildren().add(triajYazi("Açık acil kayıt", 11, "#B42337", true));
                HBox satir = new HBox(10, ikon("fas-user", 17, "#B18B45"), metin);
                satir.setAlignment(Pos.CENTER_LEFT);
                satir.setPadding(new Insets(5));
                setGraphic(satir);
                setOnMouseClicked(e -> {
                    if (e.getButton() == javafx.scene.input.MouseButton.PRIMARY && !isEmpty())
                        hastaSeciminiOnayla(getItem());
                });
            }
        });
        HBox aramaSatiri = new HBox(8, ikon("fas-search", 16, "#B18B45"), hastaArama);
        aramaSatiri.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(hastaArama, Priority.ALWAYS);
        VBox popupIcerik = new VBox(9, aramaSatiri, hastaSonucSayisi, hastaSonuclari);
        popupIcerik.setPadding(new Insets(12));
        popupIcerik.setStyle("-fx-background-color:white; -fx-background-radius:10;"
                + "-fx-border-color:#B18B45; -fx-border-radius:10;"
                + "-fx-effect:dropshadow(gaussian,rgba(16,54,83,0.18),14,0,0,4);");
        hastaSecimPopup.getContent().add(popupIcerik);
        hastaSecimPopup.setAutoHide(true);
        hastaSecimPopup.setHideOnEscape(true);
        hastaSecimPopup.setOnHidden(e -> hastaArama.clear());
        popupIcerik.addEventFilter(javafx.scene.input.KeyEvent.KEY_PRESSED, e -> {
            switch (e.getCode()) {
                case DOWN -> {
                    if (hastaArama.isFocused() && !hastaSonuclari.getItems().isEmpty()) {
                        hastaSonuclari.requestFocus();
                        hastaSonuclari.getSelectionModel().selectFirst();
                        e.consume();
                    }
                }
                case ENTER -> {
                    Hasta h = hastaSonuclari.getSelectionModel().getSelectedItem();
                    if (h == null && hastaSonuclari.getItems().size() == 1) h = hastaSonuclari.getItems().get(0);
                    if (h != null) hastaSeciminiOnayla(h);
                    e.consume();
                }
                default -> { }
            }
        });
        hastaSecimDugmesi.setOnAction(e -> {
            if (hastaSecimPopup.isShowing()) { hastaSecimPopup.hide(); return; }
            var konum = hastaSecimDugmesi.localToScreen(hastaSecimDugmesi.getBoundsInLocal());
            if (konum == null) return;
            hastaArama.clear();
            uygunHastalariGuncelle();
            popupIcerik.setPrefWidth(Math.max(280, hastaSecimDugmesi.getWidth()));
            hastaSecimPopup.show(hastaSecimDugmesi, konum.getMinX(), konum.getMaxY() + 4);
            javafx.application.Platform.runLater(hastaArama::requestFocus);
        });
    }

    private void hastaSeciminiOnayla(Hasta h) {
        if (h == null) return;
        hastaSecimi.setValue(h);
        hastaSecimPopup.hide();
        sikayetAlani.requestFocus();
    }

    private String hastaNoGoster(Hasta hasta) {
        String no = hasta.getHastaNo();
        // Ortak anahtar değiştirilmez: ödeme/yatış/randevu bağlantıları aynı kalır.
        return no != null && no.matches("DEMO-H00[1-9]|DEMO-H01[0-2]")
                ? "H-ESKI-" + no.substring(6) : no;
    }

    private VBox turkceKlavye(TextInputControl... alanlar) {
        var hedef = new javafx.beans.property.SimpleObjectProperty<TextInputControl>(alanlar[0]);
        for (TextInputControl alan : alanlar) {
            alan.focusedProperty().addListener((o, eski, odak) -> {
                if (odak) hedef.set(alan);
            });
        }
        ToggleButton ac = new ToggleButton("Türkçe Q klavye");
        ac.getStyleClass().add("acil-secondary");
        ac.setFocusTraversable(false);
        VBox tuslar = new VBox(4);
        tuslar.visibleProperty().bind(ac.selectedProperty());
        tuslar.managedProperty().bind(ac.selectedProperty());
        ToggleButton buyuk = new ToggleButton("⇧");
        buyuk.setFocusTraversable(false);
        Locale tr = Locale.forLanguageTag("tr-TR");
        for (String satir : List.of("q w e r t y u ı o p ğ ü", "a s d f g h j k l ş i", "z x c v b n m ö ç")) {
            HBox sira = new HBox(3);
            for (String harf : satir.split(" ")) {
                Button tus = new Button(harf);
                tus.getStyleClass().add("acil-klavye-tus");
                tus.setFocusTraversable(false);
                tus.setMinWidth(0);
                tus.setMaxWidth(Double.MAX_VALUE);
                HBox.setHgrow(tus, Priority.ALWAYS);
                tus.textProperty().bind(javafx.beans.binding.Bindings.createStringBinding(
                        () -> buyuk.isSelected() ? harf.toUpperCase(tr) : harf, buyuk.selectedProperty()));
                tus.setOnAction(e -> hedef.get().replaceSelection(tus.getText()));
                sira.getChildren().add(tus);
            }
            tuslar.getChildren().add(sira);
        }
        Button bosluk = new Button("Boşluk");
        Button sil = new Button("⌫");
        for (Button tus : List.of(bosluk, sil)) {
            tus.setFocusTraversable(false);
            tus.getStyleClass().add("acil-klavye-tus");
        }
        buyuk.getStyleClass().add("acil-klavye-tus");
        bosluk.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(bosluk, Priority.ALWAYS);
        bosluk.setOnAction(e -> hedef.get().replaceSelection(" "));
        sil.setOnAction(e -> {
            TextInputControl alan = hedef.get();
            if (alan.getSelection().getLength() > 0) alan.replaceSelection("");
            else alan.deletePreviousChar();
        });
        tuslar.getChildren().add(new HBox(4, buyuk, bosluk, sil));
        return new VBox(5, ac, tuslar);
    }

    private Label alanBasligi(String metin) {
        Label l = new Label(metin);
        l.getStyleClass().add("acil-alan-baslik");
        return l;
    }

    // TableView sütunlarını, arama ve filtreleri tanımlar. Satır seçimi hasta işlem panelini günceller.
    private VBox tabloPaneliOlustur() {
        aramaAlani.setPromptText("Hasta veya kayıt numarası ara...");
        durumFiltresi.getItems().addAll(
                "Tümü", "Bekliyor", "Tedavide", "Tamamlandı", "Taburcu Edildi", "Sevk Edildi", "İptal");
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

        tablo.getColumns().add(sutunOlustur("Kayıt No", AcilKayit::getKayitNo, 110));
        tablo.getColumns().add(sutunOlustur("Hasta", k -> k.getHasta().getAdSoyad(), 165));
        tablo.getColumns().add(sutunOlustur("Kabul", k ->
                k.getKayitZamani().format(DateTimeFormatter.ofPattern("dd.MM HH:mm")), 112));
        tablo.getColumns().add(sutunOlustur("Şikâyet", AcilKayit::getSikayet, 200));
        TableColumn<AcilKayit,String> bekleme = sutunOlustur("Bekleme", this::beklemeMetni, 108);
        bekleme.setSortable(false);
        bekleme.setCellFactory(c -> new TableCell<>() {
            @Override protected void updateItem(String metin, boolean bos) {
                super.updateItem(metin, bos);
                setText(bos ? null : metin);
                getStyleClass().remove("acil-v52-bekleme");
                if (!bos && metin != null && !metin.equals("—")) getStyleClass().add("acil-v52-bekleme");
            }
        });
        tablo.getColumns().add(bekleme);

        TableColumn<AcilKayit, String> oncelik = sutunOlustur(
                "Öncelik", k -> oncelikMetni(k.getOncelik()), 110);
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

                k -> doktorIsmi(k.getDoktorNo()), 224));
        TableColumn<AcilKayit, String> durum = sutunOlustur(
                "Durum", this::kayitDurumMetni, 149);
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
                        case "Tamamlandı", "Taburcu Edildi" -> "yesil";
                        case "Sevk Edildi" -> "mavi";
                        default -> "gri";
                    };
                    setGraphic(rozet(metin, renk));
                }
            }
        });
        tablo.getColumns().add(durum);

        tablo.setColumnResizePolicy(TableView.UNCONSTRAINED_RESIZE_POLICY);
        // Geniş ekranda boş alanı hasta, şikâyet ve doktor sütunları paylaşır.
        double toplamGenislik = tablo.getColumns().stream().mapToDouble(TableColumn::getMinWidth).sum();
        tablo.widthProperty().addListener((obs, eski, yeni) -> {
            double ek = Math.max(0, yeni.doubleValue() - toplamGenislik - 25);
            tablo.getColumns().get(1).setPrefWidth(165 + ek * .25);
            tablo.getColumns().get(3).setPrefWidth(200 + ek * .45);
            tablo.getColumns().get(6).setPrefWidth(224 + ek * .30);
        });
        tablo.setFocusTraversable(false);
        tablo.addEventFilter(javafx.scene.input.ScrollEvent.SCROLL, e -> {
            if (sayfaKaydirma == null || e.getDeltaY() == 0) return;
            double alan = sayfaIcerik.getHeight() - sayfaKaydirma.getViewportBounds().getHeight();
            if (alan > 0) sayfaKaydirma.setVvalue(Math.max(0, Math.min(1,
                    sayfaKaydirma.getVvalue() - e.getDeltaY() / alan)));
            e.consume();
        });
        tablo.addEventFilter(javafx.scene.input.KeyEvent.KEY_PRESSED, e -> {
            if (sayfaKaydirma == null) return;
            double adim = switch (e.getCode()) {
                case UP -> -40; case DOWN -> 40;
                case PAGE_UP -> -sayfaKaydirma.getViewportBounds().getHeight();
                case PAGE_DOWN -> sayfaKaydirma.getViewportBounds().getHeight();
                case HOME -> -Double.MAX_VALUE; case END -> Double.MAX_VALUE;
                default -> 0;
            };
            if (adim != 0 && sayfaKaydirma != null) {
                double alan = sayfaIcerik.getHeight() - sayfaKaydirma.getViewportBounds().getHeight();
                if (alan > 0) sayfaKaydirma.setVvalue(Math.max(0, Math.min(1,
                        sayfaKaydirma.getVvalue() + adim / alan)));
                e.consume();
            }
        });
        tablo.setPrefHeight(520);
        tablo.setMinHeight(460);
        tablo.setMinWidth(0);
        tablo.setPlaceholder(bosTabloOlustur());
        tablo.getSelectionModel().selectedItemProperty().addListener((o, eski, yeni) -> {
            doktorAlani.setValue(null);
            bildirim.setVisible(false);
            bildirim.setManaged(true);
            islemDurumuGuncelle();
        });
        secimiTemizle.getStyleClass().add("acil-secondary");
        secimiTemizle.setFocusTraversable(false);
        secimiTemizle.setOnAction(e -> tabloSeciminiTemizle());
        secimiTemizle.setTooltip(new Tooltip("Hasta seçimini kaldır (Esc)"));
        VBox panel = new VBox(14, filtreler, tablo);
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
        etiket.setMinWidth(Region.USE_PREF_SIZE);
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
        if ("TABURCU".equals(kayit.getCikisSonucu())) return "Taburcu Edildi";
        if ("SEVK".equals(kayit.getCikisSonucu())) return "Sevk Edildi";
        return durumMetni(kayit.getDurum());
    }

    private TableColumn<AcilKayit, String> sutunOlustur(
            String baslik, Function<AcilKayit, String> deger, int genislik) {
        TableColumn<AcilKayit, String> sutun = new TableColumn<>(baslik);
        sutun.setMinWidth(genislik);
        sutun.setPrefWidth(genislik);
        sutun.setCellFactory(c -> new TableCell<>() {
            @Override protected void updateItem(String metin, boolean bos) {
                super.updateItem(metin, bos);
                setText(bos ? null : metin);
                setWrapText(true);
                setTooltip(bos || metin == null ? null : new Tooltip(metin));
            }
        });
        sutun.setCellValueFactory(v ->
                new SimpleStringProperty(deger.apply(v.getValue())));
        return sutun;
    }

    // Bağımsız İrem branch'i: Reyhan'ın Git'teki kurgusal başlangıç listesi.
    // Birleştirmede gerçek ObservableList üzerinden çalışan kaynak setDoktorKaynagi ile verilir.
    private List<DoktorBilgisi> ornekDoktorlariOku() {
        try (var akis = getClass().getResourceAsStream("/acil-doktorlar.tsv")) {
            if (akis == null) return List.of();
            try (var okuyucu = new java.io.BufferedReader(new java.io.InputStreamReader(
                    akis, java.nio.charset.StandardCharsets.UTF_8))) {
                return okuyucu.lines().filter(s -> !s.isBlank()).map(s -> s.split("\\t", -1))
                        .filter(x -> x.length == 4)
                        .map(x -> new DoktorBilgisi(x[0], x[1], x[2], Boolean.parseBoolean(x[3]))).toList();
            }
        } catch (java.io.IOException e) { return List.of(); }
    }

    public void setDoktorKaynagi(java.util.function.Supplier<List<DoktorBilgisi>> kaynak) {
        doktorKaynagi = Objects.requireNonNull(kaynak);
        ortakDoktorKaynagi = true;
        doktorIcinSeciliKayit = null;
        // Ortak hasta ve doktor kaynakları bağlandıktan sonra eski örnekleri bir kez tamamla.
        var doktorlar = doktorlariGetir();
        if (!doktorlar.isEmpty() && !servis.baslangicTamamlandi()) {
            AcilServisBaslangicVerileri.tamamla(hastaKaynagi, hastaKaydedici, servis,
                    doktorlar.stream().map(DoktorBilgisi::no).collect(Collectors.toSet()));
            servis.baslangicTamamlandiIsaretle();
        }
        ekranGuncelle();
    }

    private List<DoktorBilgisi> doktorlariGetir() {
        List<DoktorBilgisi> liste = doktorKaynagi.get();
        return liste == null ? List.of() : liste;
    }
    private String doktorIsmi(String no) {
        if (no == null || no.isBlank()) {
            return "Henüz atanmadı";
        }

        return doktorlariGetir().stream()
                .filter(d -> no.equals(d.no()))
                .map(DoktorBilgisi::adSoyad)
                .findFirst()
                .orElse("Doktor bulunamadı (" + no + ")");
    }

    private String doktorAdi(String no) {
        if (no == null || no.isBlank()) return "Henüz atanmadı";
        return doktorlariGetir().stream().filter(d -> no.equals(d.no()))
                .map(d -> d.adSoyad() + " · " + d.brans()).findFirst().orElse(no);
    }

    // Acil serviste aktif atanmış vakalar yük hesabına dahil edilir.
    private long doktorAktifVaka(DoktorBilgisi d, AcilKayit secili) {
        return servis.getKayitlar().stream().filter(k -> (secili == null || !k.getKayitNo().equals(secili.getKayitNo())) && d.no().equals(k.getDoktorNo()))
                .filter(k -> k.getDurum() == AcilKayit.Durum.TEDAVIDE).count();
    }

    private String doktorEtiketi(DoktorBilgisi d, AcilKayit k) {
        long yuk = doktorAktifVaka(d, k);
        String durum = !d.musait() ? "Müsait değil" : yuk > 0 ? "Meşgul (" + yuk + " aktif)" : "Müsait";
        return d.no() + " · " + d.adSoyad() + " · " + d.brans() + " · " + durum;
    }

    private String sadeMetin(String metin) {
        return java.text.Normalizer.normalize(metin == null ? "" : metin.toLowerCase(new Locale("tr","TR"))
                .replace('ı','i'), java.text.Normalizer.Form.NFD).replaceAll("\\p{M}", "");
    }

    // Yalnızca eğitim projesindeki örnek şikâyetler için arayüz filtre önerisidir.
    // Tanı koymaz, triaj kararı vermez; kullanıcı branşı değiştirebilir.
    private String onerilenBrans(AcilKayit k, List<String> branslar) {
        return onerilenBrans(k.getSikayet(), branslar);
    }

    private String onerilenBrans(String sikayet, List<String> branslar) {
        String s = sadeMetin(sikayet);
        String[] adaylar = s.contains("gogus agrisi") ? new String[]{"kardiyoloji"}
                : s.contains("nefes darligi") ? new String[]{"gogus hastaliklari"}
                : s.contains("kusma") || s.contains("karin") || s.contains("bulanti") || s.contains("kusuyor")
                ? new String[]{"ic hastaliklari", "dahiliye", "gastroenteroloji"}
                : s.contains("burkulma") || s.contains("bel agrisi") || s.contains("kirik") ? new String[]{"ortopedi"}
                : s.contains("bas agrisi") || s.contains("bas donmesi") ? new String[]{"noroloji"}
                : s.contains("oksuruk") ? new String[]{"gogus hastaliklari"}
                : s.contains("kulak") ? new String[]{"kulak burun bogaz", "kbb"}
                : s.contains("goz") ? new String[]{"goz hastaliklari"}
                : s.contains("halsizlik") ? new String[]{"ic hastaliklari", "dahiliye"}
                : new String[]{};
        for (String a : adaylar) for (String b : branslar)
            if (sadeMetin(b).contains(a)) return b;
        return null;
    }

    private String klinikOneriMetni(String sikayet) {
        if (sikayet == null || sikayet.isBlank()) return "Klinik önerisi: —";
        String oneri = onerilenBrans(sikayet, doktorlariGetir().stream()
                .map(DoktorBilgisi::brans).filter(b -> b != null && !b.isBlank()).distinct().sorted().toList());
        return oneri == null ? "Klinik önerisi bulunamadı; yetkili değerlendirmesi gerekir."
                : "Önerilen klinik: " + oneri + " (yalnızca öneri; sevk kararı değildir.)";
    }

    private boolean tedaviyeUygun(AcilKayit k) {
        if (!doktorAtanmis(k) || k.getDurum() != AcilKayit.Durum.BEKLIYOR) return false;
        if (ortakDoktorKaynagi) return servis.tedaviBaslatilabilir(k.getKayitNo());
        return doktorlariGetir().stream().filter(d -> d.no().equals(k.getDoktorNo()))
                .anyMatch(d -> d.musait() && doktorAktifVaka(d, k) == 0);
    }

    private boolean doktorAtanmis(AcilKayit k) {
        return k != null && k.getDoktorNo() != null && !k.getDoktorNo().isBlank();
    }

    private void doktorKaydiniGuncelle(AcilKayit k) {
        if (doktorIcinSeciliKayit != k || k == null) {
            doktorIcinSeciliKayit = k;
            doktorDegisiklikModu = false;
            doktorListeGuncelleniyor = true;
            try {
                List<String> branslar = acilAtamaDoktorlari().stream().map(DoktorBilgisi::brans)
                        .filter(b -> b != null && !b.isBlank()).distinct().sorted().toList();
                bransSecimi.getItems().setAll(branslar);
                bransSecimi.setValue(branslar.size() == 1 ? branslar.get(0) : null);
                doktorAlani.setValue(null);
            } finally { doktorListeGuncelleniyor = false; }
        }
        doktorSecenekleriniGuncelle();
    }

    private List<DoktorBilgisi> acilAtamaDoktorlari() {
        if (!ortakDoktorKaynagi) return doktorlariGetir();
        var numaralar = servis.nobetciDoktorlar().stream()
                .map(Doktor::getPersonelNo).collect(Collectors.toSet());
        return doktorlariGetir().stream().filter(d -> numaralar.contains(d.no())).toList();
    }

    private void doktorSecenekleriniGuncelle() {
        AcilKayit k = doktorIcinSeciliKayit;
        DoktorBilgisi onceki = doktorAlani.getValue();
        if (k == null) {
            doktorAlani.setValue(null); doktorAlani.getItems().clear(); doktorKaynakBilgisi.setText(""); doktorAtaDurumu(); return;
        }
        boolean atanmis = doktorAtanmis(k);
        doktorOneri.setText((atanmis ? "Atanan doktor: " + doktorAdi(k.getDoktorNo())
                + " — tekrar seçim gerekmez. " : "Nöbetçi acil doktoru seçin. ")
                + klinikOneriMetni(k.getSikayet()));
        if (atanmis && !doktorDegisiklikModu) {
            doktorAlani.setValue(null);
            doktorAlani.getItems().clear();
            doktorKaynakBilgisi.setText("Mevcut doktorla tedaviyi başlatabilirsiniz; müsaitlik kontrol edilir.");
            doktorAtaDurumu();
            return;
        }
        String brans = bransSecimi.getValue();
        List<DoktorBilgisi> secenekler = acilAtamaDoktorlari().stream()
                .filter(d -> brans == null || brans.equals(d.brans()))
                .filter(d -> !d.no().equals(k.getDoktorNo()))
                .sorted(Comparator.comparing((DoktorBilgisi d) -> !d.musait())
                        .thenComparingLong(d -> doktorAktifVaka(d, k))
                        .thenComparing(DoktorBilgisi::adSoyad)).toList();
        doktorAlani.getItems().setAll(secenekler);
        doktorAlani.setValue(onceki == null ? null : secenekler.stream()
                .filter(d -> d.no().equals(onceki.no())).findFirst().orElse(null));
        doktorKaynakBilgisi.setText((ortakDoktorKaynagi ? "Ortak personel listesi" : "Personel başlangıç listesi (Git)")
                + " · " + secenekler.size() + " doktor · Müsait olanlar önce");
        doktorAtaDurumu();
    }

    private void doktorAtaDurumu() {
        DoktorBilgisi d = doktorAlani.getValue();
        AcilKayit k = doktorIcinSeciliKayit;
        boolean uygun = k != null && k.getDurum() == AcilKayit.Durum.BEKLIYOR
                && d != null && d.musait() && doktorAktifVaka(d, k) == 0;
        boolean bekliyor = k != null && k.getDurum() == AcilKayit.Durum.BEKLIYOR;
        boolean secimAcik = bekliyor && (!doktorAtanmis(k) || doktorDegisiklikModu);
        bransSecimi.setDisable(!secimAcik);
        doktorAlani.setDisable(!secimAcik);
        doktorDegisiklikAc.setDisable(!bekliyor || !doktorAtanmis(k) || doktorDegisiklikModu
                || acilAtamaDoktorlari().stream().noneMatch(a -> !a.no().equals(k.getDoktorNo())
                    && a.musait() && doktorAktifVaka(a, k) == 0));
        doktorSeciminiIptal.setDisable(!secimAcik || (d == null && !doktorDegisiklikModu));
        AcilKayit secili = tablo.getSelectionModel().getSelectedItem();
        doktorAtamasiniKaldir.setDisable(!doktorAtanmis(secili) ||
                (secili.getDurum() != AcilKayit.Durum.BEKLIYOR && secili.getDurum() != AcilKayit.Durum.TEDAVIDE));
        doktorAta.setDisable(!uygun || doktorAtanmis(k));
        doktorDegistir.setDisable(!uygun || !doktorDegisiklikModu || !doktorAtanmis(k) || d.no().equals(k.getDoktorNo()));
    }

    private boolean doktorDegisiklikOnayi(AcilKayit k, DoktorBilgisi secim) {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("DC MEDİCA | Doktor Değişikliği");
        if (getScene() != null) dialog.initOwner(getScene().getWindow());
        DialogPane pane = dialog.getDialogPane();
        pane.setPrefWidth(480);
        pane.setStyle("-fx-background-color: white;");
        ButtonType kabul = new ButtonType("Değişikliği Onayla", ButtonBar.ButtonData.OK_DONE);
        ButtonType vazgec = new ButtonType("Vazgeç", ButtonBar.ButtonData.CANCEL_CLOSE);
        pane.getButtonTypes().setAll(vazgec, kabul);
        Label baslik = new Label("Doktor Değişikliği");
        baslik.setStyle("-fx-font-size: 23px; -fx-font-weight: bold; -fx-text-fill: #B91C1C;");
        Label hasta = new Label(k.getHasta().getAdSoyad() + " · " + k.getKayitNo());
        Label eski = new Label("MEVCUT DOKTOR\n" + doktorAdi(k.getDoktorNo()));
        Label yeni = new Label("YENİ DOKTOR\n" + secim.no() + " · " + secim.adSoyad());
        for (Label l : List.of(eski, yeni)) { l.setWrapText(true); l.setStyle("-fx-font-size: 15px; -fx-text-fill: #334155;"); }
        VBox kart = new VBox(12, eski, new Separator(), yeni);
        kart.setStyle("-fx-background-color: #F1F5F9; -fx-background-radius: 12; -fx-padding: 18;");
        Label bilgi = new Label("Hastanın doktor bilgisi güncellenecektir. Devam etmek istiyor musunuz?");
        bilgi.setWrapText(true);
        VBox icerik = new VBox(14, baslik, hasta, kart, bilgi);
        icerik.setPadding(new Insets(20));
        pane.setContent(icerik);
        esitDialogButonlari(pane, kabul, vazgec, "#B91C1C");
        return dialog.showAndWait().orElse(vazgec) == kabul;
    }

    private void doktorAtamaIslemi(boolean degistir) {
        AcilKayit k = seciliKayit();
        DoktorBilgisi secim = doktorAlani.getValue();
        if (k == null || secim == null) return;
        if (degistir) {
            if (!doktorDegisiklikOnayi(k, secim)) return;
        }
        islemYap(() -> {
            if (seciliKayit() != k || k.getDurum() != AcilKayit.Durum.BEKLIYOR
                    || doktorAtanmis(k) != degistir)
                throw new IllegalStateException("Hasta durumu bu işleme uygun değil.");
            DoktorBilgisi guncel = acilAtamaDoktorlari().stream()
                    .filter(d -> d.no().equals(secim.no())).findFirst().orElse(null);
            if (guncel == null || !guncel.musait() || doktorAktifVaka(guncel, k) > 0
                    || guncel.no().equals(k.getDoktorNo()))
                throw new IllegalStateException("Farklı ve müsait bir doktor seçin.");
            if (degistir) servis.doktorDegistir(k.getKayitNo(), guncel.no());
            else servis.doktorAta(k.getKayitNo(), guncel.no());
            doktorDegisiklikModu = false;
            doktorAlani.setValue(null);
        }, degistir ? "Doktor değiştirildi." : "Doktor ataması tamamlandı.");
    }

    private VBox islemPaneliOlustur() {
        secimBilgisi.getStyleClass().add("acil-secim");
        secimBilgisi.setWrapText(true);
        bransSecimi.setPromptText("Branş seçin");
        bransSecimi.setPrefWidth(200);
        bransSecimi.setMaxWidth(Double.MAX_VALUE);
        doktorAlani.setPromptText("Doktor seçin");
        doktorAlani.setPrefWidth(440);
        doktorAlani.setMaxWidth(Double.MAX_VALUE);
        doktorAlani.setMinWidth(180);
        doktorAlani.setConverter(new StringConverter<DoktorBilgisi>() {
            @Override public String toString(DoktorBilgisi d) {
                return d == null ? "" : doktorEtiketi(d, doktorIcinSeciliKayit);
            }
            @Override public DoktorBilgisi fromString(String s) { return null; }
        });
        doktorAlani.setCellFactory(l -> new ListCell<>() {
            @Override protected void updateItem(DoktorBilgisi d, boolean bos) {
                super.updateItem(d, bos);
                if (bos || d == null) { setText(null); setGraphic(null); return; }
                setText(doktorEtiketi(d, doktorIcinSeciliKayit));
                setGraphic(null);
            }
        });
        doktorOneri.setWrapText(true);
        doktorOneri.getStyleClass().add("acil-yardim");
        doktorKaynakBilgisi.setWrapText(true);
        doktorKaynakBilgisi.getStyleClass().add("acil-yardim");
        bransSecimi.valueProperty().addListener((o,e,y) -> {
            if (!doktorListeGuncelleniyor) doktorSecenekleriniGuncelle();
        });
        doktorAlani.valueProperty().addListener((o,e,y) -> doktorAtaDurumu());
        doktorAlani.setOnShowing(e -> doktorSecenekleriniGuncelle());

        doktorAta.getStyleClass().addAll("primary-button", "acil-primary");
        doktorDegistir.getStyleClass().add("acil-secondary");
        doktorSeciminiIptal.getStyleClass().add("acil-secondary");
        doktorSeciminiIptal.setFocusTraversable(false);
        doktorDegisiklikAc.getStyleClass().add("acil-secondary");
        doktorDegisiklikAc.setOnAction(e -> {
            doktorDegisiklikModu = true;
            doktorSecenekleriniGuncelle();
        });
        doktorSeciminiIptal.setOnAction(e -> {
            double konum = kaydirmaKonumu();
            doktorDegisiklikModu = false;
            doktorAlani.getSelectionModel().clearSelection();
            doktorAlani.setValue(null);
            doktorSecenekleriniGuncelle();
            kaydirmaKoru(konum);
        });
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

        for (Button dugme : List.of(doktorAta, doktorDegistir, baslat, tamamla, iptal, taburcu, sevk, guncelle))
            dugme.setFocusTraversable(false);
        doktorAta.setOnAction(e -> doktorAtamaIslemi(false));
        doktorDegistir.setOnAction(e -> doktorAtamaIslemi(true));
        doktorAtamasiniKaldir.getStyleClass().add("acil-secondary");
        doktorAtamasiniKaldir.setFocusTraversable(false);
        doktorAtamasiniKaldir.setOnAction(e -> {
            AcilKayit k = tablo.getSelectionModel().getSelectedItem();
            if (k != null && islemOnayi(k, "Doktor Atamasını Kaldır", "Onayla",
                    "Hasta beklemeye alınacak. Muayene tamamlanmış sayılmayacaktır.", "#B91C1C"))
                islemYap(() -> servis.doktorAtamasiniKaldir(k.getKayitNo()), "Doktor ataması kaldırıldı.");
        });
        baslat.setOnAction(e -> islemYap(
                () -> {
                    AcilKayit k = seciliKayit();
                    if (!tedaviyeUygun(k)) throw new IllegalStateException("Atanmış ve müsait bir doktor gerekli.");
                    servis.tedaviBaslat(k.getKayitNo());
                },
                "Tedavi süreci başlatıldı."));
        tamamla.setOnAction(e -> islemYap(
                () -> servis.tedaviTamamla(seciliKayit().getKayitNo()),
                "Tedavi kaydı tamamlandı."));
        iptal.setOnAction(e -> {
            AcilKayit kayit = tablo.getSelectionModel().getSelectedItem();
            if (kayit == null) return;
            if (islemOnayi(kayit, "Hasta Kaydını İptal Et", "İptali Onayla", "Kayıt iptal edilecek ancak işlem geçmişinde saklanacaktır.", "#B91C1C")) {
                islemYap(() -> servis.kayitIptalEt(kayit.getKayitNo()), "Kayıt iptal edildi.");
            }
        });

        FlowPane kayitIslemleri = new FlowPane(10, 10, detay, guncelle, iptal, secimiTemizle);
        kayitIslemleri.setAlignment(Pos.CENTER_LEFT);
        FlowPane doktorSatiri = new FlowPane(8, 8, bransSecimi, doktorAlani, doktorAta, doktorDegisiklikAc, doktorDegistir, doktorAtamasiniKaldir, doktorSeciminiIptal);
        doktorSatiri.setAlignment(Pos.CENTER_LEFT);
        FlowPane tedaviSatiri = new FlowPane(8, 8, baslat, tamamla);
        tedaviSatiri.setAlignment(Pos.CENTER_LEFT);
        VBox islemler = new VBox(9, doktorOneri, doktorSatiri, doktorKaynakBilgisi, tedaviSatiri);
        FlowPane cikisIslemleri = new FlowPane(8, 8, taburcu, sevk);
        cikisIslemleri.setAlignment(Pos.CENTER_LEFT);

        bildirim.getStyleClass().add("acil-bildirim");
        bildirim.setWrapText(true);
        bildirim.setMinHeight(44);
        bildirim.setFocusTraversable(false);
        bildirim.setVisible(false);
        bildirim.setManaged(true);

        secimiTemizle.setGraphic(ikon("fas-times", 15, "#0076A8"));
        iptal.getStyleClass().add("acil-iptal-dugme");
        tamamla.getStyleClass().add("acil-tamamla-dugme");
        doktorAta.setGraphic(ikon("fas-user-plus", 15, "#FFFFFF"));
        baslat.setGraphic(ikon("fas-play", 14, "#FFFFFF"));
        tamamla.setGraphic(ikon("fas-check", 14, "#FFFFFF"));
        taburcu.setGraphic(ikon("fas-check-circle", 14, "#FFFFFF"));
        sevk.setGraphic(ikon("fas-ambulance", 15, "#0076A8"));
        Label surecBaslik = new Label("Hasta Süreç Takibi");
        surecBaslik.getStyleClass().add("acil-v51-surec-baslik");
        surecHasta.getStyleClass().add("acil-v51-surec-hasta");
        surecPaneli.getStyleClass().add("acil-v51-surec-panel");
        surecPaneli.getChildren().setAll(surecBaslik, surecHasta, surecSatiri);
        VBox panel = new VBox(16,
                bolumBasligi("Seçili Hasta İşlemleri"),
                secimBilgisi, surecPaneli, new Separator(),
                panelBasligi("Kayıt İşlemleri", "fas-clipboard-list"), kayitIslemleri, new Separator(),
                panelBasligi("Doktor ve Tedavi İşlemleri", "fas-stethoscope"), islemler, new Separator(),
                panelBasligi("Çıkış ve Yönlendirme", "fas-ambulance"), cikisIslemleri, bildirim);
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

    // Seçilen hastanın bilgilerini ve tarihli işlem geçmişini ayrı bir pencerede gösterir.
    private void detayGoster() {
        AcilKayit k = seciliKayit();
        Hasta h = k.getHasta();
        Dialog<Void> pencere = new Dialog<>();
        pencere.setTitle("DC MEDICA | Hasta Detayı ve Geçmiş");
        iletisimPenceresiStil(pencere);
        pencere.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);

        String[] adlar = h.getAdSoyad().trim().split("\\s+");
        String harfler = adlar[0].isEmpty() ? "?" : adlar[0].substring(0,1)
                + (adlar.length > 1 ? adlar[adlar.length-1].substring(0,1) : "");
        Label avatar = new Label(harfler.toUpperCase(new Locale("tr", "TR")));
        avatar.getStyleClass().add("acil-v53-avatar");
        Label ad = new Label(h.getAdSoyad());
        ad.getStyleClass().add("acil-v53-detay-ad");
        ad.setWrapText(true);
        Label no = new Label(k.getKayitNo() + "  ·  Hasta no: " + hastaNoGoster(h));
        no.getStyleClass().add("acil-v53-detay-no");
        HBox rozetler = new HBox(8, rozet(oncelikMetni(k.getOncelik()),
                k.getOncelik().name().toLowerCase(Locale.ROOT)),
                rozet(kayitDurumMetni(k), k.getDurum() == AcilKayit.Durum.BEKLIYOR ? "sari" : "mavi"));
        VBox kimlik = new VBox(6, ad, no, rozetler);
        HBox baslik = new HBox(16, avatar, kimlik);
        baslik.setAlignment(Pos.CENTER_LEFT);
        baslik.getStyleClass().add("acil-v53-detay-hero");

        GridPane bilgiler = new GridPane();
        bilgiler.setHgap(14); bilgiler.setVgap(12);
        for (int i = 0; i < 2; i++) {
            ColumnConstraints c = new ColumnConstraints();
            c.setPercentWidth(50); c.setHgrow(Priority.ALWAYS);
            bilgiler.getColumnConstraints().add(c);
        }

        bilgiler.add(detayKutusu("Yaş",
                String.valueOf(h.getYas())), 0, 0);

        bilgiler.add(detayKutusu("Kan grubu",
                h.getKanGrubu()), 1, 0);

        bilgiler.add(detayKutusu("Hasta numarası",
                hastaNoGoster(h)), 0, 1);

        bilgiler.add(detayKutusu("Telefon numarası",
                h.getTelefon()), 1, 1);

        bilgiler.add(detayKutusu("Kabul zamanı",
                k.getKayitZamani().format(
                        DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm"))), 0, 2);

        bilgiler.add(detayKutusu("Sorumlu doktor",
                doktorIsmi(k.getDoktorNo())), 1, 2);

        bilgiler.add(detayKutusu("Triaj önceliği",
                oncelikMetni(k.getOncelik())), 0, 3);

        bilgiler.add(detayKutusu("Tedavi durumu",
                kayitDurumMetni(k)), 1, 3);

        if (k.getDurum() == AcilKayit.Durum.BEKLIYOR) {
            bilgiler.add(detayKutusu("Bekleme süresi",
                    beklemeMetni(k)), 0, 4);
        }

        if (k.getSevkHedefi() != null) {
            bilgiler.add(detayKutusu("Sevk edilen kurum",
                    k.getSevkHedefi()), 1, 4);
        }
        String cikisMetni;

        if ("TABURCU".equals(k.getCikisSonucu())) {
            cikisMetni = "Hasta taburcu edildi";
        } else if ("SEVK".equals(k.getCikisSonucu())) {
            cikisMetni = "Hasta sevk edildi";
        } else if (k.getDurum() == AcilKayit.Durum.TAMAMLANDI) {
            cikisMetni = "Çıkış işlemi bekleniyor";
        } else if (k.getDurum() == AcilKayit.Durum.IPTAL) {
            cikisMetni = "Kayıt iptal edildi";
        } else {
            cikisMetni = "Henüz çıkış yapılmadı";
        }

        bilgiler.add(detayKutusu("Çıkış sonucu", cikisMetni), 0, 5, 2, 1);

        VBox sikayet = detayKutusu("Başvuru şikâyeti", k.getSikayet());
        Label klinikBilgisi = new Label(klinikOneriMetni(k.getSikayet()));
        klinikBilgisi.setWrapText(true);
        klinikBilgisi.getStyleClass().add("acil-yardim");
        sikayet.getChildren().add(klinikBilgisi);
        sikayet.getStyleClass().add("acil-v53-detay-sikayet");
        VBox gecmis = new VBox(10);
        for (String satir : k.getIslemGecmisi()) {
            String[] parca = satir.split(" · ", 2);
            Label tarih = new Label(parca.length == 2 ? parca[0] : "");
            tarih.getStyleClass().add("acil-yardim");
            Label olay = new Label(parca.length == 2 ? parca[1] : satir);
            olay.getStyleClass().add("acil-v53-gecmis-olay");
            olay.setWrapText(true);
            VBox metin = new VBox(3, tarih, olay);
            HBox.setHgrow(metin, Priority.ALWAYS);
            StackPane nokta = new StackPane(ikon("fas-check", 12, "#0076A8"));
            nokta.getStyleClass().add("acil-v53-gecmis-nokta");
            nokta.setMinSize(30,30); nokta.setMaxSize(30,30);
            HBox olaySatiri = new HBox(12, nokta, metin);
            olaySatiri.setAlignment(Pos.CENTER_LEFT);
            olaySatiri.getStyleClass().add("acil-v53-gecmis-satir");
            gecmis.getChildren().add(olaySatiri);
        }
        if (gecmis.getChildren().isEmpty()) gecmis.getChildren().add(new Label("İşlem geçmişi bulunmuyor."));
        VBox gecmisKart = new VBox(12, panelBasligi("İşlem Geçmişi", "fas-clock"), gecmis);
        gecmisKart.getStyleClass().add("acil-v53-detay-kart");
        VBox icerik = new VBox(16, baslik, bilgiler, sikayet, gecmisKart);
        icerik.setPadding(new Insets(12));
        ScrollPane kaydirma = new ScrollPane(icerik);
        kaydirma.getStyleClass().add("acil-scroll");
        kaydirma.setFitToWidth(true);
        kaydirma.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        kaydirma.setPrefViewportWidth(640);
        kaydirma.setPrefViewportHeight(530);
        pencere.getDialogPane().setContent(kaydirma);
        pencere.setResizable(true);
        pencere.showAndWait();
    }

    private VBox detayKutusu(String baslik, String deger) {
        Label etiket = alanBasligi(baslik);
        Label bilgi = new Label(deger == null || deger.isBlank() ? "Belirtilmedi" : deger);
        bilgi.getStyleClass().add("acil-v53-detay-bilgi");
        bilgi.setWrapText(true);
        VBox kart = new VBox(5, etiket, bilgi);
        kart.getStyleClass().add("acil-v53-detay-kart");
        kart.setMaxWidth(Double.MAX_VALUE);
        return kart;
    }

    private void detaySatiri(GridPane grid, int satir, String baslik, String deger) {
        Label etiket = alanBasligi(baslik);
        Label icerik = new Label(deger == null ? "Belirtilmedi" : deger);
        icerik.getStyleClass().add("acil-detay-deger");
        icerik.setWrapText(true);
        icerik.setMaxWidth(330);
        grid.addRow(satir, etiket, icerik);
    }

    // Aktif kayıtta şikâyet ve öncelik değişikliklerini doğrulayıp servise iletir.
    private void kayitDuzenle() {
        AcilKayit k = seciliKayit();
        Dialog<ButtonType> pencere = new Dialog<>();
        pencere.setTitle("DC MEDİCA | Kayıt Düzenleme");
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

        VBox alan = new VBox(10, islemBasligi(k, "Hasta Kaydını Güncelle", "#B91C1C"), alanBasligi("Hasta şikâyeti"), sikayet,
                turkceKlavye(sikayet), alanBasligi("Öncelik seviyesi"), oncelik, bilgi, hata);
        alan.setPadding(new Insets(14));
        alan.setPrefWidth(440);
        pencere.getDialogPane().setContent(alan);

        ButtonType kaydet = new ButtonType("Güncelle", ButtonBar.ButtonData.OK_DONE);
        ButtonType vazgec = new ButtonType("Vazgeç", ButtonBar.ButtonData.CANCEL_CLOSE);
        pencere.getDialogPane().getButtonTypes().addAll(vazgec, kaydet);
        esitDialogButonlari(pencere.getDialogPane(), kaydet, vazgec, "#B91C1C");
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

    private void esitDialogButonlari(DialogPane pane, ButtonType kabul, ButtonType vazgec, String renk) {
        pane.setPrefWidth(510);
        pane.setStyle("-fx-background-color: white;");
        for (ButtonType tip : List.of(kabul, vazgec)) {
            Button btn = (Button) pane.lookupButton(tip);
            btn.setMinSize(205, 44); btn.setPrefSize(205, 44); btn.setMaxSize(205, 44);
            ButtonBar.setButtonUniformSize(btn, false);
            btn.setStyle("-fx-font-size: 14px; -fx-font-weight: bold; -fx-background-radius: 8; -fx-border-radius: 8; "
                    + (tip == kabul ? "-fx-background-color: " + renk + "; -fx-text-fill: white;" : "-fx-background-color: #F1F5F9; -fx-text-fill: #334155; -fx-border-color: #CBD5E1;"));
        }
    }

    private VBox islemBasligi(AcilKayit k, String baslik, String renk) {
        Label ad = new Label(baslik);
        ad.setStyle("-fx-font-size: 23px; -fx-font-weight: bold; -fx-text-fill: " + renk + ";");
        Label marka = new Label("DC MEDICA | Acil Servis");
        Label hasta = new Label(k.getHasta().getAdSoyad() + " · " + k.getKayitNo() + "\n" + kayitDurumMetni(k));
        hasta.setWrapText(true);
        hasta.setMaxWidth(Double.MAX_VALUE);
        hasta.setStyle("-fx-background-color: #F1F5F9; -fx-background-radius: 10; -fx-padding: 14; -fx-font-size: 15px; -fx-text-fill: #334155;");
        return new VBox(8, ad, marka, new Separator(), hasta);
    }

    private boolean islemOnayi(AcilKayit k, String baslik, String eylem, String mesaj, String renk) {
        Dialog<ButtonType> d = new Dialog<>();
        d.setTitle("DC MEDICA | " + baslik);
        iletisimPenceresiStil(d);
        Label bilgi = new Label(mesaj); bilgi.setWrapText(true);
        VBox alan = new VBox(16, islemBasligi(k, baslik, renk), bilgi);
        alan.setPadding(new Insets(20)); alan.setPrefWidth(460);
        d.getDialogPane().setContent(alan);
        ButtonType kabul = new ButtonType(eylem, ButtonBar.ButtonData.OK_DONE);
        ButtonType vazgec = new ButtonType("Vazgeç", ButtonBar.ButtonData.CANCEL_CLOSE);
        d.getDialogPane().getButtonTypes().setAll(vazgec, kabul);
        esitDialogButonlari(d.getDialogPane(), kabul, vazgec, renk);
        return d.showAndWait().orElse(vazgec) == kabul;
    }

    private void taburcuOnayi() {
        AcilKayit k = seciliKayit();
        if (k.getCikisSonucu() != null || k.getDurum() != AcilKayit.Durum.TAMAMLANDI) return;
        if (islemOnayi(k, "Hasta Taburcu İşlemi", "Taburcu Et", "Hastanın acil servis çıkış kaydı oluşturulacaktır.", "#15803D"))
            islemYap(() -> servis.taburcuEt(k.getKayitNo()), "Taburcu kaydı tamamlandı.");
    }

    private void sevkPenceresi() {
        AcilKayit k = seciliKayit();
        if (k.getCikisSonucu() != null || (k.getDurum() != AcilKayit.Durum.TEDAVIDE && k.getDurum() != AcilKayit.Durum.TAMAMLANDI)) return;
        Dialog<ButtonType> d = new Dialog<>();
        d.setTitle("DC MEDICA | Hasta Sevk İşlemi"); iletisimPenceresiStil(d);
        RadioButton ic = new RadioButton("Hastane içi sevk");
        RadioButton dis = new RadioButton("Hastane dışı sevk");
        ToggleGroup grup = new ToggleGroup(); ic.setToggleGroup(grup); dis.setToggleGroup(grup); ic.setSelected(true);
        ComboBox<String> klinik = new ComboBox<>();
        klinik.getItems().setAll(doktorlariGetir().stream().map(DoktorBilgisi::brans).filter(x -> x != null && !x.isBlank()).distinct().sorted().toList());
        klinik.setPromptText("Klinik seçiniz"); klinik.setMaxWidth(Double.MAX_VALUE);
        TextField kurum = new TextField(); kurum.setPromptText("Hastane veya kurum adını giriniz");
        ComboBox<DoktorBilgisi> hedefDoktor = new ComboBox<>();
        hedefDoktor.setPromptText("Sevk edilecek doktor");
        hedefDoktor.setMaxWidth(Double.MAX_VALUE);
        hedefDoktor.setConverter(new StringConverter<DoktorBilgisi>() {
            public String toString(DoktorBilgisi d) { return d == null ? "" : d.adSoyad(); }
            public DoktorBilgisi fromString(String s) { return null; }
        });
        klinik.valueProperty().addListener((obs, eski, yeni) -> {
            hedefDoktor.setValue(null);
            hedefDoktor.getItems().setAll(doktorlariGetir().stream()
                    .filter(x -> java.util.Objects.equals(yeni, x.brans())).toList());
        });
        Label sevkOnerisi = new Label(klinikOneriMetni(k.getSikayet()));
        sevkOnerisi.setWrapText(true);
        sevkOnerisi.getStyleClass().add("acil-yardim");
        VBox icAlan = new VBox(7, sevkOnerisi, alanBasligi("Sevk edilecek klinik"), klinik,
                alanBasligi("Sevk edilecek doktor"), hedefDoktor);
        VBox disAlan = new VBox(7, alanBasligi("Sevk edilecek kurum"), kurum, turkceKlavye(kurum));
        icAlan.visibleProperty().bind(ic.selectedProperty()); icAlan.managedProperty().bind(icAlan.visibleProperty());
        disAlan.visibleProperty().bind(dis.selectedProperty()); disAlan.managedProperty().bind(disAlan.visibleProperty());
        VBox alan = new VBox(14, islemBasligi(k, "Hasta Sevk İşlemi", "#B91C1C"), alanBasligi("Sevk türü"), ic, dis, icAlan, disAlan);
        alan.setPadding(new Insets(20)); alan.setPrefWidth(460); d.getDialogPane().setContent(alan);
        ButtonType kabul = new ButtonType("Sevki Onayla", ButtonBar.ButtonData.OK_DONE);
        ButtonType vazgec = new ButtonType("Vazgeç", ButtonBar.ButtonData.CANCEL_CLOSE);
        d.getDialogPane().getButtonTypes().setAll(vazgec, kabul);
        esitDialogButonlari(d.getDialogPane(), kabul, vazgec, "#B91C1C");
        d.getDialogPane().lookupButton(kabul).disableProperty().bind(javafx.beans.binding.Bindings.createBooleanBinding(
                () -> ic.isSelected() ? klinik.getValue() == null || hedefDoktor.getValue() == null : kurum.getText().isBlank(), ic.selectedProperty(), klinik.valueProperty(), hedefDoktor.valueProperty(), kurum.textProperty()));
        if (d.showAndWait().orElse(vazgec) == kabul) {
            String hedef = ic.isSelected() ? klinik.getValue() : kurum.getText().trim();
            islemYap(() -> {
                if (ic.isSelected()) servis.sevkEt(k.getKayitNo(), hedef, hedefDoktor.getValue().no());
                else servis.sevkEt(k.getKayitNo(), hedef);
            }, "Sevk kaydı tamamlandı.");
        }
    }

    // Formdaki üç alanı kullanarak yeni acil başvurusunu servis sınıfı üzerinden kaydeder.
    private void kayitOlustur() {
        java.util.List<String> eksikler = new java.util.ArrayList<>();

        if (hastaSecimi.getValue() == null)
            eksikler.add("• Kayıtlı hasta seçin veya yeni hasta oluşturun.");

        if (sikayetAlani.getText().isBlank())
            eksikler.add("• Hastanın şikâyetini yazın.");

        if (oncelikSecimi.getValue() == null)
            eksikler.add("• Öncelik seviyesini seçin.");

        if (!eksikler.isEmpty()) {
            acilUyariGoster(
                    "Eksik kayıt bilgileri",
                    String.join("\n\n", eksikler));
            return;
        }
        if (servis.aktifHastaKaydiVar(hastaSecimi.getValue())) {
            acilUyariGoster("Açık acil kayıt", "Bu hastanın açık acil servis kaydı bulunmaktadır. Mevcut kaydı kullanın.");
            formTemizle();
            return;
        }

        islemYap(() -> {
            servis.nobetciIleKayitEkle(yeniKayitNo(), hastaSecimi.getValue(),
                    sikayetAlani.getText(), oncelikSecimi.getValue());
            formTemizle();
            formBildirim.setText("Yeni acil hasta kaydı oluşturuldu.");
            formBildirim.setManaged(true);
            formBildirim.setVisible(true);
        }, "Yeni acil hasta kaydı oluşturuldu.");
    }

    // Aynı kayıt numarasının tekrar kullanılmasını önler.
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
        formBildirim.setVisible(false);
        formBildirim.setManaged(false);
        hastaSecimi.getSelectionModel().clearSelection();
        hastaSecimi.setValue(null);
        hastaSecimPopup.hide();
        hastaArama.clear();
        sikayetAlani.clear();
        oncelikSecimi.getSelectionModel().clearSelection();
        oncelikSecimi.setValue(null);
    }

    // Aktif acil kaydı olmayan hastalar kayıt formunda seçilebilir.
    // Aktif acil kaydı bulunan hastaların ikinci kez kaydedilmesini önleyen seçim listesini oluşturur.
    private void uygunHastalariGuncelle() {
        Hasta secili = hastaSecimi.getValue();
        List<Hasta> tum = new java.util.ArrayList<>();
        for (Hasta h : hastaKaynagi.get()) {
            if (h != null && tum.stream().noneMatch(a -> AcilServis.ayniHasta(a, h))) tum.add(h);
        }
        List<Hasta> uygunlar = tum.stream()
                .sorted(Comparator.comparing(h -> sadeMetin(h.getAdSoyad())))
                .toList();
        if (!hastaSecimi.getItems().equals(uygunlar)) hastaSecimi.getItems().setAll(uygunlar);
        hastaSecimi.setValue(secili == null ? null : uygunlar.stream()
                .filter(h -> AcilServis.ayniHasta(h, secili)).findFirst().orElse(null));
        long uygun = uygunlar.stream().filter(h -> !servis.aktifHastaKaydiVar(h)).count();
        uygunHastaBilgisi.setText(uygunlar.size() + " kayıtlı hasta · " + uygun + " yeni kayda uygun.");
        hastaSonuclariniGuncelle();
    }

    private void hastaSonuclariniGuncelle() {
        String arama = sadeMetin(hastaArama.getText().trim());
        List<Hasta> sonuc = hastaSecimi.getItems().stream()
                .filter(h -> sadeMetin(h.getAdSoyad()).contains(arama)
                        || sadeMetin(h.getHastaNo()).contains(arama)
                        || sadeMetin(hastaNoGoster(h)).contains(arama))
                .toList();
        hastaSonuclari.getItems().setAll(sonuc);
        hastaSonuclari.getSelectionModel().clearSelection();
        hastaSonucSayisi.setText(sonuc.size() + " hasta bulundu");
    }

    // Hasta kayıt ekranı: yeni hastanın kişisel bilgileri ve otomatik hasta numarası.
    // Sistemde olmayan hastanın bilgilerini doğrulayıp listeye ekler.
    private void yeniHastaEkle() {
        Dialog<Hasta> pencere = new Dialog<>();
        pencere.setTitle("DC MEDİCA | Yeni Hasta");
        iletisimPenceresiStil(pencere);
        pencere.setResizable(true);
        pencere.getDialogPane().setStyle("-fx-background-color:#F2F7FA;");

        ButtonType olustur = new ButtonType(
                "Hastayı Kaydet", ButtonBar.ButtonData.OK_DONE);

        ButtonType iptal = new ButtonType(
                "Vazgeç", ButtonBar.ButtonData.CANCEL_CLOSE);

        pencere.getDialogPane().getButtonTypes().addAll(iptal, olustur);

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
        alanlar.setHgap(14);
        alanlar.setVgap(15);

        for (int i = 0; i < 2; i++) {
            ColumnConstraints c = new ColumnConstraints();
            c.setPercentWidth(50);
            c.setHgrow(Priority.ALWAYS);
            alanlar.getColumnConstraints().add(c);
        }

        alanlar.add(hastaDialogAlani("Ad", ad), 0, 0);
        alanlar.add(hastaDialogAlani("Soyad", soyad), 1, 0);
        alanlar.add(hastaDialogAlani("T.C. kimlik no", tc), 0, 1);
        alanlar.add(hastaDialogAlani("Telefon", telefon), 1, 1);
        alanlar.add(hastaDialogAlani("Yaş", yas), 0, 2);
        alanlar.add(hastaDialogAlani("Kan grubu", kan), 1, 2);

        VBox govde = new VBox(17,
                triajYazi("Hasta bilgileri", 17, "#103653", true),
                alanlar, turkceKlavye(ad, soyad));

        govde.setPadding(new Insets(20));
        govde.setStyle("-fx-background-color:white;"
                + "-fx-background-radius:14;"
                + "-fx-border-color:#D5E5ED;"
                + "-fx-border-radius:14;");

        Label yardim = triajYazi(
                "Kaydedilen hasta acil kayıt formunda otomatik seçilir. Ardından şikâyet ve öncelik bilgilerini girin.",
                13, "#31556B", false);

        yardim.setWrapText(true);

        HBox bilgi = new HBox(10,
                ikon("fas-info-circle", 19, "#0076A8"), yardim);

        HBox.setHgrow(yardim, Priority.ALWAYS);
        bilgi.setAlignment(Pos.CENTER_LEFT);
        bilgi.setPadding(new Insets(12));
        bilgi.setStyle("-fx-background-color:#E6F2F9;"
                + "-fx-background-radius:10;");

        Label hata = triajYazi("", 13, "#B42337", false);
        hata.setWrapText(true);
        hata.setMaxWidth(Double.MAX_VALUE);
        hata.setPadding(new Insets(12));

        hata.setStyle(hata.getStyle()
                + "-fx-background-color:#FFF0F2;"
                + "-fx-background-radius:8;");

        hata.visibleProperty().bind(hata.textProperty().isNotEmpty());
        hata.managedProperty().bind(hata.visibleProperty());

        VBox icerik = new VBox(14,
                acilDialogBasligi(
                    "Yeni Hasta Oluştur",
                    "DC MEDICA / Acil Servis",
                    "fas-user-plus", "#0076A8", "#E6F2F9"),
                govde, bilgi, hata);

        icerik.setPadding(new Insets(12));
        icerik.setPrefWidth(550);

        pencere.getDialogPane().setContent(icerik);

        acilDialogButonStil(
                pencere.getDialogPane().lookupButton(olustur), true);

        acilDialogButonStil(
                pencere.getDialogPane().lookupButton(iptal), false);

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
                if (hastaKaynagi.get().stream().anyMatch(h -> kimlik.equals(h.getTcNo()))) {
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
                // Hastayı bağlı kayıt kaynağına kaydet.
                hastaKaydedici.accept(sonuc[0]);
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
            hastaArama.clear();
            uygunHastalariGuncelle();
            hastaSecimi.setValue(hasta);
            sikayetAlani.requestFocus();
        });
    }

    private VBox hastaDialogAlani(String ad, Control girdi) {
        girdi.setMaxWidth(Double.MAX_VALUE);
        girdi.setMinHeight(40);
        return new VBox(6,
                triajYazi(ad, 13, "#103653", true), girdi);
    }

    private HBox acilDialogBasligi(
            String baslik, String alt, String simge,
            String renk, String arka) {

        StackPane amblem = new StackPane(
                ikon(simge, 25, renk));

        amblem.setMinSize(56, 56);
        amblem.setMaxSize(56, 56);

        amblem.setStyle("-fx-background-color:" + arka
                + "; -fx-background-radius:14;");

        Label baslikEtiketi = triajYazi(
                baslik, 23, "#103653", true);

        baslikEtiketi.setWrapText(true);

        VBox metin = new VBox(4,
                baslikEtiketi,
                triajYazi(alt, 12, "#557283", false));

        HBox satir = new HBox(13, amblem, metin);
        satir.setAlignment(Pos.CENTER_LEFT);

        return satir;
    }

    private void acilDialogButonStil(Node b, boolean ana) {
        if (ana) {
            b.setStyle("-fx-background-color:#103653;"
                    + "-fx-text-fill:white;"
                    + "-fx-font-weight:bold;"
                    + "-fx-background-radius:8;"
                    + "-fx-padding:11 20;");
        } else {
            b.setStyle("-fx-background-color:#E6F0F5;"
                    + "-fx-text-fill:#103653;"
                    + "-fx-background-radius:8;"
                    + "-fx-padding:11 18;");
        }
    }

    private void acilUyariGoster(String baslik, String mesaj) {
        Dialog<Void> d = new Dialog<>();
        d.setTitle("DC MEDICA | Acil Servis");

        iletisimPenceresiStil(d);

        d.getDialogPane().setStyle(
                "-fx-background-color:#F2F7FA;");

        ButtonType tamam = new ButtonType(
                "Anladım", ButtonBar.ButtonData.CANCEL_CLOSE);

        d.getDialogPane().getButtonTypes().add(tamam);

        Label aciklama = triajYazi(
                mesaj == null || mesaj.isBlank()
                ? "İşlemi kontrol ederek yeniden deneyin."
                : mesaj, 14, "#31556B", false);

        aciklama.setWrapText(true);
        aciklama.setMaxWidth(Double.MAX_VALUE);

        VBox metin = new VBox(aciklama);
        metin.setPadding(new Insets(16));

        metin.setStyle("-fx-background-color:white;"
                + "-fx-background-radius:10;"
                + "-fx-border-color:#D5E5ED;"
                + "-fx-border-radius:10;");

        VBox panel = new VBox(16,
                acilDialogBasligi(
                        baslik,
                        "Lütfen bilgileri kontrol edin.",
                        "fas-exclamation-circle",
                        "#B78114", "#FFF5DA"),
                metin);

        panel.setPadding(new Insets(12));
        panel.setPrefWidth(430);

        d.getDialogPane().setContent(panel);

        acilDialogButonStil(
                d.getDialogPane().lookupButton(tamam), true);

        d.showAndWait();
    }

    private String yeniHastaNo() {
        int sayi = hastaKaynagi.get().size() + 1;
        while (true) {
            String no = String.format("H%03d", sayi);
            boolean var = hastaKaynagi.get().stream().anyMatch(h -> no.equals(h.getHastaNo()))
                    || servis.getKayitlar().stream().anyMatch(k -> no.equals(k.getHasta().getHastaNo()));
            if (!var) return no;
            sayi++;
        }
    }

    // Sayaçlar, öncelik grafiği, tablo ve çıkış kartları aynı servis verileriyle güncellenir.
    private void ekranGuncelle() {
        nobetciYenile();
        toplamSayisi.setText(String.valueOf(servis.getToplamKayitSayisi()));
        bekleyenSayisi.setText(String.valueOf(servis.getBekleyenHastaSayisi()));
        tedaviSayisi.setText(String.valueOf(servis.getTedavidekiHastaSayisi()));
        tamamlananSayisi.setText(String.valueOf(servis.getTamamlananHastaSayisi()));
        iptalSayisi.setText(String.valueOf(servis.getIptalKayitSayisi()));
        triajGrafikGuncelle();
        taburcuSayisi.setText(servis.getKayitlar().stream()
                .filter(k -> "TABURCU".equals(k.getCikisSonucu())).count() + " taburcu · " + servis.getKayitlar().stream().filter(k -> kartIslemUygun(k, taburcu)).count() + " uygun");
        sevkSayisi.setText(servis.getKayitlar().stream()
                .filter(k -> "SEVK".equals(k.getCikisSonucu())).count() + " sevk · " + servis.getKayitlar().stream().filter(k -> kartIslemUygun(k, sevk)).count() + " uygun");
        hareketleriGuncelle();
        doktorUyarilariniGuncelle();
        uygunHastalariGuncelle();
        tabloGuncelle();
        islemDurumuGuncelle();
    }

    // Stream ile arama ve filtreleme yapar; durum, öncelik ve kayıt zamanı ile sıralar.
    private void tabloGuncelle() {
        AcilKayit eskiSecim = tablo.getSelectionModel().getSelectedItem();
        String arama = sadeMetin(aramaAlani.getText().trim());
        String filtre = durumFiltresi.getValue();
        String oncelikF = oncelikFiltresi.getValue();

        List<AcilKayit> sonuc = servis.getKayitlar().stream()
                .filter(k -> filtre == null || filtre.equals("Tümü")
                        || kayitDurumMetni(k).equals(filtre))
                .filter(k -> oncelikF == null || oncelikF.equals("Tüm öncelikler")
                        || oncelikMetni(k.getOncelik()).equals(oncelikF))
                .filter(k -> sadeMetin(k.getKayitNo()).contains(arama)
                        || sadeMetin(k.getHasta().getHastaNo()).contains(arama)
                        || sadeMetin(hastaNoGoster(k.getHasta())).contains(arama)
                        || sadeMetin(k.getHasta().getAdSoyad()).contains(arama)
                        || sadeMetin(k.getSikayet()).contains(arama)
                        || sadeMetin(doktorIsmi(k.getDoktorNo())).contains(arama))
                .sorted(Comparator.comparing(AcilKayit::getDurum)
                        .thenComparing(AcilKayit::getOncelik)
                        .thenComparing(AcilKayit::getKayitZamani))
                .toList();
        if (!tablo.getItems().equals(sonuc)) tablo.getItems().setAll(sonuc);
        tablo.refresh();
        // Seçim, dış çerçeve yerine segmentin içinde onay işaretiyle belirtilir.
        triajSecimGorunumu(kirmiziFiltre, "Kırmızı", filtre, oncelikF);
        triajSecimGorunumu(sariFiltre, "Sarı", filtre, oncelikF);
        triajSecimGorunumu(yesilFiltre, "Yeşil", filtre, oncelikF);
        if (eskiSecim != null && sonuc.contains(eskiSecim)) {
            if (tablo.getSelectionModel().getSelectedItem() != eskiSecim)
                tablo.getSelectionModel().select(eskiSecim);
        } else {
            tablo.getSelectionModel().clearSelection();
            tablo.getFocusModel().focus(-1);
        }
        islemDurumuGuncelle();
    }

    // Seçimi kaldırır ancak hiçbir hasta kaydını silmez.
    private void triajSecimGorunumu(
            Button b, String renk, String durum, String oncelik) {

        int i = b == kirmiziFiltre ? 0 : b == sariFiltre ? 1 : 2;

        triajKartStili(b, triajRenkleri[i], renk.equals(oncelik));
    }

    private void tabloSeciminiTemizle() {
        double konum = kaydirmaKonumu();
        if (tablo.getSelectionModel().getSelectedItem() == null) return;
        tablo.getSelectionModel().clearSelection();
        tablo.getFocusModel().focus(-1);
        doktorAlani.setValue(null);
        bildirim.setVisible(false);
        bildirim.setManaged(true);
        islemDurumuGuncelle();
        kaydirmaKoru(konum);
    }

    // Boş alana tıklamak veya Esc, filtreyi ve hasta seçimini temizler.
    // Düğmeler, dolu tablo satırları ve form girişleri normal davranır.
    private boolean triajAktif() {
        return oncelikFiltresi.getValue() != null
                && !"Tüm öncelikler".equals(oncelikFiltresi.getValue());
    }

    private void triajTemizle() {
        if (!triajAktif()) return;
        durumFiltresi.setValue("Tümü");
        oncelikFiltresi.setValue("Tüm öncelikler");
    }

    private void bosAlanTemizle() {
        triajTemizle();
        tabloSeciminiTemizle();
    }

    private void secimKisayollariniKur() {
        addEventFilter(javafx.scene.input.KeyEvent.KEY_PRESSED, e -> {
            if (e.getCode() != javafx.scene.input.KeyCode.ESCAPE) return;
            if (hastaSecimPopup.isShowing() || oncelikSecimi.isShowing()
                    || durumFiltresi.isShowing() || oncelikFiltresi.isShowing()
                    || bransSecimi.isShowing() || doktorAlani.isShowing()) return;
            if (triajAktif() || tablo.getSelectionModel().getSelectedItem() != null) {
                bosAlanTemizle();
                e.consume();
            }
        });
        addEventFilter(javafx.scene.input.MouseEvent.MOUSE_CLICKED, e -> {
            if (e.getButton() != javafx.scene.input.MouseButton.PRIMARY
                    || !(e.getTarget() instanceof Node)) return;
            Node n = (Node) e.getTarget();
            while (n != null && n != this) {
                if (n instanceof TableRow<?>) {
                    if (((TableRow<?>) n).isEmpty()) bosAlanTemizle();
                    return;
                }
                if (n instanceof TableView<?> || n instanceof ButtonBase
                        || n instanceof TextInputControl || n instanceof ComboBoxBase<?>
                        || n instanceof ScrollBar || n instanceof ListView<?>) return;
                n = n.getParent();
            }
            if (n == this) bosAlanTemizle();
        });
    }

    // Duruma uygun olmayan işlem düğmelerini pasifleştirir.
    private void islemDurumuGuncelle() {
        AcilKayit k = tablo.getSelectionModel().getSelectedItem();
        boolean bekliyor = k != null && k.getDurum() == AcilKayit.Durum.BEKLIYOR;
        boolean tedavide = k != null && k.getDurum() == AcilKayit.Durum.TEDAVIDE;

        boolean atanabilir = bekliyor;
        bransSecimi.setDisable(!atanabilir);
        doktorAlani.setDisable(!atanabilir);
        doktorKaydiniGuncelle(atanabilir ? k : null);
        doktorAtaDurumu();
        baslat.setDisable(!tedaviyeUygun(k));
        tamamla.setDisable(!tedavide);
        iptal.setDisable(!bekliyor);
        detay.setDisable(k == null);
        secimiTemizle.setDisable(k == null);
        guncelle.setDisable(!bekliyor && !tedavide);
        boolean tamamlandi = k != null && k.getDurum() == AcilKayit.Durum.TAMAMLANDI;
        boolean cikisYok = k != null && k.getCikisSonucu() == null;
        taburcu.setDisable(!tamamlandi || !cikisYok);
        sevk.setDisable((!tedavide && !tamamlandi) || !cikisYok);

        surecGuncelle(k);
        secimBilgisi.setText(k == null ? "İşlem yapmak için tablodan bir kayıt seçin."
                : k.getKayitNo() + " · " + k.getHasta().getAdSoyad()
                + " · Hasta no: " + hastaNoGoster(k.getHasta())
                + " · " + kayitDurumMetni(k)
                + " · " + k.getKayitZamani().format(DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm")));
    }

    // Durum bilgilerini doğrudan seçili nesneden okur; klinik karar vermez.
    private void surecGuncelle(AcilKayit k) {
        surecSatiri.getChildren().clear();
        if (k == null) {
            surecPaneli.setManaged(false);
            surecPaneli.setVisible(false);
            return;
        }
        surecPaneli.setManaged(true);
        surecPaneli.setVisible(true);
        surecHasta.setText(k.getHasta().getAdSoyad() + " · " + k.getKayitNo());
        boolean iptalMi = k.getDurum() == AcilKayit.Durum.IPTAL;
        boolean sevkMi = "SEVK".equals(k.getCikisSonucu());
        boolean aktif = k.getDurum() == AcilKayit.Durum.TEDAVIDE;
        boolean tedaviBitti = k.getDurum() == AcilKayit.Durum.TAMAMLANDI
                && (!sevkMi || k.getIslemGecmisi().stream().anyMatch(g -> g.contains("Tedavi tamamlandı.")));
        String[] adlar = {"Hasta Kabulü", "Doktor Atama", "Tedavi", "Çıkış"};
        String[] durumlar = {"Tamamlandı", k.getDoktorNo() != null ? "Tamamlandı" : "Bekliyor",
                iptalMi ? "İptal" : tedaviBitti ? "Tamamlandı" : sevkMi ? "Sevk edildi" : aktif ? "Devam ediyor" : "Bekliyor",
                iptalMi ? "İptal" : k.getCikisSonucu() == null ? "Bekliyor" : kayitDurumMetni(k)};
        boolean[] tamam = {true, k.getDoktorNo() != null, tedaviBitti, k.getCikisSonucu() != null};
        String[] simgeler = {"fas-clipboard-list", "fas-user-md", "fas-stethoscope", "fas-door-open"};
        for (int i = 0; i < adlar.length; i++) {
            boolean devam = i == 2 && aktif;
            StackPane daire = new StackPane(ikon(tamam[i] ? "fas-check" : simgeler[i], 19,
                    tamam[i] || devam ? "#FFFFFF" : "#7893A3"));
            daire.getStyleClass().add(tamam[i] ? "acil-v51-daire-tamam" : devam ? "acil-v51-daire-aktif" : "acil-v51-daire-bekle");
            daire.setMinSize(44,44); daire.setMaxSize(44,44);
            Label ad = new Label(adlar[i]); ad.setWrapText(true);
            ad.getStyleClass().add("acil-v51-adim-ad");
            Label durum = new Label(durumlar[i]); durum.setWrapText(true);
            durum.getStyleClass().add("acil-v51-adim-durum");
            VBox adim = new VBox(5, daire, ad, durum);
            adim.setAlignment(Pos.CENTER);
            adim.setMaxWidth(Double.MAX_VALUE);
            HBox.setHgrow(adim, Priority.ALWAYS);
            surecSatiri.getChildren().add(adim);
            if (i < 3) surecSatiri.getChildren().add(ikon("fas-chevron-right", 18, "#75AFC7"));
        }
        surecSatiri.setAlignment(Pos.CENTER);
        surecSatiri.setSpacing(8);
    }


    private final javafx.animation.PauseTransition bildirimSuresi =
            new javafx.animation.PauseTransition(javafx.util.Duration.seconds(4));

    private double kaydirmaKonumu() {
        return sayfaKaydirma == null ? 0 : sayfaKaydirma.getVvalue() * Math.max(0, sayfaIcerik.getHeight() - sayfaKaydirma.getViewportBounds().getHeight());
    }

    private void kaydirmaKoru(double konum) {
        if (sayfaKaydirma == null) return;
        Runnable geri = () -> {
            if (sayfaKaydirma.getScene() == null) return;
            double alan = sayfaIcerik.getHeight() - sayfaKaydirma.getViewportBounds().getHeight();
            sayfaKaydirma.setVvalue(alan <= 0 ? 0 : Math.max(0, Math.min(1, konum / alan)));
        };
        geri.run();
        javafx.application.Platform.runLater(() -> {
            sayfaKaydirma.applyCss();
            sayfaKaydirma.layout();
            geri.run();
            javafx.application.Platform.runLater(geri);
        });
    }

    private void basariBildirimi(String mesaj) {
        bildirimSuresi.stop();
        Label hedef = mesaj.equals("Yeni acil hasta kaydı oluşturuldu.") ? formBildirim : bildirim;
        hedef.setText("✓  " + mesaj);
        hedef.setManaged(true);
        hedef.setVisible(true);
        bildirimSuresi.setOnFinished(e -> {
            double konum = kaydirmaKonumu();
            hedef.setText("");
            hedef.setVisible(false);
            // İşlem panelinde ayrılmış alan korunur; sayfa yüksekliği değişmez.
            if (hedef == formBildirim) hedef.setManaged(false);
            kaydirmaKoru(konum);
        });
        bildirimSuresi.playFromStart();
    }

    // Başarılı her işlemde tablo ve sayaçlar yeniden hesaplanır. Hata olursa uyarı gösterilir.
    private void islemYap(Runnable islem, String mesaj) {
        double konum = kaydirmaKonumu();
        bildirimSuresi.stop();
        bildirim.setVisible(false);
        formBildirim.setVisible(false);
        formBildirim.setManaged(false);
        try {
            AcilKayit oncekiHasta = tablo.getSelectionModel().getSelectedItem();
            islem.run();
            // Focus on the view rather than a control that may become disabled.
            ekranGuncelle();
            if (mesaj.startsWith("Doktor")) {
                if (oncekiHasta != null && tablo.getItems().contains(oncekiHasta))
                    tablo.getSelectionModel().select(oncekiHasta);
                bransSecimi.setValue(null);
                doktorAlani.setValue(null);
                islemDurumuGuncelle();
            }
            kaliciKaydet.run();
            basariBildirimi(mesaj);
        } catch (RuntimeException hata) {
            acilUyariGoster(
                    "İşlem gerçekleştirilemedi",
                    hata.getMessage());
        } finally {
            kaydirmaKoru(konum);
        }
    }
}

