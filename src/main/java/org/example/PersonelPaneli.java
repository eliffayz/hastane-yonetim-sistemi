package org.example;

import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.ListChangeListener;
import javafx.collections.transformation.FilteredList;
import javafx.collections.transformation.SortedList;
import javafx.event.ActionEvent;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.geometry.Rectangle2D;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.*;
import javafx.scene.shape.Rectangle;
import javafx.stage.FileChooser;
import javafx.util.StringConverter;

import java.io.File;
import java.util.*;
import java.util.function.Function;

public class PersonelPaneli extends VBox {

    private final ObservableList<Personel> kayitlar = FXCollections.observableArrayList();
    private ObservableList<Hasta> hastaKaynak = FXCollections.observableArrayList();
    private final FilteredList<Personel> filtreliListe = new FilteredList<>(kayitlar);
    private final Map<Personel, Image> fotograflar = new IdentityHashMap<>();

    private final ScrollPane scroll = new ScrollPane();
    private final VBox sayfa = new VBox(20);
    private final VBox listeSayfasi = new VBox(18);
    private final TilePane galeri = new TilePane(16, 16);
    private final VBox tabloAlani = new VBox(12);
    private final TableView<Personel> tablo = new TableView<>();
    private final Label tabloDetay = new Label("Bilgilerini görüntülemek için bir kayıt seçin.");
    private final VBox profilAlani = new VBox(16);
    private final VBox galeriAlani = new VBox(12);
    private final Label bosListe = new Label("Görüntülenecek kayıt bulunmuyor.");
    private final TextField arama = new TextField();
    private final ComboBox<String> turFiltre = new ComboBox<>();
    private final ComboBox<String> bransFiltre = new ComboBox<>();
    private final ComboBox<String> vardiyaFiltre = new ComboBox<>();
    private final ComboBox<String> durumFiltre = new ComboBox<>();
    private final Label doktorSayisi = new Label();
    private final Label personelSayisi = new Label();
    private final Label musaitSayisi = new Label();
    private final Label muayeneSayisi = new Label();
    private final Label bildirim = new Label();
    private final Label sonucSayisi = new Label();
    private final ToggleButton kartGorunum = new ToggleButton("Kart görünümü");
    private final ToggleButton tabloGorunum = new ToggleButton("Liste görünümü");
    private Personel secilen;
    private boolean profilAcik;
    private boolean yenileniyor;

    public PersonelPaneli() {
        setMinHeight(0);
        getStyleClass().add("personel-paneli");
        var css = getClass().getResource("/css/personel.css");
        if (css != null) getStylesheets().add(css.toExternalForm());

        ekranOlustur();
        ornekKayitlariYukle();
        hastaKaynak.addAll(
                new Hasta("Deneme", "Hasta A", "00000000101", "05000000101", "H001", 32, "A+", "Kontrol"),
                new Hasta("Deneme", "Hasta B", "00000000102", "05000000102", "H002", 45, "B+", "Kontrol"),
                new Hasta("Deneme", "Hasta C", "00000000103", "05000000103", "H003", 28, "0+", "Kontrol")
        );
        kayitlar.addListener((ListChangeListener<Personel>) c -> yenile());
        yenile();
    }

