
package org.example;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.Stage;
import javafx.stage.Window;

import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.function.BiFunction;

public class DoktorTakvimPenceresi {

    private static final String NAVY = "#103653";
    private static final String GOLD = "#B18B45";
    private static final Locale TR = Locale.forLanguageTag("tr-TR");

    private final Doktor doktor;
    private final BiFunction<Doktor, LocalDate,
            List<PersonelPaneli.TakvimRandevusu>> kaynak;

    private final VBox takvim = new VBox(12);
    private final VBox detay = new VBox(12);
    private final HBox istatistik = new HBox(12);

    private final DatePicker tarih = new DatePicker(LocalDate.now());
    private final Label donem = new Label();

    private String gorunum = "Haftalık";

    public DoktorTakvimPenceresi(
            Doktor doktor,
            BiFunction<Doktor, LocalDate,
                    List<PersonelPaneli.TakvimRandevusu>> kaynak) {

        this.doktor = doktor;
        this.kaynak = kaynak;
    }
    public void goster(Window owner, Node fotograf,
                       String doktorAdi, String vardiya) {

        Stage stage = new Stage();

        if (owner != null) {
            stage.initOwner(owner);
        }

        stage.setTitle("DC MEDICA | Klinik Planlama Merkezi");

        VBox root = new VBox(18);
        root.setPadding(new Insets(24));
        root.setStyle("-fx-background-color: #F1F5F9;");

        Label marka = yazi("DC MEDICA", 23, GOLD, true);
        Label baslik = yazi("Klinik Planlama Merkezi", 20, "white", true);

        Region ustBosluk = new Region();
        HBox.setHgrow(ustBosluk, Priority.ALWAYS);

        Button kapat = new Button("Kapat  ✕");

        kapat.setStyle(
                "-fx-background-color: #FFFFFF18;"
                        + "-fx-text-fill: white;"
                        + "-fx-font-size: 13px;"
                        + "-fx-font-weight: bold;"
                        + "-fx-border-color: #FFFFFF50;"
                        + "-fx-border-radius: 7;"
                        + "-fx-background-radius: 7;"
                        + "-fx-padding: 10 18;"
                        + "-fx-cursor: hand;"
        );

        kapat.setOnAction(e -> stage.close());

        HBox ust = new HBox(
                30, marka, baslik, ustBosluk, kapat
        );
        ust.setAlignment(Pos.CENTER_LEFT);
        ust.setPadding(new Insets(20));
        ust.setStyle("-fx-background-color:" + NAVY
                + ";-fx-background-radius:12;");

        VBox kimlik = new VBox(7,
                yazi(doktorAdi, 24, NAVY, true),
                yazi(doktor.getDepartman(), 14, "#64748B", false),
                yazi("Sicil No: " + doktor.getPersonelNo(),
                        13, "#64748B", false),
                yazi("Çalışma saatleri: " + vardiya,
                        13, NAVY, false));

        Region bosluk = new Region();
        HBox.setHgrow(bosluk, Priority.ALWAYS);

        Label durum = yazi(
                doktor.isMusait() ? "MÜSAİT" : "MEŞGUL",
                13,
                doktor.isMusait() ? "#15803D" : "#B45309",
                true);

        HBox profil = new HBox(20, fotograf, kimlik, bosluk, durum);
        profil.setAlignment(Pos.CENTER_LEFT);
        profil.setPadding(new Insets(20));
        profil.setStyle(kartStili());

        ToggleGroup grup = new ToggleGroup();

        HBox secenekler = new HBox(6);

        for (String secenek :
                List.of("Günlük", "Haftalık", "Aylık")) {

            ToggleButton buton = new ToggleButton(secenek);
            buton.setToggleGroup(grup);
            buton.setSelected(secenek.equals(gorunum));

            buton.setOnAction(e -> {
                buton.setSelected(true);
                gorunum = secenek;
                yenile();
            });

            secenekler.getChildren().add(buton);
        }

        Button onceki = buton("‹");
        Button sonraki = buton("›");
        Button bugun = buton("Bugün");

        onceki.setOnAction(e -> tarihKaydir(-1));
        sonraki.setOnAction(e -> tarihKaydir(1));
        bugun.setOnAction(e -> tarih.setValue(LocalDate.now()));

        tarih.setOnAction(e -> yenile());

        donem.setStyle("-fx-font-size:17px;"
                + "-fx-font-weight:bold;"
                + "-fx-text-fill:" + NAVY + ";");

        HBox navigasyon = new HBox(
                10, onceki, sonraki, bugun,
                tarih, donem);

        navigasyon.setAlignment(Pos.CENTER_LEFT);

        VBox takvimPaneli = new VBox(
                15, secenekler, navigasyon, takvim);

        takvimPaneli.setPadding(new Insets(18));
        takvimPaneli.setStyle(kartStili());
        HBox.setHgrow(takvimPaneli, Priority.ALWAYS);

        detay.setPadding(new Insets(18));
        detay.setPrefWidth(285);
        detay.setMinWidth(245);
        detay.setStyle(kartStili());

        HBox icerik = new HBox(15, takvimPaneli, detay);


        root.getChildren().addAll(
                ust, profil, istatistik, icerik);

        ScrollPane scroll = new ScrollPane(root);
        scroll.setFitToWidth(true);
        scroll.setStyle("-fx-background-color:transparent;");

        Scene scene = new Scene(scroll, 1250, 800);

        scene.setOnKeyPressed(e -> {
            if (e.getCode() == javafx.scene.input.KeyCode.ESCAPE) {
                stage.close();
            }
        });

        stage.setScene(scene);
        stage.setMinWidth(950);
        stage.setMinHeight(650);

        yenile();
        stage.show();
    }

