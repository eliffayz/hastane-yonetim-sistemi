package org.example;

import java.time.LocalDateTime;
import java.util.Locale;

public final class AcilServisBaslangicVerileri {

    private AcilServisBaslangicVerileri() {
    }

    private static final String[][] HASTALAR = {
            {"Ayşe", "Yılmaz"},
            {"Mehmet", "Kaya"},
            {"Selin", "Demir"},
            {"Ece", "Çelik"},
            {"Burak", "Aydın"},
            {"Deniz", "Koç"},
            {"Mert", "Şahin"},
            {"Elvan", "Arslan"},
            {"Seda", "Yıldız"},
            {"Kerem", "Öztürk"},
            {"Aslı", "Aksoy"},
            {"Emre", "Kurt"},
            {"Derya", "Kılıç"},
            {"Can", "Güneş"},
            {"Elif", "Özkan"},
            {"Ozan", "Yalçın"},
            {"Zeynep", "Tekin"},
            {"Eren", "Bulut"},
            {"Melis", "Acar"},
            {"Berk", "Özer"},
            {"Ceren", "Keskin"},
            {"Onur", "Polat"},
            {"Nazlı", "Ergin"},
            {"Arda", "Yücel"},
            {"İlayda", "Sarı"},
            {"Umut", "Doğan"},
            {"Pelin", "Avcı"},
            {"Kaan", "Erdem"},
            {"Sinem", "Işık"},
            {"Alp", "Durmaz"},
            {"Nil", "Karaca"},
            {"Buse", "Korkmaz"},
            {"Yağmur", "Çetin"},
            {"Eylül", "Taş"},
            {"Bora", "Özdemir"}
    };

    private static final String[] KAN_GRUPLARI = {
            "A+", "0+", "B+", "AB+",
            "A-", "0-", "B-", "AB-"
    };

    private static final String[] SIKAYETLER = {
            "Baş ağrısı",
            "Göğüs ağrısı",
            "Ayak bileği burkulması",
            "Baş dönmesi",
            "Yüksek ateş",
            "Bel ağrısı",
            "Karın ağrısı",
            "Halsizlik",
            "Nefes darlığı",
            "Gözde ağrı"
    };

    // Şikâyet sırasına uygun örnek doktorlar
    private static final String[] DOKTORLAR = {
            "D003",
            "D001",
            "D021",
            "D027",
            "D023",
            "D022",
            "D016",
            "D011",
            "D012",
            "D013"
    };

    private static final AcilKayit.Oncelik[] ONCELIKLER = {
            AcilKayit.Oncelik.SARI,
            AcilKayit.Oncelik.KIRMIZI,
            AcilKayit.Oncelik.YESIL,
            AcilKayit.Oncelik.SARI,
            AcilKayit.Oncelik.SARI,
            AcilKayit.Oncelik.YESIL,
            AcilKayit.Oncelik.SARI,
            AcilKayit.Oncelik.YESIL,
            AcilKayit.Oncelik.KIRMIZI,
            AcilKayit.Oncelik.SARI
    };

    public static void olustur(
            Hastane hastane, AcilServis servis) {

        // Mevcut kayıtların üzerine yazılmaz.
        if (servis.getToplamKayitSayisi() != 0) {
            return;
        }

        LocalDateTime simdi = LocalDateTime.now();

        for (int i = 0; i < HASTALAR.length; i++) {

            String hastaNo = String.format(
                    Locale.ROOT, "H-AC-%03d", i + 1);

            Hasta hasta = hastane.hastaAra(hastaNo);

            if (hasta == null) {

                hasta = new Hasta(
                        HASTALAR[i][0],
                        HASTALAR[i][1],
                        String.format(
                                Locale.ROOT,
                                "000009%05d", i + 1),
                        "05000000000",
                        hastaNo,
                        18 + (i * 7) % 65,
                        KAN_GRUPLARI[i % KAN_GRUPLARI.length],
                        "Acil servis başvurusu",
                        simdi.minusDays(1)
                );

                hastane.hastaEkle(hasta);
            }

            String kayitNo = String.format(
                    Locale.ROOT, "AC-%03d", i + 1);

            int sikayetIndex = i % SIKAYETLER.length;

            servis.kayitEkle(
                    kayitNo,
                    hasta,
                    SIKAYETLER[sikayetIndex],
                    ONCELIKLER[sikayetIndex],
                    simdi.minusMinutes(5L + i * 4L)
            );

            // 18 bekleyen hasta
            if (i < 18) {
                continue;
            }

            // 10 tamamlanan hasta
            if (i < 28) {

                servis.doktorAta(
                        kayitNo,
                        DOKTORLAR[sikayetIndex]);

                servis.tedaviBaslat(kayitNo);
                servis.tedaviTamamla(kayitNo);

                // 5 taburcu
                if (i < 23) {
                    servis.taburcuEt(kayitNo);
                }

                // 3 sevk
                else if (i < 26) {
                    servis.sevkEt(
                            kayitNo,
                            "İlgili uzmanlık kliniği");
                }

                // 2 hasta çıkış işlemi bekliyor
            }

            // 6 tedavideki hasta
            else if (i < 34) {

                servis.doktorAta(
                        kayitNo,
                        DOKTORLAR[sikayetIndex]);

                servis.tedaviBaslat(kayitNo);
            }

            // 1 iptal edilen kayıt
            else {
                servis.kayitIptalEt(kayitNo);
            }
        }

        System.out.println(
                "35 acil servis başlangıç kaydı oluşturuldu.");
    }
}