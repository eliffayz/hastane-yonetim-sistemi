package org.example;

public class AcilServisTest {

    private static int basariliTest = 0;

    public static void main(String[] args) {

        AcilServis servis = new AcilServis();

        Hasta hasta1 = hastaOlustur("Test", "Bir", "H001");
        Hasta hasta2 = hastaOlustur("Test", "Iki", "H002");
        Hasta hasta3 = hastaOlustur("Test", "Uc", "H003");
        Hasta hasta4 = hastaOlustur("Test", "Dort", "H004");

        // 1. Kayit olusturma
        AcilKayit kayit1 = servis.kayitEkle(
                "AC001", hasta1, "Bas agrisi",
                AcilKayit.Oncelik.SARI);

        kontrol(kayit1.getDurum() == AcilKayit.Durum.BEKLIYOR,
                "Yeni kayit bekliyor durumunda olusmali.");

        // 2. Doktor atama
        servis.doktorAta("AC001", "DR001");

        kontrol("DR001".equals(kayit1.getDoktorNo()),
                "Doktor atamasi basarili olmali.");

        // 3. Tedavi baslatma
        servis.tedaviBaslat("AC001");

        kontrol(kayit1.getDurum() == AcilKayit.Durum.TEDAVIDE,
                "Tedavi baslatilmali.");

        // 4. Tedavi tamamlama
        servis.tedaviTamamla("AC001");

        kontrol(kayit1.getDurum() == AcilKayit.Durum.TAMAMLANDI,
                "Tedavi tamamlanmali.");

        // 5. Bekleyen kayit
        servis.kayitEkle(
                "AC002", hasta2, "Yuksek ates",
                AcilKayit.Oncelik.KIRMIZI);

        kontrol(servis.getBekleyenHastaSayisi() == 1,
                "Bekleyen hasta sayisi 1 olmali.");

        // 6. Iptal islemi
        servis.kayitEkle(
                "AC003", hasta3, "Kontrol",
                AcilKayit.Oncelik.YESIL);

        servis.kayitIptalEt("AC003");

        kontrol(servis.getIptalKayitSayisi() == 1,
                "Iptal kayit sayisi 1 olmali.");

        // 7. Aktif kayit kontrolu
        boolean aktifKayitEngellendi = false;

        try {
            servis.kayitEkle(
                    "AC004", hasta2, "Ikinci kayit",
                    AcilKayit.Oncelik.SARI);
        } catch (IllegalStateException e) {
            aktifKayitEngellendi = true;
        }

        kontrol(aktifKayitEngellendi,
                "Ayni hastaya ikinci aktif kayit engellenmeli.");

        // 8. Doktor olmadan tedavi baslatma
        AcilKayit kayit4 = servis.kayitEkle(
                "AC005", hasta4, "Bas donmesi",
                AcilKayit.Oncelik.YESIL);

        boolean doktorKontrolu = false;

        try {
            kayit4.tedaviBaslat();
        } catch (IllegalStateException e) {
            doktorKontrolu = true;
        }

        kontrol(doktorKontrolu,
                "Doktor atanmadan tedavi baslatilmamali.");

        // 9. Toplam kayit kontrolu
        kontrol(servis.getToplamKayitSayisi() == 4,
                "Toplam kayit sayisi 4 olmali.");

        // 10. Durum istatistikleri
        kontrol(servis.getTamamlananHastaSayisi() == 1,
                "Tamamlanan hasta sayisi 1 olmali.");

        kontrol(servis.getBekleyenHastaSayisi() == 2,
                "Bekleyen hasta sayisi 2 olmali.");

        kontrol(servis.getIptalKayitSayisi() == 1,
                "Iptal sayisi 1 olmali.");

        System.out.println();
        System.out.println("================================");
        System.out.println(" ACIL SERVIS TEST SONUCLARI");
        System.out.println("================================");
        System.out.println("Basarili test: " + basariliTest);
        System.out.println("Basarisiz test: 0");
        System.out.println("================================");
        System.out.println("ACIL SERVIS TESTLERI TAMAMLANDI.");
    }

    private static Hasta hastaOlustur(
            String ad, String soyad, String no) {

        return new Hasta(
                ad,
                soyad,
                "11111111111",
                "05000000000",
                no,
                30,
                "A+",
                "Test verisi"
        );
    }

    private static void kontrol(boolean sonuc, String mesaj) {

        if (!sonuc) {
            throw new AssertionError(mesaj);
        }

        basariliTest++;
        System.out.println("BASARILI: " + mesaj);
    }
}
