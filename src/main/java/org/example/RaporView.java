package org.example;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.geometry.Side;
import javafx.print.PrinterJob;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.transform.Scale;
import javafx.scene.chart.*;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.FileChooser;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.TreeMap;
import java.time.DayOfWeek;
import java.time.temporal.TemporalAdjusters;

public class RaporView extends VBox {

    private final Hastane hastane;
    private final AcilServis acilServis;

    private final Label acilKayitSayisi = new Label();
    private final Label bekleyenHastaSayisi = new Label();
    private final Label tedavidekiHastaSayisi = new Label();
    private final Label tamamlananHastaSayisi = new Label();
    private final Label iptalKayitSayisi = new Label();

    private final PieChart acilDurumGrafigi = new PieChart();

    private final Label hastaSayisi = new Label();
    private final Label yatakSayisi = new Label();
    private final Label doluYatak = new Label();
    private final Label bosYatak = new Label();
    private final Label yatakDoluluk = new Label();
    private final Label yatakHizmetDisi = new Label();

    private final NumberAxis yatakSayiEkseni = new NumberAxis();
    private final CategoryAxis yatakBirimEkseni = new CategoryAxis();

    private final StackedBarChart<Number, String> yatakGrafigi =
            new StackedBarChart<>(yatakSayiEkseni, yatakBirimEkseni);
    private final Label ortalamaYas = new Label();
    private final Label durum = new Label();
    private final Label donemBilgisi = new Label();
    private final Label bugunkuKayit = new Label();
    private final Label tamamlanmaOrani = new Label();
    private final CheckBox detayliCsv = new CheckBox("Acil kayıt detaylarını CSV’ye ekle");
    private final CategoryAxis trendEkseni = new CategoryAxis();
    private final NumberAxis trendSayiEkseni = new NumberAxis();
    private final LineChart<String, Number> trendGrafigi =
            new LineChart<>(trendEkseni, trendSayiEkseni);
    private final CategoryAxis oncelikEkseni = new CategoryAxis();
    private final NumberAxis oncelikSayiEkseni = new NumberAxis();
    private final BarChart<String, Number> oncelikGrafigi =
            new BarChart<>(oncelikEkseni, oncelikSayiEkseni);
    private Map<String, Integer> trendVerileri = new LinkedHashMap<>();
    private List<AcilKayit> aktifAcilKayitlar = List.of();
    private static final String NAVY = "#103653";
    private static final String GOLD = "#B18B45";

    private final CategoryAxis yasEkseni = new CategoryAxis();
    private final NumberAxis sayiEkseni = new NumberAxis();

    private final BarChart<String, Number> yasGrafigi =
            new BarChart<>(yasEkseni, sayiEkseni);

    private final PieChart kanGrafigi = new PieChart();

    private final Label bosVeri = new Label();

    private final ComboBox<String> donemSecimi = new ComboBox<>();
    private final DatePicker baslangicTarihi = new DatePicker();
    private final DatePicker bitisTarihi = new DatePicker();

    private List<Hasta> filtreliHastalar = List.of();
    private LocalDate filtreBaslangic;
    private LocalDate filtreBitis;

    public RaporView(Hastane hastane, AcilServis acilServis) {

        this.hastane = hastane;
        this.acilServis = acilServis;

        setSpacing(14);
        setPadding(new Insets(16));
        setMinWidth(0);
        setStyle("-fx-background-color: #F2F7FA;");

        ekranOlustur();
        yenile();
    }

