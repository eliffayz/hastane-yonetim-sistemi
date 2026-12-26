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

import javafx.scene.control.*;
import javafx.scene.layout.*;

public class PersonelPaneli extends VBox {

    private final ObservableList<Personel> kayitlar = FXCollections.observableArrayList();
    private ObservableList<Hasta> hastaKaynak = FXCollections.observableArrayList();
    private final FilteredList<Personel> filtreliListe = new FilteredList<>(kayitlar);
    private final Map<Personel, Image> fotograflar = new IdentityHashMap<>();
    private final Map<Personel, String> fotografReferanslari = new IdentityHashMap<>();
    private final PersonelDosyaYonetimi personelDosyasi = new PersonelDosyaYonetimi();
    private boolean kayitYazilabilir = true;
    private final ScrollPane scroll = new ScrollPane();
    private final VBox sayfa = new VBox(8);
    private final VBox listeSayfasi = new VBox(10);
    private final VBox galeri = new VBox(10);
    private final HBox departmanButonlari = new HBox(8);
    private final ComboBox<String> siralama = new ComboBox<>();
    private final Map<Label, javafx.scene.shape.Arc> istatistikHalkalari = new IdentityHashMap<>();
    private final Map<Label, Label> istatistikOranlari = new IdentityHashMap<>();
    private final Map<Label, Label> istatistikAlt = new IdentityHashMap<>();
    private String departmanSecimi = "Tümü";
    private final VBox tabloAlani = new VBox(12);
    private final TableView<Personel> tablo = new TableView<>();
    private final Label tabloDetay = new Label("Bilgilerini görüntülemek için bir kayıt seçin.");
    private final VBox profilAlani = new VBox(16);
    // Profil gezinme çubuğu ScrollPane dışında tutulur; sayfa kayarken üstte sabit kalır.
    private final HBox profilSabitMenu = new HBox(8);
    private final VBox profilSabitAlan = new VBox(10);
    private final ScrollPane profilMenuKaydirma = new ScrollPane(profilSabitMenu);
    private final List<Button> profilMenuButonlari = new ArrayList<>();
    private Node[] aktifProfilBolumleri = new Node[0];
    private boolean profilKaydirmaGuncelleBekliyor;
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
    private final Label canliDurum = new Label();
    private final Map<Label, Pane> miniGrafikler = new IdentityHashMap<>();
    private final Map<Label, Tooltip> grafikIpucu = new IdentityHashMap<>();
    private final ToggleButton kartGorunum = new ToggleButton("Kart görünümü");
    private final ToggleButton tabloGorunum = new ToggleButton("Liste görünümü");

    // Hasta Yönetimi, ortak randevu kaynağını bu arayüzle bağlayabilir.
    public record TakvimRandevusu(java.time.LocalTime saat, String hastaAdi, String aciklama) {
    }

    private java.util.function.BiFunction<Doktor, java.time.LocalDate, List<TakvimRandevusu>> randevuKaynak;

    public void setRandevuKaynak(java.util.function.BiFunction<Doktor, java.time.LocalDate,
            List<TakvimRandevusu>> kaynak) {
        randevuKaynak = Objects.requireNonNull(kaynak);
        if (javafx.application.Platform.isFxApplicationThread()) yenile();
        else javafx.application.Platform.runLater(this::yenile);
    }

    private AcilServis acilServis;

    public void setAcilServis(AcilServis servis) {
        acilServis = Objects.requireNonNull(servis);
        doktorlariAcileBagla();
        yenile();
    }

    private void doktorlariAcileBagla() {
        if (acilServis != null) kayitlar.stream().filter(Doktor.class::isInstance)
                .map(Doktor.class::cast).forEach(d -> d.setAcilServis(acilServis));
    }

    public void ortakDoktorDurumunuYenile() {
        yenile();
    }

    private Personel secilen;
    private boolean profilAcik;
    private boolean yenileniyor;

    public PersonelPaneli() {
        setMinHeight(0);
        getStyleClass().add("personel-paneli");
        var css = getClass().getResource("/css/personel.css");
        if (css != null) getStylesheets().add(css.toExternalForm());
        var vitrinCss = getClass().getResource("/css/personel-vitrin.css");
        if (vitrinCss != null) getStylesheets().add(vitrinCss.toExternalForm());

        ekranOlustur();
        kaliciKayitlariYukle();
        personelFotograflariniYukle();
        hastaKaynak.addAll(
                new Hasta("Deneme", "Hasta A", "00000000101", "05000000101", "H001", 32, "A+", "Kontrol"),
                new Hasta("Deneme", "Hasta B", "00000000102", "05000000102", "H002", 45, "B+", "Kontrol"),
                new Hasta("Deneme", "Hasta C", "00000000103", "05000000103", "H003", 28, "0+", "Kontrol")
        );
        kayitlar.addListener((ListChangeListener<Personel>) c -> {
            doktorlariAcileBagla();
            yenile();
        });
        yenile();
    }

    private void kaliciKayitlariYukle() {
        try {
            Optional<List<PersonelDosyaYonetimi.Kayit>> kayit = personelDosyasi.yukle();
            if (kayit.isEmpty()) {
                ornekKayitlariYukle();
                kaliciKaydet("Örnek kadro kaydedildi.");
                return;
            }
            for (PersonelDosyaYonetimi.Kayit k : kayit.get()) {
                Personel p = k.personel();
                kayitlar.add(p);
                fotografYukle(p, k.fotograf());
            }
        } catch (java.io.IOException | RuntimeException ex) {
            // Var olan veriyi silmeyiz veya örnek kayıtla ezmeyiz.
            kayitYazilabilir = false;
            kayitlar.clear();
            fotograflar.clear();
            fotografReferanslari.clear();
            ornekKayitlariYukle();
            String uyar = "Personel dosyası okunamadı. Örnek kadro yalnızca görüntüleme modunda açıldı; "
                    + "mevcut verinin üzerine yazılmayacak.";
            mesaj(uyar);
            javafx.application.Platform.runLater(() -> kayitHatasi(uyar, ex));
        }
    }

    private void fotografYukle(Personel p, String ref) {
        if (ref == null || ref.isBlank()) return;
        fotografReferanslari.put(p, ref);
        try {
            String url = null;
            if (ref.startsWith("kaynak:")) {
                var kaynak = getClass().getResource(ref.substring("kaynak:".length()));
                if (kaynak != null) url = kaynak.toExternalForm();
            } else {
                var yol = personelDosyasi.yerelFotograf(ref);
                if (yol.isPresent() && java.nio.file.Files.isRegularFile(yol.get()))
                    url = yol.get().toUri().toString();
            }
            if (url != null) {
                Image im = new Image(url);
                if (!im.isError()) fotograflar.put(p, im);
            }
        } catch (RuntimeException ex) {
            // Eksik veya bozuk fotoğraf roster yüklemesini engellemez.
        }
    }

    private void kayitHatasi(String metin, Exception ex) {
        Alert hata = new Alert(Alert.AlertType.ERROR);
        hata.setTitle("Personel kayıt sistemi");
        hata.setHeaderText(metin);
        hata.setContentText(Objects.toString(ex.getMessage(), "Bilinmeyen kayıt hatası."));
        if (getScene() != null && getScene().getWindow() != null)
            hata.initOwner(getScene().getWindow());
        hata.showAndWait();
    }

    private boolean yazmaIzniniKontrolEt() {
        if (kayitYazilabilir) return true;
        mesaj("Kayıt dosyası okunamadığı için değişiklikler engellendi.");
        return false;
    }

    private boolean kaliciKaydet(String basari) {
        if (!kayitYazilabilir) return false;
        try {
            List<PersonelDosyaYonetimi.Kayit> veri = kayitlar.stream()
                    .map(p -> new PersonelDosyaYonetimi.Kayit(p,
                            fotografReferanslari.getOrDefault(p, ""))).toList();
            personelDosyasi.kaydet(veri);
            mesaj(basari);
            return true;
        } catch (java.io.IOException | RuntimeException ex) {
            mesaj("Değişiklik bellekte kaldı; dosyaya kaydedilemedi.");
            if (getScene() == null)
                javafx.application.Platform.runLater(() -> kayitHatasi("Kayıt diske yazılamadı.", ex));
            else kayitHatasi("Kayıt diske yazılamadı.", ex);
            return false;
        }
    }

    private void ekranOlustur() {
        sayfa.getStyleClass().add("personel-compact-page");
        sayfa.setMinWidth(0);
        sayfa.setMinHeight(Region.USE_PREF_SIZE);

        scroll.setContent(sayfa);
        scroll.setFitToWidth(true);
        scroll.setFitToHeight(false);
        scroll.setMinHeight(0);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.setVbarPolicy(ScrollPane.ScrollBarPolicy.ALWAYS);
        VBox.setVgrow(scroll, Priority.ALWAYS);
        profilSabitMenu.getStyleClass().add("personel-profile-sticky-nav");
        profilSabitAlan.getStyleClass().add("personel-profile-fixed-header");
        profilMenuKaydirma.setFitToHeight(true);
        profilMenuKaydirma.setFitToWidth(true);
        profilMenuKaydirma.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        profilMenuKaydirma.setVbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        profilMenuKaydirma.setMinHeight(90);
        profilMenuKaydirma.setPrefHeight(90);
        profilMenuKaydirma.setMaxHeight(90);
        profilSabitAlan.getChildren().add(profilMenuKaydirma);
        profilSabitAlan.setVisible(false);
        profilSabitAlan.setManaged(false);
        getChildren().addAll(profilSabitAlan, scroll);
        scroll.vvalueProperty().addListener((obs, eski, yeni) -> profilAktifBolumGuncelle());
        scroll.viewportBoundsProperty().addListener((obs, eski, yeni) -> profilAktifBolumGuncelle());
        sayfa.layoutBoundsProperty().addListener((obs, eski, yeni) -> profilAktifBolumGuncelle());

        Label baslik = etiket("Doktor ve Personel Yönetimi", "dc-personel-hero-title");

        HBox kartlar = new HBox(12,
                istatistik("Toplam Doktor", doktorSayisi),
                istatistik("Toplam Personel", personelSayisi),
                istatistik("Müsait Doktor", musaitSayisi),
                istatistik("Tamamlanan Muayene", muayeneSayisi));
        for (Node kart : kartlar.getChildren()) HBox.setHgrow(kart, Priority.ALWAYS);
        kartlar.getStyleClass().add("dc-personel-kpi-row");

        arama.setPromptText("İsim, sicil veya branş ara...");
        HBox.setHgrow(arama, Priority.ALWAYS);
        arama.setMinWidth(110);
        Button doktorEkle = buton("+ Yeni Doktor", "primary-button", () -> formAc(null, true));
        Button personelEkle = buton("+ Yeni Personel", "personel-outline", () -> formAc(null, false));
        doktorEkle.getStyleClass().add("dc-personel-hero-primary");
        personelEkle.getStyleClass().add("dc-personel-hero-secondary");
        FlowPane ekleme = new FlowPane(9, 9, doktorEkle, personelEkle);
        ekleme.setAlignment(Pos.CENTER_LEFT);
        Label altBaslik = etiket("Sağlığın gücü, uzman kadromuz.", "dc-personel-hero-subtitle");
        baslik.setWrapText(true);
        altBaslik.setWrapText(true);
        Label marka = etiket("DC MEDICA", "dc-personel-hero-brand");
        VBox baslikAlani = new VBox(12, marka, baslik, altBaslik, ekleme);
        baslikAlani.getStyleClass().add("dc-personel-hero-copy");
        baslikAlani.setMinWidth(0);
        baslikAlani.setAlignment(Pos.CENTER_LEFT);
        Region vitrinFoto = new Region();
        vitrinFoto.getStyleClass().add("dc-personel-hero-photo");
        vitrinFoto.setMinWidth(0);
        GridPane ust = new GridPane();
        ust.getStyleClass().add("dc-personel-hero");
        ust.setMinWidth(0);
        ust.setMinHeight(330);
        ust.setPrefHeight(350);
        ColumnConstraints sol = new ColumnConstraints();
        sol.setPercentWidth(37);
        ColumnConstraints sag = new ColumnConstraints();
        sag.setPercentWidth(63);
        ust.getColumnConstraints().addAll(sol, sag);
        RowConstraints satirHero = new RowConstraints();
        satirHero.setVgrow(Priority.ALWAYS);
        satirHero.setFillHeight(true);
        ust.getRowConstraints().add(satirHero);
        ust.add(baslikAlani, 0, 0);
        ust.add(vitrinFoto, 1, 0);
        Rectangle vitrinKlip = new Rectangle();
        vitrinKlip.widthProperty().bind(ust.widthProperty());
        vitrinKlip.heightProperty().bind(ust.heightProperty());
        vitrinKlip.setArcWidth(26);
        vitrinKlip.setArcHeight(26);
        ust.setClip(vitrinKlip);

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

        siralama.getItems().addAll("Sicil No", "Ad (A–Z)", "Ad (Z–A)", "Müsaitlik", "Deneyim");
        siralama.setValue("Sicil No");
        kartGorunum.setText("Kartlar");
        tabloGorunum.setText("Tablo");
        ScrollPane departmanScroll = new ScrollPane(departmanButonlari);
        departmanScroll.setFitToHeight(true);
        departmanScroll.setVbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        departmanScroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        departmanScroll.getStyleClass().add("personel-departman-scroll");
        departmanScroll.setMinHeight(39);
        departmanScroll.setPrefHeight(39);
        departmanScroll.setMaxHeight(39);
        HBox.setHgrow(departmanScroll, Priority.ALWAYS);
        departmanScroll.setMinWidth(50);
        sonucSayisi.getStyleClass().add("personel-meta");
        sonucSayisi.setMinWidth(Region.USE_PREF_SIZE);
        HBox departmanSatiri = new HBox(7, departmanScroll, sonucSayisi);
        departmanSatiri.setAlignment(Pos.CENTER_LEFT);

        // Sığan masaüstü genişliklerinde tüm filtreler tek satır.
        kompaktSecim(turFiltre, 110, "Kayıt türü");
        kompaktSecim(bransFiltre, 137, "Branş");
        kompaktSecim(vardiyaFiltre, 115, "Vardiya");
        kompaktSecim(durumFiltre, 112, "Durum");
        kompaktSecim(siralama, 98, "Sıralama");
        arama.getStyleClass().add("personel-compact-search");
        kartGorunum.getStyleClass().add("personel-compact-toggle");
        tabloGorunum.getStyleClass().add("personel-compact-toggle");
        FlowPane filtreler = new FlowPane(10, 10,
                turFiltre, bransFiltre, vardiyaFiltre,
                durumFiltre, siralama);
        filtreler.setAlignment(Pos.CENTER_LEFT);
        arama.setPrefWidth(175);
        TitledPane detayliFiltreler = new TitledPane(
                "Detaylı Filtreler",
                new VBox(10, departmanSatiri, filtreler)
        );

        detayliFiltreler.setExpanded(false);
        detayliFiltreler.setAnimated(false);

        Label kadroBaslik = new Label("Sağlık Kadromuz");
        kadroBaslik.setStyle(
                "-fx-font-size: 24px;" +
                        "-fx-font-weight: bold;" +
                        "-fx-text-fill: #103653;"
        );

        arama.setPromptText("İsim, sicil veya branş ara...");
        arama.setPrefWidth(350);
        arama.setMaxWidth(Double.MAX_VALUE);

        HBox aramaSatiri = new HBox(10,
                arama, kartGorunum, tabloGorunum);

        aramaSatiri.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(arama, Priority.ALWAYS);
        Button tumKadro = kategoriButonu("Tüm Kadro", "#103653");
        Button doktorlar = kategoriButonu("Doktorlar", "#168BBF");
        Button personeller = kategoriButonu("Personeller", "#B18B45");
        Button musaitDoktorlar = kategoriButonu("Müsait Doktorlar", "#249D79");

        tumKadro.setOnAction(e ->
                hizliFiltre("Tüm Kayıtlar", "Tüm Durumlar", "Tüm Vardiyalar"));

        doktorlar.setOnAction(e ->
                hizliFiltre("Doktorlar", "Tüm Durumlar", "Tüm Vardiyalar"));

        personeller.setOnAction(e ->
                hizliFiltre("Diğer Personeller", "Tüm Durumlar", "Tüm Vardiyalar"));

        musaitDoktorlar.setOnAction(e ->
                hizliFiltre("Doktorlar", "Müsait", "Tüm Vardiyalar"));

        HBox kategoriSatiri = new HBox(10,
                tumKadro, doktorlar, personeller, musaitDoktorlar);

        kategoriSatiri.setAlignment(Pos.CENTER_LEFT);

        VBox filtreKarti = new VBox(10,
                aramaSatiri,
                detayliFiltreler);
        filtreKarti.getStyleClass().add("personel-compact-filter");

        arama.textProperty().addListener((o, a, b) -> filtrele());
        siralama.valueProperty().addListener((o, a, b) -> filtrele());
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

        galeri.setFillWidth(true);
        galeri.setMinWidth(0);
        galeri.setMaxWidth(Double.MAX_VALUE);
        galeriAlani.setMinWidth(0);
        galeriAlani.setFillWidth(true);
        bosListe.getStyleClass().add("subtitle");
        galeriAlani.getChildren().addAll(galeri, bosListe);

        tablo.getColumns().addAll(
                sutun("Sicil No", Personel::getPersonelNo),
                sutun("Ad Soyad", this::unvan),
                sutun("Departman", Personel::getDepartman),
                sutun("Uzmanlık", p -> p instanceof Doktor d ? d.getUzmanlikAlani() : "—"),
                sutun("Vardiya", Personel::getVardiya),
                sutun("Durum", p -> p.isMusait() ? "Müsait" : "Meşgul")
        );
        SortedList<Personel> siraliListe = new SortedList<>(filtreliListe);
        siraliListe.comparatorProperty().bind(javafx.beans.binding.Bindings.createObjectBinding(
                () -> tablo.getComparator() != null ? tablo.getComparator() : kartKarsilastirici(),
                tablo.comparatorProperty(), siralama.valueProperty()));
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

        // Tek dikey ScrollPane: önceki kaydırma düzeltmesini korur.
        listeSayfasi.setMinHeight(Region.USE_PREF_SIZE);
        canliDurum.getStyleClass().add("personel-live-label");
        canliDurum.setWrapText(true);
        canliDurum.setMaxWidth(Double.MAX_VALUE);
        canliDurum.setAlignment(Pos.CENTER);
        HBox durumSeridi = new HBox(canliDurum);
        HBox.setHgrow(canliDurum, Priority.ALWAYS);
        durumSeridi.getStyleClass().add("personel-live-strip");
        HBox vitrinKartlari = new HBox(14,
                vitrinKarti("Doktorlarımız", "vitrin-doktorlar.png",
                        () -> hizliFiltre("Doktorlar", "Tüm Durumlar", "Tüm Vardiyalar")),

                vitrinKarti("Diğer Personeller", "vitrin-personeller.png",
                        () -> hizliFiltre("Diğer Personeller", "Tüm Durumlar", "Tüm Vardiyalar")),

                vitrinKarti("Nöbetçi Kadro", "vitrin-nobet.png",
                        () -> hizliFiltre("Tüm Kayıtlar", "Tüm Durumlar", "Nöbet")),

                vitrinKarti("Muayene ve Çalışma Takvimi", "vitrin-takvim.png",
                        this::vitrinTakvimAc)
        );

        vitrinKartlari.setAlignment(Pos.CENTER);

        listeSayfasi.getChildren().addAll(
                ust,
                kartlar,
                filtreKarti,
                vitrinKartlari,
                galeriAlani,
                tabloAlani
        );


        bildirim.setWrapText(true);
        bildirim.setVisible(false);
        bildirim.setManaged(false);
        bildirim.getStyleClass().add("personel-feedback");
        sayfa.getChildren().addAll(bildirim, listeSayfasi, profilAlani);
        profilAlani.setMinHeight(Region.USE_PREF_SIZE);
        profilAlani.setVisible(false);
        profilAlani.setManaged(false);
        gorunumGuncelle();
    }

