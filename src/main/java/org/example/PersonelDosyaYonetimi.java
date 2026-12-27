package org.example;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

/**
 * DC MEDICA öğrenci projesi: doktor/personel kadrosunu yerel dosyada saklar.
 * Hasta kayıtları ve randevular kendi modüllerinde tutulur.
 */
public final class PersonelDosyaYonetimi {
    public record Kayit(Personel personel, String fotograf) {}

    private final Path dizin;
    private final Path dosya;
    private static final String KADRO_SURUMU = "1";

    public PersonelDosyaYonetimi() {
        this(Path.of(System.getProperty("user.home"), ".dcmedica", "personel"));
    }

    // Testlerde farklı bir geçici klasör kullanılabilir.
    PersonelDosyaYonetimi(Path dizin) {
        this.dizin = dizin.toAbsolutePath().normalize();
        this.dosya = this.dizin.resolve("personel.properties");
    }

    public Optional<List<Kayit>> yukle() throws IOException {
        // Boş kayıt listesi ile henüz hiç dosya oluşturulmamış olması farklıdır.
        if (Files.notExists(dosya)) return Optional.empty();
        Properties veri = new Properties();
        try (Reader r = Files.newBufferedReader(dosya, StandardCharsets.UTF_8)) {
            veri.load(r);
        }
        try {
            if (!"1".equals(zorunlu(veri, "surum")))
                throw new IllegalArgumentException("Desteklenmeyen dosya sürümü.");
            int sayi = Integer.parseInt(zorunlu(veri, "sayi"));
            if (sayi < 0 || sayi > 10000) throw new IllegalArgumentException("Geçersiz kayıt sayısı.");
            List<Kayit> sonuc = new ArrayList<>();
            Set<String> siciller = new HashSet<>();
            for (int i = 0; i < sayi; i++) {
                String k = "kayit." + i + ".";
                String ad = zorunlu(veri, k + "ad");
                String soyad = zorunlu(veri, k + "soyad");
                String tc = zorunlu(veri, k + "tc");
                String telefon = zorunlu(veri, k + "telefon");
                String no = zorunlu(veri, k + "no");
                String dep = zorunlu(veri, k + "departman");
                String vardiya = zorunlu(veri, k + "vardiya");
                double maas = Double.parseDouble(zorunlu(veri, k + "maas"));
                if (no.isBlank() || !siciller.add(no.toLowerCase(Locale.ROOT))
                        || !Double.isFinite(maas) || maas < 0)
                    throw new IllegalArgumentException("Geçersiz veya tekrarlanan personel kaydı.");
                Personel p;
                switch (zorunlu(veri, k + "tur")) {
                    case "doktor" -> {
                        Doktor d = new Doktor(ad, soyad, tc, telefon, no, dep, vardiya, maas,
                                zorunlu(veri, k + "uzmanlik"), zorunlu(veri, k + "diploma"),
                                Integer.parseInt(zorunlu(veri, k + "deneyim")));
                        d.setUnvan(zorunlu(veri, k + "unvan"));
                        d.setEposta(zorunlu(veri, k + "eposta"));
                        d.setPoliklinik(zorunlu(veri, k + "poliklinik"));
                        d.setOda(zorunlu(veri, k + "oda"));
                        d.setOrnekProfilNo(Integer.parseInt(zorunlu(veri, k + "ornekProfilNo")));
                        d.kayitliMuayeneSayisiniYukle(Integer.parseInt(zorunlu(veri, k + "muayene")));
                        p = d;
                    }
                    case "personel" -> p = new Personel(ad, soyad, tc, telefon, no, dep, vardiya, maas);
                    default -> throw new IllegalArgumentException("Bilinmeyen personel türü.");
                }
                String musait = zorunlu(veri, k + "musait");
                if (!musait.equals("true") && !musait.equals("false"))
                    throw new IllegalArgumentException("Geçersiz müsaitlik değeri.");
                p.setMusait(Boolean.parseBoolean(musait));
                sonuc.add(new Kayit(p, zorunlu(veri, k + "fotograf")));
            }
            // Eski kadro verilerine yeni Acil Tip guncellemesini uygula.
            if ("0".equals(veri.getProperty("kadroSurumu", "0"))) {

                for (Kayit kayit : sonuc) {

                    if (kayit.personel() instanceof Doktor doktor) {

                        String no = doktor.getPersonelNo();

                        if ("D029".equals(no) || "D035".equals(no)) {

                            doktor.setUzmanlikAlani("Acil Tıp");
                            doktor.setDepartman("Acil Servis");
                        }
                    }
                }

                kaydet(sonuc);
            }
            return Optional.of(sonuc);
        } catch (RuntimeException ex) {
            throw new IOException("Personel verileri okunamadı: " + ex.getMessage(), ex);
        }
    }

