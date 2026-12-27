package org.example;

import java.time.LocalDate;
import java.time.LocalDateTime;

public class DemoVeriOlusturucu {

    private DemoVeriOlusturucu() {
    }

    public static void olustur(Hastane hastane, AcilServis acilServis) {

        // Demo verileri daha önce oluşturulmuşsa tekrar ekleme.
        if (hastane.hastaAra("DEMO-H001") != null) {
            System.out.println("Demo verileri zaten mevcut.");
            return;
        }

        LocalDate bugun = LocalDate.now();

        Hasta[] hastalar = {
            hasta("Ali", "Yilmaz", "DEMO-H001", 24, "A+", bugun.minusDays(1)),
            hasta("Ayse", "Demir", "DEMO-H002", 35, "0+", bugun.minusDays(2)),
            hasta("Mehmet", "Kaya", "DEMO-H003", 52, "B+", bugun.minusDays(3)),
            hasta("Zeynep", "Arslan", "DEMO-H004", 17, "AB+", bugun.minusDays(5)),
            hasta("Can", "Yildiz", "DEMO-H005", 68, "A-", bugun.minusDays(8)),
            hasta("Elif", "Celik", "DEMO-H006", 42, "0-", bugun.minusDays(10)),
            hasta("Mert", "Aydin", "DEMO-H007", 29, "B-", bugun.minusDays(12)),
            hasta("Ece", "Sahin", "DEMO-H008", 15, "A+", bugun.minusDays(15)),
            hasta("Deniz", "Koc", "DEMO-H009", 73, "AB-", bugun.minusDays(20)),
            hasta("Emre", "Ozdemir", "DEMO-H010", 46, "0+", bugun.minusDays(25)),
            hasta("Selin", "Kurt", "DEMO-H011", 31, "B+", bugun.minusDays(30)),
            hasta("Burak", "Acar", "DEMO-H012", 56, "A-", bugun.minusDays(35))
        };

        for (Hasta hasta : hastalar) {
            hastane.hastaEkle(hasta);
        }

        acilKayitOlustur(acilServis, "DEMO-A001",
                hastalar[0], "Yuksek ates ve bas agrisi",
                AcilKayit.Oncelik.SARI, bugun.minusDays(1), 0);

        acilKayitOlustur(acilServis, "DEMO-A002",
                hastalar[1], "Gogus agrisi",
                AcilKayit.Oncelik.KIRMIZI, bugun.minusDays(1), 1);

        acilKayitOlustur(acilServis, "DEMO-A003",
                hastalar[2], "Kol yaralanmasi",
                AcilKayit.Oncelik.SARI, bugun.minusDays(2), 2);

        acilKayitOlustur(acilServis, "DEMO-A004",
                hastalar[3], "Bas donmesi",
                AcilKayit.Oncelik.YESIL, bugun.minusDays(3), 3);

        acilKayitOlustur(acilServis, "DEMO-A005",
                hastalar[4], "Dusme sonucu yaralanma",
                AcilKayit.Oncelik.SARI, bugun.minusDays(4), 4);

        acilKayitOlustur(acilServis, "DEMO-A006",
                hastalar[5], "Nefes darligi",
                AcilKayit.Oncelik.KIRMIZI, bugun.minusDays(5), 5);

        System.out.println("12 demo hasta ve 6 acil kayit olusturuldu.");
    }
    private static Hasta hasta(String ad, String soyad, String no,
                               int yas, String kan, LocalDate tarih) {

        String tcNo = "00000800" + no.substring(no.length() - 3);

        return new Hasta(
                ad, soyad, tcNo, "05000000000",
                no, yas, kan, "Acil servis başvurusu",
                tarih.atTime(10, 0)
        );
    }


    private static void acilKayitOlustur(
            AcilServis servis, String no, Hasta hasta,
            String sikayet, AcilKayit.Oncelik oncelik,
            LocalDate tarih, int durum) {

        AcilKayit kayit = new AcilKayit(
                no, hasta, sikayet, oncelik,
                tarih.atTime(11, 0)
        );

        servis.kayitEkle(kayit);

        // Iptal edilecek kayit bekleme durumunda kalmalidir.
        if (durum == 3) {
            servis.kayitIptalEt(no);
            return;
        }

        // Diger kayitlara doktor atanir ve tedavi baslatilir.
        if (durum == 1 || durum == 2 || durum == 4) {
            servis.doktorAta(no, "DR-DEMO-00" + durum);
            servis.tedaviBaslat(no);
        }

        // Tamamlanacak kayitlarin tedavisi bitirilir.
        if (durum == 2 || durum == 4) {
            servis.tedaviTamamla(no);
        }
    }
}
