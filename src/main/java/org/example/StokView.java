package org.example;

import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.FileChooser;
import javafx.stage.Modality;
import javafx.stage.Window;

import java.io.File;
import java.io.IOException;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.function.Function;

public final class StokView extends VBox {
    private final StokYonetimi stok;
    private final YonetimFotograflari fotograflar;
    private final List<String> birimler;
    private final TableView<StokMalzeme> tablo = new TableView<>();
    private final TableView<StokHareketi> hareketTablo = new TableView<>();
    private final Label toplam = new Label(), kritik = new Label(), skt = new Label(), dagitim = new Label();
    private final Label mesaj = new Label();
    private final TextField arama = new TextField(), hareketArama = new TextField();
    private final ComboBox<String> filtre = new ComboBox<>(), hareketFiltre = new ComboBox<>();
    private static final DateTimeFormatter TARIH = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm");

    public static void ac(Window sahip, Path dosya, List<String> birimler) {
        try {
            StokView view = olustur(dosya,birimler);
            Dialog<Void> d = new Dialog<>();
            if (sahip != null) d.initOwner(sahip);
            d.initModality(Modality.WINDOW_MODAL);
            d.setTitle("DC MEDICA | Stok ve Malzeme Yönetimi");
            d.setResizable(true);
            d.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);
            d.getDialogPane().setContent(view);
            double w = sahip == null ? 1060 : Math.max(720, Math.min(1200, sahip.getWidth() - 70));
            double h = sahip == null ? 660 : Math.max(460, Math.min(760, sahip.getHeight() - 100));
            d.getDialogPane().setPrefSize(w, h);
            d.showAndWait();
        } catch (IOException e) {
            Alert a = new Alert(Alert.AlertType.ERROR, e.getMessage(), ButtonType.OK);
            if (sahip != null) a.initOwner(sahip);
            a.setHeaderText("Stok dosyası açılamadı");
            a.showAndWait();
        }
    }

    static StokView olustur(Path dosya,List<String> birimler) throws IOException {
        StokYonetimi stok=new StokYonetimi(dosya);
        if(stok.malzemeler().isEmpty()&&stok.hareketler().isEmpty())stok.ornekleriEkle();
        return new StokView(stok,birimler,dosya);
    }

    private StokView(StokYonetimi stok, List<String> birimler, Path dosya) {
        this.stok = stok;
        this.fotograflar = new YonetimFotograflari(dosya, "stok");
        this.birimler = List.copyOf(birimler);
        setSpacing(12);
        setPadding(new Insets(16));
        setStyle("-fx-background-color: #F2F7FA;");
        Label baslik = new Label("Stok ve Malzeme Yönetimi");
        baslik.setStyle("-fx-font-size: 25px; -fx-font-weight: bold; -fx-text-fill: white;");
        Label alt = new Label("Merkez depo, malzeme partileri ve birimlere dağıtım");
        alt.setStyle("-fx-text-fill: #CDE3ED; -fx-font-size: 13px;");
        alt.setWrapText(true);
        VBox ust = new VBox(5, baslik, alt);
        ust.setPadding(new Insets(15,20,15,20));
        ust.setStyle("-fx-background-color: #103653; -fx-background-radius: 12;");

        GridPane ozet = new GridPane();
        ozet.setHgap(10); ozet.setVgap(10);
        List<VBox> kartlar = List.of(kart("Malzeme partisi", toplam, "#103653"),
                kart("Kritik / tükenen", kritik, "#9D7409"),
                kart("SKT uyarısı", skt, "#B83232"), kart("Dağıtım hareketi", dagitim, "#16805D"));
        for (int i = 0; i < 4; i++) {
            ColumnConstraints c = new ColumnConstraints();
            c.setPercentWidth(25); c.setHgrow(Priority.ALWAYS); c.setMinWidth(0);
            ozet.getColumnConstraints().add(c);
            ozet.add(kartlar.get(i), i, 0);
        }
        Tab a = new Tab("Malzemeler", malzemeAlani());
        Tab b = new Tab("Stok hareketleri", hareketAlani());
        TabPane sekmeler = new TabPane(a, b);
        sekmeler.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        VBox.setVgrow(sekmeler, Priority.ALWAYS);
        mesaj.setWrapText(true);
        mesaj.setStyle("-fx-font-size: 12px; -fx-text-fill: #16805D;");
        Button csv = dugme("Tüm kayıtları CSV", false);
        Button pdf = dugme("Tüm kayıtları PDF", false);
        csv.setOnAction(e -> rapor(false));
        pdf.setOnAction(e -> rapor(true));
        Button ornek = dugme("Örnek stok ekle", false);
        ornek.setOnAction(e -> {
            try {
                int adet = stok.ornekleriEkle();
                yenile();
                mesaj.setText(adet == 0 ? "Örnek stok kodları daha önce kullanılmış."
                        : adet + " örnek malzeme kaydedildi. Mevcut kayıtlar korundu.");
            } catch (IOException | IllegalArgumentException ex) { hata(ex); }
        });
        FlowPane raporlar = new FlowPane(8,8,csv,pdf,ornek);
        getChildren().addAll(ust, ozet, sekmeler, raporlar, mesaj);
        yenile();
    }

    private VBox kart(String baslik, Label deger, String renk) {
        deger.setStyle("-fx-font-size: 26px; -fx-font-weight: bold; -fx-text-fill: " + renk + ";");
        Label l = new Label(baslik); l.setWrapText(true);
        l.setStyle("-fx-text-fill: #557283; -fx-font-size: 13px;");
        VBox k = new VBox(5, deger, l);
        k.setPadding(new Insets(12));
        k.setMinWidth(0);
        k.setStyle("-fx-background-color: white; -fx-background-radius: 10; -fx-border-radius: 10;"
                + "-fx-border-color: #DCE7EE;");
        return k;
    }

    private VBox malzemeAlani() {
        arama.setPromptText("Kod, malzeme, kategori veya parti ara");
        arama.setPrefWidth(285);
        filtre.getItems().setAll("Tümü", "Kritik / tükenen", "SKT geçmiş", "SKT 30 gün içinde", "Normal");
        filtre.setValue("Tümü");
        arama.textProperty().addListener((o,a,b) -> malzemeFiltrele());
        filtre.valueProperty().addListener((o,a,b) -> malzemeFiltrele());
        tablo.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        tablo.setMinHeight(220);
        tablo.setPlaceholder(new Label("Malzeme bulunamadı. Yeni Malzeme ile kayıt açabilirsiniz."));
        tablo.setFixedCellSize(50);
        tablo.getColumns().addAll(
                fotograflar.fotografSutunu(StokMalzeme::kod),
                sutun("Kod", StokMalzeme::kod, 80), sutun("Malzeme", StokMalzeme::ad, 150),
                sutun("Kategori", StokMalzeme::kategori, 105), sutun("Parti", StokMalzeme::parti, 95),
                sutun("Miktar", StokMalzeme::miktar, 75), sutun("Birim", StokMalzeme::olcuBirimi, 70),
                sutun("Kritik", StokMalzeme::kritikSeviye, 65),
                sutun("SKT", m -> m.sonKullanma() == null ? "—" : m.sonKullanma().toString(), 105),
                durumSutunu()
        );
        Button yeni = dugme("Yeni malzeme", true);
        Button duzenle = dugme("Düzenle", false), sil = dugme("Sil", false);
        Button giris = dugme("Stok girişi", true), cikis = dugme("Stok çıkışı", false);
        Button dagit = dugme("Birime dağıt", true);
        Button detay = dugme("Fotoğraf / Detay", false);
        detay.disableProperty().bind(tablo.getSelectionModel().selectedItemProperty().isNull());
        detay.setOnAction(e -> detayAc(secili()));
        tablo.setRowFactory(t -> {
            TableRow<StokMalzeme> row = new TableRow<>();
            row.setOnMouseClicked(e -> { if (e.getClickCount() == 2 && !row.isEmpty()) detayAc(row.getItem()); });
            return row;
        });
        for (Button b : List.of(duzenle, sil, giris, cikis, dagit))
            b.disableProperty().bind(tablo.getSelectionModel().selectedItemProperty().isNull());
        yeni.setOnAction(e -> malzemeFormu(null));
        duzenle.setOnAction(e -> malzemeFormu(secili()));
        sil.setOnAction(e -> sil());
        giris.setOnAction(e -> hareketFormu(StokHareketi.Tur.GIRIS));
        cikis.setOnAction(e -> hareketFormu(StokHareketi.Tur.CIKIS));
        dagit.setOnAction(e -> hareketFormu(StokHareketi.Tur.DAGITIM));
        FlowPane filtreSatiri = new FlowPane(8,8,arama,filtre);
        FlowPane islemSatiri = new FlowPane(8,8,yeni,duzenle,sil,giris,cikis,dagit,detay);
        VBox alan = new VBox(10, filtreSatiri, tablo, islemSatiri);
        alan.setPadding(new Insets(10));
        VBox.setVgrow(tablo, Priority.ALWAYS);
        return alan;
    }

    private VBox hareketAlani() {
        hareketArama.setPromptText("Kod, malzeme, birim veya açıklama ara");
        hareketArama.setPrefWidth(325);
        hareketFiltre.getItems().add("Tümü");
        for (var tur : StokHareketi.Tur.values()) hareketFiltre.getItems().add(tur.toString());
        hareketFiltre.setValue("Tümü");
        hareketArama.textProperty().addListener((o,a,b) -> hareketFiltrele());
        hareketFiltre.valueProperty().addListener((o,a,b) -> hareketFiltrele());
        hareketTablo.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        hareketTablo.setPlaceholder(new Label("Henüz stok hareketi bulunmuyor."));
        hareketTablo.setMinHeight(220);
        hareketTablo.getColumns().addAll(
                sutun("Tarih / saat", h -> h.zaman().format(TARIH), 134),
                sutun("İşlem", h -> h.tur().toString(), 105),
                sutun("Kod", StokHareketi::kod, 75),
                sutun("Malzeme", StokHareketi::malzeme, 105),
                sutun("Miktar", StokHareketi::miktar, 65),
                sutun("Birim", StokHareketi::olcuBirimi, 65),
                sutun("Önce", StokHareketi::onceki, 65),
                sutun("Sonra", StokHareketi::sonraki, 65),
                sutun("Hedef", StokHareketi::hedef, 100),
                sutun("Açıklama", StokHareketi::aciklama, 140)
        );
        hareketTablo.setRowFactory(t -> {
            TableRow<StokHareketi> satir = new TableRow<>();
            satir.setOnMouseClicked(e -> {
                if (e.getClickCount() == 2 && !satir.isEmpty()) {
                    var h = satir.getItem();
                    Alert a = uyari(Alert.AlertType.INFORMATION, "Stok hareketi",
                            h.zaman().format(TARIH) + " | " + h.tur() + "\n" + h.kod() + " – " + h.malzeme()
                            + "\nMiktar: " + h.miktar() + " " + h.olcuBirimi()
                            + "\nStok: " + h.onceki() + " → " + h.sonraki()
                            + "\nHedef: " + h.hedef() + "\nAçıklama: " + h.aciklama());
                    a.showAndWait();
                }
            });
            return satir;
        });
        VBox alan = new VBox(10, new FlowPane(8,8,hareketArama,hareketFiltre), hareketTablo);
        alan.setPadding(new Insets(10));
        VBox.setVgrow(hareketTablo, Priority.ALWAYS);
        return alan;
    }

    private static <T,V> TableColumn<T,V> sutun(String ad, Function<T,V> f, double genislik) {
        TableColumn<T,V> c = new TableColumn<>(ad);
        c.setCellValueFactory(p -> new ReadOnlyObjectWrapper<>(f.apply(p.getValue())));
        c.setPrefWidth(genislik);
        return c;
    }

    private TableColumn<StokMalzeme,String> durumSutunu() {
        TableColumn<StokMalzeme,String> c = sutun("Durum", StokMalzeme::durum, 105);
        c.setCellFactory(col -> new TableCell<>() {
            @Override protected void updateItem(String durum, boolean bos) {
                super.updateItem(durum,bos);
                setText(bos ? null : durum);
                setStyle(bos || durum == null ? "" : "-fx-font-weight: bold; -fx-text-fill: "
                        + switch (durum) {
                    case "Normal" -> "#16805D";
                    case "Tarihi geçti", "Tükendi" -> "#B83232";
                    default -> "#9D7409";
                } + ";");
            }
        });
        return c;
    }

    private void yenile() {
        List<StokMalzeme> liste = stok.malzemeler();
        toplam.setText(Integer.toString(liste.size()));
        kritik.setText(Long.toString(liste.stream().filter(StokMalzeme::kritik).count()));
        skt.setText(Long.toString(liste.stream().filter(m -> m.miktar() > 0 &&
                (m.tarihiGecmis() || m.tarihiYaklasan())).count()));
        dagitim.setText(Long.toString(stok.hareketler().stream()
                .filter(h -> h.tur() == StokHareketi.Tur.DAGITIM).count()));
        malzemeFiltrele();
        hareketFiltrele();
    }

    private static String kucuk(String s) { return s.toLowerCase(Locale.forLanguageTag("tr-TR")); }

    private void malzemeFiltrele() {
        String s = kucuk(arama.getText().strip());
        String f = filtre.getValue();
        tablo.getItems().setAll(stok.malzemeler().stream()
                .filter(m -> kucuk(m.kod() + " " + m.ad() + " " + m.kategori() + " " + m.parti()).contains(s))
                .filter(m -> switch (f == null ? "Tümü" : f) {
                    case "Kritik / tükenen" -> m.kritik();
                    case "SKT geçmiş" -> m.tarihiGecmis() && m.miktar() > 0;
                    case "SKT 30 gün içinde" -> m.tarihiYaklasan() && m.miktar() > 0;
                    case "Normal" -> m.durum().equals("Normal");
                    default -> true;
                }).toList());
    }

    private void hareketFiltrele() {
        String s = kucuk(hareketArama.getText().strip());
        String f = hareketFiltre.getValue();
        hareketTablo.getItems().setAll(stok.hareketler().stream()
                .filter(h -> kucuk(h.kod()+" "+h.malzeme()+" "+h.hedef()+" "+h.aciklama()).contains(s))
                .filter(h -> f == null || f.equals("Tümü") || h.tur().toString().equals(f))
                .sorted(java.util.Comparator.comparing(StokHareketi::zaman).reversed()).toList());
    }

    private StokMalzeme secili() { return tablo.getSelectionModel().getSelectedItem(); }

    private void detayAc(StokMalzeme m) {
        if (m == null) return;
        fotograflar.detayAc(getScene().getWindow(), m.kod(), m.ad(),
                "Stok kodu: " + m.kod() + "\nKategori: " + m.kategori() + "\nParti: " + m.parti()
                + "\nMevcut stok: " + m.miktar() + " " + m.olcuBirimi()
                + "\nKritik seviye: " + m.kritikSeviye()
                + "\nSon kullanma: " + (m.sonKullanma() == null ? "—" : m.sonKullanma())
                + "\nDurum: " + m.durum(), tablo::refresh);
    }

    private void malzemeFormu(StokMalzeme eski) {
        Dialog<ButtonType> d = form(eski == null ? "Yeni malzeme partisi" : "Malzeme düzenle");
        TextField kod = alan(eski == null ? "" : eski.kod(), "Örn. MLZ-001-A");
        TextField ad = alan(eski == null ? "" : eski.ad(), "Örn. Steril gazlı bez");
        TextField kategori = alan(eski == null ? "" : eski.kategori(), "Örn. Sarf malzemesi");
        TextField parti = alan(eski == null ? "" : eski.parti(), "Parti / lot numarası");
        TextField birim = alan(eski == null ? "" : eski.olcuBirimi(), "Adet, kutu, paket...");
        TextField esik = alan(eski == null ? "10" : Integer.toString(eski.kritikSeviye()), "Kritik miktar");
        TextField miktar = alan(eski == null ? "0" : Integer.toString(eski.miktar()), "Başlangıç stoku");
        DatePicker tarih = new DatePicker(eski == null ? null : eski.sonKullanma());
        tarih.setEditable(false);
        Button temizleTarih = dugme("Tarihsiz", false);
        temizleTarih.setOnAction(e -> tarih.setValue(null));
        if (eski != null) { kod.setDisable(true); parti.setDisable(true); birim.setDisable(true); miktar.setDisable(true); }
        GridPane g = formIzgara();
        formSatir(g,0,"Stok kodu (partiye özel)",kod); formSatir(g,1,"Malzeme adı",ad);
        formSatir(g,2,"Kategori",kategori); formSatir(g,3,"Parti / lot",parti);
        formSatir(g,4,"Ölçü birimi",birim);
        formSatir(g,5,"Son kullanma (isteğe bağlı)",new HBox(8,tarih,temizleTarih));
        formSatir(g,6,"Kritik seviye",esik); formSatir(g,7,"Miktar",miktar);
        d.getDialogPane().setContent(g);
        onay(d, () -> {
            var m = new StokMalzeme(kod.getText(), ad.getText(), kategori.getText(), parti.getText(),
                    birim.getText(), tarih.getValue(), sayi(esik.getText()), sayi(miktar.getText()));
            if (eski == null) stok.ekle(m); else stok.duzenle(m);
        });
    }

    private void hareketFormu(StokHareketi.Tur tur) {
        StokMalzeme m = secili();
        if (m == null) return;
        Dialog<ButtonType> d = form(tur.toString() + " | " + m.kod());
        TextField miktar = alan("", "İşlem miktarı");
        TextField not = alan("", tur == StokHareketi.Tur.CIKIS ? "Örn. İmha / kullanım" : "İşlem açıklaması");
        ComboBox<String> birim = new ComboBox<>();
        birim.getItems().setAll(birimler);
        birim.setPromptText("Birim seçiniz");
        GridPane g = formIzgara();
        formSatir(g,0,"Mevcut stok",new Label(m.ad() + " — " + m.miktar() + " " + m.olcuBirimi()));
        formSatir(g,1,"Miktar",miktar);
        formSatir(g,2,"Açıklama",not);
        if (tur == StokHareketi.Tur.DAGITIM) formSatir(g,3,"Hedef birim",birim);
        d.getDialogPane().setContent(g);
        onay(d, () -> stok.hareketEkle(m.kod(),tur,sayi(miktar.getText()),birim.getValue(),not.getText()));
    }

    private void sil() {
        StokMalzeme m = secili();
        if (m == null) return;
        if (m.miktar() != 0) {
            uyari(Alert.AlertType.WARNING,"Silme engellendi","Önce tüm stok miktarını çıkış işlemiyle düşürün.").showAndWait();
            return;
        }
        if (uyari(Alert.AlertType.CONFIRMATION,"Malzeme silinsin mi?",
                m.kod() + " – " + m.ad() + "\nİşlem geçmişi silinmeyecek.")
                .showAndWait().filter(ButtonType.OK::equals).isPresent()) {
            try { stok.sil(m.kod()); basarili(); }
            catch (IOException | IllegalArgumentException e) { hata(e); }
        }
    }

    private void rapor(boolean pdf) {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Stok raporunu kaydet");
        String uzanti = pdf ? "pdf" : "csv";
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter(uzanti.toUpperCase(Locale.ROOT),"*."+uzanti));
        chooser.setInitialFileName("DC_MEDICA_Stok_" + LocalDate.now() + "." + uzanti);
        File f = chooser.showSaveDialog(getScene().getWindow());
        if (f == null) return;
        try {
            if (pdf) StokRaporu.pdf(f.toPath(),stok); else StokRaporu.csv(f.toPath(),stok);
            mesaj.setText("Rapor kaydedildi: " + f.getName());
        } catch (IOException | RuntimeException e) { hata(e); }
    }

    private Dialog<ButtonType> form(String baslik) {
        Dialog<ButtonType> d = new Dialog<>();
        d.initOwner(getScene().getWindow());
        d.setTitle("DC MEDICA | " + baslik);
        d.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
        d.getDialogPane().setPrefWidth(555);
        return d;
    }

    private static GridPane formIzgara() {
        GridPane g = new GridPane();
        g.setHgap(12); g.setVgap(10); g.setPadding(new Insets(16));
        ColumnConstraints a = new ColumnConstraints(); a.setPercentWidth(42);
        ColumnConstraints b = new ColumnConstraints(); b.setPercentWidth(58); b.setHgrow(Priority.ALWAYS);
        g.getColumnConstraints().addAll(a,b);
        return g;
    }

    private static void formSatir(GridPane g, int r, String ad, Node n) {
        Label l = new Label(ad); l.setWrapText(true);
        g.add(l,0,r); g.add(n,1,r); GridPane.setHgrow(n,Priority.ALWAYS);
    }

    private static TextField alan(String deger, String ipucu) {
        TextField f = new TextField(deger); f.setPromptText(ipucu); return f;
    }

    private static int sayi(String s) {
        try { int n = Integer.parseInt(s.strip()); if (n < 0) throw new NumberFormatException(); return n; }
        catch (NumberFormatException e) { throw new IllegalArgumentException("Miktar ve kritik seviye negatif olmayan tam sayı olmalıdır."); }
    }

    @FunctionalInterface private interface Islem { void yap() throws IOException; }

    private void onay(Dialog<ButtonType> d, Islem islem) {
        d.getDialogPane().lookupButton(ButtonType.OK).addEventFilter(javafx.event.ActionEvent.ACTION, e -> {
            try { islem.yap(); basarili(); }
            catch (IOException | IllegalArgumentException ex) {
                e.consume();
                Alert a = new Alert(Alert.AlertType.ERROR, ex.getMessage(), ButtonType.OK);
                a.initOwner(d.getDialogPane().getScene().getWindow());
                a.setHeaderText("İşlem yapılamadı");
                a.showAndWait();
            }
        });
        d.showAndWait();
    }

    private void basarili() { yenile(); mesaj.setText("İşlem tamamlandı ve stok dosyasına kaydedildi."); }
    private void hata(Exception e) { uyari(Alert.AlertType.ERROR,"İşlem yapılamadı", e.getMessage()).showAndWait(); }
    private Alert uyari(Alert.AlertType tur, String baslik, String metin) {
        Alert a = new Alert(tur, metin);
        a.initOwner(getScene().getWindow()); a.setHeaderText(baslik); return a;
    }
    private static Button dugme(String metin, boolean ana) {
        Button b = new Button(metin);
        b.setStyle(ana ? "-fx-background-color: #103653; -fx-text-fill: white; -fx-background-radius: 7; -fx-cursor: hand; -fx-padding: 9 12;"
                : "-fx-background-color: white; -fx-text-fill: #103653; -fx-border-color: #B18B45; -fx-border-radius: 7; -fx-background-radius: 7; -fx-cursor: hand; -fx-padding: 9 12;");
        return b;
    }
}