    private void ekranOlustur() {
        sayfa.getStyleClass().add("content-area");
        sayfa.setMinWidth(0);
        sayfa.setMinHeight(Region.USE_PREF_SIZE);

        scroll.setContent(sayfa);
        scroll.setFitToWidth(true);
        scroll.setFitToHeight(false);
        scroll.setMinHeight(0);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        VBox.setVgrow(scroll, Priority.ALWAYS);
        getChildren().add(scroll);

        Label baslik = etiket("Doktor ve Personel Yönetimi", "page-title");
        Label alt = etiket("Kadro, vardiya ve muayene işlemlerini yönetin.", "subtitle");
        alt.setWrapText(true);

        FlowPane kartlar = new FlowPane(14, 14,
                istatistik("Toplam Doktor", doktorSayisi),
                istatistik("Toplam Personel", personelSayisi),
                istatistik("Müsait Doktor", musaitSayisi),
                istatistik("Tamamlanan Muayene", muayeneSayisi));

        arama.setPromptText("İsim, sicil no, branş veya departman ara...");
        HBox.setHgrow(arama, Priority.ALWAYS);
        arama.setMinWidth(100);
        Button doktorEkle = buton("+ Yeni Doktor", "primary-button", () -> formAc(null, true));
        Button personelEkle = buton("+ Yeni Personel", "personel-outline", () -> formAc(null, false));
        FlowPane ekleme = new FlowPane(10, 10, doktorEkle, personelEkle);
        HBox ust = new HBox(12, arama, ekleme);
        ust.setAlignment(Pos.CENTER_LEFT);

        turFiltre.getItems().addAll("Doktorlar", "Tüm Kayıtlar", "Diğer Personeller");
        turFiltre.setValue("Doktorlar");
        bransFiltre.getItems().add("Tüm Branşlar");
        bransFiltre.setValue("Tüm Branşlar");
        vardiyaFiltre.getItems().addAll("Tüm Vardiyalar", "Gündüz", "Gece", "Nöbet");
        vardiyaFiltre.setValue("Tüm Vardiyalar");
        durumFiltre.getItems().addAll("Tüm Durumlar", "Müsait", "Meşgul");
        durumFiltre.setValue("Tüm Durumlar");
        ToggleGroup gorunum = new ToggleGroup();
        kartGorunum.setToggleGroup(gorunum);
        tabloGorunum.setToggleGroup(gorunum);
        kartGorunum.setSelected(true);

        FlowPane filtreler = new FlowPane(10, 10,
                turFiltre, bransFiltre, vardiyaFiltre, durumFiltre, kartGorunum, tabloGorunum);
        VBox filtreKarti = new VBox(12, ust, filtreler, sonucSayisi);
        filtreKarti.getStyleClass().add("card");
        sonucSayisi.getStyleClass().add("subtitle");

        arama.textProperty().addListener((o, a, b) -> filtrele());
        for (ComboBox<String> c : List.of(turFiltre, bransFiltre, vardiyaFiltre, durumFiltre)) {
            c.valueProperty().addListener((o, a, b) -> filtrele());
        }
        gorunum.selectedToggleProperty().addListener((o, a, b) -> {
            if (b == null) {
                if (a != null) a.setSelected(true);
                return;
            }
            gorunumGuncelle();
        });

        galeri.setPrefColumns(3);
        galeri.setTileAlignment(Pos.TOP_CENTER);
        galeri.setMinWidth(0);
        galeri.widthProperty().addListener((o, a, b) -> galeriBoyutlandir(b.doubleValue()));
        bosListe.getStyleClass().add("subtitle");
        galeriAlani.getChildren().addAll(galeri, bosListe);

        tablo.getColumns().addAll(
                sutun("Sicil No", Personel::getPersonelNo),
                sutun("Ad Soyad", Personel::getAdSoyad),
                sutun("Departman", Personel::getDepartman),
                sutun("Uzmanlık", p -> p instanceof Doktor d ? d.getUzmanlikAlani() : "—"),
                sutun("Vardiya", Personel::getVardiya),
                sutun("Durum", p -> p.isMusait() ? "Müsait" : "Meşgul")
        );
        SortedList<Personel> siraliListe = new SortedList<>(filtreliListe);
        siraliListe.comparatorProperty().bind(tablo.comparatorProperty());
        tablo.setItems(siraliListe);
        tablo.getSelectionModel().selectedItemProperty().addListener((o, a, b) -> tabloDetayGoster());
        tablo.setMinHeight(320);
        tablo.setPrefHeight(420);
        tablo.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        tablo.setPlaceholder(new Label("Kayıt bulunamadı."));
        tablo.setOnMouseClicked(e -> {
            if (e.getClickCount() == 2 && tablo.getSelectionModel().getSelectedItem() != null)
                profilAc(tablo.getSelectionModel().getSelectedItem());
        });
        Button profil = buton("Profili Aç", "primary-button", () -> {
            Personel p = tablo.getSelectionModel().getSelectedItem();
            if (p == null) mesaj("Önce bir kayıt seçin.");
            else profilAc(p);
        });
        Button guncelle = buton("Güncelle", "primary-button", () -> tabloIslem(p -> formAc(p, p instanceof Doktor)));
        Button silButonu = buton("Sil", "emergency-button", () -> tabloIslem(this::sil));
        Button durum = buton("Müsaitlik Değiştir", "personel-outline", () -> tabloIslem(this::durumDegistir));
        FlowPane tabloButonlari = new FlowPane(10, 10, profil, guncelle, silButonu, durum);
        Button ata = buton("Hasta Ata ve Muayene Başlat", "primary-button", () -> tabloDoktorIslem(this::hastaAta));
        Button tamamla = buton("Muayeneyi Tamamla", "primary-button", () -> tabloDoktorIslem(this::muayeneTamamla));
        Button iptal = buton("Muayeneyi İptal Et", "emergency-button", () -> tabloDoktorIslem(this::muayeneIptalEt));
        tabloDetay.setWrapText(true);
        tabloDetay.getStyleClass().add("personel-field-value");
        VBox detayKarti = new VBox(12, etiket("Seçilen Personelin Bilgileri", "personel-section"),
                tabloDetay, etiket("Muayene İşlemleri", "card-title"), new FlowPane(10, 10, ata, tamamla, iptal));
        detayKarti.getStyleClass().add("card");
        tabloAlani.getChildren().addAll(tablo, tabloButonlari, detayKarti);
        tabloAlani.getStyleClass().add("card");

        listeSayfasi.getChildren().addAll(new VBox(5, baslik, alt), kartlar,
                filtreKarti, galeriAlani, tabloAlani);
        bildirim.setWrapText(true);
        bildirim.setVisible(false); bildirim.setManaged(false);
        bildirim.getStyleClass().add("personel-feedback");
        sayfa.getChildren().addAll(bildirim, listeSayfasi, profilAlani);
        profilAlani.setVisible(false);
        profilAlani.setManaged(false);
        gorunumGuncelle();
    }

    private void galeriBoyutlandir(double w) {
        if (w <= 0) return;
        int n = w >= 800 ? 3 : w >= 520 ? 2 : 1;
        galeri.setPrefColumns(n);
        double tile = Math.max(180, (w - (n - 1) * 16 - 2) / n);
        galeri.setPrefTileWidth(tile);
        for (Node node : galeri.getChildren())
            if (node instanceof Region r) {
                r.setPrefWidth(tile);
                r.setMinWidth(0);
                r.setMaxWidth(tile);
            }
    }

    private void gorunumGuncelle() {
        boolean kart = kartGorunum.isSelected();
        galeriAlani.setVisible(kart);
        galeriAlani.setManaged(kart);
        tabloAlani.setVisible(!kart);
        tabloAlani.setManaged(!kart);
    }