    private void ekranOlustur() {
        Label marka = new Label("DC MEDICA");
        marka.setStyle(
                "-fx-font-size: 15px; -fx-font-weight: bold;"
                + "-fx-text-fill: #C1E0EE;"
        );

        Label baslik = new Label("Raporlar ve İstatistikler");

        baslik.setStyle(
                "-fx-font-size: 34px; -fx-font-weight: bold;"
                + "-fx-text-fill: white;"
        );

        Label altBaslik = new Label(
                "Hasta, yatak kapasitesi ve acil servis analizleri"
        );

        altBaslik.setStyle(
                "-fx-font-size: 15px;"
                + "-fx-text-fill: #D6EBF4;"
        );

        VBox baslikAlani = new VBox(
                9, marka, baslik, altBaslik
        );

        baslikAlani.setPadding(new Insets(25, 30, 25, 30));
        baslikAlani.setStyle(
                "-fx-background-color: linear-gradient(to right,"
                + "#082F48, #166B93);"
                + "-fx-background-radius: 15;"
        );

        VBox filtreKarti = filtreAlaniOlustur();
        GridPane kartlar = kartIzgarasi(4,
                istatistikKarti("Seçili Dönem Hasta", hastaSayisi, "Kayıt tarihine göre", "#0076A8"),
                istatistikKarti("Yatak Kapasitesi", yatakSayisi, "Toplam tanımlı kapasite", NAVY),
                istatistikKarti("Ortalama Yaş", ortalamaYas, "Seçili hasta kayıtları", GOLD),
                istatistikKarti("Bugünkü Kayıt", bugunkuKayit, "Tüm hastane, bugün", "#16805D")
        );

        yasEkseni.setLabel("Yaş Grubu");
        sayiEkseni.setLabel("Hasta sayısı");
        cubukAyarla(yasGrafigi, sayiEkseni);
        pastaAyarla(kanGrafigi);

        trendGrafigi.setLegendVisible(false);
        trendGrafigi.setAnimated(false);
        trendGrafigi.setCreateSymbols(true);
        trendGrafigi.setPrefHeight(235);
        trendGrafigi.setMinWidth(0);
        trendSayiEkseni.setForceZeroInRange(true);
        trendSayiEkseni.setMinorTickVisible(false);
        trendSayiEkseni.setTickUnit(1);
        trendSayiEkseni.setLabel("Hasta kaydı");
        VBox trendKart = grafikKarti("Hasta Kayıt Trendi", "Kayıt tarihine göre hasta sayısındaki değişim", trendGrafigi);

        GridPane grafikler = kartIzgarasi(2,
                grafikKarti("Hasta Yaş Dağılımı",
                        "Yaş gruplarına göre hasta sayısı", yasGrafigi),
                grafikKarti("Kan Grubu Dağılımı",
                        "Kayıtlı kan grupları", kanGrafigi));

        HBox acilBaslik =
                raporBolumBasligi("Acil Servis İstatistikleri");
        GridPane acilKartlar = kartIzgarasi(3,
                istatistikKarti("Toplam Acil Kayıt", acilKayitSayisi, "Seçili dönem", NAVY),
                istatistikKarti("Bekleyen", bekleyenHastaSayisi, "Bekleyen kayıtlar", GOLD),
                istatistikKarti("Tedavide", tedavidekiHastaSayisi, "Aktif tedavide", "#0076A8"),
                istatistikKarti("Tamamlanan", tamamlananHastaSayisi, "Tedavi tamamlandı", "#16805D"),
                istatistikKarti("İptal Edilen", iptalKayitSayisi, "İptal kayıtları", "#60788B"),
                istatistikKarti("Tamamlanma Oranı", tamamlanmaOrani, "Tamamlanan / tüm acil kayıtlar", "#16805D")
        );
        pastaAyarla(acilDurumGrafigi);
        oncelikEkseni.setLabel("Öncelik");
        oncelikSayiEkseni.setLabel("Kayıt sayısı");
        cubukAyarla(oncelikGrafigi, oncelikSayiEkseni);
        GridPane acilGrafikler = kartIzgarasi(2,
                grafikKarti("Acil Servis Öncelik Dağılımı",
                        "Kayıtların triyaj öncelikleri", oncelikGrafigi),
                grafikKarti("Acil Servis Durum Dağılımı",
                        "Mevcut kayıt durumları", acilDurumGrafigi));

        GridPane yatakKartlar = kartIzgarasi(4,
                istatistikKarti("Dolu Yatak", doluYatak,
                        "Güncel yatak durumu", NAVY),
                istatistikKarti("Boş Yatak", bosYatak,
                        "Atanabilir yataklar", "#16805D"),
                istatistikKarti("Doluluk Oranı", yatakDoluluk,
                        "Güncel kapasite kullanımı", GOLD),
                istatistikKarti("Hizmet Dışı", yatakHizmetDisi,
                        "Temizlik ve bakım", "#60788B")
        );

        yatakGrafigi.setAnimated(false);
        yatakGrafigi.setMinWidth(0);
        yatakGrafigi.setLegendVisible(true);
        yatakSayiEkseni.setLabel("Yatak sayısı");
        yatakSayiEkseni.setForceZeroInRange(true);
        yatakSayiEkseni.setMinorTickVisible(false);

        VBox yatakAnalizi = grafikKarti(
                "Birim Bazlı Yatak Kapasitesi",
                "Güncel dolu ve boş yataklar — tarih filtresinden bağımsızdır.",
                yatakGrafigi
        );

        bosVeri.setWrapText(true);
        bosVeri.getStyleClass().add("subtitle");
        bosVeri.managedProperty().bind(bosVeri.visibleProperty());
        bosVeri.visibleProperty().bind(bosVeri.textProperty().isNotEmpty());
        durum.setWrapText(true);
        durum.setStyle("-fx-text-fill: #103653; -fx-font-weight: bold;");
        durum.setPadding(new Insets(6));
        getChildren().addAll(
                baslikAlani,
                filtreKarti,
                raporBolumBasligi("Hasta İstatistikleri"),
                kartlar,
                bosVeri,
                trendKart,
                grafikler,
                raporBolumBasligi("Yatak ve Birim Kapasitesi"),
                yatakKartlar,
                yatakAnalizi,
                acilBaslik,
                acilKartlar,
                acilGrafikler,
                durum
        );
    }

    private HBox raporBolumBasligi(String metin) {

        Region vurgu = new Region();

        vurgu.setMinSize(5, 25);
        vurgu.setMaxSize(5, 25);
        vurgu.setPrefSize(5, 25);

        vurgu.setStyle(
                "-fx-background-color: #00A5B5;"
                + "-fx-background-radius: 4;"
        );

        Label baslik = new Label(metin);

        baslik.setStyle(
                "-fx-font-size: 23px; -fx-font-weight: bold;"
                + "-fx-text-fill: #103653;"
        );

        HBox alan = new HBox(12, vurgu, baslik);

        alan.setAlignment(Pos.CENTER_LEFT);

        return alan;
    }

    private GridPane kartIzgarasi(int sutunSayisi, Region... kartlar) {
        GridPane alan = new GridPane();
        alan.setHgap(14);
        alan.setVgap(14);
        Runnable genislikGuncelle = () -> {
            int sutun = getWidth() > 0 && getWidth() < 760
                    ? Math.min(sutunSayisi, getWidth() < 560 ? 1 : 2)
                    : sutunSayisi;
            if (alan.getColumnConstraints().size() == sutun && !alan.getChildren().isEmpty()) return;
            alan.getChildren().clear();
            alan.getColumnConstraints().clear();
            for (int i=0; i<sutun; i++) {
                ColumnConstraints c = new ColumnConstraints();
                c.setPercentWidth(100.0 / sutun);
                c.setMinWidth(0);
                c.setHgrow(Priority.ALWAYS);
                alan.getColumnConstraints().add(c);
            }
            for (int i=0; i<kartlar.length; i++) alan.add(kartlar[i], i%sutun, i/sutun);
        };
        genislikGuncelle.run();
        widthProperty().addListener((obs, eski, yeni) -> genislikGuncelle.run());
        return alan;
    }

