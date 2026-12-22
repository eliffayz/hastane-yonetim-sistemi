package org.example;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;

public class YatakYonetimiTest {

    private static int basarili = 0;

    public static void main(String[] args) throws Exception {

        Path klasor = Files.createTempDirectory("dc-medica-yatak-test");
        Path dosya = klasor.resolve("test.properties");

        try {

            Hastane hastane = new Hastane(
                    "DC MEDICA TEST", "Istanbul",
                    "02120000000", 10
            );

            hastane.hastaEkle(new Hasta(
                    "Ali", "Yilmaz", "11111111111",
                    "05000000001", "H001", 25,
                    "A+", "Test"
            ));

            kontrol(hastane.getBosYatakSayisi() == 10,
                    "Baslangic yatak kapasitesi dogru.");

            hastane.yatakAta(1, "H001");

            kontrol(hastane.getDoluYatakSayisi() == 1,
                    "Hasta yataga atandi.");

            kontrol(hastane.getYatakDurumu(1) == Hastane.YatakDurumu.DOLU,
                    "Yatak dolu durumuna gecti.");

            LocalDateTime yatis =
                    hastane.getAktifYatisZamani("H001").orElseThrow();

            hataBekle(() -> hastane.yatakAta(2, "H001"),
                    "Ayni hastaya ikinci yatak atanamadi.");

            hastane.yatakTransferEt(1, 3);

            kontrol("H001".equals(hastane.yataktakiHasta(3)),
                    "Hasta yeni yataga transfer edildi.");

            kontrol(hastane.yataktakiHasta(1) == null,
                    "Eski yatak hasta kaydindan arindirildi.");

            kontrol(hastane.getYatakDurumu(1) ==
                            Hastane.YatakDurumu.TEMIZLIKTE,
                    "Eski yatak temizlik durumuna gecti.");

            kontrol(hastane.getDoluYatakSayisi() == 1,
                    "Transferde dolu yatak sayisi korundu.");

            kontrol(yatis.equals(
                            hastane.getAktifYatisZamani("H001").orElseThrow()),
                    "Transferde yatis zamani korundu.");

            hataBekle(() -> hastane.yatakTransferEt(3, 1),
                    "Temizlikteki yataga transfer engellendi.");

            hastane.yatakDurumuDegistir(
                    4, Hastane.YatakDurumu.BAKIMDA
            );

            kontrol(hastane.getBakimYatakSayisi() == 1,
                    "Bakim sayaci dogru.");

            hataBekle(() -> hastane.yatakTransferEt(3, 4),
                    "Bakimdaki yataga transfer engellendi.");

            kontrol(hastane.getYatakGecmisi().size() == 2,
                    "Yatis ve transfer gecmisi dogru.");

            kontrol(hastane.getBosYatakSayisi() == 7,
                    "Hizmet disi yataklar bos yatak sayisina eklenmedi.");

            DosyaYonetimi yonetim = new DosyaYonetimi(dosya);

            yonetim.kaydet(hastane);

            Hastane yuklenen = yonetim.yukle();

            kontrol(yuklenen.getYatakDurumu(1) ==
                            Hastane.YatakDurumu.TEMIZLIKTE,
                    "Temizlik durumu dosyada korundu.");

            kontrol(yuklenen.getYatakDurumu(4) ==
                            Hastane.YatakDurumu.BAKIMDA,
                    "Bakim durumu dosyada korundu.");

            kontrol("H001".equals(yuklenen.yataktakiHasta(3)),
                    "Yatak atamasi dosyada korundu.");

            kontrol(yuklenen.getYatakGecmisi().size() == 2,
                    "Gecmis korundu ve sahte kayit olusturulmadi.");

            kontrol(yatis.equals(
                            yuklenen.getAktifYatisZamani("H001").orElseThrow()),
                    "Yatis zamani dosyada korundu.");

            yuklenen.yatakBosalt("H001");

            kontrol(yuklenen.getYatakDurumu(3) ==
                            Hastane.YatakDurumu.TEMIZLIKTE,
                    "Bosaltilan yatak temizlige alindi.");

            kontrol(yuklenen.getAktifYatisZamani("H001").isEmpty(),
                    "Aktif yatis sona erdi.");

            yuklenen.yatakDurumuDegistir(
                    3, Hastane.YatakDurumu.BOS
            );

            kontrol(yuklenen.getYatakDurumu(3) ==
                            Hastane.YatakDurumu.BOS,
                    "Temizlik tamamlandi ve yatak kullanima acildi.");

            System.out.println("==============================");
            System.out.println("YATAK YONETIMI TEST SONUCU");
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

    private static void hataBekle(Runnable islem, String mesaj) {

        try {
            islem.run();
        } catch (IllegalArgumentException beklenen) {
            kontrol(true, mesaj);
            return;
        }

        throw new AssertionError(mesaj);
    }
}