    private void filtrele() {
        if (yenileniyor) return;
        Locale tr = Locale.forLanguageTag("tr");
        String q = arama.getText().strip().toLowerCase(tr);
        filtreliListe.setPredicate(p -> {
            String brans = p instanceof Doktor d ? d.getUzmanlikAlani() : "";
            String metin = p.getAdSoyad() + " " + p.getPersonelNo() + " " + p.getDepartman() + " " + brans;
            boolean tur = switch (Objects.toString(turFiltre.getValue(), "")) {
                case "Doktorlar" -> p instanceof Doktor;
                case "Diğer Personeller" -> !(p instanceof Doktor);
                default -> true;
            };
            return tur && metin.toLowerCase(tr).contains(q)
                    && ("Tüm Branşlar".equals(bransFiltre.getValue()) || Objects.equals(brans, bransFiltre.getValue()))
                    && ("Tüm Vardiyalar".equals(vardiyaFiltre.getValue()) || Objects.equals(p.getVardiya(), vardiyaFiltre.getValue()))
                    && ("Tüm Durumlar".equals(durumFiltre.getValue()) || Objects.equals(p.isMusait() ? "Müsait" : "Meşgul", durumFiltre.getValue()));
        });
        sonucSayisi.setText(filtreliListe.size() + " kayıt gösteriliyor");
        galeri.getChildren().clear();
        for (Personel p : filtreliListe) galeri.getChildren().add(doktorKarti(p));
        bosListe.setVisible(filtreliListe.isEmpty());
        bosListe.setManaged(filtreliListe.isEmpty());
        galeriBoyutlandir(galeri.getWidth());
        tablo.refresh();
        tabloDetayGoster();
    }

    private VBox doktorKarti(Personel p) {
        StackPane foto = portre(p, 250);
        Label ad = etiket(unvan(p), "doktor-isim");
        ad.setWrapText(true);
        Label brans = etiket(p instanceof Doktor d ? d.getUzmanlikAlani() : p.getDepartman(), "doktor-brans");
        brans.setWrapText(true);
        Label vardiya = etiket("Vardiya: " + p.getVardiya(), "subtitle");
        Button ac = buton("Profili Aç  ›", "primary-button", () -> profilAc(p));
        ac.setMaxWidth(Double.MAX_VALUE);
        VBox body = new VBox(8, ad, brans, vardiya, durumEtiketi(p), ac);
        body.setPadding(new Insets(16));
        VBox kart = new VBox(foto, body);
        kart.getStyleClass().add("doktor-karti");
        kart.setPrefWidth(270);
        kart.setMinWidth(0);
        return kart;
    }

    private StackPane portre(Personel p, double h) {
        StackPane alan = new StackPane();
        alan.getStyleClass().add("doktor-foto");
        alan.setMinHeight(h);
        alan.setPrefHeight(h);
        alan.setMaxHeight(h);
        alan.setMinWidth(0);
        Image im = fotograflar.get(p);
        if (im == null || im.isError()) {
            Label placeholder = etiket(basHarf(p), "doktor-harf");
            alan.getChildren().add(placeholder);
            return alan;
        }
        ImageView view = new ImageView(im);
        view.setSmooth(true);
        view.setPreserveRatio(false);
        alan.getChildren().add(view);
        view.setManaged(false);
        Runnable ayarla = () -> {
            double w = alan.getWidth();
            if (w <= 0) return;
            double oran = w / h;
            double iw = im.getWidth(), ih = im.getHeight();
            double cw = Math.min(iw, ih * oran), ch = cw / oran;
            double x = (iw - cw) / 2, y = Math.max(0, (ih - ch) * 0.12);
            view.setViewport(new Rectangle2D(x, y, cw, ch));
            view.setFitWidth(w); view.setFitHeight(h);
            view.relocate(0, 0);
        };
        alan.widthProperty().addListener((o, a, b) -> ayarla.run());
        Rectangle clip = new Rectangle();
        clip.widthProperty().bind(alan.widthProperty());
        clip.heightProperty().bind(alan.heightProperty());
        clip.setArcWidth(22); clip.setArcHeight(22);
        alan.setClip(clip);
        return alan;
    }

    private String basHarf(Personel p) {
        String a = Objects.toString(p.getAd(), "").strip();
        String s = Objects.toString(p.getSoyad(), "").strip();
        return (a.isEmpty() ? "" : a.substring(0, 1)) + (s.isEmpty() ? "" : s.substring(0, 1));
    }

    private void profilAc(Personel p) {
        secilen = p;
        profilAcik = true;
        listeSayfasi.setVisible(false); listeSayfasi.setManaged(false);
        profilAlani.setVisible(true); profilAlani.setManaged(true);
        profilYenile();
        scroll.setVvalue(0);
    }

    private void listeyeDon() {
        profilAcik = false;
        profilAlani.setVisible(false); profilAlani.setManaged(false);
        listeSayfasi.setVisible(true); listeSayfasi.setManaged(true);
        scroll.setVvalue(0);
        yenile();
    }