    private VBox grafikKarti(String baslik, String aciklama, Chart grafik) {
        Label alt = etiket(aciklama, "subtitle");
        alt.setWrapText(true);
        VBox kart = new VBox(5, kartBasligi(baslik), alt, grafik);
        kartTasarimi(kart);
        VBox.setVgrow(grafik, Priority.ALWAYS);
        return kart;
    }

    private void cubukAyarla(BarChart<String, Number> grafik, NumberAxis eksen) {
        grafik.setLegendVisible(false);
        grafik.setAnimated(false);
        grafik.setPrefHeight(235);
        grafik.setMinWidth(0);
        grafik.setCategoryGap(22);
        eksen.setForceZeroInRange(true);
        eksen.setMinorTickVisible(false);
    }

    private void pastaAyarla(PieChart grafik) {
        grafik.setAnimated(false);
        grafik.setPrefHeight(235);
        grafik.setMinWidth(0);
        grafik.setLegendVisible(true);
        grafik.setLegendSide(Side.RIGHT);
        grafik.setLabelsVisible(false);
    }

    private VBox filtreAlaniOlustur() {
        donemSecimi.getItems().addAll("Tüm Zamanlar", "Günlük", "Haftalık",
                "Aylık", "Yıllık", "Özel Tarih Aralığı");
        donemSecimi.setValue("Tüm Zamanlar");
        donemSecimi.setPrefWidth(180);
        baslangicTarihi.setPromptText("Başlangıç tarihi");
        bitisTarihi.setPromptText("Bitiş tarihi");
        baslangicTarihi.setPrefWidth(155);
        bitisTarihi.setPrefWidth(155);
        baslangicTarihi.setEditable(false);
        bitisTarihi.setEditable(false);

        Button uygula = buton("Filtreyi Uygula");
        uygula.setOnAction(e -> filtreUygula());
        Button temizle = ikincilButon("Temizle");
        temizle.setOnAction(e -> {
            donemSecimi.setValue("Tüm Zamanlar");
            filtreUygula();
        });
        Button yenile = ikincilButon("Raporu Yenile");
        yenile.setOnAction(e -> {
            yenile();
            durum.setText("Uygulanan dönemin raporu güncellendi.");
        });
        Button csv = ikincilButon("CSV Dışa Aktar");
        csv.setOnAction(e -> raporDisaAktar());
        Button yazdir = ikincilButon("PDF / Yazdır");
        yazdir.setOnAction(e -> raporYazdir());

        donemSecimi.valueProperty().addListener((o,a,b) -> tarihSecicileriGuncelle());
        tarihSecicileriGuncelle();
        FlowPane secimler = new FlowPane(10, 10, donemSecimi, baslangicTarihi, bitisTarihi,
                uygula, temizle);
        FlowPane islemler = new FlowPane(10, 10, yenile, csv, yazdir, detayliCsv);
        secimler.setAlignment(Pos.CENTER_LEFT);
        islemler.setAlignment(Pos.CENTER_LEFT);
        donemBilgisi.setStyle("-fx-text-fill: #0076A8; -fx-font-weight: bold;");
        donemBilgisi.setWrapText(true);
        detayliCsv.setWrapText(true);
        VBox alan = new VBox(10, kartBasligi("Rapor Dönemi"), secimler, donemBilgisi,
                new Separator(), islemler);
        kartTasarimi(alan);
        return alan;
    }

    private void filtreUygula() {
        try {
            tarihAraliginiBelirle();
            yenile();
            durum.setText("Seçilen tarih aralığı uygulandı.");
        } catch (IllegalArgumentException e) {
            new Alert(Alert.AlertType.WARNING, e.getMessage()).showAndWait();
        }
    }

    private void tarihSecicileriGuncelle() {

        boolean ozel = "Özel Tarih Aralığı".equals(
                donemSecimi.getValue()
        );

        baslangicTarihi.setDisable(!ozel);
        bitisTarihi.setDisable(!ozel);

        if (!ozel) {
            baslangicTarihi.setValue(null);
            bitisTarihi.setValue(null);
        }
    }

    private void tarihAraliginiBelirle() {

        LocalDate bugun = LocalDate.now();
        String secim = donemSecimi.getValue();

        LocalDate baslangic = null;
        LocalDate bitis = null;

        if ("Günlük".equals(secim)) {
            baslangic = bugun;
            bitis = bugun;

        } else if ("Haftalık".equals(secim)) {
            baslangic =
                    bugun.with(DayOfWeek.MONDAY);
            bitis =
                    bugun.with(DayOfWeek.SUNDAY);

        } else if ("Aylık".equals(secim)) {
            baslangic =
                    bugun.withDayOfMonth(1);
            bitis =
                    bugun.with(TemporalAdjusters.lastDayOfMonth());

        } else if ("Yıllık".equals(secim)) {
            baslangic =
                    bugun.withDayOfYear(1);
            bitis =
                    bugun.with(TemporalAdjusters.lastDayOfYear());

        } else if ("Özel Tarih Aralığı".equals(secim)) {

            baslangic = baslangicTarihi.getValue();
            bitis = bitisTarihi.getValue();

            if (baslangic == null || bitis == null) {
                throw new IllegalArgumentException(
                        "Başlangıç ve bitiş tarihlerini seçmelisiniz."
                );
            }

            if (baslangic.isAfter(bitis)) {
                throw new IllegalArgumentException(
                        "Başlangıç tarihi bitiş tarihinden sonra olamaz."
                );
            }
        }
        filtreBaslangic = baslangic;
        filtreBitis = bitis;
    }