    private void tarihKaydir(int yon) {

        LocalDate secili = tarih.getValue();

        if (secili == null) return;

        tarih.setValue(switch (gorunum) {
            case "Günlük" -> secili.plusDays(yon);
            case "Aylık" -> secili.plusMonths(yon);
            default -> secili.plusWeeks(yon);
        });
    }

    private List<PersonelPaneli.TakvimRandevusu>
    randevular(LocalDate gun) {

        if (kaynak == null) return List.of();

        var liste = kaynak.apply(doktor, gun);

        if (liste == null) return List.of();

        return liste.stream()
                .sorted(Comparator.comparing(
                        PersonelPaneli.TakvimRandevusu::saat))
                .toList();
    }

    private int toplam(LocalDate baslangic, int gunSayisi) {

        int sonuc = 0;

        for (int i = 0; i < gunSayisi; i++) {
            sonuc += randevular(baslangic.plusDays(i)).size();
        }

        return sonuc;
    }

    private void yenile() {

        LocalDate secili = tarih.getValue();

        if (secili == null) return;

        LocalDate bugun = LocalDate.now();

        LocalDate hafta = bugun.with(DayOfWeek.MONDAY);
        LocalDate ay = bugun.withDayOfMonth(1);

        istatistik.getChildren().setAll(
                istatistikKarti("Bugünkü randevular",
                        randevular(bugun).size()),
                istatistikKarti("Bu haftaki randevular",
                        toplam(hafta, 7)),
                istatistikKarti("Bu ayki randevular",
                        toplam(ay, ay.lengthOfMonth())),
                istatistikKarti("Tamamlanan muayeneler",
                        doktor.getBakilanHastaSayisi())
        );

        takvim.getChildren().clear();

        switch (gorunum) {
            case "Günlük" -> saatTakvimi(secili, 1);
            case "Aylık" -> aylikTakvim(secili);
            default -> saatTakvimi(
                    secili.with(DayOfWeek.MONDAY), 7);
        }

        gunDetayi(secili);
    }