    private void profilYenile() {
        if (!profilAcik || secilen == null) return;
        Personel p = secilen;
        if (!kayitlar.contains(p)) { listeyeDon(); return; }
        profilAlani.getChildren().clear();
        Button geri = buton("‹ Doktor ve Personel Listesi", "personel-outline", this::listeyeDon);

        VBox roster = new VBox(8, etiket("Hastane Kadrosu", "personel-section"));
        roster.getStyleClass().add("card");
        roster.setPrefWidth(255); roster.setMinWidth(190); roster.setMaxWidth(300);
        for (Personel kisi : kayitlar) {
            StackPane mini = portre(kisi, 54);
            mini.setPrefWidth(54); mini.setMaxWidth(54); mini.setMinWidth(54);
            Label n = etiket(unvan(kisi), "personel-roster-name");
            n.setWrapText(true);
            Label b = etiket(kisi instanceof Doktor d ? d.getUzmanlikAlani() : kisi.getDepartman(), "subtitle");
            b.setWrapText(true);
            VBox metin = new VBox(3, n, b);
            HBox.setHgrow(metin, Priority.ALWAYS);
            HBox satir = new HBox(9, mini, metin);
            satir.setAlignment(Pos.CENTER_LEFT);
            satir.getStyleClass().add(kisi == p ? "personel-roster-selected" : "personel-roster-row");
            satir.setOnMouseClicked(e -> profilAc(kisi));
            roster.getChildren().add(satir);
        }

        StackPane foto = portre(p, 245);
        foto.setPrefWidth(195); foto.setMinWidth(160); foto.setMaxWidth(220);
        Label ad = etiket(unvan(p), "personel-profile-name");
        ad.setWrapText(true);
        Label depart = etiket(p instanceof Doktor d ? d.getUzmanlikAlani() : p.getDepartman(), "doktor-brans");
        depart.setWrapText(true);
        Button degistirFoto = buton("Fotoğraf Değiştir", "personel-outline", () -> fotografDegistir(p));
        VBox basBilgi = new VBox(10, ad, depart, durumEtiketi(p),
                etiket("Sicil No: " + p.getPersonelNo(), "subtitle"),
                etiket("Vardiya: " + p.getVardiya(), "subtitle"), degistirFoto);
        HBox.setHgrow(basBilgi, Priority.ALWAYS);
        HBox profilUst = new HBox(18, foto, basBilgi);
        profilUst.setAlignment(Pos.CENTER_LEFT);

        Button duzenle = buton("Bilgileri Düzenle", "primary-button", () -> formAc(p, p instanceof Doktor));
        Button durum = buton("Müsaitliği Değiştir", "personel-outline", () -> durumDegistir(p));
        Button sil = buton("Kaydı Sil", "emergency-button", () -> sil(p));
        FlowPane genel = new FlowPane(10, 10, duzenle, durum, sil);

        VBox profilKart = new VBox(18, profilUst, genel);
        profilKart.getStyleClass().add("card");

        VBox bilgi = new VBox(9, etiket("Personel Bilgileri", "personel-section"),
                alanBilgisi("Ad Soyad", p.getAdSoyad()),
                alanBilgisi("Personel No", p.getPersonelNo()),
                alanBilgisi("Departman", p.getDepartman()),
                alanBilgisi("Telefon", p.getTelefon()),
                alanBilgisi("Vardiya", p.getVardiya()),
                alanBilgisi("Maaş", String.format(Locale.forLanguageTag("tr"), "%,.2f TL", p.getMaas())));
        bilgi.getStyleClass().add("card");
        VBox sag = new VBox(16, profilKart, bilgi);
        sag.setMinWidth(0);
        HBox.setHgrow(sag, Priority.ALWAYS);

        if (p instanceof Doktor d) {
            bilgi.getChildren().addAll(alanBilgisi("Diploma No", d.getDiplomaNo()),
                    alanBilgisi("Deneyim", d.getDeneyimYili() + " yıl"));
            Button ata = buton("Hasta Ata", "primary-button", () -> hastaAta(d));
            Button tamamla = buton("Muayeneyi Tamamla", "primary-button", () -> muayeneTamamla(d));
            Button iptal = buton("Muayeneyi İptal Et", "emergency-button", () -> muayeneIptalEt(d));
            ata.setDisable(!d.isMusait());
            tamamla.setDisable(!d.isMuayeneDevamEdiyor());
            iptal.setDisable(!d.isMuayeneDevamEdiyor());
            FlowPane muayeneButonlari = new FlowPane(10, 10, ata, tamamla, iptal);
            VBox muayene = new VBox(12, etiket("Muayene Yönetimi", "personel-section"),
                    alanBilgisi("Aktif Hasta", d.getAktifHastaAdi()),
                    alanBilgisi("Tamamlanan Muayene", String.valueOf(d.getBakilanHastaSayisi())),
                    muayeneButonlari);
            muayene.getStyleClass().add("card");
            sag.getChildren().add(1, muayene);
        }
        HBox master = new HBox(16, roster, sag);
        master.setAlignment(Pos.TOP_LEFT);
        profilAlani.getChildren().addAll(geri, master);
    }

    private HBox alanBilgisi(String k, String v) {
        Label key = etiket(k, "subtitle");
        Label val = etiket(Objects.toString(v, "—"), "personel-field-value");
        val.setWrapText(true); val.setMaxWidth(Double.MAX_VALUE);
        Region bos = new Region(); HBox.setHgrow(bos, Priority.ALWAYS);
        HBox row = new HBox(12, key, bos, val);
        row.setAlignment(Pos.CENTER_LEFT);
        row.getStyleClass().add("personel-info-row");
        return row;
    }

