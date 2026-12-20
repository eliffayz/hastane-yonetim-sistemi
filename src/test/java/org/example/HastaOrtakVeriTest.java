package org.example;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.Map;

public class HastaOrtakVeriTest {
    private static void kontrol(boolean sonuc, String metin) {
        if (!sonuc) throw new AssertionError(metin);
        System.out.println("OK: " + metin);
    }
    public static void main(String[] args) throws Exception {
        Path klasor = Files.createTempDirectory("dc-ortak-hasta-test");
        Path dosya = klasor.resolve("hastane.properties");
        try {
            Hastane h = new Hastane("TEST", "", "", 200);
            Hasta a = new Hasta("Demo", "Hasta", "12345678901", "05000000000",
                    "HM-10440", 25, "A+", "Test", LocalDateTime.now());
            h.hastaEkle(a);
            kontrol(h.hastaAra("HM-10440") == a, "Ortak hasta nesnesi");
            try {
                h.hastaEkle(new Hasta("Diger", "Hasta", "12345678901", "", "AC-1", 20, "A+", ""));
                throw new AssertionError("Ayni kimlige ikinci kayit kabul edildi");
            } catch (IllegalArgumentException beklenen) {
                System.out.println("OK: Ayni kimlige ikinci kayit engellendi");
            }
            try {
                h.hastaEkle(new Hasta("Diger", "Hasta", "22222222222", "", "hm-10440", 20, "A+", ""));
                throw new AssertionError("Ayni hasta numarasi kabul edildi");
            } catch (IllegalArgumentException beklenen) {
                System.out.println("OK: Ayni hasta numarasi engellendi");
            }
            h.hastaEkle(new Hasta("Acil", "Hasta", "22222222222", "", "AC-2", 21, "B+", ""));
            a.setHastaYonetimBilgileri(Map.of("ucret", "0", "doktor", "Dr. Demo",
                    "randevuTarihi", "2027-01-02", "randevuSaati", "10:00",
                    "tedaviSayisi", "1", "tedavi.0.islem", "Demo muayene",
                    "alerji", "Demo notu"));
            a.setTelefon("05000000001");
            h.setHastaYonetimAktarildi(true);
            DosyaYonetimi d = new DosyaYonetimi(dosya);
            d.kaydet(h);
            Hastane y = d.yukle();
            kontrol(y.getToplamHastaSayisi() == 2, "Acil ve poliklinik hastalari ayni dosyada");
            kontrol(y.hastaAra("HM-10440").getHastaYonetimBilgileri().equals(a.getHastaYonetimBilgileri()),
                    "Randevu, ödeme ve tedavi alanları kalıcı");
            kontrol(y.hastaAra("HM-10440").getTelefon().equals("05000000001"), "Hasta guncelleme");
            kontrol(y.isHastaYonetimAktarildi(), "Aktarim isareti kalici");
            kontrol(y.hastaSil("AC-2") && y.hastaAra("AC-2") == null, "Ortak hasta silme");
            d.kaydet(y);
            kontrol(d.yukle().getToplamHastaSayisi() == 1, "Silme kalici");
            System.out.println("ORTAK HASTA VERI TESTLERI BASARILI");
        } finally {
            Files.deleteIfExists(dosya);
            Files.deleteIfExists(klasor);
        }
    }
}
