package org.example;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.List;
import java.util.Properties;

public class AcilServisDosyaYonetimi {

    private final Path dosyaYolu =
            Path.of("data", "acil-servis.properties").toAbsolutePath();

    public void kaydet(AcilServis servis) throws IOException {

        Properties veriler = new Properties();
        veriler.setProperty("baslangicTamamlandi", String.valueOf(servis.baslangicTamamlandi()));

        List<AcilKayit> kayitlar = servis.getKayitlar();

        veriler.setProperty("kayitSayisi",
                String.valueOf(kayitlar.size()));

        for (int i = 0; i < kayitlar.size(); i++) {

            AcilKayit kayit = kayitlar.get(i);
            String anahtar = "kayit." + i + ".";

            veriler.setProperty(anahtar + "kayitNo",
                    kayit.getKayitNo());

            veriler.setProperty(anahtar + "hastaNo",
                    kayit.getHasta().getHastaNo());

            veriler.setProperty(anahtar + "sikayet",
                    kayit.getSikayet());

            veriler.setProperty(anahtar + "oncelik",
                    kayit.getOncelik().name());

            veriler.setProperty(anahtar + "durum",
                    kayit.getDurum().name());

            veriler.setProperty(anahtar + "doktorNo",
                    kayit.getDoktorNo() == null
                            ? "" : kayit.getDoktorNo());

            veriler.setProperty(anahtar + "sorumluDoktorNo", java.util.Objects.toString(kayit.getSorumluDoktorNo(), ""));
            veriler.setProperty(anahtar + "cikisSonucu", java.util.Objects.toString(kayit.getCikisSonucu(), ""));
            veriler.setProperty(anahtar + "sevkHedefi", java.util.Objects.toString(kayit.getSevkHedefi(), ""));
            veriler.setProperty(anahtar + "sevkDoktorNo", java.util.Objects.toString(kayit.getSevkDoktorNo(), ""));
            veriler.setProperty(anahtar + "sevkDoktorAdi", java.util.Objects.toString(kayit.getSevkDoktorAdi(), ""));
            veriler.setProperty(anahtar + "sevkZamani", java.util.Objects.toString(kayit.getSevkZamani(), ""));
            veriler.setProperty(anahtar + "gecmis", String.join("\n", kayit.getIslemGecmisi()));
            veriler.setProperty(anahtar + "kayitZamani",
                    kayit.getKayitZamani().toString());
        }

        Files.createDirectories(dosyaYolu.getParent());

        try (Writer writer = Files.newBufferedWriter(
                dosyaYolu, StandardCharsets.UTF_8)) {

            veriler.store(writer, "DC MEDICA Acil Servis Kayitlari");
        }

        System.out.println("Acil servis verileri kaydedildi.");
    }

    private static String bosIseNull(Properties p, String key) {
        String s = p.getProperty(key, ""); return s.isBlank() ? null : s;
    }

    public void yukle(AcilServis servis, Hastane hastane)
            throws IOException {

        if (!Files.exists(dosyaYolu)) {
            return;
        }

        Properties veriler = new Properties();

        try (Reader reader = Files.newBufferedReader(
                dosyaYolu, StandardCharsets.UTF_8)) {

            veriler.load(reader);
        }

        try {
            int sayi = Integer.parseInt(
                    veriler.getProperty("kayitSayisi", "0"));

            List<AcilKayit> yuklenen = new java.util.ArrayList<>();
            for (int i = 0; i < sayi; i++) {

                String anahtar = "kayit." + i + ".";

                Hasta hasta = hastane.hastaAra(
                        veriler.getProperty(anahtar + "hastaNo"));

                if (hasta == null) {
                    throw new IOException(
                            "Acil kaydin hastasi bulunamadi: "
                                    + anahtar);
                }

                AcilKayit kayit = new AcilKayit(
                        veriler.getProperty(anahtar + "kayitNo"),
                        hasta,
                        veriler.getProperty(anahtar + "sikayet"),
                        AcilKayit.Oncelik.valueOf(
                                veriler.getProperty(anahtar + "oncelik")),
                        java.time.LocalDateTime.parse(
                                veriler.getProperty(anahtar + "kayitZamani"))
                );


                String doktor = veriler.getProperty(
                        anahtar + "doktorNo", "");

                AcilKayit.Durum durum = AcilKayit.Durum.valueOf(
                        veriler.getProperty(anahtar + "durum"));

                if (!doktor.isBlank()) {
                    kayit.doktorAta(doktor);
                }

                if (durum == AcilKayit.Durum.TEDAVIDE
                        || durum == AcilKayit.Durum.TAMAMLANDI) {
                    kayit.tedaviBaslat();
                }

                if (durum == AcilKayit.Durum.TAMAMLANDI) {
                    kayit.tedaviTamamla();
                }

                if (durum == AcilKayit.Durum.IPTAL) {
                    kayit.kayitIptalEt();
                }
                String cikis = veriler.getProperty(anahtar + "cikisSonucu", "");
                if ("TABURCU".equals(cikis)) kayit.taburcuEt();
                else if ("SEVK".equals(cikis)) kayit.sevkEt(veriler.getProperty(anahtar + "sevkHedefi", ""));
                String zaman = veriler.getProperty(anahtar + "sevkZamani", "");
                String gecmis = veriler.getProperty(anahtar + "gecmis", "");
                kayit.cikisBilgileriniYukle(cikis.isBlank() ? null : cikis,
                        bosIseNull(veriler, anahtar + "sevkHedefi"),
                        bosIseNull(veriler, anahtar + "sevkDoktorNo"),
                        bosIseNull(veriler, anahtar + "sevkDoktorAdi"),
                        zaman.isBlank() ? null : java.time.LocalDateTime.parse(zaman),
                        gecmis.isBlank() ? List.of() : List.of(gecmis.split("\n")));
                if (veriler.containsKey(anahtar + "sorumluDoktorNo"))
                    kayit.sorumluDoktorYukle(bosIseNull(veriler, anahtar + "sorumluDoktorNo"));
                yuklenen.add(kayit);
            }
            servis.kayitlariDosyadanEkle(yuklenen);

            if (Boolean.parseBoolean(veriler.getProperty("baslangicTamamlandi", "false")))
                servis.baslangicTamamlandiIsaretle();
            System.out.println("Acil servis verileri yuklendi.");

        } catch (IllegalArgumentException
                 | IllegalStateException e) {

            throw new IOException(
                    "Acil servis dosyasinda gecersiz veri var.", e);
        }
    }
}