    private void fotografDegistir(Personel p) {
        FileChooser fc = new FileChooser();
        fc.setTitle("Profil fotoğrafı seç");
        fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("Fotoğraflar", "*.jpg", "*.jpeg", "*.png"));
        File f = fc.showOpenDialog(getScene() == null ? null : getScene().getWindow());
        if (f == null) return;
        Image im = new Image(f.toURI().toString());
        if (im.isError()) { mesaj("Fotoğraf açılamadı."); return; }
        fotograflar.put(p, im);
        mesaj("Profil fotoğrafı güncellendi.");
        yenile();
    }

    private void yenile() {
        yenileniyor = true;
        long doktor = kayitlar.stream().filter(p -> p instanceof Doktor).count();
        long musait = kayitlar.stream().filter(p -> p instanceof Doktor && p.isMusait()).count();
        int muayene = kayitlar.stream().filter(p -> p instanceof Doktor)
                .mapToInt(p -> ((Doktor)p).getBakilanHastaSayisi()).sum();
        doktorSayisi.setText(String.valueOf(doktor));
        personelSayisi.setText(String.valueOf(kayitlar.size()));
        musaitSayisi.setText(String.valueOf(musait));
        muayeneSayisi.setText(String.valueOf(muayene));
        String sec = bransFiltre.getValue();
        List<String> branslar = new ArrayList<>();
        branslar.add("Tüm Branşlar");
        kayitlar.stream().filter(p -> p instanceof Doktor)
                .map(p -> ((Doktor)p).getUzmanlikAlani()).filter(Objects::nonNull)
                .distinct().sorted().forEach(branslar::add);
        bransFiltre.getItems().setAll(branslar);
        bransFiltre.setValue(branslar.contains(sec) ? sec : "Tüm Branşlar");
        yenileniyor = false;
        filtrele();
        if (profilAcik) profilYenile();
    }

    private void tabloIslem(java.util.function.Consumer<Personel> islem) {
        Personel p = tablo.getSelectionModel().getSelectedItem();
        if (p == null) mesaj("Önce bir kayıt seçin.");
        else islem.accept(p);
    }

    private void tabloDoktorIslem(java.util.function.Consumer<Doktor> islem) {
        tabloIslem(p -> {
            if (p instanceof Doktor d) islem.accept(d);
            else mesaj("Lütfen bir doktor seçin.");
        });
    }

    private void tabloDetayGoster() {
        Personel p = tablo.getSelectionModel().getSelectedItem();
        if (p == null) {
            tabloDetay.setText("Bilgilerini görüntülemek için bir kayıt seçin.");
            return;
        }
        String metin = "Ad Soyad: " + p.getAdSoyad()
                + "\nPersonel No: " + p.getPersonelNo()
                + "\nTelefon: " + p.getTelefon()
                + "\nDepartman: " + p.getDepartman()
                + "\nVardiya: " + p.getVardiya()
                + "\nMaaş: " + p.getMaas() + " TL"
                + "\nDurum: " + (p.isMusait() ? "Müsait" : "Meşgul");
        if (p instanceof Doktor d)
            metin += "\nUzmanlık: " + d.getUzmanlikAlani()
                    + "\nDiploma No: " + d.getDiplomaNo()
                    + "\nDeneyim: " + d.getDeneyimYili() + " yıl"
                    + "\nAktif Hasta: " + d.getAktifHastaAdi()
                    + "\nTamamlanan Muayene: " + d.getBakilanHastaSayisi();
        tabloDetay.setText(metin);
    }

    private void formAc(Personel eski, boolean doktor) {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle(eski == null ? "Yeni Kayıt" : "Kayıt Güncelle");
        dialog.setHeaderText(doktor ? "Doktor Bilgileri" : "Personel Bilgileri");
        ButtonType kaydet = new ButtonType("Kaydet", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(kaydet, ButtonType.CANCEL);
        GridPane form = new GridPane();
        form.setHgap(14); form.setVgap(10); form.setPadding(new Insets(18));
        TextField ad = alan(eski == null ? "" : eski.getAd());
        TextField soyad = alan(eski == null ? "" : eski.getSoyad());
        TextField tc = alan(eski == null ? "" : eski.getTcNo());
        TextField telefon = alan(eski == null ? "" : eski.getTelefon());
        TextField no = alan(eski == null ? "" : eski.getPersonelNo());
        TextField dep = alan(eski == null ? "" : eski.getDepartman());
        ComboBox<String> vardiya = new ComboBox<>();
        vardiya.getItems().addAll("Gündüz", "Gece", "Nöbet");
        vardiya.setValue(eski == null ? "Gündüz" : eski.getVardiya());
        TextField maas = alan(eski == null ? "" : String.valueOf(eski.getMaas()));
        TextField uzmanlik = alan(eski instanceof Doktor d ? d.getUzmanlikAlani() : "");
        TextField diploma = alan(eski instanceof Doktor d ? d.getDiplomaNo() : "");
        TextField deneyim = alan(eski instanceof Doktor d ? String.valueOf(d.getDeneyimYili()) : "");
        String[] basliklar = {"Ad", "Soyad", "TC No", "Telefon", "Personel No", "Departman", "Vardiya", "Maaş"};
        Node[] alanlar = {ad, soyad, tc, telefon, no, dep, vardiya, maas};
        for (int i = 0; i < basliklar.length; i++) form.addRow(i, new Label(basliklar[i]), alanlar[i]);
        if (doktor) {
            form.addRow(8, new Label("Uzmanlık"), uzmanlik);
            form.addRow(9, new Label("Diploma No"), diploma);
            form.addRow(10, new Label("Deneyim Yılı"), deneyim);
        }
        Label hata = new Label(); hata.setWrapText(true); hata.setStyle("-fx-text-fill: #C62940;");
        form.add(hata, 0, 11, 2, 1);
        ScrollPane formScroll = new ScrollPane(form);
        formScroll.setFitToWidth(true);
        formScroll.setPrefViewportHeight(doktor ? 550 : 410);
        dialog.getDialogPane().setContent(formScroll);
        dialogStil(dialog.getDialogPane());
        Node dugme = dialog.getDialogPane().lookupButton(kaydet);
        dugme.getStyleClass().add("primary-button");
        dugme.addEventFilter(ActionEvent.ACTION, e -> {
            try {
                if (ad.getText().isBlank() || soyad.getText().isBlank() || no.getText().isBlank() || dep.getText().isBlank())
                    throw new IllegalArgumentException("Zorunlu alanları doldurun.");
                if (!tc.getText().matches("[0-9]{11}"))
                    throw new IllegalArgumentException("TC numarası 11 rakam olmalıdır.");
                if (kayitlar.stream().anyMatch(p -> p != eski && p.getPersonelNo().equalsIgnoreCase(no.getText().strip())))
                    throw new IllegalArgumentException("Personel numarası zaten kayıtlı.");
                double m = Double.parseDouble(maas.getText().strip().replace(',', '.'));
                int yil = doktor ? Integer.parseInt(deneyim.getText().strip()) : 0;
                if (!Double.isFinite(m) || m < 0 || yil < 0 || vardiya.getValue() == null)
                    throw new IllegalArgumentException("Maaş, deneyim ve vardiya bilgilerini kontrol edin.");
                if (doktor && (uzmanlik.getText().isBlank() || diploma.getText().isBlank()))
                    throw new IllegalArgumentException("Uzmanlık ve diploma numarası zorunludur.");
                if (eski == null) {
                    Personel yeni = doktor ? new Doktor(ad.getText().strip(), soyad.getText().strip(), tc.getText(),
                            telefon.getText(), no.getText().strip(), dep.getText().strip(), vardiya.getValue(), m,
                            uzmanlik.getText().strip(), diploma.getText().strip(), yil)
                            : new Personel(ad.getText().strip(), soyad.getText().strip(), tc.getText(),
                            telefon.getText(), no.getText().strip(), dep.getText().strip(), vardiya.getValue(), m);
                    kayitlar.add(yeni);
                    // Yeni kaydın görünür olması için filtreler temizlenir.
                    arama.clear(); turFiltre.setValue(doktor ? "Doktorlar" : "Diğer Personeller");
                    bransFiltre.setValue("Tüm Branşlar"); vardiyaFiltre.setValue("Tüm Vardiyalar");
                    durumFiltre.setValue("Tüm Durumlar");
                    mesaj("Yeni kayıt oluşturuldu.");
                } else {
                    eski.setAd(ad.getText().strip()); eski.setSoyad(soyad.getText().strip());
                    eski.setTcNo(tc.getText()); eski.setTelefon(telefon.getText());
                    eski.setPersonelNo(no.getText().strip()); eski.setDepartman(dep.getText().strip());
                    eski.setVardiya(vardiya.getValue()); eski.setMaas(m);
                    if (eski instanceof Doktor d) {
                        d.setUzmanlikAlani(uzmanlik.getText().strip());
                        d.setDiplomaNo(diploma.getText().strip()); d.setDeneyimYili(yil);
                    }
                    mesaj("Kayıt güncellendi.");
                }
                yenile();
            } catch (NumberFormatException ex) {
                hata.setText("Maaş ve deneyim için geçerli sayı girin."); e.consume();
            } catch (IllegalArgumentException ex) {
                hata.setText(ex.getMessage()); e.consume();
            }
        });
        dialog.showAndWait();
    }

    private void sil(Personel p) {
        if (p instanceof Doktor d && d.isMuayeneDevamEdiyor()) {
            mesaj("Muayenesi devam eden doktor silinemez."); return;
        }
        Alert onay = new Alert(Alert.AlertType.CONFIRMATION, p.getAdSoyad(), ButtonType.OK, ButtonType.CANCEL);
        onay.setHeaderText("Personel kaydı silinsin mi?");
        if (onay.showAndWait().orElse(ButtonType.CANCEL) == ButtonType.OK) {
            fotograflar.remove(p); kayitlar.remove(p);
            mesaj("Kayıt silindi."); listeyeDon();
        }
    }

    private void durumDegistir(Personel p) {
        try {
            p.musaitlikDegistir(); mesaj("Müsaitlik güncellendi."); yenile();
        } catch (IllegalStateException ex) { mesaj(ex.getMessage()); }
    }

    private void hastaAta(Doktor d) {
        if (!d.isMusait()) { mesaj("Doktor müsait değil."); return; }
        ComboBox<Hasta> secim = new ComboBox<>();
        for (Hasta h : hastaKaynak) {
            boolean atanmis = kayitlar.stream().filter(p -> p instanceof Doktor)
                    .map(p -> ((Doktor)p).getAktifHasta())
                    .anyMatch(a -> a != null && (a == h || Objects.equals(a.getHastaNo(), h.getHastaNo())));
            if (!atanmis) secim.getItems().add(h);
        }
        if (secim.getItems().isEmpty()) { mesaj("Atanabilecek hasta bulunmuyor."); return; }
        secim.setConverter(new StringConverter<Hasta>() {
            @Override public String toString(Hasta h) { return h == null ? "" : h.getHastaNo() + " — " + h.getAdSoyad(); }
            @Override public Hasta fromString(String s) { return null; }
        });
        secim.setPromptText("Hasta seçiniz"); secim.setPrefWidth(330);
        Dialog<Hasta> dialog = new Dialog<>();
        dialog.setTitle("Hasta Atama"); dialog.setHeaderText(d.getDoktorUnvani());
        ButtonType onay = new ButtonType("Muayeneyi Başlat", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(onay, ButtonType.CANCEL);
        VBox icerik = new VBox(12, new Label("Muayene edilecek hastayı seçin."), secim);
        icerik.setPadding(new Insets(20)); dialog.getDialogPane().setContent(icerik);
        dialogStil(dialog.getDialogPane());
        dialog.getDialogPane().lookupButton(onay).disableProperty().bind(secim.valueProperty().isNull());
        dialog.setResultConverter(b -> b == onay ? secim.getValue() : null);
        dialog.showAndWait().ifPresent(h -> {
            if (d.muayeneBaslat(h)) mesaj(h.getAdSoyad() + " için muayene başlatıldı.");
            else mesaj("Muayene başlatılamadı.");
            yenile();
        });
    }

    private void muayeneTamamla(Doktor d) {
        if (!d.isMuayeneDevamEdiyor()) { mesaj("Aktif muayene bulunmuyor."); return; }
        d.muayeneBitir(); mesaj("Muayene tamamlandı."); yenile();
    }

    private void muayeneIptalEt(Doktor d) {
        if (!d.isMuayeneDevamEdiyor()) { mesaj("Aktif muayene bulunmuyor."); return; }
        Alert a = new Alert(Alert.AlertType.CONFIRMATION);
        a.setHeaderText("Muayene iptal edilsin mi?");
        if (a.showAndWait().orElse(ButtonType.CANCEL) == ButtonType.OK) {
            d.muayeneIptalEt(); mesaj("Muayene iptal edildi."); yenile();
        }
    }

    private void dialogStil(DialogPane pane) {
        if (getScene() != null) pane.getStylesheets().addAll(getScene().getStylesheets());
        pane.getStylesheets().addAll(getStylesheets());
    }
    private TextField alan(String s) { TextField f = new TextField(s); f.setPrefWidth(250); return f; }
    private void mesaj(String s) { bildirim.setText(s); bildirim.setVisible(true); bildirim.setManaged(true); }
    private String unvan(Personel p) { return p instanceof Doktor d ? d.getDoktorUnvani() : p.getAdSoyad(); }
    private Label etiket(String s, String style) { Label l = new Label(s); l.getStyleClass().add(style); return l; }
    private Button buton(String s, String style, Runnable r) {
        Button b = new Button(s); b.getStyleClass().add(style); b.setOnAction(e -> r.run()); return b;
    }
    private Label durumEtiketi(Personel p) {
        return etiket(p.isMusait() ? "●  Müsait" : "●  Meşgul",
                p.isMusait() ? "personel-durum-musait" : "personel-durum-mesgul");
    }
    private VBox istatistik(String s, Label deger) {
        deger.getStyleClass().add("card-value");
        VBox k = new VBox(8, etiket(s, "card-title"), deger);
        k.setPrefWidth(185); k.getStyleClass().add("card"); return k;
    }
    private TableColumn<Personel,String> sutun(String s, Function<Personel,String> fn) {
        TableColumn<Personel,String> col = new TableColumn<>(s);
        col.setCellValueFactory(c -> new ReadOnlyStringWrapper(fn.apply(c.getValue())));
        if (s.equals("Durum")) col.setCellFactory(c -> new TableCell<>() {
            @Override protected void updateItem(String durum, boolean empty) {
                super.updateItem(durum, empty); setText(null); setGraphic(null);
                if (!empty && durum != null)
                    setGraphic(etiket(durum, "Müsait".equals(durum) ? "personel-durum-musait" : "personel-durum-mesgul"));
            }
        });
        return col;
    }

    private void ornekKayitlariYukle() {
        if (!kayitlar.isEmpty()) return;
        doktorEkle("D001", "Reyhan", "Oğurlu", "Kardiyoloji", "Kardiyoloji", "Gündüz", 85000, 12, "reyhan");
        doktorEkle("D002", "İrem", "Oruç", "Acil Servis", "Acil Tıp", "Gece", 82000, 9, "irem");
        doktorEkle("D003", "Zeynep Sude", "Koyuncu", "Nöroloji", "Nöroloji", "Gündüz", 88000, 10, "zeynep");
        doktorEkle("D004", "Elif", "Ayaz", "Pediatri", "Çocuk Sağlığı", "Nöbet", 80000, 8, "elif");
        doktorEkle("D005", "Şükran Nur", "Sungur", "Beyin Cerrahisi", "Beyin ve Sinir Cerrahisi", "Gündüz", 95000, 11, "sukran");
        doktorEkle("D006", "Burak", "Aydın", "Dermatoloji", "Dermatoloji", "Gündüz", 76000, 6, "burak");
        doktorEkle("D007", "Merve Cevizci", "Pınar", "Dermatoloji", "Dermatoloji", "Gündüz", 90000, 12, "merve");
        doktorEkle("D008", "Kazım", "Yıldız", "Romatoloji", "Romatoloji", "Gündüz", 80000, 12, "kazım");
        doktorEkle("D009", "Damla", "Mengüş", "Nefroloji", "Nefroloji", "Gece", 90000, 10, "damla");
        doktorEkle("D010", "Fatma Bayhan", "Oğurlu", "Kadın Hastalıkları", "Kadın Hastalıkları ve Doğum", "Gece", 92000, 18, "fatma");
        doktorEkle("D011", "Selin", "Karaca", "Dahiliye", "İç Hastalıkları", "Gündüz", 81000, 9, "selin");
        doktorEkle("D012", "Mert", "Demir", "Göğüs Hastalıkları", "Göğüs Hastalıkları", "Nöbet", 84000, 14, "mert");
        doktorEkle("D013", "Ece", "Korkmaz", "Göz Hastalıkları", "Göz Hastalıkları", "Gündüz", 83000, 8, "ece");
        doktorEkle("D014", "Emre", "Yalçın", "Radyoloji", "Radyoloji", "Gece", 80000, 7, "emre");
        doktorEkle("D015", "Deniz", "Aksoy",
                "Kulak Burun Boğaz", "Kulak Burun Boğaz",
                "Gündüz", 82000, 8, "deniz");

        doktorEkle("D016", "Kerem", "Yıldız",
                "Gastroenteroloji", "Gastroenteroloji",
                "Gündüz", 88000, 12, "kerem");

        doktorEkle("D017", "Onur", "Demir",
                "Üroloji", "Üroloji", "Gece", 85000, 10, "onur");

        doktorEkle("D018", "Aslı", "Yılmaz",
                "Endokrinoloji", "Endokrinoloji",
                "Gündüz", 90000, 11, "asli");

        doktorEkle("D019", "Eylül", "Aydın",
                "Psikiyatri", "Psikiyatri", "Gündüz", 86000, 9, "eylul");

        doktorEkle("D020", "Barış", "Çelik",
                "Genel Cerrahi", "Genel Cerrahi",
                "Nöbet", 94000, 15, "baris");

        doktorEkle("D021", "Derya", "Akın",
                "Ortopedi", "Ortopedi ve Travmatoloji",
                "Gündüz", 87000, 10, "derya");

        doktorEkle("D022", "Ceren", "Şahin",
                "Fizik Tedavi", "Fizik Tedavi ve Rehabilitasyon",
                "Gündüz", 83000, 7, "ceren");

        doktorEkle("D023", "Tolga", "Arslan",
                "Enfeksiyon Hastalıkları", "Enfeksiyon Hastalıkları",
                "Nöbet", 89000, 13, "tolga");
        // D024 - D043 Ek Doktor Kadrosu

        doktorEkle("D024", "Ayşe", "Demir",
                "Kardiyoloji", "Kardiyoloji",
                "Gündüz", 87000, 14, "ayse");

        doktorEkle("D025", "Mehmet", "Kaya",
                "Kardiyoloji", "Kardiyoloji",
                "Gece", 90000, 16, "mehmet");

        doktorEkle("D026", "Sude", "Ergin",
                "Acil Servis", "Acil Tıp",
                "Nöbet", 85000, 7, "sude");

        doktorEkle("D027", "Can", "Yılmaz",
                "Nöroloji", "Nöroloji",
                "Gündüz", 88000, 11, "can");

        doktorEkle("D028", "Melis", "Acar",
                "Pediatri", "Çocuk Sağlığı",
                "Gündüz", 82000, 6, "melis");

        doktorEkle("D029", "Ahmet", "Şahin",
                "Beyin Cerrahisi", "Beyin ve Sinir Cerrahisi",
                "Nöbet", 96000, 17, "ahmet");

        doktorEkle("D030", "İrem", "Koç",
                "Kadın Hastalıkları", "Kadın Hastalıkları ve Doğum",
                "Gündüz", 89000, 10, "irem2");

        doktorEkle("D031", "Eda", "Yıldırım",
                "Dermatoloji", "Dermatoloji",
                "Gündüz", 83000, 8, "eda");

        doktorEkle("D032", "Berk", "Öztürk",
                "Romatoloji", "Romatoloji",
                "Gündüz", 85000, 9, "berk");

        doktorEkle("D033", "Esra", "Çetin",
                "Nefroloji", "Nefroloji",
                "Gece", 88000, 12, "esra");

        doktorEkle("D034", "Burcu", "Arslan",
                "Dahiliye", "İç Hastalıkları",
                "Gündüz", 84000, 10, "burcu");

        doktorEkle("D035", "Oğuz", "Demir",
                "Göğüs Hastalıkları", "Göğüs Hastalıkları",
                "Nöbet", 86000, 13, "oguz");

        doktorEkle("D036", "Nazlı", "Korkmaz",
                "Göz Hastalıkları", "Göz Hastalıkları",
                "Gündüz", 82000, 7, "nazli");

        doktorEkle("D037", "Selim", "Aydın",
                "Radyoloji", "Radyoloji",
                "Gece", 85000, 9, "selim");

        doktorEkle("D038", "Merve", "Aksoy",
                "Kulak Burun Boğaz", "Kulak Burun Boğaz",
                "Gündüz", 83000, 8, "merve2");

        doktorEkle("D039", "Elif", "Yalçın",
                "Gastroenteroloji", "Gastroenteroloji",
                "Gündüz", 88000, 11, "elif2");

        doktorEkle("D040", "Deniz", "Kaya",
                "Üroloji", "Üroloji",
                "Nöbet", 87000, 10, "deniz2");

        doktorEkle("D041", "Zeynep", "Erdem",
                "Endokrinoloji", "Endokrinoloji",
                "Gündüz", 90000, 12, "zeynep2");

        doktorEkle("D042", "Eren", "Çelik",
                "Genel Cerrahi", "Genel Cerrahi",
                "Nöbet", 94000, 15, "eren");

        doktorEkle("D043", "Dila", "Şahin",
                "Ortopedi", "Ortopedi ve Travmatoloji",
                "Gündüz", 87000, 9, "dila");
        kayitlar.addAll(
                new Personel("Zeynep", "Aksoy", "00000000007", "05000000007", "P001", "Hemşirelik", "Gündüz", 42000),
                new Personel("İrem", "Koç", "00000000008", "05000000008", "P002", "Hasta Kayıt", "Gece", 35000),
                new Personel("Merve", "Şahin", "00000000009", "05000000009", "P003", "Laboratuvar", "Gündüz", 40000),
                new Personel("Emre", "Yıldız", "00000000010", "05000000010", "P004", "Radyoloji", "Nöbet", 45000)
        );
        kayitlar.get(1).setMusait(false);
        kayitlar.get(3).setMusait(false);
        kayitlar.get(9).setMusait(false);
    }

    private void doktorEkle(String no, String ad, String soyad,
                            String dep, String brans,
                            String vardiya, double maas,
                            int yil, String foto) {

        int n = Integer.parseInt(no.substring(1));
        int testKimlik = n <= 6 ? n : n + 4;

        Doktor d = new Doktor(ad, soyad,
                String.format(Locale.ROOT, "%011d", testKimlik),
                String.format(Locale.ROOT, "050%08d", testKimlik),
                no, dep, vardiya, maas, brans,
                String.format(Locale.ROOT, "DP%03d", n), yil);

        kayitlar.add(d);

        var url = getClass().getResource("/images/" + foto + ".jpg");

        if (url != null) {
            Image im = new Image(url.toExternalForm());

            if (!im.isError()) {
                fotograflar.put(d, im);
            }
        }
    }

    public ObservableList<Personel> getKayitlar() { return kayitlar; }
    public void setHastaKaynak(ObservableList<Hasta> hastalar) { hastaKaynak = Objects.requireNonNull(hastalar); }
    public Image getPersonelFotografi(Personel personel) {
        return fotograflar.get(personel);
    }
    public boolean personelProfiliniAc(String sicilNo) {

        for (Personel kisi : kayitlar) {

            if (kisi.getPersonelNo()
                    .equalsIgnoreCase(sicilNo)) {

                profilAc(kisi);
                return true;
            }
        }

        return false;
    }
}