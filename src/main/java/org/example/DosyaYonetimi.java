package org.example;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Objects;
import java.util.Properties;

public class DosyaYonetimi {

    private final Path dosyaYolu;

    // Varsayilan constructor
    public DosyaYonetimi() {
        this(Path.of("data", "hastane.properties"));
    }

    // Parametreli constructor
    public DosyaYonetimi(Path dosyaYolu) {
        this.dosyaYolu = dosyaYolu.toAbsolutePath();
    }

    public Path getDosyaYolu() {
        return dosyaYolu;
    }

    // Verileri dosyaya kaydetme
    public void kaydet(Hastane hastane) throws IOException {

        Objects.requireNonNull(hastane, "Hastane bos olamaz!");

        Properties veriler = new Properties();

        veriler.setProperty("surum", "1");
        veriler.setProperty("hastaYonetimAktarildi",
                Boolean.toString(hastane.isHastaYonetimAktarildi()));

        veriler.setProperty(
                "hastaneAdi", hastane.getHastaneAdi());

        veriler.setProperty(
                "adres", Objects.toString(hastane.getAdres(), ""));

        veriler.setProperty(
                "telefon", Objects.toString(hastane.getTelefon(), ""));

        veriler.setProperty(
                "yatakKapasitesi",
                String.valueOf(hastane.getYatakKapasitesi()));

        List<Hasta> hastalar = hastane.getHastalar();

        veriler.setProperty(
                "hastaSayisi", String.valueOf(hastalar.size()));

        // Hasta bilgilerini kaydet
        for (int i = 0; i < hastalar.size(); i++) {

            Hasta hasta = hastalar.get(i);

            String anahtar = "hasta." + i + ".";

            veriler.setProperty(anahtar + "ad",
                    Objects.toString(hasta.getAd(), ""));

            veriler.setProperty(anahtar + "soyad",
                    Objects.toString(hasta.getSoyad(), ""));

            veriler.setProperty(anahtar + "tcNo",
                    Objects.toString(hasta.getTcNo(), ""));

            veriler.setProperty(anahtar + "telefon",
                    Objects.toString(hasta.getTelefon(), ""));

            veriler.setProperty(anahtar + "hastaNo",
                    Objects.toString(hasta.getHastaNo(), ""));

            veriler.setProperty(anahtar + "yas",
                    String.valueOf(hasta.getYas()));

            veriler.setProperty(anahtar + "kanGrubu",
                    Objects.toString(hasta.getKanGrubu(), ""));

            veriler.setProperty(anahtar + "hastalik",
                    Objects.toString(hasta.getHastalikBilgisi(), ""));

            veriler.setProperty(anahtar + "kayitTarihi",
                    hasta.getKayitTarihi().toString());

            // Ek alanlar eski dosya biçimiyle geriye uyumlu bir ön ek kullanır.
            hasta.getHastaYonetimBilgileri().forEach((k, v) ->
                    veriler.setProperty(anahtar + "yonetim." + k, v));
        }

// Yatak kayıtlarını dosyaya kaydet
        for (int i = 1; i <= hastane.getYatakKapasitesi(); i++) {

            String hastaNo = hastane.yataktakiHasta(i);

            if (hastaNo != null) {
                veriler.setProperty("yatak." + i, hastaNo);
            }
        }

        List<Hastane.YatakIslem> gecmis =
                hastane.getYatakGecmisi();

        veriler.setProperty(
                "yatakGecmisiSayisi",
                String.valueOf(gecmis.size())
        );

        for (int i = 0; i < gecmis.size(); i++) {

            Hastane.YatakIslem islem = gecmis.get(i);
            String a = "yatakGecmisi." + i + ".";

            veriler.setProperty(a + "zaman", islem.zaman().toString());
            veriler.setProperty(a + "tur", islem.tur().name());
            veriler.setProperty(a + "hastaNo", islem.hastaNo());
            veriler.setProperty(a + "hastaAdi", islem.hastaAdi());
            veriler.setProperty(a + "eskiYatak",
                    String.valueOf(islem.eskiYatak()));
            veriler.setProperty(a + "yeniYatak",
                    String.valueOf(islem.yeniYatak()));
        }

        for (int i = 1; i <= hastane.getYatakKapasitesi(); i++) {

            Hastane.YatakDurumu durum =
                    hastane.getYatakDurumu(i);

            if (durum == Hastane.YatakDurumu.TEMIZLIKTE
                    || durum == Hastane.YatakDurumu.BAKIMDA) {

                veriler.setProperty(
                        "yatakDurum." + i, durum.name()
                );
            }
        }

        Files.createDirectories(dosyaYolu.getParent());

        // Kayit sirasinda veri kaybini engellemek icin
        // once gecici dosyaya yazilir.
        Path geciciDosya = Files.createTempFile(
                dosyaYolu.getParent(), "hastane-", ".tmp");

        try {

            try (Writer writer = Files.newBufferedWriter(
                    geciciDosya, StandardCharsets.UTF_8)) {

                veriler.store(writer, "DC MEDICA Hastane Kayitlari");
            }

            Files.move(geciciDosya, dosyaYolu,
                    StandardCopyOption.REPLACE_EXISTING);

        } finally {
            Files.deleteIfExists(geciciDosya);
        }

        System.out.println("Veriler basariyla kaydedildi.");
    }