    private boolean tarihAraliginda(LocalDate tarih) {

        if (filtreBaslangic == null || filtreBitis == null) {
            return true;
        }

        return !tarih.isBefore(filtreBaslangic)
                && !tarih.isAfter(filtreBitis);
    }

    private List<AcilKayit> filtreliAcilKayitlar() {

        return acilServis.getKayitlar().stream()
                .filter(kayit -> kayit.getKayitZamani() != null && tarihAraliginda(
                        kayit.getKayitZamani().toLocalDate()))
                .toList();
    }

    public void yenile() {

        filtreliHastalar = hastane.getHastalar().stream()
                .filter(hasta -> hasta.getKayitTarihi() != null && tarihAraliginda(
                        hasta.getKayitTarihi().toLocalDate()))
                .toList();

        List<Hasta> hastalar = filtreliHastalar;
        aktifAcilKayitlar = filtreliAcilKayitlar();
        donemBilgisi.setText("Uygulanan dönem: " + secilenDonem());
        bugunkuKayit.setText(String.valueOf(hastane.getHastalar().stream()
                .filter(h -> h.getKayitTarihi() != null &&
                        h.getKayitTarihi().toLocalDate().equals(LocalDate.now())).count()));

        hastaSayisi.setText(
                String.valueOf(hastalar.size()));

        yatakSayisi.setText(
                String.valueOf(hastane.getYatakKapasitesi()));

        double ortalama = hastalar.stream()
                .mapToInt(Hasta::getYas)
                .average()
                .orElse(0);

        ortalamaYas.setText(
                hastalar.isEmpty()
                        ? "—"
                        : String.format(Locale.ROOT, "%.1f", ortalama)
        );

        bosVeri.setText(hastalar.isEmpty()
                ? "Seçili dönemde hasta kaydı bulunamadı."
                : "");

        yasGrafigi.getData().clear();

        XYChart.Series<String, Number> seri =
                new XYChart.Series<>();

        yasDagilimi().forEach((grup, sayi) -> {

            XYChart.Data<String, Number> veri =
                    new XYChart.Data<>(grup, sayi);

            veri.nodeProperty().addListener(
                    (obs, eski, yeni) -> {
                        if (yeni != null) {
                            yeni.setStyle(
                                    "-fx-bar-fill: #0076A8;");
                        }
                    }
            );

            seri.getData().add(veri);
        });

        yasGrafigi.getData().add(seri);

        kanGrafigi.getData().clear();

        kanDagilimi().forEach((grup, sayi) ->
                kanGrafigi.getData().add(
                        new PieChart.Data(grup, sayi)
                )
        );

        kanGrafigi.setTitle(hastalar.isEmpty() ? "Kayıt bulunamadı" : "");
        pastaAracIpuclari(kanGrafigi);
        trendYenile();
        yatakAnaliziniYenile();
        acilIstatistikleriniYenile();
    }


    private Map<String, int[]> birimYatakVerileri() {

        Map<String, int[]> veriler = new LinkedHashMap<>();

        int kapasite = hastane.getYatakKapasitesi();
        int katSayisi = kapasite == 0 ? 0 : (kapasite - 1) / 50 + 1;

        for (int kat = 1; kat <= katSayisi; kat++) {

            String birim = switch (kat) {
                case 1 -> "Genel Servis";
                case 2 -> "Dahiliye";
                case 3 -> "Cerrahi";
                case 4 -> "Özel Odalar";
                default -> "Ek Servis";
            };

            int bas = (kat - 1) * 50 + 1;
            int bit = Math.min(kat * 50, kapasite);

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

            int bos = bit - bas + 1 - dolu - temizlik - bakim;

            veriler.put(
                    kat + ". Kat - " + birim,
                    new int[]{dolu, bos, temizlik, bakim}
            );
        }

        return veriler;
    }

    private void yatakAnaliziniYenile() {

        doluYatak.setText(
                String.valueOf(hastane.getDoluYatakSayisi())
        );

        bosYatak.setText(
                String.valueOf(hastane.getBosYatakSayisi())
        );

        yatakDoluluk.setText(String.format(
                Locale.forLanguageTag("tr-TR"),
                "%%%.1f",
                hastane.getYatakDolulukOrani()
        ));

        yatakHizmetDisi.setText(String.valueOf(
                hastane.getTemizlikYatakSayisi()
                + hastane.getBakimYatakSayisi()
        ));

        yatakGrafigi.getData().clear();

        XYChart.Series<Number, String> doluSeri = new XYChart.Series<>();
        XYChart.Series<Number, String> bosSeri = new XYChart.Series<>();

        doluSeri.setName("Dolu yatak");
        bosSeri.setName("Boş yatak");

        XYChart.Series<Number, String> temizlikSeri = new XYChart.Series<>();
        XYChart.Series<Number, String> bakimSeri = new XYChart.Series<>();

        temizlikSeri.setName("Temizlikte");
        bakimSeri.setName("Bakımda");

        Map<String, int[]> veriler = birimYatakVerileri();

        veriler.forEach((birim, sayilar) -> {

            doluSeri.getData().add(
                    new XYChart.Data<>(sayilar[0], birim)
            );

            bosSeri.getData().add(
                    new XYChart.Data<>(sayilar[1], birim)
            );

            temizlikSeri.getData().add(
                    new XYChart.Data<>(sayilar[2], birim)
            );

            bakimSeri.getData().add(
                    new XYChart.Data<>(sayilar[3], birim)
            );
        });

        yatakGrafigi.setPrefHeight(
                Math.max(250, veriler.size() * 55 + 65)
        );

        yatakGrafigi.getData().addAll(doluSeri, bosSeri, temizlikSeri, bakimSeri);

        yatakGrafigi.setTitle(
                veriler.isEmpty() ? "Tanımlı yatak bulunamadı" : ""
        );
    }