    private void saatTakvimi(LocalDate baslangic, int gunSayisi) {

        LocalDate bitis = baslangic.plusDays(gunSayisi - 1);

        donem.setText(tarihYaz(baslangic)
                + (gunSayisi > 1 ? " – " + tarihYaz(bitis) : ""));

        GridPane grid = new GridPane();
        grid.setHgap(1);
        grid.setVgap(1);
        grid.setStyle("-fx-background-color:#E2E8F0;");

        ColumnConstraints saatKolonu = new ColumnConstraints();
        saatKolonu.setPrefWidth(58);
        grid.getColumnConstraints().add(saatKolonu);

        grid.add(hucre("SAAT", "#EAF0F6"), 0, 0);

        List<List<PersonelPaneli.TakvimRandevusu>> veriler =
                new ArrayList<>();

        int ilkSaat = 8;
        int sonSaat = 18;

        for (int i = 0; i < gunSayisi; i++) {

            LocalDate gun = baslangic.plusDays(i);
            var liste = randevular(gun);
            veriler.add(liste);

            for (var r : liste) {
                ilkSaat = Math.min(ilkSaat, r.saat().getHour());
                sonSaat = Math.max(sonSaat, r.saat().getHour());
            }

            ColumnConstraints kolon = new ColumnConstraints();
            kolon.setHgrow(Priority.ALWAYS);
            kolon.setMinWidth(75);
            kolon.setPercentWidth(100.0 / (gunSayisi + 1));

            grid.getColumnConstraints().add(kolon);

            VBox gunBasligi = new VBox(5,
                    yazi(gun.format(DateTimeFormatter.ofPattern(
                            "EEE", TR)), 12, NAVY, true),
                    yazi(String.valueOf(gun.getDayOfMonth()),
                            22, NAVY, true),
                    yazi(liste.size() + " randevu",
                            10, "#64748B", false));

            gunBasligi.setAlignment(Pos.CENTER);
            gunBasligi.setPadding(new Insets(10));
            gunBasligi.setStyle("-fx-background-color:"
                    + (gun.equals(LocalDate.now())
                    ? "#E5EEF7" : "#F8FAFC") + ";");

            gunBasligi.setOnMouseClicked(e -> tarih.setValue(gun));


            grid.add(gunBasligi, i + 1, 0);
        }

        for (int saat = ilkSaat; saat <= sonSaat; saat++) {

            int satir = saat - ilkSaat + 1;

            grid.add(hucre(
                    String.format("%02d:00", saat),
                    "#F8FAFC"), 0, satir);

            for (int i = 0; i < gunSayisi; i++) {

                LocalDate gun = baslangic.plusDays(i);

                VBox alan = new VBox(4);
                alan.setPadding(new Insets(4));
                alan.setMinHeight(55);
                alan.setStyle("-fx-background-color:white;");


                for (var r : veriler.get(i)) {

                    if (r.saat().getHour() == saat) {
                        alan.getChildren().add(
                                randevuBlogu(r, gun));
                    }
                }

                grid.add(alan, i + 1, satir);
            }
        }

        takvim.getChildren().add(grid);
    }

    private void aylikTakvim(LocalDate secili) {

        LocalDate ilk = secili.withDayOfMonth(1);

        donem.setText(ilk.format(
                DateTimeFormatter.ofPattern("MMMM yyyy", TR)));

        GridPane grid = new GridPane();
        grid.setHgap(5);
        grid.setVgap(5);

        String[] gunler = {
                "Pzt", "Sal", "Çar", "Per",
                "Cum", "Cmt", "Paz"
        };

        for (int i = 0; i < 7; i++) {

            ColumnConstraints c = new ColumnConstraints();
            c.setPercentWidth(100.0 / 7);
            c.setHgrow(Priority.ALWAYS);

            grid.getColumnConstraints().add(c);
            grid.add(hucre(gunler[i], "#EAF0F6"), i, 0);
        }

        int kayma = ilk.getDayOfWeek().getValue() - 1;

        for (int i = 0; i < ilk.lengthOfMonth(); i++) {

            LocalDate gun = ilk.plusDays(i);
            int konum = i + kayma;
            int adet = randevular(gun).size();

            VBox kart = new VBox(8,
                    yazi(String.valueOf(gun.getDayOfMonth()),
                            17, NAVY, true));

            if (adet > 0) {
                kart.getChildren().add(
                        yazi(adet + " randevu", 11, "#0F766E", true));
            }

            kart.setPadding(new Insets(10));
            kart.setMinHeight(85);
            kart.setStyle("-fx-background-color:"
                    + (gun.equals(secili) ? "#E5EEF7" : "white")
                    + ";-fx-border-color:#DCE4ED;"
                    + "-fx-border-radius:7;"
                    + "-fx-background-radius:7;"
                    + "-fx-cursor:hand;");

            kart.setOnMouseClicked(e -> tarih.setValue(gun));

            grid.add(kart, konum % 7, konum / 7 + 1);
        }

        takvim.getChildren().add(grid);
    }

    private VBox randevuBlogu(
            PersonelPaneli.TakvimRandevusu r,
            LocalDate gun) {

        VBox kart = new VBox(3,
                yazi(r.saat().toString(), 11, "#0F766E", true),
                yazi(r.hastaAdi(), 11, NAVY, true));

        kart.setPadding(new Insets(7));

        kart.setStyle("-fx-background-color:#E0F2F1;"
                + "-fx-border-color:#0D9488;"
                + "-fx-border-width:0 0 0 3;"
                + "-fx-background-radius:5;"
                + "-fx-cursor:hand;");

        kart.setOnMouseClicked(e -> randevuDetayi(r, gun));

        return kart;
    }