    private void kompaktSecim(ComboBox<String> secim, double genislik, String ipucu) {
        secim.setPrefWidth(genislik);
        secim.setMinWidth(genislik);
        secim.setMaxWidth(genislik);
        secim.getStyleClass().add("personel-compact-combo");
        secim.setTooltip(new Tooltip(ipucu));
    }

    private Comparator<Personel> kartKarsilastirici() {
        java.text.Collator tr = java.text.Collator.getInstance(Locale.forLanguageTag("tr-TR"));
        Comparator<Personel> ad = Comparator.comparing(Personel::getAdSoyad, tr);
        Comparator<Personel> sicil = Comparator.comparing(Personel::getPersonelNo,
                Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER));
        return switch (Objects.toString(siralama.getValue(), "Sicil No")) {
            case "Ad (A–Z)" -> ad.thenComparing(sicil);
            case "Ad (Z–A)" -> ad.reversed().thenComparing(sicil);
            case "Müsaitlik" -> Comparator.comparing((Personel p) -> !p.isMusait()).thenComparing(ad);
            case "Deneyim" -> Comparator.comparingInt(
                            (Personel p) -> p instanceof Doktor d ? d.getDeneyimYili() : -1)
                    .reversed().thenComparing(ad);
            default -> sicil;
        };
    }

    private void departmanlariYenile() {
        Map<String, Long> sayilar = new TreeMap<>(java.text.Collator.getInstance(Locale.forLanguageTag("tr-TR")));
        for (Personel p : kayitlar) {
            if (p instanceof Doktor && p.getDepartman() != null && !p.getDepartman().isBlank())
                sayilar.merge(p.getDepartman(), 1L, Long::sum);
        }
        // Diğer personellerin bölümleri de filtrelenebilir.
        for (Personel p : kayitlar)
            if (p.getDepartman() != null && !p.getDepartman().isBlank())
                sayilar.putIfAbsent(p.getDepartman(), 0L);
        if (!sayilar.containsKey(departmanSecimi)) departmanSecimi = "Tümü";
        ToggleGroup grup = new ToggleGroup();
        departmanButonlari.getChildren().clear();
        departmanDugmesi("Tümü", kayitlar.stream().filter(p -> p instanceof Doktor).count(), grup);
        sayilar.forEach((bolum, sayi) -> departmanDugmesi(bolum, sayi, grup));
    }

    private void departmanDugmesi(String bolum, long sayi, ToggleGroup grup) {
        ToggleButton dugme = new ToggleButton(bolum + "  (" + sayi + ")");
        dugme.getStyleClass().add("personel-departman");
        dugme.setToggleGroup(grup);
        dugme.setSelected(bolum.equals(departmanSecimi));
        dugme.setOnAction(e -> {
            departmanSecimi = bolum;
            dugme.setSelected(true);
            filtrele();
            scroll.setVvalue(0);
        });
        departmanButonlari.getChildren().add(dugme);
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
            String metin = unvan(p) + " " + p.getPersonelNo() + " " + p.getDepartman() + " " + brans;
            boolean tur = switch (Objects.toString(turFiltre.getValue(), "")) {
                case "Doktorlar" -> p instanceof Doktor;
                case "Diğer Personeller" -> !(p instanceof Doktor);
                default -> true;
            };
            return tur && metin.toLowerCase(tr).contains(q)
                    && ("Tümü".equals(departmanSecimi) || Objects.equals(p.getDepartman(), departmanSecimi))
                    && ("Tüm Branşlar".equals(bransFiltre.getValue()) || Objects.equals(brans, bransFiltre.getValue()))
                    && ("Tüm Vardiyalar".equals(vardiyaFiltre.getValue()) || Objects.equals(p.getVardiya(), vardiyaFiltre.getValue()))
                    && ("Tüm Durumlar".equals(durumFiltre.getValue()) || Objects.equals(p.isMusait() ? "Müsait" : "Meşgul", durumFiltre.getValue()));
        });
        sonucSayisi.setText(filtreliListe.size() + " kayıt gösteriliyor");
        galeri.getChildren().clear();
        filtreliListe.stream().sorted(kartKarsilastirici())
                .forEach(p -> galeri.getChildren().add(doktorKarti(p)));
        bosListe.setVisible(filtreliListe.isEmpty());
        bosListe.setManaged(filtreliListe.isEmpty());
        tablo.refresh();
        tabloDetayGoster();
    }

    private HBox doktorKarti(Personel p) {
        // Portre tam kadraj: orijinal fotoğraflar kesilmez.
        StackPane foto = portre(p, 145);
        foto.setMinWidth(116);
        foto.setPrefWidth(116);
        foto.setMaxWidth(116);

        Label ad = etiket(unvan(p), "doktor-isim");
        ad.setWrapText(true);
        Label brans = etiket(p instanceof Doktor d ? d.getUzmanlikAlani() : p.getDepartman(), "doktor-brans");
        brans.setWrapText(true);
        Label departman = etiket("Departman: " + p.getDepartman(), "personel-meta");
        departman.setWrapText(true);
        FlowPane detay = new FlowPane(8, 2,
                etiket("Sicil: " + p.getPersonelNo(), "personel-meta"),
                etiket("Vardiya: " + p.getVardiya(), "personel-meta"));
        if (p instanceof Doktor d)
            detay.getChildren().add(etiket("Deneyim: " + d.getDeneyimYili() + " yıl", "personel-meta"));

        VBox bilgi = new VBox(4, ad, brans, departman, detay);
        bilgi.getStyleClass().add("personel-compact-doctor-info");
        bilgi.setAlignment(Pos.CENTER_LEFT);
        bilgi.setMinWidth(70);
        HBox.setHgrow(bilgi, Priority.ALWAYS);

        // Branşa özel kurgusal ilgi alanları ve poliklinik bilgileri.
        VBox klinik = new VBox(5);
        klinik.getStyleClass().add("personel-klinik-alani");
        klinik.setAlignment(Pos.CENTER_LEFT);
        klinik.setMinWidth(185);
        klinik.setPrefWidth(200);
        klinik.setMaxWidth(220);
        klinik.setVisible(p instanceof Doktor);
        klinik.setManaged(p instanceof Doktor);
        if (p instanceof Doktor d) {
            FlowPane etiketler = new FlowPane(5, 4);
            for (String alan : ilgiAlanlari(d)) {
                Label et = etiket(alan, "personel-ilgi-etiketi");
                et.setWrapText(true);
                etiketler.getChildren().add(et);
            }
            bilgi.getChildren().addAll(etiket("İlgi Alanları · örnek", "personel-kucuk-baslik"), etiketler);
            KartRandevuOzeti ozet = kartRandevuOzeti(d);
            Label oda = etiket("Örnek poliklinik: " + ornekPoliklinik(d), "personel-klinik-metin");
            Label saat = etiket("Örnek saat: " + ornekVardiyaSaati(d), "personel-klinik-metin");
            oda.setWrapText(true);
            saat.setWrapText(true);
            Label kapasite = etiket("Örnek kapasite: 20 / gün", "personel-klinik-metin");
            Label siradaki = etiket(ozet.siradaki(), "personel-randevu-metin");
            siradaki.setWrapText(true);
            siradaki.setMinHeight(Region.USE_PREF_SIZE);
            klinik.getChildren().addAll(etiket("Çalışma Bilgileri", "personel-kucuk-baslik"), oda, saat, kapasite);
            if (ozet.kayitSayisi() >= 0) {
                Label doluluk = etiket("Bugünkü planlanan: " + ozet.kayitSayisi() + " / 20", "personel-klinik-metin");
                doluluk.setWrapText(true);
                ProgressBar dolulukBar = new ProgressBar(Math.min(1.0, ozet.kayitSayisi() / 20.0));
                dolulukBar.setMaxWidth(Double.MAX_VALUE);
                dolulukBar.getStyleClass().add("personel-randevu-progress");
                klinik.getChildren().addAll(doluluk, dolulukBar);
            }
            klinik.getChildren().addAll(etiket("Sıradaki Randevu", "personel-kucuk-baslik"));
        }

        VBox durum = new VBox(5, durumEtiketi(p));
        durum.getStyleClass().add("personel-kart-durum");
        durum.setAlignment(Pos.CENTER_LEFT);
        durum.setMinWidth(125);
        durum.setPrefWidth(140);
        if (p instanceof Doktor d) {
            durum.getChildren().addAll(
                    etiket("Toplam Muayene", "personel-kucuk-baslik"),
                    etiket(String.valueOf(d.getBakilanHastaSayisi()),
                            "personel-muayene-deger"),
                    etiket(d.isMuayeneDevamEdiyor() ? "Aktif muayene var" : "Aktif muayene yok", "personel-meta"));
        }

        Button ac = buton("Profili Gör", "primary-button", () -> profilAc(p));
        Button takvim = buton("Çalışma Takvimi", "personel-outline", () -> takvimAc(p));
        ac.setMaxWidth(Double.MAX_VALUE);
        takvim.setMaxWidth(Double.MAX_VALUE);
        ac.getStyleClass().add("personel-compact-button");
        takvim.getStyleClass().add("personel-compact-button");
        VBox islemler = new VBox(6, ac, takvim);
        islemler.setAlignment(Pos.CENTER);
        islemler.setMinWidth(165);
        islemler.setPrefWidth(165);
        islemler.setMaxWidth(165);

        HBox sag = new HBox(15, durum, islemler);
        sag.setAlignment(Pos.CENTER_RIGHT);
        HBox kart = new HBox(16, foto, bilgi, klinik, sag);
        kart.setAlignment(Pos.CENTER_LEFT);
        kart.getStyleClass().addAll("doktor-karti", "personel-yatay-kart");
        kart.setMinWidth(0);
        kart.setMaxWidth(Double.MAX_VALUE);

        // Pencere daralırsa ek klinik bilgileri ve durum sol bilgi alanına taşınır.
        kart.widthProperty().addListener((o, eski, yeni) -> {
            boolean dar = yeni.doubleValue() < 850;
            if (dar && kart.getChildren().contains(klinik) && p instanceof Doktor) {
                kart.getChildren().remove(klinik);
                bilgi.getChildren().add(klinik);
            } else if (!dar && bilgi.getChildren().contains(klinik)) {
                bilgi.getChildren().remove(klinik);
                kart.getChildren().add(2, klinik);
            }
            boolean cokDar = yeni.doubleValue() < 680;
            if (cokDar && sag.getChildren().contains(durum)) {
                sag.getChildren().remove(durum);
                bilgi.getChildren().add(durum);
            } else if (!cokDar && bilgi.getChildren().contains(durum)) {
                bilgi.getChildren().remove(durum);
                sag.getChildren().add(0, durum);
            }
        });
        return kart;
    }

    // Bu alanlar öğrenci projesi için kurgusal uzmanlık örnekleridir.
    // Doktorun gerçek yetkinliğine ilişkin tıbbi veya mesleki iddia değildir.
    private static final Map<String, List<String>> ORNEK_ILGI_ALANLARI = Map.ofEntries(
            Map.entry("Kardiyoloji", List.of("Kalp Hastalıkları", "EKG", "Hipertansiyon", "Ritim Bozuklukları", "Kalp Yetmezliği", "Ekokardiyografi")),
            Map.entry("Kalp ve Damar Hastalıkları", List.of("Kalp Sağlığı", "Damar Hastalıkları", "Varis", "Aort Hastalıkları", "Dolaşım Sistemi", "Periferik Damar Hastalıkları")),
            Map.entry("Nöroloji", List.of("Baş Ağrısı", "Migren", "Epilepsi", "Hareket Bozuklukları", "Uyku Bozuklukları", "Sinir Hastalıkları")),
            Map.entry("Çocuk Sağlığı", List.of("Çocuk Gelişimi", "Çocuk Enfeksiyonları", "Büyüme Takibi", "Yenidoğan", "Aşılama", "Çocuk Sağlığı İzlemi")),
            Map.entry("Beyin ve Sinir Cerrahisi", List.of("Omurga Cerrahisi", "Beyin Cerrahisi", "Sinir Sıkışması", "Omurilik Hastalıkları", "Nöroşirürji", "Omurga Hastalıkları")),
            Map.entry("Dermatoloji", List.of("Akne", "Egzama", "Saç Hastalıkları", "Cilt Alerjileri", "Sedef Hastalığı", "Ben Takibi")),
            Map.entry("Romatoloji", List.of("Eklem Hastalıkları", "Romatoid Artrit", "Bağ Dokusu Hastalıkları", "Vaskülit", "Gut", "İltihaplı Romatizma")),
            Map.entry("Nefroloji", List.of("Böbrek Hastalıkları", "Hipertansiyon", "Diyaliz", "Elektrolit Bozuklukları", "Böbrek Fonksiyonları", "Kronik Böbrek Hastalığı")),
            Map.entry("Kadın Hastalıkları ve Doğum", List.of("Gebelik Takibi", "Kadın Sağlığı", "Doğum", "Menopoz", "Jinekoloji", "Üreme Sağlığı")),
            Map.entry("İç Hastalıkları", List.of("Metabolik Hastalıklar", "Kansızlık", "Kronik Hastalık Takibi", "Diyabet", "Genel Dahiliye", "Hipertansiyon")),
            Map.entry("Göğüs Hastalıkları", List.of("Astım", "KOAH", "Solunum Hastalıkları", "Uyku Apnesi", "Akciğer Hastalıkları", "Solunum Testleri")),
            Map.entry("Göz Hastalıkları", List.of("Görme Bozuklukları", "Katarakt", "Glokom", "Retina Hastalıkları", "Göz Muayenesi", "Kornea Hastalıkları")),
            Map.entry("Radyoloji", List.of("Ultrasonografi", "MR Görüntüleme", "Bilgisayarlı Tomografi", "Röntgen", "Tanısal Görüntüleme", "Görüntü Değerlendirme")),
            Map.entry("Kulak Burun Boğaz", List.of("İşitme Sağlığı", "Sinüzit", "Ses Bozuklukları", "Burun Hastalıkları", "Kulak Hastalıkları", "Denge Bozuklukları")),
            Map.entry("Gastroenteroloji", List.of("Mide Hastalıkları", "Endoskopi", "Karaciğer Hastalıkları", "Bağırsak Hastalıkları", "Reflü", "Sindirim Sistemi")),
            Map.entry("Üroloji", List.of("Böbrek Taşları", "İdrar Yolu Hastalıkları", "Prostat", "Mesane Sağlığı", "Ürolojik Cerrahi", "Üriner Sistem")),
            Map.entry("Endokrinoloji", List.of("Tiroid Hastalıkları", "Diyabet", "Hormon Hastalıkları", "Metabolizma", "Hipofiz Hastalıkları", "Endokrin Takip")),
            Map.entry("Psikiyatri", List.of("Duygudurum Bozuklukları", "Kaygı Bozuklukları", "Uyku Sorunları", "Ruh Sağlığı", "Psikiyatrik Değerlendirme", "Stres Yönetimi")),
            Map.entry("Genel Cerrahi", List.of("Karın Cerrahisi", "Fıtık", "Safra Kesesi", "Meme Cerrahisi", "Laparoskopik Cerrahi", "Cerrahi Takip")),
            Map.entry("Ortopedi ve Travmatoloji", List.of("Eklem Hastalıkları", "Spor Yaralanmaları", "Kırık ve Çıkıklar", "El Cerrahisi", "Protez Cerrahisi", "Kas-İskelet Sistemi")),
            Map.entry("Fizik Tedavi ve Rehabilitasyon", List.of("Fizik Tedavi", "Hareket Rehabilitasyonu", "Kas-İskelet Sağlığı", "Egzersiz Programları", "Nörolojik Rehabilitasyon", "Ağrı Rehabilitasyonu")),
            Map.entry("Enfeksiyon Hastalıkları", List.of("Enfeksiyon Takibi", "Ateşli Hastalıklar", "Bağışıklama", "Viral Enfeksiyonlar", "Bakteriyel Enfeksiyonlar", "Enfeksiyon Kontrolü"))
    );

    private int ornekSicil(Doktor d) {
        String no = Objects.toString(d.getPersonelNo(), "");
        if (!no.matches("D[0-9]{3}")) return -1;
        int n = Integer.parseInt(no.substring(1));
        return n >= 1 && n <= 43 ? n : -1;
    }

    private List<String> ilgiAlanlari(Doktor d) {
        List<String> aday = ORNEK_ILGI_ALANLARI.get(Objects.toString(d.getUzmanlikAlani(), ""));
        if (aday == null || aday.isEmpty())
            return List.of(Objects.toString(d.getUzmanlikAlani(), "Uzmanlık belirtilmemiş"));
        // Aynı branştaki doktorlarda sırayla farklı örnek alanlar gösterilir.
        List<Doktor> ayniBrans = kayitlar.stream().filter(Doktor.class::isInstance)
                .map(Doktor.class::cast)
                .filter(kisi -> Objects.equals(kisi.getUzmanlikAlani(), d.getUzmanlikAlani()))
                .sorted(Comparator.comparing(Doktor::getPersonelNo,
                        Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER))).toList();
        int baslangic = Math.max(0, ayniBrans.indexOf(d)) % aday.size();
        List<String> sonuc = new ArrayList<>();
        for (int i = 0; i < Math.min(3, aday.size()); i++)
            sonuc.add(aday.get((baslangic + i) % aday.size()));
        return sonuc;
    }

    private String ornekPoliklinik(Doktor d) {
        return d.getPoliklinik().isBlank() ? "Belirlenmedi" : d.getPoliklinik();
    }

    private String ornekVardiyaSaati(Doktor d) {
        return switch (Objects.toString(d.getVardiya(), "")) {
            case "Gündüz" -> "08:00 – 16:00";
            case "Gece" -> "20:00 – 08:00";
            case "Nöbet" -> "Nöbet planına göre";
            default -> "Belirlenmedi";
        };
    }

    private record KartRandevuOzeti(int kayitSayisi, String siradaki) {
    }

    private KartRandevuOzeti kartRandevuOzeti(Doktor d) {
        if (randevuKaynak == null) return new KartRandevuOzeti(-1, "Randevu sistemi henüz bağlı değil");
        try {
            List<TakvimRandevusu> veri = randevuKaynak.apply(d, java.time.LocalDate.now());
            if (veri == null) return new KartRandevuOzeti(-1, "Randevu bilgisi alınamadı");
            List<TakvimRandevusu> randevular = veri.stream().filter(Objects::nonNull).toList();
            java.time.LocalTime simdi = java.time.LocalTime.now();
            String sonraki = randevular.stream().map(TakvimRandevusu::saat)
                    .filter(Objects::nonNull).filter(saat -> !saat.isBefore(simdi)).min(Comparator.naturalOrder())
                    .map(saat -> saat.format(java.time.format.DateTimeFormatter.ofPattern("HH:mm")))
                    .orElse("Bugün kalan randevu yok");
            return new KartRandevuOzeti(randevular.size(), sonraki);
        } catch (RuntimeException ex) {
            return new KartRandevuOzeti(-1, "Randevu bilgisi okunamadı");
        }
    }


    private void takvimAc(Personel p) {
        if (p instanceof Doktor d) {

            DoktorTakvimPenceresi pencere =
                    new DoktorTakvimPenceresi(d, randevuKaynak);

            pencere.goster(
                    getScene() == null
                            ? null : getScene().getWindow(),
                    portre(d, 105),
                    unvan(d),
                    ornekVardiyaSaati(d)
            );

            return;
        }

        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("DC MEDICA | Çalışma Takvimi");

        if (getScene() != null && getScene().getWindow() != null) {
            dialog.initOwner(getScene().getWindow());
        }

        dialog.setResizable(true);

        ButtonType kapat = new ButtonType(
                "Kapat", ButtonBar.ButtonData.CANCEL_CLOSE);

        dialog.getDialogPane().getButtonTypes().add(kapat);

        java.time.LocalDate bugun = java.time.LocalDate.now();

        Locale tr = Locale.forLanguageTag("tr-TR");

        var tarihFormat = java.time.format.DateTimeFormatter
                .ofPattern("dd MMMM yyyy", tr);

        var saatFormat = java.time.format.DateTimeFormatter
                .ofPattern("HH:mm");

        // DOKTOR PROFİL BAŞLIĞI

        StackPane foto = portre(p, 105);
        foto.setPrefWidth(90);
        foto.setMinWidth(90);
        foto.setMaxWidth(90);

        Label isim = new Label(unvan(p));
        isim.setStyle(
                "-fx-font-size: 24px;" +
                        "-fx-font-weight: bold;" +
                        "-fx-text-fill: white;");

        Label departman = new Label(
                p.getDepartman() + "  |  " + p.getVardiya());

        departman.setStyle(
                "-fx-font-size: 14px;" +
                        "-fx-text-fill: #DCECF4;");

        Label musaitlik = new Label(
                p.isMusait() ? "● Müsait" : "● Meşgul");

        musaitlik.setStyle(
                "-fx-font-weight: bold;" +
                        "-fx-text-fill: " +
                        (p.isMusait() ? "#A7F3D0;" : "#FECACA;"));

        VBox profil = new VBox(9, isim, departman, musaitlik);
        profil.setAlignment(Pos.CENTER_LEFT);

        HBox baslik = new HBox(20, foto, profil);
        baslik.setAlignment(Pos.CENTER_LEFT);
        baslik.setPadding(new Insets(20));

        baslik.setStyle(
                "-fx-background-color: #103653;" +
                        "-fx-background-radius: 16;");

        // İSTATİSTİK KARTLARI

        Label gunlukSayi = new Label("0");
        Label haftalikSayi = new Label("0");
        Label aylikSayi = new Label("0");

        Label tamamlanan = new Label(
                p instanceof Doktor d
                        ? String.valueOf(d.getBakilanHastaSayisi())
                        : "—");

        HBox istatistikler = new HBox(12,
                takvimIstatistikKarti(
                        "Bugünkü Randevu", gunlukSayi, "#007DA5"),
                takvimIstatistikKarti(
                        "Bu Hafta", haftalikSayi, "#103653"),
                takvimIstatistikKarti(
                        "Bu Ay", aylikSayi, "#B18B45"),
                takvimIstatistikKarti(
                        "Tamamlanan Muayene", tamamlanan, "#16836B")
        );

        // TAKVİM KONTROLLERİ

        DatePicker tarihSec = new DatePicker(bugun);
        tarihSec.setEditable(false);

        ToggleGroup gorunumGrubu = new ToggleGroup();

        ToggleButton gunluk = new ToggleButton("Günlük");
        ToggleButton haftalik = new ToggleButton("Haftalık");
        ToggleButton aylik = new ToggleButton("Aylık");

        gunluk.setToggleGroup(gorunumGrubu);
        haftalik.setToggleGroup(gorunumGrubu);
        aylik.setToggleGroup(gorunumGrubu);

        haftalik.setSelected(true);

        for (ToggleButton b : List.of(gunluk, haftalik, aylik)) {

            Runnable stil = () -> b.setStyle(
                    "-fx-background-radius: 8;" +
                            "-fx-padding: 10 18;" +
                            "-fx-font-weight: bold;" +
                            "-fx-cursor: hand;" +
                            (b.isSelected()
                                    ? "-fx-background-color: #103653;" +
                                    "-fx-text-fill: white;"
                                    : "-fx-background-color: #EAF3F7;" +
                                    "-fx-text-fill: #103653;"));

            b.selectedProperty().addListener(
                    (o, a, yeni) -> stil.run());

            stil.run();
        }

        Button onceki = new Button("‹");
        Button sonraki = new Button("›");
        Button buguneDon = new Button("Bugün");

        for (Button b : List.of(onceki, sonraki, buguneDon)) {
            b.setStyle(
                    "-fx-background-color: #EAF3F7;" +
                            "-fx-text-fill: #103653;" +
                            "-fx-background-radius: 8;" +
                            "-fx-padding: 10 15;" +
                            "-fx-font-weight: bold;" +
                            "-fx-cursor: hand;");
        }

        Region bosluk = new Region();
        HBox.setHgrow(bosluk, Priority.ALWAYS);

        HBox kontroller = new HBox(8,
                gunluk, haftalik, aylik, bosluk,
                onceki, tarihSec, sonraki, buguneDon);

        kontroller.setAlignment(Pos.CENTER_LEFT);

        Label donemBasligi = new Label();
        donemBasligi.setStyle(
                "-fx-font-size: 20px;" +
                        "-fx-font-weight: bold;" +
                        "-fx-text-fill: #103653;");

        javafx.scene.layout.GridPane takvim =
                new javafx.scene.layout.GridPane();

        takvim.setHgap(7);
        takvim.setVgap(7);

        VBox randevuListesi = new VBox(10);

        Label listeBasligi = new Label();
        listeBasligi.setStyle(
                "-fx-font-size: 18px;" +
                        "-fx-font-weight: bold;" +
                        "-fx-text-fill: #103653;");

        // ORTAK RANDEVU KAYNAĞI

        java.util.function.Function<
                java.time.LocalDate,
                List<TakvimRandevusu>> getir = tarih -> {

            if (!(p instanceof Doktor d) || randevuKaynak == null) {
                return List.of();
            }

            List<TakvimRandevusu> veri =
                    randevuKaynak.apply(d, tarih);

            if (veri == null) {
                throw new IllegalStateException(
                        "Randevu bilgisi alınamadı.");
            }

            return veri.stream()
                    .filter(Objects::nonNull)
                    .sorted(Comparator.comparing(
                            TakvimRandevusu::saat,
                            Comparator.nullsLast(
                                    Comparator.naturalOrder())))
                    .toList();
        };

        // TAKVİMİ VE RANDEVULARI YENİLE

        Runnable yenileTakvim = () -> {

            java.time.LocalDate secili = tarihSec.getValue();

            if (secili == null) return;

            takvim.getChildren().clear();
            takvim.getColumnConstraints().clear();
            randevuListesi.getChildren().clear();

            try {

                gunlukSayi.setText(
                        String.valueOf(getir.apply(bugun).size()));

                java.time.LocalDate haftaBaslangic =
                        bugun.with(java.time.temporal.TemporalAdjusters
                                .previousOrSame(java.time.DayOfWeek.MONDAY));

                int haftaToplam = 0;

                for (int i = 0; i < 7; i++) {
                    haftaToplam += getir.apply(
                            haftaBaslangic.plusDays(i)).size();
                }

                haftalikSayi.setText(String.valueOf(haftaToplam));

                int ayToplam = 0;

                for (int i = 1; i <= bugun.lengthOfMonth(); i++) {
                    ayToplam += getir.apply(
                            bugun.withDayOfMonth(i)).size();
                }

                aylikSayi.setText(String.valueOf(ayToplam));

                // GÜNLÜK GÖRÜNÜM

                if (gunluk.isSelected()) {

                    donemBasligi.setText(
                            secili.format(tarihFormat));

                } else {

                    // HAFTALIK VE AYLIK GÖRÜNÜM

                    String[] gunler = {
                            "Pzt", "Sal", "Çar", "Per",
                            "Cum", "Cmt", "Paz"
                    };

                    for (int i = 0; i < 7; i++) {

                        javafx.scene.layout.ColumnConstraints sutun =
                                new javafx.scene.layout.ColumnConstraints();

                        sutun.setPercentWidth(100.0 / 7);
                        takvim.getColumnConstraints().add(sutun);

                        Label gunAdi = new Label(gunler[i]);
                        gunAdi.setMaxWidth(Double.MAX_VALUE);
                        gunAdi.setAlignment(Pos.CENTER);

                        gunAdi.setStyle(
                                "-fx-text-fill: #607D8B;" +
                                        "-fx-font-weight: bold;");

                        takvim.add(gunAdi, i, 0);
                    }

                    java.time.LocalDate baslangic;
                    int gunSayisi;

                    if (aylik.isSelected()) {

                        donemBasligi.setText(secili.format(
                                java.time.format.DateTimeFormatter
                                        .ofPattern("MMMM yyyy", tr)));

                        baslangic = secili.withDayOfMonth(1);
                        gunSayisi = secili.lengthOfMonth();

                    } else {

                        baslangic = secili.with(
                                java.time.temporal.TemporalAdjusters
                                        .previousOrSame(
                                                java.time.DayOfWeek.MONDAY));

                        gunSayisi = 7;

                        donemBasligi.setText(
                                baslangic.format(tarihFormat)
                                        + " — " +
                                        baslangic.plusDays(6)
                                                .format(tarihFormat));
                    }

                    int kaydirma =
                            baslangic.getDayOfWeek().getValue() - 1;

                    for (int i = 0; i < gunSayisi; i++) {

                        java.time.LocalDate gun =
                                baslangic.plusDays(i);

                        int adet = getir.apply(gun).size();

                        boolean secildi = gun.equals(secili);

                        Label numara = new Label(
                                String.valueOf(gun.getDayOfMonth()));

                        numara.setStyle(
                                "-fx-font-size: 20px;" +
                                        "-fx-font-weight: bold;" +
                                        "-fx-text-fill: " +
                                        (secildi ? "white;" : "#103653;"));

                        Label kayit = new Label(
                                adet > 0
                                        ? adet + " randevu"
                                        : "—");

                        kayit.setStyle(
                                "-fx-font-size: 11px;" +
                                        "-fx-text-fill: " +
                                        (secildi ? "white;" : "#007DA5;"));

                        VBox gunKarti = new VBox(5, numara, kayit);

                        gunKarti.setAlignment(Pos.CENTER);
                        gunKarti.setMinHeight(68);
                        gunKarti.setPadding(new Insets(8));

                        gunKarti.setStyle(
                                "-fx-background-radius: 10;" +
                                        "-fx-border-radius: 10;" +
                                        "-fx-cursor: hand;" +
                                        "-fx-background-color: " +
                                        (secildi ? "#103653;"
                                                : adet > 0 ? "#E0F3F5;"
                                                : "#FFFFFF;") +
                                        "-fx-border-color: " +
                                        (gun.equals(bugun)
                                                ? "#B18B45;" : "#DCE6EC;"));

                        gunKarti.setOnMouseClicked(
                                e -> tarihSec.setValue(gun));

                        int konum = i + kaydirma;

                        takvim.add(gunKarti,
                                konum % 7,
                                konum / 7 + 1);
                    }
                }

                // SEÇİLİ GÜNÜN RANDEVULARI

                List<TakvimRandevusu> veri = getir.apply(secili);

                listeBasligi.setText(
                        secili.format(tarihFormat) +
                                " | " + veri.size() + " randevu");

                if (veri.isEmpty()) {

                    Label bos = new Label(
                            "Bu tarihte planlanmış randevu bulunmuyor.");

                    bos.setStyle(
                            "-fx-text-fill: #607D8B;" +
                                    "-fx-padding: 20;");

                    randevuListesi.getChildren().add(bos);

                } else {

                    for (TakvimRandevusu r : veri) {

                        randevuListesi.getChildren().add(
                                takvimRandevuKarti(r, secili, saatFormat));
                    }
                }

                // YAKLAŞAN RANDEVULAR

                Label yaklasanBaslik = new Label(
                        "Yaklaşan Randevular | Önümüzdeki 30 Gün");

                yaklasanBaslik.setStyle(
                        "-fx-font-size: 18px;" +
                                "-fx-font-weight: bold;" +
                                "-fx-text-fill: #103653;" +
                                "-fx-padding: 15 0 5 0;");

                randevuListesi.getChildren().add(yaklasanBaslik);

                int gosterilen = 0;

                for (int i = 0; i < 30 && gosterilen < 8; i++) {

                    java.time.LocalDate gun = bugun.plusDays(i);

                    for (TakvimRandevusu r : getir.apply(gun)) {

                        if (gun.equals(bugun) && r.saat() != null
                                && r.saat().isBefore(
                                java.time.LocalTime.now())) {
                            continue;
                        }

                        randevuListesi.getChildren().add(
                                takvimRandevuKarti(r, gun, saatFormat));

                        gosterilen++;

                        if (gosterilen >= 8) break;
                    }
                }

                if (gosterilen == 0) {
                    randevuListesi.getChildren().add(
                            new Label("Yaklaşan randevu bulunmuyor."));
                }

                if (!(p instanceof Doktor)) {
                    listeBasligi.setText(
                            "Bu personel için randevu tutulmuyor.");
                } else if (randevuKaynak == null) {
                    listeBasligi.setText(
                            "Randevu kaynağı henüz bağlı değil.");
                }

            } catch (RuntimeException ex) {

                gunlukSayi.setText("—");
                haftalikSayi.setText("—");
                aylikSayi.setText("—");

                randevuListesi.getChildren().clear();

                randevuListesi.getChildren().add(
                        new Label("Randevu bilgileri okunamadı."));

                ex.printStackTrace();
            }

        };

        // BUTON İŞLEMLERİ

        onceki.setOnAction(e -> {

            java.time.LocalDate t = tarihSec.getValue();

            if (aylik.isSelected()) {
                tarihSec.setValue(t.minusMonths(1));
            } else if (haftalik.isSelected()) {
                tarihSec.setValue(t.minusWeeks(1));
            } else {
                tarihSec.setValue(t.minusDays(1));
            }
        });

        sonraki.setOnAction(e -> {

            java.time.LocalDate t = tarihSec.getValue();

            if (aylik.isSelected()) {
                tarihSec.setValue(t.plusMonths(1));
            } else if (haftalik.isSelected()) {
                tarihSec.setValue(t.plusWeeks(1));
            } else {
                tarihSec.setValue(t.plusDays(1));
            }
        });

        buguneDon.setOnAction(e -> tarihSec.setValue(bugun));

        tarihSec.valueProperty().addListener(
                (o, a, b) -> yenileTakvim.run());

        gorunumGrubu.selectedToggleProperty().addListener(
                (o, a, b) -> {
                    if (b == null) {
                        if (a != null) gorunumGrubu.selectToggle(a);
                    } else {
                        yenileTakvim.run();
                    }
                });

        // AKTİF HASTA BİLGİSİ

        VBox aktifBilgi = new VBox(8);

        if (p instanceof Doktor d) {
            aktifBilgi.getChildren().add(
                    alanBilgisi("Aktif Hasta", d.getAktifHastaAdi()));
        }

        aktifBilgi.getChildren().add(
                alanBilgisi("Vardiya", p.getVardiya()));

        aktifBilgi.setPadding(new Insets(12));
        aktifBilgi.setStyle(
                "-fx-background-color: white;" +
                        "-fx-background-radius: 12;");

        VBox icerik = new VBox(18,
                baslik,
                istatistikler,
                aktifBilgi,
                kontroller,
                donemBasligi,
                takvim,
                listeBasligi,
                randevuListesi);

        icerik.setPadding(new Insets(20));
        icerik.setStyle("-fx-background-color: #F0F6FA;");

        ScrollPane scrollPane = new ScrollPane(icerik);

        scrollPane.setFitToWidth(true);
        scrollPane.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);

        scrollPane.setPrefViewportWidth(960);
        scrollPane.setPrefViewportHeight(650);

        scrollPane.setStyle(
                "-fx-background-color: transparent;" +
                        "-fx-border-color: transparent;");

        dialog.getDialogPane().setContent(scrollPane);

        dialogStil(dialog.getDialogPane());

        dialog.getDialogPane().getStyleClass().add("personel-paneli");

        dialog.getDialogPane().lookupButton(kapat).setStyle(
                "-fx-background-color: #103653;" +
                        "-fx-text-fill: white;" +
                        "-fx-background-radius: 8;" +
                        "-fx-padding: 10 25;" +
                        "-fx-font-weight: bold;");

        yenileTakvim.run();

        dialog.showAndWait();
    }


    private VBox takvimIstatistikKarti(
            String baslik, Label deger, String renk) {

        Label ad = new Label(baslik);
        ad.setWrapText(true);

        ad.setStyle(
                "-fx-text-fill: #607D8B;" +
                        "-fx-font-size: 12px;" +
                        "-fx-font-weight: bold;");

        deger.setStyle(
                "-fx-font-size: 29px;" +
                        "-fx-font-weight: bold;" +
                        "-fx-text-fill: " + renk + ";");

        VBox kart = new VBox(8, deger, ad);

        kart.setPadding(new Insets(16));
        kart.setMaxWidth(Double.MAX_VALUE);
        kart.setPrefWidth(200);

        HBox.setHgrow(kart, Priority.ALWAYS);

        kart.setStyle(
                "-fx-background-color: white;" +
                        "-fx-background-radius: 12;" +
                        "-fx-border-radius: 12;" +
                        "-fx-border-color: " + renk + " #DCE6EC #DCE6EC #DCE6EC;" +
                        "-fx-border-width: 3 1 1 1;");

        return kart;
    }


    private HBox takvimRandevuKarti(
            TakvimRandevusu r,
            java.time.LocalDate tarih,
            java.time.format.DateTimeFormatter saatFormat) {

        Label saat = new Label(
                r.saat() == null
                        ? "—" : r.saat().format(saatFormat));

        saat.setStyle(
                "-fx-font-size: 21px;" +
                        "-fx-font-weight: bold;" +
                        "-fx-text-fill: #007DA5;");

        Label gun = new Label(tarih.format(
                java.time.format.DateTimeFormatter
                        .ofPattern("dd MMM",
                                Locale.forLanguageTag("tr-TR"))));

        gun.setStyle("-fx-text-fill: #607D8B;");

        VBox zaman = new VBox(4, saat, gun);
        zaman.setMinWidth(90);

        Region cizgi = new Region();
        cizgi.setMinWidth(4);
        cizgi.setStyle(
                "-fx-background-color: #007DA5;" +
                        "-fx-background-radius: 5;");

        Label hasta = new Label(
                Objects.toString(r.hastaAdi(), "Hasta belirtilmedi"));

        hasta.setStyle(
                "-fx-font-size: 16px;" +
                        "-fx-font-weight: bold;" +
                        "-fx-text-fill: #103653;");

        Label aciklama = new Label(
                Objects.toString(r.aciklama(), "Açıklama yok"));

        aciklama.setWrapText(true);
        aciklama.setStyle("-fx-text-fill: #607D8B;");

        VBox detay = new VBox(6, hasta, aciklama);
        HBox.setHgrow(detay, Priority.ALWAYS);

        Label durum = new Label("Randevu");

        durum.setStyle(
                "-fx-background-color: #E0F3F5;" +
                        "-fx-text-fill: #007DA5;" +
                        "-fx-background-radius: 20;" +
                        "-fx-padding: 7 12;" +
                        "-fx-font-weight: bold;");

        HBox kart = new HBox(15, zaman, cizgi, detay, durum);

        kart.setAlignment(Pos.CENTER_LEFT);
        kart.setPadding(new Insets(15));

        kart.setStyle(
                "-fx-background-color: white;" +
                        "-fx-background-radius: 12;" +
                        "-fx-border-color: #DCE6EC;" +
                        "-fx-border-radius: 12;");

        return kart;
    }

    private StackPane portre(Personel p, double h) {
        StackPane alan = new StackPane();
        alan.getStyleClass().add("doktor-foto");

        alan.setAlignment(Pos.CENTER);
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

        // Fotoğrafın tamamını göster, hiçbir yeri kesme.
        view.setPreserveRatio(true);
        view.setSmooth(true);
        view.setFitWidth(alan.getWidth());
        view.setFitHeight(h);

        alan.getChildren().add(view);

        Runnable ayarla = () -> {
            double w = alan.getWidth();

            if (w <= 0) return;

            view.setFitWidth(w);
            view.setFitHeight(h);
        };

        alan.widthProperty().addListener((o, a, b) -> ayarla.run());

        Rectangle clip = new Rectangle();
        clip.widthProperty().bind(alan.widthProperty());
        clip.heightProperty().bind(alan.heightProperty());
        clip.setArcWidth(22);
        clip.setArcHeight(22);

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
        setSpacing(0);

        VBox.setMargin(profilSabitAlan, Insets.EMPTY);
        VBox.setMargin(scroll, Insets.EMPTY);
        profilAcik = true;
        listeSayfasi.setVisible(false);
        listeSayfasi.setManaged(false);
        profilAlani.setVisible(true);
        profilAlani.setManaged(true);
        profilSabitAlan.setVisible(true);
        profilSabitAlan.setManaged(true);
        scroll.setVvalue(0);
        profilYenile();
    }

    private void listeyeDon() {
        profilAcik = false;
        profilAlani.setVisible(false);
        profilAlani.setManaged(false);
        profilSabitAlan.setVisible(false);
        profilSabitAlan.setManaged(false);
        profilSabitMenu.getChildren().clear();
        profilMenuButonlari.clear();
        listeSayfasi.setVisible(true);
        listeSayfasi.setManaged(true);
        scroll.setVvalue(0);
        yenile();
    }


    private void profilYenile() {
        if (!profilAcik || secilen == null) return;
        final double eskiKaydirma = scroll.getVvalue();

        Personel p = secilen;

        DoktorProfilVerisi.Profil profilVerisi =
                p instanceof Doktor d
                        ? DoktorProfilVerisi.getir(d)
                        : null;

        if (!kayitlar.contains(p)) {
            listeyeDon();
            return;
        }

        profilAlani.getChildren().clear();
        profilAlani.setSpacing(16);
        profilAlani.setPadding(new Insets(8, 4, 24, 4));

        // Geri dönüş
        Button geri = buton(
                "‹ Doktor ve Personel Listesi",
                "personel-outline",
                this::listeyeDon
        );
        geri.getStyleClass().add("personel-profile-back-button");
        profilSabitAlan.getChildren().clear();
        profilSabitAlan.getChildren().add(geri);
        profilSabitAlan.getChildren().add(profilMenuKaydirma);

        // DOKTOR FOTOĞRAFI
        StackPane foto = portre(p, 180);
        foto.setPrefWidth(145);
        foto.setMinWidth(145);
        foto.setMaxWidth(145);

// DOKTOR BAŞLIĞI
        Label ad = etiket(unvan(p), "personel-profile-name");
        ad.setWrapText(true);

        Label brans = etiket(
                p instanceof Doktor d
                        ? d.getUzmanlikAlani()
                        : p.getDepartman(),
                "doktor-brans"
        );

        Label sicil = etiket(
                "Sicil No: " + p.getPersonelNo(),
                "personel-profile-info"
        );

        Label telefon = etiket(
                "Telefon: " + (profilVerisi != null
                        ? profilVerisi.telefon()
                        : p.getTelefon()),
                "personel-profile-info"
        );

        Label eposta = etiket(
                "E-posta: " + (profilVerisi != null
                        ? profilVerisi.eposta()
                        : "Belirtilmedi"),
                "personel-profile-info"
        );

        Label poliklinik = etiket(
                "Poliklinik: " + (profilVerisi != null
                        ? profilVerisi.poliklinik() : "—"),
                "personel-profile-info"
        );

        Label oda = etiket(
                "Oda: " + (profilVerisi != null
                        ? profilVerisi.oda() : "—"),
                "personel-profile-info"
        );

        Label vardiya = etiket(
                "Vardiya: " + p.getVardiya(),
                "personel-profile-info"
        );

        Label deneyim = etiket(
                p instanceof Doktor d
                        ? d.getDeneyimYili() + " yıl deneyim"
                        : p.getDepartman(),
                "personel-profile-info"
        );

        FlowPane kisaBilgiler = new FlowPane(
                15, 6, sicil, deneyim, durumEtiketi(p)
        );

        FlowPane klinikBilgileri = new FlowPane(
                20, 6, poliklinik, oda, vardiya
        );

// SAĞ ÜST BUTONLAR
        Button iletisim = buton(
                "Bize Ulaşın",
                "personel-outline",
                () -> doktorIletisimGoster(p)
        );

        Button paylas = buton(
                "Paylaş",
                "personel-outline",
                () -> doktorProfilPaylas(p)
        );

        javafx.scene.shape.SVGPath paylasIkon =
                new javafx.scene.shape.SVGPath();

        paylasIkon.setContent(
                "M7 12 L17 6 M7 12 L17 18 "
                        + "M7 12 m-3 0 a3 3 0 1 0 6 0 a3 3 0 1 0 -6 0 "
                        + "M17 6 m-3 0 a3 3 0 1 0 6 0 a3 3 0 1 0 -6 0 "
                        + "M17 18 m-3 0 a3 3 0 1 0 6 0 a3 3 0 1 0 -6 0"
        );

        paylasIkon.setFill(javafx.scene.paint.Color.TRANSPARENT);
        paylasIkon.setStroke(javafx.scene.paint.Color.web("#0076A8"));
        paylasIkon.setStrokeWidth(1.5);

        paylas.setGraphic(paylasIkon);

        HBox ustButonlar = new HBox(8, iletisim, paylas);
        ustButonlar.setAlignment(Pos.CENTER_RIGHT);

// PERSONEL İŞLEMLERİ
        Button duzenle = buton(
                "Bilgileri Düzenle",
                "primary-button",
                () -> formAc(p, p instanceof Doktor)
        );

        Button durum = buton(
                "Müsaitliği Değiştir",
                "personel-outline",
                () -> durumDegistir(p)
        );

        Button fotograf = buton(
                "Fotoğraf Değiştir",
                "personel-outline",
                () -> fotografDegistir(p)
        );

        Button sil = buton(
                "Kaydı Sil",
                "personel-outline",
                () -> sil(p)
        );

        FlowPane islemler = new FlowPane(
                7, 7, duzenle, durum, fotograf, sil
        );
        for (Button b : List.of(
                duzenle, durum, fotograf, sil,
                iletisim, paylas)) {

            b.setStyle(
                    "-fx-font-size: 13px;"
                            + "-fx-padding: 9 16;"
            );
        }

        // Doktor ismi ve sağ üst butonlar
        ad.setMinWidth(0);
        ad.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(ad, Priority.ALWAYS);

        ustButonlar.setMinWidth(Region.USE_PREF_SIZE);

        HBox baslikSatiri = new HBox(
                14, ad, ustButonlar
        );
        baslikSatiri.setAlignment(Pos.CENTER_LEFT);

// Telefon ve e-posta aynı satırda
        // Doktorun ilgi alanları
        FlowPane ilgiAlanlariSatiri = new FlowPane(7, 6);
        ilgiAlanlariSatiri.setAlignment(Pos.CENTER_LEFT);

        if (profilVerisi != null) {

            Label ilgiBaslik = etiket(
                    "İlgi Alanları:", "personel-field-value"
            );

            ilgiAlanlariSatiri.getChildren().add(ilgiBaslik);


            List<String> alanlar = profilVerisi.ilgiAlanlari();

            for (int i = 0; i < alanlar.size(); i++) {

                String alan = alanlar.get(i);

                if (i < alanlar.size() - 1) {
                    alan += ",";
                }

                Label ilgiEtiketi = etiket(
                        alan, "personel-ilgi-etiketi"
                );

                ilgiEtiketi.setWrapText(true);

                ilgiAlanlariSatiri.getChildren().add(ilgiEtiketi);
            }

        }

// Doktorun profil bilgileri
        VBox profilMetin = new VBox(
                9,
                baslikSatiri,
                brans,
                kisaBilgiler,
                ilgiAlanlariSatiri,
                klinikBilgileri,
                islemler
        );

        profilMetin.setAlignment(Pos.CENTER_LEFT);
        profilMetin.setMinWidth(0);
        HBox.setHgrow(profilMetin, Priority.ALWAYS);

        HBox profilGovde = new HBox(20, foto, profilMetin);
        profilGovde.setAlignment(Pos.CENTER_LEFT);

        VBox profilUst = new VBox(profilGovde);
        profilUst.getStyleClass().add("personel-profile-hero");

        // PROFİL BÖLÜMLERİ

        VBox genelBakis = new VBox(14);

        if (profilVerisi != null) {

            genelBakis.getChildren().add(
                    profilBolumKarti(
                            "Mesleki Profil Özeti",
                            profilVerisi.biyografi()
                    )
            );

            FlowPane ilgiAlanlari = new FlowPane(8, 8);

            for (String alan : profilVerisi.ilgiAlanlari()) {
                Label et = etiket(
                        alan,
                        "personel-ilgi-etiketi"
                );

                ilgiAlanlari.getChildren().add(et);
            }

            genelBakis.getChildren().add(
                    profilBolumKarti(
                            "Uzmanlık ve İlgi Alanları",
                            ilgiAlanlari
                    )
            );
        }


        VBox hakkinda = new VBox(14);

        if (profilVerisi != null) {
            hakkinda.getChildren().add(
                    profilBolumKarti(
                            "Doktor Hakkında",
                            profilVerisi.biyografi()
                    )
            );
        }
        VBox deneyimEgitim = new VBox(14);

        if (profilVerisi != null) {

            deneyimEgitim.getChildren().addAll(

                    profilBolumKarti(
                            "Eğitim Geçmişi",
                            listeMetni(profilVerisi.egitim())
                    ),

                    profilBolumKarti(
                            "İş Deneyimi ve Kariyer",
                            listeMetni(profilVerisi.deneyim())
                    ),

                    profilBolumKarti(
                            "Sertifikalar ve Mesleki Eğitimler",
                            listeMetni(profilVerisi.sertifikalar())
                    )
            );
        }
        VBox yayinlar = new VBox(14);

        if (profilVerisi != null) {
            VBox yayinIcerik = new VBox(10);
            Label yayinNotu = etiket(
                    "Aşağıdaki başlıklar DC MEDICA öğrenci projesinde profil görünümünü göstermek amacıyla oluşturulmuş örnek akademik içeriklerdir; gerçek yayın kaydı değildir.",
                    "personel-profile-description"
            );
            yayinNotu.setWrapText(true);
            Label yayinMetin = etiket(
                    listeMetni(profilVerisi.yayinlar()),
                    "personel-profile-description"
            );
            yayinMetin.setWrapText(true);
            yayinIcerik.getChildren().addAll(yayinNotu, yayinMetin);
            yayinlar.getChildren().add(
                    profilBolumKarti(
                            "Bilimsel Yayınlar ve Akademik Çalışmalar",
                            yayinIcerik
                    )
            );
        }

        VBox dernekler = new VBox(14);

        if (profilVerisi != null) {
            dernekler.getChildren().add(
                    profilBolumKarti(
                            "Dernekler ve Vakıflar",
                            listeMetni(profilVerisi.uyelikler())
                    )
            );
        }

        VBox muayene = new VBox(14);

        if (p instanceof Doktor d) {
            muayene.getChildren().addAll(
                    profilBolumKarti(
                            "Muayene ve Nöbet Bilgileri",
                            "Tamamlanan muayene: "
                                    + d.getBakilanHastaSayisi()
                                    + "\nAktif hasta: "
                                    + d.getAktifHastaAdi()
                                    + "\nDurum: "
                                    + (d.isMuayeneDevamEdiyor()
                                    ? "Aktif muayene var"
                                    : "Aktif muayene yok")
                                    + "\nVardiya: " + d.getVardiya()
                    )
            );

            Button takvim = buton(
                    "Çalışma Takvimini Görüntüle",
                    "primary-button",
                    () -> takvimAc(p)
            );

            muayene.getChildren().add(takvim);
        }

        // SABİT PROFİL GEZİNME MENÜSÜ
        Node[] bolumler = {
                genelBakis, hakkinda, deneyimEgitim,
                yayinlar, dernekler, muayene
        };

        String[] sekmeAdlari = {
                "Genel Bakış", "Doktor Hakkında", "Deneyim ve Eğitim",
                "Bilimsel Yayınlar", "Dernekler ve Vakıflar", "Muayene ve Nöbetler"
        };

        aktifProfilBolumleri = bolumler;
        profilSabitMenu.getChildren().clear();
        profilMenuButonlari.clear();

        String[] sekmeSimgeleri = {"⌂", "✚", "▤", "▧", "✥", "◷"};
        for (int i = 0; i < sekmeAdlari.length; i++) {
            final int index = i;
            Label simge = new Label(sekmeSimgeleri[i]);

            simge.setStyle(
                    "-fx-font-family: 'Segoe UI Symbol';" +
                            "-fx-font-size: 22px;" +
                            "-fx-font-weight: bold;"
            );

            simge.getStyleClass().add("personel-profile-tab-icon");
            Button sekme = new Button(sekmeAdlari[i], simge);
            sekme.setContentDisplay(ContentDisplay.TOP);
            sekme.setGraphicTextGap(2);
            sekme.setMaxWidth(Double.MAX_VALUE);
            sekme.setMinWidth(0);
            HBox.setHgrow(sekme, Priority.ALWAYS);
            sekme.setWrapText(true);
            sekme.getStyleClass().add("personel-profile-tab");
            sekme.setOnAction(e -> {
                profilBolumuneGit(bolumler[index]);
                profilMenuAktifYap(index);
            });
            profilMenuButonlari.add(sekme);
            profilSabitMenu.getChildren().add(sekme);
        }
        profilMenuAktifYap(0);

        // TÜM BÖLÜMLER TEK SAYFADA
        VBox icerik = new VBox(
                18,
                genelBakis,
                hakkinda,
                deneyimEgitim,
                yayinlar,
                dernekler,
                muayene
        );

        icerik.setFillWidth(true);

        // Son bölüm kısa olsa bile başlığı görünümün üstüne kadar kaydırılabilsin.
        // Bunun için ekran boyutuna göre yalnızca gereken alt boşluk eklenir.
        if (p instanceof Doktor) {
            Region sonBolumBosluk = new Region();
            var gerekenBosluk = javafx.beans.binding.Bindings.createDoubleBinding(
                    () -> Math.max(0, scroll.getViewportBounds().getHeight()
                            - muayene.getLayoutBounds().getHeight()),
                    scroll.viewportBoundsProperty(), muayene.layoutBoundsProperty());
            sonBolumBosluk.minHeightProperty().bind(gerekenBosluk);
            sonBolumBosluk.prefHeightProperty().bind(gerekenBosluk);
            sonBolumBosluk.maxHeightProperty().bind(gerekenBosluk);
            sonBolumBosluk.setMouseTransparent(true);
            icerik.getChildren().add(sonBolumBosluk);
        }

        profilAlani.getChildren().addAll(
                profilUst,
                icerik
        );

        scroll.setVvalue(eskiKaydirma);
    }


    // PROFİL KARTI OLUŞTURUCU
    private VBox profilBolumKarti(
            String baslik,
            String aciklama
    ) {
        Label metin = etiket(
                aciklama,
                "personel-profile-description"
        );

        metin.setWrapText(true);
        return profilBolumKarti(baslik, metin);
    }

    private VBox profilBolumKarti(
            String baslik,
            Node icerik
    ) {
        Label baslikEtiketi = etiket(
                baslik,
                "personel-section"
        );

        VBox kart = new VBox(15, baslikEtiketi, icerik);
        kart.getStyleClass().add(
                "personel-profile-section-card"
        );

        kart.setPadding(new Insets(22));
        kart.setMaxWidth(Double.MAX_VALUE);
        kart.setMinWidth(0);

        return kart;
    }


    private void profilMenuAktifYap(int aktif) {

        for (int i = 0; i < profilMenuButonlari.size(); i++) {

            Button b = profilMenuButonlari.get(i);

            boolean aktifOlmali = i == aktif;

            boolean zatenAktif = b.getStyleClass()
                    .contains("personel-profile-tab-active");

            if (aktifOlmali != zatenAktif) {

                if (aktifOlmali) {
                    b.getStyleClass()
                            .add("personel-profile-tab-active");
                } else {
                    b.getStyleClass()
                            .remove("personel-profile-tab-active");
                }
            }

            if (b.getGraphic() instanceof Label simge) {

                javafx.scene.paint.Color renk =
                        javafx.scene.paint.Color.web(
                                aktifOlmali ? "#FFFFFF" : "#39718F");

                if (!renk.equals(simge.getTextFill())) {
                    simge.setTextFill(renk);
                }
            }
        }
    }

    // İçerik koordinatları kaydırmadan bağımsızdır; viewport minY kullanılmaz.
    private double profilKaydirmaAraligi() {
        return Math.max(0, sayfa.getLayoutBounds().getHeight()
                - scroll.getViewportBounds().getHeight());
    }

    private double profilBolumY(Node bolum) {
        return sayfa.sceneToLocal(bolum.localToScene(0, 0)).getY();
    }

    // Kaydırma, pencere boyutu ve içerik değişikliklerinde aktif sekmeyi hesapla.
    private void profilAktifBolumGuncelle() {
        if (!profilAcik || aktifProfilBolumleri.length == 0
                || profilMenuButonlari.isEmpty() || profilKaydirmaGuncelleBekliyor) return;
        profilKaydirmaGuncelleBekliyor = true;
        javafx.application.Platform.runLater(() -> {
            profilKaydirmaGuncelleBekliyor = false;
            if (!profilAcik || scroll.getScene() == null
                    || !scroll.isVisible() || aktifProfilBolumleri.length == 0) return;

            double aralik = profilKaydirmaAraligi();
            double degerAraligi = scroll.getVmax() - scroll.getVmin();
            double oran = degerAraligi <= 0 ? 0
                    : (scroll.getVvalue() - scroll.getVmin()) / degerAraligi;
            oran = Math.max(0, Math.min(1, oran));
            double ust = aralik * oran;
            double esik = ust + Math.min(70, scroll.getViewportBounds().getHeight() * 0.12);
            int aktif = 0;
            if (aralik > 1 && oran > 0.0001) {
                for (int i = 0; i < aktifProfilBolumleri.length; i++) {
                    Node bolum = aktifProfilBolumleri[i];
                    if (bolum.getScene() != null && bolum.getLayoutBounds().getHeight() > 0
                            && (profilBolumY(bolum) <= esik || oran >= 0.9999)) aktif = i;
                }
            }
            profilMenuAktifYap(aktif);
        });
    }

    // Sekme tıklaması ve elle kaydırma aynı içerik koordinatlarını kullanır.
    private void profilBolumuneGit(Node hedef) {
        javafx.application.Platform.runLater(() -> {
            if (!profilAcik || hedef.getScene() == null || sayfa.getScene() == null) return;
            scroll.applyCss();
            scroll.layout();
            double aralik = profilKaydirmaAraligi();
            double hedefY = hedef == aktifProfilBolumleri[0] ? 0 : profilBolumY(hedef);
            double oran = aralik <= 0 ? 0 : Math.max(0, Math.min(1, hedefY / aralik));
            scroll.setVvalue(scroll.getVmin() + oran * (scroll.getVmax() - scroll.getVmin()));
            profilAktifBolumGuncelle();
        });
    }


    // DOKTOR İLETİŞİMİ

    private void doktorIletisimGoster(Personel p) {
        Alert bilgi = new Alert(Alert.AlertType.INFORMATION);

        bilgi.setTitle("Doktor İletişim Bilgileri");
        bilgi.setHeaderText(unvan(p));

        bilgi.setContentText(
                "Hastane Telefonu: 444 55 44"
                        + "\nDepartman: "
                        + Objects.toString(p.getDepartman(), "Belirtilmedi")
                        + "\nE-posta: " + (p instanceof Doktor d
                        ? DoktorProfilVerisi.getir(d).eposta()
                        : "Belirtilmedi")
        );

        bilgi.showAndWait();
    }


    // Ekranda görünen tüm mesleki profil bölümleri, güncel model verisinden hazırlanır.
    private String paylasimMetni(Personel p) {
        StringBuilder metin = new StringBuilder("DC MEDICA — Öğrenci projesi / örnek profil\n");
        metin.append(unvan(p)).append("\n")
                .append("Sicil No: ").append(p.getPersonelNo()).append("\n")
                .append("Departman: ").append(p.getDepartman()).append("\n")
                .append("Vardiya: ").append(p.getVardiya()).append("\n")
                .append("Durum: ").append(p.isMusait() ? "Müsait" : "Meşgul").append("\n");
        if (p instanceof Doktor d) {
            DoktorProfilVerisi.Profil profil = DoktorProfilVerisi.getir(d);
            metin.append("Uzmanlık: ").append(d.getUzmanlikAlani()).append("\n")
                    .append("Deneyim: ").append(d.getDeneyimYili()).append(" yıl\n")
                    .append("Hastane Telefonu: 444 55 44").append("\n")
                    .append("E-posta: ").append(profil.eposta()).append("\n")
                    .append("Poliklinik: ").append(profil.poliklinik()).append("\n")
                    .append("Oda: ").append(profil.oda()).append("\n");
            paylasimBolumu(metin, "Mesleki Profil Özeti / Doktor Hakkında", List.of(profil.biyografi()));
            paylasimBolumu(metin, "Uzmanlık ve İlgi Alanları", profil.ilgiAlanlari());
            paylasimBolumu(metin, "Eğitim Geçmişi", profil.egitim());
            paylasimBolumu(metin, "İş Deneyimi ve Kariyer", profil.deneyim());
            paylasimBolumu(metin, "Sertifikalar ve Mesleki Eğitimler", profil.sertifikalar());
            paylasimBolumu(metin, "Bilimsel Yayınlar ve Akademik Çalışmalar", profil.yayinlar());
            paylasimBolumu(metin, "Dernekler ve Vakıflar", profil.uyelikler());
            paylasimBolumu(metin, "Muayene ve Nöbet Bilgileri", List.of(
                    "Tamamlanan muayene: " + d.getBakilanHastaSayisi(),
                    "Durum: " + (d.isMuayeneDevamEdiyor() ? "Aktif muayene var" : "Aktif muayene yok"),
                    "Vardiya: " + d.getVardiya(),
                    "Çalışma saati: " + ornekVardiyaSaati(d)));
        } else {
            metin.append("Telefon: ").append(p.getTelefon()).append("\n");
        }
        return metin.toString();
    }

    private void paylasimBolumu(StringBuilder metin, String baslik, List<String> maddeler) {
        metin.append("\n").append(baslik).append("\n");
        for (String madde : maddeler) metin.append("• ").append(madde).append("\n");
    }

    private void doktorProfilPaylas(Personel p) {
        String metin = paylasimMetni(p);

        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Profili Paylaş");
        dialog.setHeaderText(unvan(p));
        if (getScene() != null && getScene().getWindow() != null)
            dialog.initOwner(getScene().getWindow());
        dialog.getDialogPane().getButtonTypes().add(
                new ButtonType("Kapat", ButtonBar.ButtonData.CANCEL_CLOSE));
        dialog.setResizable(true);
        dialog.getDialogPane().setPrefWidth(720);
        dialogStil(dialog.getDialogPane());

        TextArea onizleme = new TextArea(metin);
        onizleme.setEditable(false);
        onizleme.setWrapText(true);
        onizleme.setPrefRowCount(17);
        onizleme.setPrefHeight(350);
        onizleme.setMinHeight(180);
        VBox.setVgrow(onizleme, Priority.ALWAYS);
        Label sonuc = new Label();
        sonuc.setWrapText(true);

        Button posta = buton("E-posta ile gönder", "primary-button", () -> {
            try {
                if (!java.awt.Desktop.isDesktopSupported()
                        || !java.awt.Desktop.getDesktop().isSupported(java.awt.Desktop.Action.MAIL))
                    throw new UnsupportedOperationException("E-posta uygulaması bulunamadı.");
                String konu = java.net.URLEncoder.encode("DC MEDICA – " + unvan(p),
                        java.nio.charset.StandardCharsets.UTF_8).replace("+", "%20");
                String govde = java.net.URLEncoder.encode(metin,
                        java.nio.charset.StandardCharsets.UTF_8).replace("+", "%20");
                String uri = "mailto:?subject=" + konu + "&body=" + govde;
                if (uri.length() > 1800) {
                    javafx.scene.input.ClipboardContent tamProfil = new javafx.scene.input.ClipboardContent();
                    tamProfil.putString(metin);
                    boolean kopyalandi = javafx.scene.input.Clipboard.getSystemClipboard().setContent(tamProfil);
                    if (!kopyalandi) {
                        sonuc.setText("Tam profil kopyalanamadı. Dosya olarak dışa aktarın.");
                        return;
                    }
                    java.awt.Desktop.getDesktop().mail(java.net.URI.create("mailto:?subject=" + konu));
                    sonuc.setText("Tam profil panoya kopyalandı. Açılan e-posta taslağına Ctrl+V ile yapıştırın.");
                } else {
                    java.awt.Desktop.getDesktop().mail(java.net.URI.create(uri));
                    sonuc.setText("E-posta taslağı açılmak üzere gönderildi. Alıcıyı siz seçin.");
                }
            } catch (Exception ex) {
                sonuc.setText("E-posta uygulaması açılamadı. Dosya veya kopyalama seçeneğini kullanın.");
            }
        });
        Button dosya = buton("Dosya olarak dışa aktar", "personel-outline", () -> {
            FileChooser secici = new FileChooser();
            secici.setTitle("Profil özetini kaydet");
            secici.setInitialFileName("DC-MEDICA-profil.txt");
            secici.getExtensionFilters().add(new FileChooser.ExtensionFilter("Metin dosyası", "*.txt"));
            File secim = secici.showSaveDialog(dialog.getDialogPane().getScene().getWindow());
            if (secim == null) return;
            try {
                java.nio.file.Files.writeString(secim.toPath(), metin,
                        java.nio.charset.StandardCharsets.UTF_8);
                sonuc.setText("Dosya kaydedildi. Windows'ta dosyaya sağ tıklayarak Paylaş'ı seçebilirsiniz.");
            } catch (java.io.IOException ex) {
                sonuc.setText("Dosya kaydedilemedi: " + ex.getMessage());
            }
        });
        Button kopyala = buton("Metni kopyala", "personel-outline", () -> {
            javafx.scene.input.ClipboardContent icerik = new javafx.scene.input.ClipboardContent();
            icerik.putString(metin);
            boolean kopyalandi = javafx.scene.input.Clipboard.getSystemClipboard().setContent(icerik);
            sonuc.setText(kopyalandi ? "Tam profil kopyalandı." : "Kopyalama başarısız.");
        });
        Label aciklama = new Label("Tam mesleki profil • Hasta adları, TC numarası ve maaş bilgileri dahil değildir.");
        aciklama.setWrapText(true);
        FlowPane secenekler = new FlowPane(8, 8, posta, dosya, kopyala);
        VBox icerik = new VBox(12, aciklama, onizleme, secenekler, sonuc);
        icerik.getStyleClass().add("personel-paneli");
        icerik.setPadding(new Insets(14));
        dialog.getDialogPane().setContent(icerik);
        dialog.showAndWait();
    }

    private HBox alanBilgisi(String k, String v) {
        Label key = etiket(k, "subtitle");
        Label val = etiket(Objects.toString(v, "—"), "personel-field-value");
        val.setWrapText(true);
        val.setMaxWidth(Double.MAX_VALUE);
        Region bos = new Region();
        HBox.setHgrow(bos, Priority.ALWAYS);
        HBox row = new HBox(12, key, bos, val);
        row.setAlignment(Pos.CENTER_LEFT);
        row.getStyleClass().add("personel-info-row");
        return row;
    }

    private void fotografDegistir(Personel p) {
        if (!yazmaIzniniKontrolEt()) return;
        FileChooser fc = new FileChooser();
        fc.setTitle("Profil fotoğrafı seç");
        fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("Fotoğraflar", "*.jpg", "*.jpeg", "*.png"));
        File f = fc.showOpenDialog(getScene() == null ? null : getScene().getWindow());
        if (f == null) return;
        Image im = new Image(f.toURI().toString());
        if (im.isError()) {
            mesaj("Fotoğraf açılamadı.");
            return;
        }
        try {
            String ref = personelDosyasi.fotografKopyala(f.toPath());
            fotograflar.put(p, im);
            fotografReferanslari.put(p, ref);
            kaliciKaydet("Profil fotoğrafı kalıcı olarak güncellendi.");
            profilIslemSonrasiYenile();
        } catch (java.io.IOException ex) {
            kayitHatasi("Fotoğraf kaydedilemedi.", ex);
        }
    }

    private void profilIslemSonrasiYenile() {
        yenile();

        if (profilAcik && secilen != null) {
            profilYenile();
        }
    }

    private void yenile() {
        yenileniyor = true;
        long doktor = kayitlar.stream().filter(p -> p instanceof Doktor).count();
        long musait = kayitlar.stream().filter(p -> p instanceof Doktor && p.isMusait()).count();
        int muayene = kayitlar.stream().filter(p -> p instanceof Doktor)
                .mapToInt(p -> ((Doktor) p).getBakilanHastaSayisi()).sum();
        doktorSayisi.setText(String.valueOf(doktor));
        personelSayisi.setText(String.valueOf(kayitlar.size()));
        musaitSayisi.setText(String.valueOf(musait));
        muayeneSayisi.setText(String.valueOf(muayene));
        long aktif = kayitlar.stream().filter(p -> p instanceof Doktor d && d.isMuayeneDevamEdiyor()).count();
        istatistikGuncelle(doktorSayisi, doktor, kayitlar.size(), "Kadro içindeki doktor oranı");
        istatistikGuncelle(personelSayisi, kayitlar.size() - doktor, kayitlar.size(),
                (kayitlar.size() - doktor) + " diğer personel");
        istatistikGuncelle(musaitSayisi, musait, doktor, musait + " / " + doktor + " doktor müsait");
        istatistikGuncelle(muayeneSayisi, muayene, muayene + aktif, aktif + " aktif muayene");
        long gunduz = kayitlar.stream().filter(p -> p instanceof Doktor && "Gündüz".equals(p.getVardiya())).count();
        long gece = kayitlar.stream().filter(p -> p instanceof Doktor && "Gece".equals(p.getVardiya())).count();
        long nobetDoktor = kayitlar.stream().filter(p -> p instanceof Doktor && "Nöbet".equals(p.getVardiya())).count();
        long nobet = kayitlar.stream().filter(p -> "Nöbet".equals(p.getVardiya())).count();
        long acilMusait = kayitlar.stream().filter(p -> p instanceof Doktor && p.isMusait()
                && "Acil Servis".equals(p.getDepartman())).count();
        miniGrafikGuncelle(doktorSayisi, "#168BBF", new String[]{"Gündüz", "Gece", "Nöbet"},
                gunduz, gece, nobetDoktor);
        miniGrafikGuncelle(personelSayisi, "#7463C7", new String[]{"Doktor", "Diğer personel"},
                doktor, kayitlar.size() - doktor);
        miniGrafikGuncelle(muayeneSayisi, "#17A9AD", new String[]{"Tamamlanan", "Aktif"}, muayene, aktif);
        canliDurum.setText("Kadro durumu   •   " + musait + " müsait doktor   •   Acil Servis: "
                + acilMusait + " müsait hekim   •   Nöbet: " + nobet + " personel   •   " + aktif + " aktif muayene");
        departmanlariYenile();
        String sec = bransFiltre.getValue();
        List<String> branslar = new ArrayList<>();
        branslar.add("Tüm Branşlar");
        kayitlar.stream().filter(p -> p instanceof Doktor)
                .map(p -> ((Doktor) p).getUzmanlikAlani()).filter(Objects::nonNull)
                .distinct().sorted().forEach(branslar::add);
        bransFiltre.getItems().setAll(branslar);
        bransFiltre.setValue(branslar.contains(sec) ? sec : "Tüm Branşlar");
        yenileniyor = false;
        filtrele();
        // if (profilAcik) profilYenile();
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
        String metin = "Ad Soyad: " + unvan(p)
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
        if (!yazmaIzniniKontrolEt()) return;
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle(eski == null ? "Yeni Kayıt" : "Kayıt Güncelle");
        dialog.setHeaderText(doktor ? "Doktor Bilgileri" : "Personel Bilgileri");
        ButtonType kaydet = new ButtonType("Kaydet", ButtonBar.ButtonData.OK_DONE);
        ButtonType iptal = new ButtonType("İptal", ButtonBar.ButtonData.CANCEL_CLOSE);
        dialog.getDialogPane().getButtonTypes().addAll(kaydet, iptal);
        if (getScene() != null && getScene().getWindow() != null)
            dialog.initOwner(getScene().getWindow());
        dialog.setResizable(true);
        GridPane form = new GridPane();
        form.setHgap(18);
        form.setVgap(12);
        form.setPadding(new Insets(18));
        ColumnConstraints etiketSutunu = new ColumnConstraints();
        etiketSutunu.setMinWidth(140);
        etiketSutunu.setPrefWidth(155);
        ColumnConstraints alanSutunu = new ColumnConstraints();
        alanSutunu.setHgrow(Priority.ALWAYS);
        alanSutunu.setFillWidth(true);
        form.getColumnConstraints().addAll(etiketSutunu, alanSutunu);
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
        ComboBox<String> unvanSecim = new ComboBox<>();
        unvanSecim.getItems().addAll("Dr.", "Uzm. Dr.", "Op. Dr.", "Dr. Öğr. Üyesi", "Doç. Dr.", "Prof. Dr.");
        unvanSecim.setValue(eski instanceof Doktor d ? d.getUnvan() : "Dr.");
        unvanSecim.setMaxWidth(Double.MAX_VALUE);
        vardiya.setMaxWidth(Double.MAX_VALUE);
        TextField eposta = alan(eski instanceof Doktor d ? d.getEposta() : "");
        TextField poliklinik = alan(eski instanceof Doktor d ? d.getPoliklinik() : "");
        TextField oda = alan(eski instanceof Doktor d ? d.getOda() : "");
        String[] basliklar = {"Ad", "Soyad", "TC No", "Telefon", "Personel No", "Departman", "Vardiya", "Maaş"};
        Node[] alanlar = {ad, soyad, tc, telefon, no, dep, vardiya, maas};
        for (int i = 0; i < basliklar.length; i++) form.addRow(i, new Label(basliklar[i]), alanlar[i]);
        if (doktor) {
            form.addRow(8, new Label("Uzmanlık"), uzmanlik);
            form.addRow(9, new Label("Diploma No"), diploma);
            form.addRow(10, new Label("Deneyim Yılı"), deneyim);
            form.addRow(11, new Label("Unvan"), unvanSecim);
            form.addRow(12, new Label("E-posta"), eposta);
            form.addRow(13, new Label("Poliklinik"), poliklinik);
            form.addRow(14, new Label("Oda"), oda);
        }
        for (Node node : form.getChildren()) {
            if (node instanceof Label l) l.setWrapText(true);
            if (node instanceof Region r && GridPane.getColumnIndex(node) != null
                    && GridPane.getColumnIndex(node) == 1) r.setMaxWidth(Double.MAX_VALUE);
        }
        Label hata = new Label();
        hata.setWrapText(true);
        hata.setStyle("-fx-text-fill: #C62940;");
        form.add(hata, 0, doktor ? 15 : 8, 2, 1);
        ScrollPane formScroll = new ScrollPane(form);
        formScroll.setFitToWidth(true);
        formScroll.setPrefViewportHeight(doktor ? 520 : 410);
        formScroll.setPrefViewportWidth(540);
        dialog.getDialogPane().setPrefWidth(610);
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
                if (doktor && unvanSecim.getValue() == null)
                    throw new IllegalArgumentException("Doktor unvanını seçin.");
                if (doktor && !eposta.getText().isBlank()
                        && !eposta.getText().strip().matches("[^\\s@]+@[^\\s@]+\\.[^\\s@]+"))
                    throw new IllegalArgumentException("Geçerli bir e-posta adresi girin.");
                if (eski instanceof Doktor && acilServis != null
                        && acilServis.doktorKaydiVar(eski.getPersonelNo())
                        && !eski.getPersonelNo().equals(no.getText().strip()))
                    throw new IllegalArgumentException("Acil kaydı bulunan doktorun sicili değiştirilemez.");
                if (eski == null) {
                    Personel yeni = doktor ? new Doktor(ad.getText().strip(), soyad.getText().strip(), tc.getText(),
                            telefon.getText(), no.getText().strip(), dep.getText().strip(), vardiya.getValue(), m,
                            uzmanlik.getText().strip(), diploma.getText().strip(), yil)
                            : new Personel(ad.getText().strip(), soyad.getText().strip(), tc.getText(),
                            telefon.getText(), no.getText().strip(), dep.getText().strip(), vardiya.getValue(), m);
                    if (yeni instanceof Doktor d) {
                        d.setUnvan(unvanSecim.getValue());
                        d.setEposta(eposta.getText());
                        d.setPoliklinik(poliklinik.getText());
                        d.setOda(oda.getText());
                    }
                    kayitlar.add(yeni);
                    // Yeni kaydın görünür olması için filtreler temizlenir.
                    departmanSecimi = "Tümü";
                    arama.clear();
                    turFiltre.setValue(doktor ? "Doktorlar" : "Diğer Personeller");
                    bransFiltre.setValue("Tüm Branşlar");
                    vardiyaFiltre.setValue("Tüm Vardiyalar");
                    durumFiltre.setValue("Tüm Durumlar");
                    kaliciKaydet("Yeni kayıt kalıcı olarak oluşturuldu.");
                } else {
                    eski.setAd(ad.getText().strip());
                    eski.setSoyad(soyad.getText().strip());
                    eski.setTcNo(tc.getText());
                    eski.setTelefon(telefon.getText());
                    eski.setPersonelNo(no.getText().strip());
                    eski.setDepartman(dep.getText().strip());
                    eski.setVardiya(vardiya.getValue());
                    eski.setMaas(m);
                    if (eski instanceof Doktor d) {
                        d.setUzmanlikAlani(uzmanlik.getText().strip());
                        d.setDiplomaNo(diploma.getText().strip());
                        d.setDeneyimYili(yil);
                        d.setUnvan(unvanSecim.getValue());
                        d.setEposta(eposta.getText());
                        d.setPoliklinik(poliklinik.getText());
                        d.setOda(oda.getText());
                    }
                    kaliciKaydet("Kayıt kalıcı olarak güncellendi.");
                }
                profilIslemSonrasiYenile();
            } catch (NumberFormatException ex) {
                hata.setText("Maaş ve deneyim için geçerli sayı girin.");
                e.consume();
            } catch (IllegalArgumentException ex) {
                hata.setText(ex.getMessage());
                e.consume();
            }
        });
        dialog.showAndWait();
    }

    private void sil(Personel p) {
        if (!yazmaIzniniKontrolEt()) return;
        if (p instanceof Doktor d && (d.isMuayeneDevamEdiyor() || d.isAcilAtamasiVar())) {
            mesaj("Aktif muayenesi veya acil ataması bulunan doktor silinemez.");
            return;
        }
        Alert onay = new Alert(Alert.AlertType.CONFIRMATION, p.getAdSoyad(), ButtonType.OK, ButtonType.CANCEL);
        onay.setHeaderText("Personel kaydı silinsin mi?");
        if (onay.showAndWait().orElse(ButtonType.CANCEL) == ButtonType.OK) {
            fotograflar.remove(p);
            fotografReferanslari.remove(p);
            kayitlar.remove(p);
            kaliciKaydet("Kayıt kalıcı olarak silindi.");
            listeyeDon();
        }
    }

    private void durumDegistir(Personel p) {
        if (!yazmaIzniniKontrolEt()) return;
        try {
            p.musaitlikDegistir();
            kaliciKaydet("Müsaitlik kalıcı olarak güncellendi.");
            profilIslemSonrasiYenile();
            ;
        } catch (IllegalStateException ex) {
            mesaj(ex.getMessage());
        }
    }

    private void hastaAta(Doktor d) {
        if (!yazmaIzniniKontrolEt()) return;
        if (!d.isMusait()) {
            mesaj("Doktor müsait değil.");
            return;
        }
        ComboBox<Hasta> secim = new ComboBox<>();
        for (Hasta h : hastaKaynak) {
            boolean atanmis = kayitlar.stream().filter(p -> p instanceof Doktor)
                    .map(p -> ((Doktor) p).getAktifHasta())
                    .anyMatch(a -> a != null && (a == h || Objects.equals(a.getHastaNo(), h.getHastaNo())));
            if (!atanmis && (acilServis == null || !acilServis.hastaAcilAtamasiVar(h.getHastaNo())))
                secim.getItems().add(h);
        }
        if (secim.getItems().isEmpty()) {
            mesaj("Atanabilecek hasta bulunmuyor.");
            return;
        }
        secim.setConverter(new StringConverter<Hasta>() {
            @Override
            public String toString(Hasta h) {
                return h == null ? "" : h.getHastaNo() + " — " + h.getAdSoyad();
            }

            @Override
            public Hasta fromString(String s) {
                return null;
            }
        });
        secim.setPromptText("Hasta seçiniz");
        secim.setPrefWidth(330);
        Dialog<Hasta> dialog = new Dialog<>();
        dialog.setTitle("Hasta Atama");
        dialog.setHeaderText(d.getDoktorUnvani());
        ButtonType onay = new ButtonType("Muayeneyi Başlat", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(onay, ButtonType.CANCEL);
        VBox icerik = new VBox(12, new Label("Muayene edilecek hastayı seçin."), secim);
        icerik.setPadding(new Insets(20));
        dialog.getDialogPane().setContent(icerik);
        dialogStil(dialog.getDialogPane());
        dialog.getDialogPane().lookupButton(onay).disableProperty().bind(secim.valueProperty().isNull());
        dialog.setResultConverter(b -> b == onay ? secim.getValue() : null);
        dialog.showAndWait().ifPresent(h -> {
            if (acilServis != null && acilServis.hastaAcilAtamasiVar(h.getHastaNo())) {
                mesaj("Hasta acil serviste başka bir doktora atanmış.");
                return;
            }
            if (d.muayeneBaslat(h)) mesaj(h.getAdSoyad() + " için muayene başlatıldı.");
            else mesaj("Muayene başlatılamadı.");
            profilIslemSonrasiYenile();
        });
    }

    private void muayeneTamamla(Doktor d) {
        if (!yazmaIzniniKontrolEt()) return;

        if (d.isAcilMuayenesi()) {
            mesaj("Acil tedavisi yalnızca Acil Servis ekranından yönetilebilir.");
            return;
        }

        if (!d.isMuayeneDevamEdiyor()) {
            mesaj("Aktif muayene bulunmuyor.");
            return;
        }

        d.muayeneBitir();
        kaliciKaydet("Muayene tamamlandı, sayaç kaydedildi.");
        profilIslemSonrasiYenile();
    }

    private void muayeneIptalEt(Doktor d) {
        if (!yazmaIzniniKontrolEt()) return;

        if (d.isAcilMuayenesi()) {
            mesaj("Acil tedavisi yalnızca Acil Servis ekranından yönetilebilir.");
            return;
        }

        if (!d.isMuayeneDevamEdiyor()) {
            mesaj("Aktif muayene bulunmuyor.");
            return;
        }

        Alert a = new Alert(Alert.AlertType.CONFIRMATION);
        a.setHeaderText("Muayene iptal edilsin mi?");

        if (a.showAndWait().orElse(ButtonType.CANCEL) == ButtonType.OK) {
            if (d.isAcilMuayenesi()) {
                mesaj("Acil kaydı personel ekranından iptal edilemez.");
                return;
            }

            d.muayeneIptalEt();
            kaliciKaydet("Muayene iptal edildi.");
            profilIslemSonrasiYenile();
        }
    }

    private void dialogStil(DialogPane pane) {
        if (getScene() != null) pane.getStylesheets().addAll(getScene().getStylesheets());
        pane.getStylesheets().addAll(getStylesheets());
    }

    private TextField alan(String s) {
        TextField f = new TextField(s);
        f.setPrefWidth(250);
        return f;
    }

    private void mesaj(String s) {
        bildirim.setText(s);
        bildirim.setVisible(true);
        bildirim.setManaged(true);
    }

    private String unvan(Personel p) {
        return p instanceof Doktor d ? d.getDoktorUnvani() : p.getAdSoyad();
    }

    private Label etiket(String s, String style) {
        Label l = new Label(s);
        l.getStyleClass().add(style);
        return l;
    }

    private Button buton(String s, String style, Runnable r) {
        Button b = new Button(s);
        b.getStyleClass().add(style);
        b.setOnAction(e -> r.run());
        return b;
    }

    private Label durumEtiketi(Personel p) {
        return etiket(p.isMusait() ? "●  Müsait" : "●  Meşgul",
                p.isMusait() ? "personel-durum-musait" : "personel-durum-mesgul");
    }

    private VBox istatistik(String s, Label deger) {
        String renk = deger == doktorSayisi ? "#168BBF" :
                deger == personelSayisi ? "#7463C7" :
                        deger == musaitSayisi ? "#249D79" : "#17A9AD";
        deger.getStyleClass().add("personel-stat-value");
        Label ad = etiket(s, "personel-stat-label");
        ad.setWrapText(true);
        Label alt = etiket("", "personel-stat-caption");
        alt.setWrapText(true);

        // Gerçek oranı gösteren küçük halka; tarihsel veri uydurulmaz.
        double cap = 48;
        javafx.scene.shape.Circle zemin = new javafx.scene.shape.Circle(24, 24, 20);
        zemin.setFill(javafx.scene.paint.Color.TRANSPARENT);
        zemin.setStroke(javafx.scene.paint.Color.web("#E4EDF3"));
        zemin.setStrokeWidth(5);
        javafx.scene.shape.Arc halka = new javafx.scene.shape.Arc(24, 24, 20, 20, 90, 0);
        halka.setType(javafx.scene.shape.ArcType.OPEN);
        halka.setFill(javafx.scene.paint.Color.TRANSPARENT);
        halka.setStroke(javafx.scene.paint.Color.web(renk));
        halka.setStrokeWidth(5);
        halka.setStrokeLineCap(javafx.scene.shape.StrokeLineCap.ROUND);
        Pane cizim = new Pane(zemin, halka);
        cizim.setMinSize(cap, cap);
        cizim.setPrefSize(cap, cap);
        cizim.setMaxSize(cap, cap);
        Label oran = etiket("—", "personel-ring-label");
        oran.setStyle("-fx-text-fill: " + renk + ";");
        StackPane grafik = new StackPane(cizim, oran);
        grafik.setMinSize(cap, cap);
        grafik.setPrefSize(cap, cap);
        grafik.setMaxSize(cap, cap);
        istatistikHalkalari.put(deger, halka);
        istatistikOranlari.put(deger, oran);
        istatistikAlt.put(deger, alt);

        VBox metin = new VBox(5, deger, ad);
        metin.setMinWidth(0);
        HBox.setHgrow(metin, Priority.ALWAYS);
        HBox satir = new HBox(8, metin, vitrinIstatistikIkonu(deger));
        if (deger != musaitSayisi) {
            Pane mini = new Pane();
            mini.setMinSize(42, 35);
            mini.setPrefSize(42, 35);
            mini.setMaxSize(42, 35);
            Tooltip ipucu = new Tooltip();
            Tooltip.install(mini, ipucu);
            miniGrafikler.put(deger, mini);
            grafikIpucu.put(deger, ipucu);
            // Grafik verisi ve hesapları korunur; sade kartta simge kullanılır.
        }
        satir.setAlignment(Pos.CENTER_LEFT);
        VBox k = new VBox(satir);
        k.setMinWidth(0);
        k.setPrefWidth(190);
        k.setMaxWidth(Double.MAX_VALUE);
        String vitrinTema = deger == doktorSayisi ? "dc-kpi-blue" :
                deger == personelSayisi ? "dc-kpi-gold" :
                        deger == musaitSayisi ? "dc-kpi-teal" : "dc-kpi-green";
        k.getStyleClass().addAll("dc-personel-kpi", vitrinTema);
        Tooltip detayIpucu = grafikIpucu.get(deger);
        if (detayIpucu == null) {
            detayIpucu = new Tooltip();
            detayIpucu.textProperty().bind(alt.textProperty().concat(" • ").concat(oran.textProperty()));
        }
        Tooltip.install(k, detayIpucu);
        return k;
    }

    private StackPane vitrinIstatistikIkonu(Label deger) {
        // Font bağımlılığı olmayan küçük çizgi ikonları.
        String yol;
        String renk;
        String zemin;
        if (deger == doktorSayisi) {
            yol = "M3 3 V9 A5 5 0 0 0 13 9 V3 M2 3 H4 M12 3 H14 M8 14 V16 A5 5 0 0 0 18 16 V13 M18 9 A2 2 0 1 0 18 13 A2 2 0 1 0 18 9";
            renk = "#078DB8";
            zemin = "#E0F4FA";
        } else if (deger == personelSayisi) {
            yol = "M9 3 A3 3 0 1 0 9 9 A3 3 0 1 0 9 3 M2 19 V16 A7 6 0 0 1 16 16 V19 M17 4 A3 3 0 0 1 17 10 M18 13 Q23 14 23 19";
            renk = "#C58A13";
            zemin = "#FFF4D9";
        } else if (deger == musaitSayisi) {
            yol = "M3 4 H21 V21 H3 Z M7 2 V7 M17 2 V7 M3 10 H21 M7 15 L10 18 L16 13";
            renk = "#008B88";
            zemin = "#DCF6F2";
        } else {
            yol = "M3 3 H16 L21 8 V21 H3 Z M16 3 V8 H21 M7 14 L10 17 L16 11";
            renk = "#148C60";
            zemin = "#DCF5E9";
        }
        javafx.scene.shape.SVGPath simge = new javafx.scene.shape.SVGPath();
        simge.setContent(yol);
        simge.setFill(javafx.scene.paint.Color.TRANSPARENT);
        simge.setStroke(javafx.scene.paint.Color.web(renk));
        simge.setStrokeWidth(1.7);
        simge.setStrokeLineCap(javafx.scene.shape.StrokeLineCap.ROUND);
        simge.setStrokeLineJoin(javafx.scene.shape.StrokeLineJoin.ROUND);
        StackPane ikon = new StackPane(simge);
        ikon.setMinSize(42, 42);
        ikon.setPrefSize(42, 42);
        ikon.setMaxSize(42, 42);
        ikon.setStyle("-fx-background-color: " + zemin + "; -fx-background-radius: 50;");
        return ikon;
    }

    private void istatistikGuncelle(Label deger, long sayi, long toplam, String alt) {
        double oran = toplam == 0 ? 0 : Math.max(0, Math.min(1, (double) sayi / toplam));
        istatistikHalkalari.get(deger).setLength(-360 * oran);
        istatistikOranlari.get(deger).setText(toplam == 0 ? "—" : "%" + Math.round(oran * 100));
        istatistikAlt.get(deger).setText(alt);
    }

    // Mini sütun grafikleri veri dağılımlarını gösterir; geçmiş trend verisi uydurulmaz.
    private void miniGrafikGuncelle(Label deger, String renk, String[] basliklar, long... sayilar) {
        Pane mini = miniGrafikler.get(deger);
        if (mini == null) return;
        mini.getChildren().clear();
        long maksimum = Math.max(1, Arrays.stream(sayilar).max().orElse(1));
        javafx.scene.shape.Line taban = new javafx.scene.shape.Line(1, 33, 41, 33);
        taban.setStroke(javafx.scene.paint.Color.web("#D8E6ED"));
        mini.getChildren().add(taban);
        StringJoiner bilgi = new StringJoiner(" • ");
        double aralik = 40.0 / sayilar.length;
        for (int i = 0; i < sayilar.length; i++) {
            double h = 29.0 * sayilar[i] / maksimum;
            javafx.scene.shape.Rectangle cubuk = new javafx.scene.shape.Rectangle(
                    1 + i * aralik + 2, 32 - h, Math.min(11, aralik - 4), h);
            cubuk.setArcWidth(4);
            cubuk.setArcHeight(4);
            cubuk.setFill(javafx.scene.paint.Color.web(renk, 0.48 + 0.48 * (i + 1) / sayilar.length));
            mini.getChildren().add(cubuk);
            bilgi.add(basliklar[i] + ": " + sayilar[i]);
        }
        grafikIpucu.get(deger).setText(bilgi.toString());
        mini.setAccessibleText(bilgi.toString());
    }

    private TableColumn<Personel, String> sutun(String s, Function<Personel, String> fn) {
        TableColumn<Personel, String> col = new TableColumn<>(s);
        col.setCellValueFactory(c -> new ReadOnlyStringWrapper(fn.apply(c.getValue())));
        if (s.equals("Durum")) col.setCellFactory(c -> new TableCell<>() {
            @Override
            protected void updateItem(String durum, boolean empty) {
                super.updateItem(durum, empty);
                setText(null);
                setGraphic(null);
                if (!empty && durum != null)
                    setGraphic(etiket(durum, "Müsait".equals(durum) ? "personel-durum-musait" : "personel-durum-mesgul"));
            }
        });
        return col;
    }

    private void ornekKayitlariYukle() {
        if (!kayitlar.isEmpty()) return;
        doktorEkle("D001", "Reyhan", "Oğurlu", "Kardiyoloji", "Kardiyoloji", "Gündüz", 85000, 12, "reyhan");
        doktorEkle("D002", "İrem", "Oruç", "Kalp ve Damar Hastalıkları", "Kalp ve Damar Hastalıkları", "Gece", 82000, 9, "irem");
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

        d.setOrnekProfilNo(n);
        // Eğitim projesine ait kurgusal unvan dağılımı.
        d.setUnvan(switch (no) {
            case "D001", "D007", "D010", "D025", "D029" -> "Prof. Dr.";
            case "D002", "D008", "D012", "D016", "D018", "D024", "D033", "D041" -> "Doç. Dr.";
            case "D005", "D013", "D017", "D020", "D021", "D036", "D042", "D043" -> "Op. Dr.";
            case "D006", "D014", "D026", "D028" -> "Dr.";
            case "D009", "D027", "D032", "D039" -> "Dr. Öğr. Üyesi";
            default -> "Uzm. Dr.";
        });
        d.setEposta(DoktorProfilVerisi.ornekEposta(d));
        d.setPoliklinik("P-" + (200 + n));
        d.setOda(String.valueOf(200 + n));
        kayitlar.add(d);

        fotografYukle(d, "kaynak:/images/" + foto + ".jpg");
    }

    public ObservableList<Personel> getKayitlar() {
        return kayitlar;
    }

    public void setHastaKaynak(ObservableList<Hasta> hastalar) {
        hastaKaynak = Objects.requireNonNull(hastalar);
    }

    private String listeMetni(List<String> maddeler) {
        StringBuilder sonuc = new StringBuilder();

        for (String madde : maddeler) {
            sonuc.append("•  ")
                    .append(madde)
                    .append("\n\n");
        }

        return sonuc.toString().trim();
    }

    public Image getPersonelFotografi(Personel personel) {
        return fotograflar.get(personel);
    }

    public boolean personelProfiliniAc(String sicilNo) {
        for (Personel kisi : kayitlar) {
            if (kisi.getPersonelNo().equalsIgnoreCase(sicilNo)) {
                profilAc(kisi);
                return true;
            }
        }

        return false;
    }

    private Button kategoriButonu(String baslik, String renk) {
        Button b = new Button(baslik);

        b.setStyle(
                "-fx-background-color: " + renk + ";" +
                        "-fx-text-fill: white;" +
                        "-fx-font-weight: bold;" +
                        "-fx-font-size: 13px;" +
                        "-fx-background-radius: 8;" +
                        "-fx-padding: 11 20;" +
                        "-fx-cursor: hand;"
        );

        return b;
    }

    private void hizliFiltre(String tur, String durum, String vardiya) {
        arama.clear();
        bransFiltre.setValue("Tüm Branşlar");
        turFiltre.setValue(tur);
        durumFiltre.setValue(durum);
        vardiyaFiltre.setValue(vardiya);
        filtrele();
    }
    private Button vitrinKarti(String baslik, String dosya, Runnable islem) {

        Region fotograf = new Region();
        fotograf.getStyleClass().add("dc-vitrin-foto");

        var kaynak = getClass().getResource("/images/" + dosya);

        if (kaynak != null) {
            fotograf.setStyle(
                    "-fx-background-image: url('" +
                            kaynak.toExternalForm() + "');"
            );
        }

        Label yazi = new Label(baslik + "  ›");
        yazi.getStyleClass().add("dc-vitrin-baslik");
        yazi.setMaxWidth(Double.MAX_VALUE);
        yazi.setWrapText(true);

        VBox icerik = new VBox(fotograf, yazi);
        icerik.setMaxWidth(Double.MAX_VALUE);

        Button kart = new Button();
        kart.setGraphic(icerik);
        kart.setMaxWidth(Double.MAX_VALUE);
        kart.setMinWidth(0);
        kart.setPrefWidth(240);
        kart.getStyleClass().add("dc-vitrin-kart");

        HBox.setHgrow(kart, Priority.ALWAYS);

        kart.setOnAction(e -> islem.run());

        return kart;
    }
    private void vitrinTakvimAc() {

        List<Doktor> doktorlar = kayitlar.stream()
                .filter(Doktor.class::isInstance)
                .map(Doktor.class::cast)
                .toList();

        if (doktorlar.isEmpty()) {
            mesaj("Kayıtlı doktor bulunamadı.");
            return;
        }

        List<String> isimler = doktorlar.stream()
                .map(d -> unvan(d) + " - " + d.getPersonelNo())
                .toList();

        ChoiceDialog<String> secim = new ChoiceDialog<>(
                isimler.get(0), isimler
        );

        secim.setTitle("Çalışma Takvimi");
        secim.setHeaderText("Doktor Çalışma Takvimi");
        secim.setContentText("Doktor seçiniz:");

        secim.showAndWait().ifPresent(isim -> {
            int index = isimler.indexOf(isim);

            if (index >= 0) {
                takvimAc(doktorlar.get(index));
            }
        });
    }
    private void personelFotograflariniYukle() {

        for (Personel p : kayitlar) {

            if (p instanceof Doktor) {
                continue;
            }

            if (fotograflar.containsKey(p)) {
                continue;
            }

            String yol = "/images/" + p.getPersonelNo() + ".png";

            var kaynak = getClass().getResource(yol);

            if (kaynak != null) {

                Image foto = new Image(kaynak.toExternalForm());

                if (!foto.isError()) {
                    fotograflar.put(p, foto);
                    fotografReferanslari.put(p, "kaynak:" + yol);
                }
            }
        }
    }
}