    private void acilIstatistikleriniYenile() {

        List<AcilKayit> kayitlar = aktifAcilKayitlar;

        int toplam = kayitlar.size();
        int bekleyen = (int) kayitlar.stream()
                .filter(k -> k.getDurum() == AcilKayit.Durum.BEKLIYOR)
                .count();
        int tedavide = (int) kayitlar.stream()
                .filter(k -> k.getDurum() == AcilKayit.Durum.TEDAVIDE)
                .count();
        int tamamlanan = (int) kayitlar.stream()
                .filter(k -> k.getDurum() == AcilKayit.Durum.TAMAMLANDI)
                .count();
        int iptal = (int) kayitlar.stream()
                .filter(k -> k.getDurum() == AcilKayit.Durum.IPTAL)
                .count();

        acilKayitSayisi.setText(String.valueOf(toplam));
        bekleyenHastaSayisi.setText(String.valueOf(bekleyen));
        tedavidekiHastaSayisi.setText(String.valueOf(tedavide));
        tamamlananHastaSayisi.setText(String.valueOf(tamamlanan));
        iptalKayitSayisi.setText(String.valueOf(iptal));

        tamamlanmaOrani.setText(toplam == 0 ? "—" : String.format(
                Locale.forLanguageTag("tr-TR"), "%%%.1f", 100.0 * tamamlanan / toplam));
        oncelikGrafigi.getData().clear();
        XYChart.Series<String, Number> oncelikSeri = new XYChart.Series<>();
        oncelikDagilimi().forEach((grup, sayi) -> {
            XYChart.Data<String, Number> veri = new XYChart.Data<>(grup, sayi);
            String renk = switch (grup) {
                case "Kırmızı" -> "#C62940";
                case "Sarı" -> "#D1A32F";
                case "Yeşil" -> "#16805D";
                default -> "#60788B";
            };
            veri.nodeProperty().addListener((o,a,b) -> {
                if (b != null) {
                    b.setStyle("-fx-bar-fill: " + renk + ";");
                    Tooltip.install(b, new Tooltip(grup + ": " + sayi));
                }
            });
            oncelikSeri.getData().add(veri);
        });
        oncelikGrafigi.getData().add(oncelikSeri);
        acilDurumGrafigi.getData().clear();

        if (toplam == 0) {
            acilDurumGrafigi.setTitle("Henüz acil servis kaydı yok");
            return;
        }

        acilDurumGrafigi.setTitle("");

        acilDurumGrafigi.getData().addAll(
                new PieChart.Data("Bekleyen", bekleyen),
                new PieChart.Data("Tedavide", tedavide),
                new PieChart.Data("Tamamlanan", tamamlanan),
                new PieChart.Data("İptal Edilen", iptal)
        );
        pastaAracIpuclari(acilDurumGrafigi);
    }

    private String secilenDonem() {
        DateTimeFormatter f = DateTimeFormatter.ofPattern("dd.MM.yyyy");
        return filtreBaslangic == null ? "Tüm Zamanlar"
                : filtreBaslangic.format(f) + " – " + filtreBitis.format(f);
    }

    private Map<String, Integer> oncelikDagilimi() {
        Map<String, Integer> map = new LinkedHashMap<>();
        map.put("Kırmızı", 0);
        map.put("Sarı", 0);
        map.put("Yeşil", 0);
        for (AcilKayit k : aktifAcilKayitlar) {
            String oncelik = k.getOncelik() == null ? "" : k.getOncelik().name();
            String ad = switch (oncelik) {
                case "KIRMIZI" -> "Kırmızı";
                case "SARI" -> "Sarı";
                case "YESIL" -> "Yeşil";
                default -> "Belirtilmedi";
            };
            map.merge(ad, 1, Integer::sum);
        }
        return map;
    }