    private void gunDetayi(LocalDate gun) {

        detay.getChildren().clear();

        detay.getChildren().addAll(
                yazi("Günlük program", 19, NAVY, true),
                yazi(tarihYaz(gun), 13, "#64748B", false),
                new Separator());

        var liste = randevular(gun);

        if (liste.isEmpty()) {
            detay.getChildren().add(
                    yazi("Bu tarihte planlanmış randevu yok.",
                            13, "#64748B", false));
        }

        for (var r : liste) {
            detay.getChildren().add(randevuBlogu(r, gun));
        }

        detay.getChildren().addAll(
                new Separator(),
                yazi("Yaklaşan randevular", 17, NAVY, true));

        int sayac = 0;

        for (int i = 0; i < 30 && sayac < 5; i++) {

            LocalDate gelecek = LocalDate.now().plusDays(i);

            for (var r : randevular(gelecek)) {

                if (sayac >= 5) break;

                if (gelecek.equals(LocalDate.now())
                        && r.saat().isBefore(LocalTime.now())) {
                    continue;
                }

                detay.getChildren().addAll(
                        yazi(tarihYaz(gelecek),
                                11, "#64748B", false),
                        randevuBlogu(r, gelecek));

                sayac++;
            }
        }

        if (sayac == 0) {
            detay.getChildren().add(
                    yazi("Yaklaşan randevu bulunmuyor.",
                            12, "#64748B", false));
        }
    }

    private void randevuDetayi(
            PersonelPaneli.TakvimRandevusu r,
            LocalDate gun) {

        detay.getChildren().setAll(
                yazi("Randevu detayları", 19, NAVY, true),
                new Separator(),
                yazi("HASTA", 11, "#64748B", true),
                yazi(r.hastaAdi(), 19, NAVY, true),
                yazi("RANDEVU TARİHİ", 11, "#64748B", true),
                yazi(tarihYaz(gun), 15, NAVY, false),
                yazi("RANDEVU SAATİ", 11, "#64748B", true),
                yazi(r.saat().toString(), 20, NAVY, true),
                yazi("AÇIKLAMA", 11, "#64748B", true),
                yazi(Objects.toString(r.aciklama(),
                                "Açıklama bulunmuyor."),
                        14, NAVY, false));

        Button geri = buton("Programa dön");

        geri.setOnAction(e -> gunDetayi(tarih.getValue()));

        detay.getChildren().add(geri);
    }

    private VBox istatistikKarti(String baslik, int deger) {

        VBox kart = new VBox(10,
                yazi(baslik, 13, "#64748B", false),
                yazi(String.valueOf(deger), 32, NAVY, true));

        kart.setPadding(new Insets(18));
        kart.setStyle(kartStili());
        kart.setMaxWidth(Double.MAX_VALUE);

        HBox.setHgrow(kart, Priority.ALWAYS);

        return kart;
    }

    private Label hucre(String metin, String renk) {

        Label label = yazi(metin, 12, NAVY, true);
        label.setAlignment(Pos.CENTER);
        label.setPadding(new Insets(10));
        label.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);
        label.setStyle(label.getStyle()
                + "-fx-background-color:" + renk + ";");

        return label;
    }

    private Label yazi(String metin, int boyut,
                       String renk, boolean kalin) {

        Label label = new Label(metin);

        label.setWrapText(true);

        label.setStyle("-fx-font-size:" + boyut + "px;"
                + "-fx-text-fill:" + renk + ";"
                + "-fx-font-weight:"
                + (kalin ? "bold" : "normal") + ";");

        return label;
    }

    private Button buton(String metin) {

        Button b = new Button(metin);

        b.setStyle("-fx-background-color:" + NAVY + ";"
                + "-fx-text-fill:white;"
                + "-fx-background-radius:7;"
                + "-fx-padding:8 14;"
                + "-fx-cursor:hand;");

        return b;
    }

    private String tarihYaz(LocalDate gun) {

        return gun.format(DateTimeFormatter.ofPattern(
                "d MMMM yyyy", TR));
    }

    private String kartStili() {

        return "-fx-background-color:white;"
                + "-fx-background-radius:12;"
                + "-fx-border-color:#E2E8F0;"
                + "-fx-border-radius:12;";
    }


}