    // Dosyadan verileri yukleme
    public Hastane yukle() throws IOException {

        Properties veriler = new Properties();

        try (Reader reader = Files.newBufferedReader(
                dosyaYolu, StandardCharsets.UTF_8)) {

            veriler.load(reader);

            if (!"1".equals(veriler.getProperty("surum"))) {
                throw new IOException("Desteklenmeyen dosya surumu!");
            }

            Hastane hastane = new Hastane(
                    gerekliAlan(veriler, "hastaneAdi"),
                    gerekliAlan(veriler, "adres"),
                    gerekliAlan(veriler, "telefon"),
                    Integer.parseInt(
                            gerekliAlan(veriler, "yatakKapasitesi"))
            );

            hastane.setHastaYonetimAktarildi(Boolean.parseBoolean(
                    veriler.getProperty("hastaYonetimAktarildi", "false")));

            int hastaSayisi = Integer.parseInt(
                    gerekliAlan(veriler, "hastaSayisi"));

            if (hastaSayisi < 0) {
                throw new IOException("Gecersiz hasta sayisi!");
            }

            for (int i = 0; i < hastaSayisi; i++) {

                String anahtar = "hasta." + i + ".";

                Hasta hasta = new Hasta(
                        gerekliAlan(veriler, anahtar + "ad"),
                        gerekliAlan(veriler, anahtar + "soyad"),
                        gerekliAlan(veriler, anahtar + "tcNo"),
                        gerekliAlan(veriler, anahtar + "telefon"),
                        gerekliAlan(veriler, anahtar + "hastaNo"),
                        Integer.parseInt(
                                gerekliAlan(veriler, anahtar + "yas")),
                        gerekliAlan(veriler, anahtar + "kanGrubu"),
                        gerekliAlan(veriler, anahtar + "hastalik"),
                        LocalDateTime.parse(
                                veriler.getProperty(
                                        anahtar + "kayitTarihi",
                                        LocalDateTime.now().toString()
                                )
                        )
                );

                java.util.Map<String, String> ekBilgiler = new java.util.LinkedHashMap<>();
                String onEk = anahtar + "yonetim.";
                for (String anahtarAdi : veriler.stringPropertyNames()) {
                    if (anahtarAdi.startsWith(onEk)) {
                        ekBilgiler.put(anahtarAdi.substring(onEk.length()),
                                veriler.getProperty(anahtarAdi));
                    }
                }
                hasta.setHastaYonetimBilgileri(ekBilgiler);
                hastane.hastaEkle(hasta);
            }
            // Yatak kayıtlarını dosyadan geri yükle
            for (int i = 1; i <= hastane.getYatakKapasitesi(); i++) {

                String hastaNo = veriler.getProperty("yatak." + i);

                if (hastaNo != null) {
                    hastane.yatakAta(i, hastaNo);
                }
            }


            for (int i = 1; i <= hastane.getYatakKapasitesi(); i++) {

                String durum = veriler.getProperty("yatakDurum." + i);

                if (durum != null) {
                    hastane.yatakDurumuDegistir(
                            i, Hastane.YatakDurumu.valueOf(durum)
                    );
                }
            }

            int gecmisSayisi = Integer.parseInt(
                    veriler.getProperty("yatakGecmisiSayisi", "0")
            );

            if (gecmisSayisi < 0) {
                throw new IOException("Geçersiz yatak geçmişi sayısı!");
            }

            List<Hastane.YatakIslem> gecmis =
                    new java.util.ArrayList<>();

            for (int i = 0; i < gecmisSayisi; i++) {

                String a = "yatakGecmisi." + i + ".";

                gecmis.add(new Hastane.YatakIslem(
                        LocalDateTime.parse(
                                gerekliAlan(veriler, a + "zaman")),
                        Hastane.YatakIslemTuru.valueOf(
                                gerekliAlan(veriler, a + "tur")),
                        gerekliAlan(veriler, a + "hastaNo"),
                        gerekliAlan(veriler, a + "hastaAdi"),
                        Integer.parseInt(
                                gerekliAlan(veriler, a + "eskiYatak")),
                        Integer.parseInt(
                                gerekliAlan(veriler, a + "yeniYatak"))
                ));
            }

            hastane.yatakGecmisiniYukle(gecmis);

            System.out.println("Veriler basariyla yuklendi.");

            return hastane;

        } catch (IllegalArgumentException | java.time.DateTimeException e) {

            throw new IOException(
                    "Dosyada gecersiz veri bulunuyor!", e);
        }
    }

    // Zorunlu alan kontrolu
    private String gerekliAlan(Properties veriler,
                               String anahtar) throws IOException {

        String deger = veriler.getProperty(anahtar);

        if (deger == null) {
            throw new IOException("Eksik alan: " + anahtar);
        }

        return deger;
    }

    // Yedek olusturma
    public Path yedekOlustur() throws IOException {

        if (!Files.exists(dosyaYolu)) {
            throw new IOException("Yedeklenecek dosya bulunamadi!");
        }

        Path yedekKlasoru = dosyaYolu.getParent()
                .resolve("yedekler");

        Files.createDirectories(yedekKlasoru);

        String tarih = LocalDateTime.now().format(
                DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm-ss-SSS"));

        Path yedekDosyasi = yedekKlasoru.resolve(
                "hastane_" + tarih + ".properties");

        Files.copy(dosyaYolu, yedekDosyasi);

        System.out.println("Yedek basariyla olusturuldu.");

        return yedekDosyasi;
    }

    // Dosyanin var olup olmadigini kontrol etme
    public boolean dosyaVarMi() {
        return Files.exists(dosyaYolu);
    }
}