    private void trendYenile() {
        trendVerileri = new LinkedHashMap<>();
        trendGrafigi.getData().clear();
        if (filtreliHastalar.isEmpty()) {
            trendGrafigi.setTitle("Kayıt bulunamadı");
            return;
        }
        trendGrafigi.setTitle("");
        LocalDate bas = filtreBaslangic != null ? filtreBaslangic
                : filtreliHastalar.stream().map(h -> h.getKayitTarihi().toLocalDate())
                .min(LocalDate::compareTo).orElse(LocalDate.now());
        LocalDate bit = filtreBitis != null ? filtreBitis
                : filtreliHastalar.stream().map(h -> h.getKayitTarihi().toLocalDate())
                .max(LocalDate::compareTo).orElse(bas);
        long gun = ChronoUnit.DAYS.between(bas, bit);
        boolean gunluk = gun <= 31;
        boolean aylik = !gunluk && ChronoUnit.MONTHS.between(YearMonth.from(bas), YearMonth.from(bit)) <= 23;
        DateTimeFormatter f = DateTimeFormatter.ofPattern(gunluk ? "dd.MM.yyyy" : aylik ? "MM.yyyy" : "yyyy");
        Map<LocalDate, Integer> gruplar = new TreeMap<>();
        for (Hasta h : filtreliHastalar) {
            LocalDate d = h.getKayitTarihi().toLocalDate();
            LocalDate anahtar = gunluk ? d : aylik ? d.withDayOfMonth(1) : d.withDayOfYear(1);
            gruplar.merge(anahtar, 1, Integer::sum);
        }
        // Makul aralıklar için kayıt olmayan gün/ayları da sıfır olarak göster.
        if (gunluk) {
            for (LocalDate d=bas; !d.isAfter(bit); d=d.plusDays(1)) gruplar.putIfAbsent(d, 0);
        } else if (aylik) {
            for (LocalDate d=bas.withDayOfMonth(1); !d.isAfter(bit); d=d.plusMonths(1)) gruplar.putIfAbsent(d, 0);
        } else if (bit.getYear() - bas.getYear() <= 30) {
            for (LocalDate d=bas.withDayOfYear(1); !d.isAfter(bit); d=d.plusYears(1)) gruplar.putIfAbsent(d, 0);
        }
        trendEkseni.setLabel(gunluk ? "Gün" : aylik ? "Ay" : "Yıl");
        trendEkseni.setTickLabelRotation(gruplar.size() > 10 ? -45 : 0);
        XYChart.Series<String, Number> seri = new XYChart.Series<>();
        gruplar.forEach((d,n) -> {
            String tarih = d.format(f);
            trendVerileri.put(tarih,n);
            XYChart.Data<String, Number> veri = new XYChart.Data<>(tarih,n);
            veri.nodeProperty().addListener((o,a,b) -> {
                if (b != null) {
                    b.setStyle("-fx-background-color: #0076A8, white;");
                    Tooltip.install(b,new Tooltip(tarih + ": " + n));
                }
            });
            seri.getData().add(veri);
        });
        seri.nodeProperty().addListener((o,a,b) -> {
            if (b != null) b.setStyle("-fx-stroke: #0076A8; -fx-stroke-width: 3px;");
        });
        trendGrafigi.getData().add(seri);
    }

    private void pastaAracIpuclari(PieChart chart) {
        for (int i=0; i<chart.getData().size(); i++) {
            PieChart.Data veri = chart.getData().get(i);
            // JavaFX'in legend rengiyle dilim renginin aynı kalması için varsayılan palet
            // korunur; dilimler üzerine değer bilgisini ekle.
            veri.nodeProperty().addListener((o,a,b) -> {
                if (b != null) Tooltip.install(b,new Tooltip(veri.getName() + ": " + (int)veri.getPieValue()));
            });
            if (veri.getNode() != null)
                Tooltip.install(veri.getNode(),new Tooltip(veri.getName() + ": " + (int)veri.getPieValue()));
        }
    }

    private Map<String, Integer> yasDagilimi() {

        Map<String, Integer> gruplar = new LinkedHashMap<>();

        gruplar.put("0-17", 0);
        gruplar.put("18-39", 0);
        gruplar.put("40-64", 0);
        gruplar.put("65+", 0);

        for (Hasta hasta : filtreliHastalar) {

            int yas = hasta.getYas();
            String grup;

            if (yas < 18) {
                grup = "0-17";
            } else if (yas < 40) {
                grup = "18-39";
            } else if (yas < 65) {
                grup = "40-64";
            } else {
                grup = "65+";
            }

            gruplar.merge(grup, 1, Integer::sum);
        }

        return gruplar;
    }

    private Map<String, Integer> kanDagilimi() {

        Map<String, Integer> gruplar =
                new LinkedHashMap<>();

        for (Hasta hasta : filtreliHastalar) {

            String kan = hasta.getKanGrubu();

            if (kan == null || kan.isBlank()) {
                kan = "Belirtilmedi";
            } else {
                kan = kan.trim().toUpperCase(Locale.ROOT);
            }

            gruplar.merge(kan, 1, Integer::sum);
        }

        return gruplar;
    }

