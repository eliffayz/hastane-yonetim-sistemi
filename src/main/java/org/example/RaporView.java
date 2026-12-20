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
        Label baslik = etiket("Raporlar ve İstatistikler", "page-title");
        Label altBaslik = etiket("Hasta kayıtları ve acil servis analizleri", "subtitle");
        Label raporIkon = new Label("▥");
        raporIkon.setStyle("-fx-font-size: 27px; -fx-font-weight: bold; -fx-text-fill: #B18B45;"
                + "-fx-background-color: #F6EEDC; -fx-background-radius: 12; -fx-padding: 7 14;");
        HBox baslikAlani = new HBox(12, raporIkon, new VBox(4, baslik, altBaslik));
        
        baslikAlani.setAlignment(Pos.CENTER_LEFT);
        baslik.setStyle("-fx-text-fill: white; -fx-font-size: 26px; -fx-font-weight: bold;");
        altBaslik.setStyle("-fx-text-fill: #EAF4F9;");
        baslikAlani.setStyle("-fx-background-color: linear-gradient(to right, #103653, #166B93); -fx-background-radius: 14; -fx-padding: 16;");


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
                trendKart,
                grafikKarti("Kan Grubu Dağılımı", "Kayıtlı kan grupları", kanGrafigi));

        Label acilBaslik = etiket("Acil Servis İstatistikleri", "page-title");
        acilBaslik.setStyle("-fx-font-size: 23px; -fx-font-weight: bold; -fx-text-fill: #103653;");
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
                grafikKarti("Hasta Yaş Dağılımı", "Yaş gruplarına göre hasta sayısı", yasGrafigi),
                grafikKarti("Acil Servis Öncelik Dağılımı", "Kayıtların triyaj öncelikleri", oncelikGrafigi));

        bosVeri.setWrapText(true);
        bosVeri.getStyleClass().add("subtitle");
        bosVeri.managedProperty().bind(bosVeri.visibleProperty());
        bosVeri.visibleProperty().bind(bosVeri.textProperty().isNotEmpty());
        durum.setWrapText(true);
        durum.setStyle("-fx-text-fill: #103653; -fx-font-weight: bold;");
        durum.setPadding(new Insets(6));
        getChildren().addAll(baslikAlani, filtreKarti, kartlar, bosVeri,
                grafikler, acilGrafikler, acilBaslik, acilKartlar,
                grafikKarti("Acil Servis Durum Dağılımı", "Mevcut kayıt durumları", acilDurumGrafigi), durum);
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
        acilIstatistikleriniYenile();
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

    private VBox istatistikKarti(String baslik, Label deger, String aciklama, String renk) {
        Label etiket = new Label(baslik);
        etiket.setWrapText(true);
        etiket.setStyle("-fx-font-weight: bold; -fx-text-fill: #60788B;");
        deger.setStyle("-fx-font-size: 27px; -fx-font-weight: bold; -fx-text-fill: " + renk + ";");
        deger.setWrapText(true);
        Label alt = new Label(aciklama);
        alt.setStyle("-fx-font-size: 12px; -fx-text-fill: #60788B;");
        alt.setWrapText(true);
        Region vurgu = new Region();
        vurgu.setMinHeight(3); vurgu.setMaxHeight(3); vurgu.setMaxWidth(36);
        vurgu.setStyle("-fx-background-color: " + renk + "; -fx-background-radius: 2;");
        VBox kart = new VBox(7, vurgu, etiket, deger, alt);
        kartTasarimi(kart);
        kart.setMinHeight(110);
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
