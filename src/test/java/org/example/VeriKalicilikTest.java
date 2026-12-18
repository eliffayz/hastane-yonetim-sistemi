package org.example;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;

public class VeriKalicilikTest {

    private static int basarili = 0;

    public static void main(String[] args) throws Exception {

        Path klasor = Files.createTempDirectory("dc-medica-test");
        Path dosya = klasor.resolve("test.properties");

        try {
            Hastane hastane = new Hastane(
                    "DC MEDICA TEST",
                    "Istanbul",
                    "02120000000",
                    200
            );

            LocalDateTime testTarihi =
                    LocalDateTime.of(2026, 12, 10, 14, 30);

            hastane.hastaEkle(new Hasta(
                    "Ali", "Yilmaz", "11111111111",
                    "05000000001", "H001", 20, "A+", "Kontrol",
                    testTarihi
            ));

            hastane.hastaEkle(new Hasta(
                    "Ayse", "Demir", "22222222222",
                    "05000000002", "H002", 40, "B+", "Kontrol"
            ));

            hastane.hastaEkle(new Hasta(
                    "Mehmet", "Kaya", "33333333333",
                    "05000000003", "H003", 60, "0+", "Kontrol"
            ));

            kontrol(hastane.getToplamHastaSayisi() == 3,
                    "Uc hasta basariyla eklendi.");

            DosyaYonetimi yonetim = new DosyaYonetimi(dosya);

            yonetim.kaydet(hastane);

            kontrol(Files.exists(dosya),
                    "Hasta verileri dosyaya kaydedildi.");

            Hastane yuklenen = yonetim.yukle();

            kontrol(yuklenen.getToplamHastaSayisi() == 3,
                    "Uc hasta dosyadan geri yuklendi.");

            kontrol(yuklenen.getHastalar().get(0)
                            .getAd().equals("Ali"),
                    "Ilk hastanin adi korundu.");

            kontrol(yuklenen.getHastalar().get(0)
                            .getKayitTarihi().equals(testTarihi),
                    "Hasta kayit tarihi dosyada korundu.");

            kontrol(yuklenen.getHastalar().get(1)
                            .getYas() == 40,
                    "Ikinci hastanin yasi korundu.");

            kontrol(yuklenen.getHastalar().get(2)
                            .getKanGrubu().equals("0+"),
                    "Ucuncu hastanin kan grubu korundu.");

            double ortalama = yuklenen.getHastalar()
                    .stream()
                    .mapToInt(Hasta::getYas)
                    .average()
                    .orElse(0);

            kontrol(ortalama == 40,
                    "Ortalama yas dogru hesaplandi.");

            kontrol(yuklenen.getHastaneAdi()
                            .equals("DC MEDICA TEST"),
                    "Hastane bilgileri korundu.");

            System.out.println("\n==============================");
            System.out.println(" VERI KALICILIK TEST SONUCU");
            System.out.println("==============================");
            System.out.println("Basarili: " + basarili);
            System.out.println("Basarisiz: 0");
            System.out.println("==============================");

        } finally {
            Files.deleteIfExists(dosya);
            Files.deleteIfExists(klasor);
        }
    }

    private static void kontrol(boolean sonuc, String mesaj) {
        if (!sonuc) {
            throw new AssertionError(mesaj);
        }

        basarili++;
        System.out.println("BASARILI: " + mesaj);
    }
}