    public void kaydet(List<Kayit> kayitlar) throws IOException {
        Properties veri = new Properties();
        veri.setProperty("surum", "1");
        veri.setProperty("kadroSurumu", KADRO_SURUMU);
        veri.setProperty("sayi", Integer.toString(kayitlar.size()));
        for (int i = 0; i < kayitlar.size(); i++) {
            Kayit kayit = kayitlar.get(i);
            Personel p = kayit.personel();
            String k = "kayit." + i + ".";
            veri.setProperty(k + "tur", p instanceof Doktor ? "doktor" : "personel");
            yaz(veri, k + "ad", p.getAd());
            yaz(veri, k + "soyad", p.getSoyad());
            yaz(veri, k + "tc", p.getTcNo());
            yaz(veri, k + "telefon", p.getTelefon());
            yaz(veri, k + "no", p.getPersonelNo());
            yaz(veri, k + "departman", p.getDepartman());
            yaz(veri, k + "vardiya", p.getVardiya());
            yaz(veri, k + "maas", p.getMaas());
            // Aktif muayenenin hasta ilişkisi ayrı modüle aittir.
            // Geçici muayene kilidi yeniden başlatmada kalıcı meşguliyete dönüşmez.
            boolean musait = p instanceof Doktor d ? d.kayitliMusaitlik() : p.isMusait();
            yaz(veri, k + "musait", musait);
            yaz(veri, k + "fotograf", kayit.fotograf());
            if (p instanceof Doktor d) {
                yaz(veri, k + "uzmanlik", d.getUzmanlikAlani());
                yaz(veri, k + "diploma", d.getDiplomaNo());
                yaz(veri, k + "deneyim", d.getDeneyimYili());
                yaz(veri, k + "unvan", d.getUnvan());
                yaz(veri, k + "eposta", d.getEposta());
                yaz(veri, k + "poliklinik", d.getPoliklinik());
                yaz(veri, k + "oda", d.getOda());
                yaz(veri, k + "ornekProfilNo", d.getOrnekProfilNo());
                yaz(veri, k + "muayene", d.getYerelMuayeneSayisi());
            }
        }
        Files.createDirectories(dizin);
        Path gecici = Files.createTempFile(dizin, "personel-", ".tmp");
        try {
            try (Writer w = Files.newBufferedWriter(gecici, StandardCharsets.UTF_8)) {
                veri.store(w, "DC MEDICA - yerel personel kayitlari");
            }
            try {
                Files.move(gecici, dosya, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException ex) {
                Files.move(gecici, dosya, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(gecici);
        }
    }

    // Kullanıcının seçtiği fotoğrafı uygulama verilerine kopyalar.
    // Kaynak fotoğraf sonradan taşınsa da profil fotoğrafı korunur.
    public String fotografKopyala(Path kaynak) throws IOException {
        String isim = kaynak.getFileName().toString().toLowerCase(Locale.ROOT);
        String uzanti = isim.endsWith(".png") ? ".png" : ".jpg";
        Path klasor = dizin.resolve("fotograflar");
        Files.createDirectories(klasor);
        String hedef = UUID.randomUUID() + uzanti;
        Files.copy(kaynak, klasor.resolve(hedef));
        return "yerel:" + hedef;
    }

    public Optional<Path> yerelFotograf(String referans) {
        if (referans == null || !referans.startsWith("yerel:")) return Optional.empty();
        String ad = referans.substring("yerel:".length());
        if (!ad.matches("[a-f0-9-]{36}\\.(jpg|png)")) return Optional.empty();
        return Optional.of(dizin.resolve("fotograflar").resolve(ad));
    }

    private static void yaz(Properties veri, String anahtar, Object deger) {
        veri.setProperty(anahtar, Objects.toString(deger, ""));
    }

    private static String zorunlu(Properties veri, String anahtar) {
        String deger = veri.getProperty(anahtar);
        if (deger == null) throw new IllegalArgumentException("Eksik alan: " + anahtar);
        return deger;
    }
}