    private void raporDisaAktar() {
        yenile();
        FileChooser secici = new FileChooser();

        secici.setTitle("Raporu Kaydet");

        secici.setInitialFileName("DC_MEDICA_Rapor.csv");

        secici.getExtensionFilters().add(
                new FileChooser.ExtensionFilter(
                        "CSV Dosyası", "*.csv")
        );

        File dosya = secici.showSaveDialog(
                getScene().getWindow());

        if (dosya == null) {
            return;
        }

        StringBuilder rapor = new StringBuilder();

        rapor.append("\uFEFF");
        rapor.append("DC MEDICA HASTANE RAPORU\n");
        rapor.append("Rapor Tarihi;")
                .append(java.time.LocalDate.now()
                        .format(java.time.format.DateTimeFormatter
                                .ofPattern("dd.MM.yyyy")))
                .append("\n");

        rapor.append("Seçilen Dönem;")
                .append(filtreBaslangic == null
                        ? "Tüm Zamanlar"
                        : filtreBaslangic + " - " + filtreBitis)
                .append("\n");

        rapor.append("Hastane Toplam Hasta;")
                .append(hastane.getToplamHastaSayisi())
                .append("\n");

        rapor.append("Filtrelenmiş Hasta;")
                .append(filtreliHastalar.size())
                .append("\n");

        rapor.append("Yatak Kapasitesi;")
                .append(hastane.getYatakKapasitesi())
                .append("\n");

        rapor.append("\nGüncel Yatak Durumu\n");
        rapor.append("Dolu Yatak;").append(doluYatak.getText()).append("\n");
        rapor.append("Boş Yatak;").append(bosYatak.getText()).append("\n");
        rapor.append("Doluluk Oranı;").append(yatakDoluluk.getText()).append("\n");

        rapor.append("Temizlikte;").append(hastane.getTemizlikYatakSayisi()).append("\n");
        rapor.append("Bakımda;").append(hastane.getBakimYatakSayisi()).append("\n");
        rapor.append("\nBirim;Dolu Yatak;Boş Yatak;Temizlikte;Bakımda\n");

        birimYatakVerileri().forEach((birim, sayilar) ->
                rapor.append(csvAlan(birim)).append(";")
                        .append(sayilar[0]).append(";")
                        .append(sayilar[1]).append(";")
                        .append(sayilar[2]).append(";")
                        .append(sayilar[3]).append("\n")
        );

        double ortalamaYasDegeri = filtreliHastalar
                .stream()
                .mapToInt(Hasta::getYas)
                .average()
                .orElse(0);

        rapor.append("Ortalama Yaş;")
                .append(filtreliHastalar.isEmpty()
                        ? "Veri yok"
                        : String.format(
                                Locale.forLanguageTag("tr-TR"),
                                "%.1f", ortalamaYasDegeri))
                .append("\n\n");

        rapor.append("Yaş Grubu;Hasta Sayısı\n");

        yasDagilimi().forEach((grup, sayi) ->
                rapor.append(grup).append(";")
                        .append(sayi).append("\n"));

        rapor.append("\nKan Grubu;Hasta Sayısı\n");

        kanDagilimi().forEach((grup, sayi) ->
                rapor.append(csvAlan(grup))
                        .append(";")
                        .append(sayi)
                        .append("\n"));

        rapor.append("\nHasta Kayıt Trendi;Sayı\n");
        trendVerileri.forEach((t,n) -> rapor.append(t).append(";").append(n).append("\n"));
        rapor.append("\nAcil Servis Öncelik Dağılımı;Sayı\n");
        oncelikDagilimi().forEach((t,n) -> rapor.append(t).append(";").append(n).append("\n"));
        rapor.append("\nAcil Servis İstatistikleri;Sayı\n");

        rapor.append("Toplam Acil Kayıt;")
                .append(filtreliAcilKayitlar().size())
                .append("\n");

        rapor.append("Bekleyen Hasta;")
                .append(filtreliAcilKayitlar().stream().filter(k -> k.getDurum() == AcilKayit.Durum.BEKLIYOR).count())
                .append("\n");

        rapor.append("Tedavideki Hasta;")
                .append(filtreliAcilKayitlar().stream().filter(k -> k.getDurum() == AcilKayit.Durum.TEDAVIDE).count())
                .append("\n");

        rapor.append("Tamamlanan Tedavi;")
                .append(filtreliAcilKayitlar().stream().filter(k -> k.getDurum() == AcilKayit.Durum.TAMAMLANDI).count())
                .append("\n");

        rapor.append("İptal Edilen Kayıt;")
                .append(filtreliAcilKayitlar().stream()
                        .filter(k -> k.getDurum() == AcilKayit.Durum.IPTAL)
                        .count())
                .append("\n");

        rapor.append("Tamamlanma Oranı;").append(tamamlanmaOrani.getText()).append("\n");
        if (detayliCsv.isSelected()) {
        rapor.append("\nAcil Servis Kayıt Detayları\n");
        rapor.append("Kayıt No;Hasta No;Hasta Adı Soyadı;")
                .append("Şikayet;Öncelik;Durum;Kayıt Tarihi\n");

        java.time.format.DateTimeFormatter tarihFormat =
                java.time.format.DateTimeFormatter
                        .ofPattern("dd.MM.yyyy HH:mm");

        for (AcilKayit kayit : aktifAcilKayitlar) {

            Hasta hasta = kayit.getHasta();

            rapor.append(csvAlan(kayit.getKayitNo())).append(";")
                    .append(csvAlan(hasta == null ? "" : hasta.getHastaNo())).append(";")
                    .append(csvAlan(hasta == null ? "" : hasta.getAdSoyad())).append(";")
                    .append(csvAlan(kayit.getSikayet())).append(";")
                    .append(kayit.getOncelik()).append(";")
                    .append(kayit.getDurum()).append(";")
                    .append(kayit.getKayitZamani().format(tarihFormat))
                    .append("\n");
        }
        }

        try {

            Files.writeString(
                    dosya.toPath(),
                    rapor.toString(),
                    StandardCharsets.UTF_8
            );

            durum.setText("Rapor başarıyla kaydedildi.");

        } catch (IOException e) {

            durum.setText("Rapor kaydedilemedi: " + e.getMessage());
        }
    }

    private String csvAlan(String deger) {
        if (deger == null) {
            return "\"\"";
        }

        if (deger.stripLeading().matches("(?s)^[=+@-].*")) deger = "'" + deger;
        return "\"" + deger.replace("\"", "\"\"") + "\"";
    }

    // Yazdırma penceresinde işletim sisteminin PDF olarak kaydet seçeneği kullanılabilir.
    private void raporYazdir() {
        yenile();
        PrinterJob job = PrinterJob.createPrinterJob();
        if (job == null) {
            durum.setText("Yazdırma hizmeti bulunamadı.");
            return;
        }
        if (!job.showPrintDialog(getScene().getWindow())) {
            job.cancelJob();
            return;
        }
        Label baslik = new Label("DC MEDICA  |  Hastane Raporu");
        baslik.setStyle("-fx-font-size: 20px; -fx-font-weight: bold; -fx-text-fill: #103653;");
        VBox sayfa = new VBox(9, baslik, new Separator(),
                new Label("Rapor tarihi: " + LocalDate.now().format(DateTimeFormatter.ofPattern("dd.MM.yyyy"))),
                new Label("Dönem: " + secilenDonem()),
                new Label("Hasta sayısı: " + hastaSayisi.getText() + "     Yatak kapasitesi: " + yatakSayisi.getText()),
                new Label("Ortalama yaş: " + ortalamaYas.getText()),
                new Label("GÜNCEL YATAK DURUMU"),
                new Label("Dolu: " + doluYatak.getText()
                        + "  Boş: " + bosYatak.getText()
                        + "  Doluluk: " + yatakDoluluk.getText()),
                new Label("Temizlikte: " + hastane.getTemizlikYatakSayisi()
                        + "  Bakımda: " + hastane.getBakimYatakSayisi()),
                new Label("YAŞ DAĞILIMI"), new Label(ozetSatiri(yasDagilimi())),
                new Label("KAN GRUBU DAĞILIMI"), new Label(ozetSatiri(kanDagilimi())),
                new Label("ACİL SERVİS"), new Label("Toplam: " + acilKayitSayisi.getText()
                        + "   Bekleyen: " + bekleyenHastaSayisi.getText()
                        + "   Tedavide: " + tedavidekiHastaSayisi.getText()),
                new Label("Tamamlanan: " + tamamlananHastaSayisi.getText() + "   İptal: " + iptalKayitSayisi.getText()),
                new Label("Tamamlanma oranı: " + tamamlanmaOrani.getText()),
                new Label("Öncelik: " + ozetSatiri(oncelikDagilimi())));
        sayfa.setPadding(new Insets(22));
        sayfa.setStyle("-fx-background-color: white; -fx-font-size: 12px;");
        double w = job.getJobSettings().getPageLayout().getPrintableWidth();
        double h = job.getJobSettings().getPageLayout().getPrintableHeight();
        sayfa.setPrefWidth(w);
        sayfa.setPrefHeight(Region.USE_COMPUTED_SIZE);
        for (Node n : sayfa.getChildren()) if (n instanceof Label l) l.setWrapText(true);
        new Scene(sayfa);
        sayfa.applyCss();
        sayfa.autosize();
        sayfa.layout();
        double oran = Math.min(1, h / Math.max(1,sayfa.getHeight()));
        sayfa.getTransforms().add(new Scale(oran, oran));
        if (job.printPage(sayfa)) {
            job.endJob();
            durum.setText("Rapor yazdırma hizmetine gönderildi.");
        } else {
            job.cancelJob();
            durum.setText("Rapor yazdırılamadı.");
        }
    }

    private String ozetSatiri(Map<String,Integer> map) {
        return map.entrySet().stream().map(e -> e.getKey() + ": " + e.getValue())
                .collect(java.util.stream.Collectors.joining("   |   "));
    }

    private VBox istatistikKarti(
            String baslik, Label deger, String aciklama, String renk) {

        Label etiket = new Label(baslik);

        etiket.setWrapText(true);
        etiket.setStyle(
                "-fx-font-size: 13px;"
                + "-fx-text-fill: #526B7C;"
        );

        deger.setStyle(
                "-fx-font-size: 29px;"
                + "-fx-font-weight: bold;"
                + "-fx-text-fill: #103653;"
        );

        deger.setWrapText(true);

        Label alt = new Label(aciklama);
        alt.setWrapText(true);

        alt.setStyle(
                "-fx-font-size: 11px;"
                + "-fx-text-fill: #60788B;"
        );

        VBox kart = new VBox(6, deger, etiket, alt);

        kart.setMinWidth(0);
        kart.setMaxWidth(Double.MAX_VALUE);
        kart.setMinHeight(105);

        kart.setStyle(
                "-fx-background-color: white;"
                + "-fx-background-radius: 14;"
                + "-fx-border-radius: 14;"
                + "-fx-border-color: " + renk + " #DCE7EE #DCE7EE #DCE7EE;"
                + "-fx-border-width: 3 1 1 1;"
                + "-fx-padding: 15;"
                + "-fx-effect: dropshadow(gaussian, rgba(16,54,83,0.10), 10, 0, 0, 3);"
        );

        return kart;
    }

    private void kartTasarimi(VBox kart) {
        kart.getStyleClass().add("card");
        kart.setStyle("-fx-background-color: white; -fx-background-radius: 15;"
                + "-fx-border-color: #DCE7EE; -fx-border-radius: 15; -fx-padding: 16;");
        kart.setMinWidth(0);
        kart.setMaxWidth(Double.MAX_VALUE);
    }

    private Label kartBasligi(String metin) {

        Label label = new Label(metin);

        label.setStyle(
                "-fx-font-size: 20px;"
                        + "-fx-font-weight: bold;"
                        + "-fx-text-fill: #103653;");

        return label;
    }

    private Label etiket(String metin, String stil) {

        Label label = new Label(metin);
        label.getStyleClass().add(stil);

        return label;
    }

    private Button buton(String metin) {

        Button button = new Button(metin);
        button.getStyleClass().add("primary-button");
        button.setStyle("-fx-background-color: #103653; -fx-text-fill: white;"
                + "-fx-font-weight: bold; -fx-background-radius: 9; -fx-padding: 10 14;"
                + "-fx-cursor: hand;");
        return button;
    }
    private Button ikincilButon(String metin) {
        Button b = buton(metin);
        b.setStyle("-fx-background-color: white; -fx-border-color: #B18B45;"
                + "-fx-border-radius: 9; -fx-background-radius: 9; -fx-text-fill: #79591C;"
                + "-fx-padding: 9 13; -fx-font-weight: bold; -fx-cursor: hand;");
        return b;
    }
}
