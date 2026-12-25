package org.example;

import java.time.LocalDateTime;
import java.util.Locale;
import java.util.List;
import java.util.Set;
import java.util.function.Supplier;
import java.util.function.Consumer;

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

    // Eski ortak Başlangıç verilerinin tam eşleşen alanları. Gerçek kullanıcı
    // girişleri, hasta numaraları ve ödeme/yatış bağlantıları yeniden yazılmaz.
    private static final String[][] ESKI_HASTALAR = {
            {"Ali", "Yilmaz", "Ali", "Yılmaz"}, {"Ayse", "Demir", "Ayşe", "Demir"},
            {"Mehmet", "Kaya", "Mehmet", "Kaya"}, {"Zeynep", "Arslan", "Zeynep", "Arslan"},
            {"Can", "Yildiz", "Can", "Yıldız"}, {"Elif", "Celik", "Elif", "Çelik"},
            {"Mert", "Aydin", "Mert", "Aydın"}, {"Ece", "Sahin", "Ece", "Şahin"},
            {"Deniz", "Koc", "Deniz", "Koç"}, {"Emre", "Ozdemir", "Emre", "Özdemir"},
            {"Selin", "Kurt", "Selin", "Kurt"}, {"Burak", "Acar", "Burak", "Acar"}
    };
    private static final String[] ESKI_SIKAYET = {
            "Yuksek ates ve bas agrisi", "Gogus agrisi", "Kol yaralanmasi",
            "Bas donmesi", "Dusme sonucu yaralanma", "Nefes darligi"
    };
    private static final String[] YENI_SIKAYET = {
            "Yüksek ateş ve baş ağrısı", "Göğüs ağrısı", "Kol yaralanması",
            "Baş dönmesi", "Düşme sonucu yaralanma", "Nefes darlığı"
    };
    private static final String[] ESKI_DOKTOR = {"", "DR-DEMO-001", "DR-DEMO-002", "", "DR-DEMO-004", ""};
    private static final String[] YENI_DOKTOR = {"", "D001", "D021", "", "D043", ""};

    public static void olustur(Hastane hastane, AcilServis servis) {
        // Başka bir çağıran varsa da aynı güvenli yöntem kullanılır.
        Set<String> bilinenDoktorlar = new java.util.HashSet<>(java.util.Arrays.asList(DOKTORLAR));
        bilinenDoktorlar.add("D043");
        tamamla(hastane::getHastalar, hastane::hastaEkle, servis, bilinenDoktorlar);
    }

    public static void tamamla(Supplier<List<Hasta>> hastaKaynagi,
                                Consumer<Hasta> hastaEkle,
                                AcilServis servis, Set<String> doktorNolari) {
        for (int i = 0; i < ESKI_HASTALAR.length; i++) {
            String no = String.format(Locale.ROOT, "DEMO-H%03d", i + 1);
            String[] ad = ESKI_HASTALAR[i];
            for (Hasta h : hastaKaynagi.get()) {
                if (!no.equals(h.getHastaNo())) continue;
                if (ad[0].equals(h.getAd()) && ad[1].equals(h.getSoyad())) {
                    h.setAd(ad[2]);
                    h.setSoyad(ad[3]);
                }
                if ("Demo hasta kaydi".equals(h.getHastalikBilgisi()))
                    h.setHastalikBilgisi("Başlangıç hasta kaydı");
            }
        }
        for (int i = 0; i < ESKI_SIKAYET.length; i++) {
            String eskiNo = String.format(Locale.ROOT, "DEMO-A%03d", i + 1);
            String eskiHasta = String.format(Locale.ROOT, "DEMO-H%03d", i + 1);
            for (AcilKayit k : servis.getKayitlar()) {
                if (!eskiNo.equals(k.getKayitNo()) || !eskiHasta.equals(k.getHasta().getHastaNo())) continue;
                String doktor = !ESKI_DOKTOR[i].isEmpty() && ESKI_DOKTOR[i].equals(k.getDoktorNo())
                        && doktorNolari.contains(YENI_DOKTOR[i]) ? YENI_DOKTOR[i] : null;
                // Eşleştirme henüz mümkün değilse ortak liste tamamlanana kadar anahtarı koru.
                if (k.getDoktorNo() != null && k.getDoktorNo().startsWith("DR-DEMO-") && doktor == null) continue;
                String sikayet = ESKI_SIKAYET[i].equals(k.getSikayet()) ? YENI_SIKAYET[i] : null;
                servis.eskiOrnekKaydiDonustur(k, bosKayitNo(servis, 901 + i), sikayet, doktor);
            }
        }
        servis.aktifTedavileriBagla();
        if (benzersizHastaSayisi(servis) >= 35) return;
        LocalDateTime simdi = LocalDateTime.now();

        for (int i = 0; i < HASTALAR.length && benzersizHastaSayisi(servis) < 35; i++) {
            String hastaNo = String.format(Locale.ROOT, "H-AC-%03d", i + 1);
            if (servis.getKayitlar().stream().anyMatch(k -> hastaNo.equals(k.getHasta().getHastaNo()))) continue;
            Hasta hasta = hastaKaynagi.get().stream()
                    .filter(h -> hastaNo.equalsIgnoreCase(h.getHastaNo())).findFirst().orElse(null);
            if (hasta == null) {
                hasta = new Hasta(HASTALAR[i][0], HASTALAR[i][1],
                        String.format(Locale.ROOT, "000009%05d", i + 1), "05000000000",
                        hastaNo, 18 + (i * 7) % 65,
                        KAN_GRUPLARI[i % KAN_GRUPLARI.length], "Acil servis başvurusu", simdi.minusDays(1));
                hastaEkle.accept(hasta);
            } else if (!HASTALAR[i][0].equals(hasta.getAd()) || !HASTALAR[i][1].equals(hasta.getSoyad())) {
                continue; // Aynı numarayı kullanan ayrı kişiye örnek başvuru ekleme.
            }
            int tur = i % SIKAYETLER.length;
            String doktor = DOKTORLAR[tur];
            String kayitNo = bosKayitNo(servis, 1);
            AcilKayit k = new AcilKayit(kayitNo, hasta, SIKAYETLER[tur],
                    ONCELIKLER[tur], simdi.minusMinutes(5L + i * 4L));
            // Geçmiş örnekler canlı muayene sayacını yapay olarak artırmaz.
            if (servis.getTamamlananHastaSayisi() < 10 && doktorNolari.contains(doktor)) {
                k.doktorAta(doktor);
                k.tedaviBaslat();
                k.tedaviTamamla();
                int sira = servis.getTamamlananHastaSayisi();
                if (sira < 5) k.taburcuEt();
                else if (sira < 8) k.sevkEt("İlgili uzmanlık kliniği");
                servis.kayitEkle(k);
            } else if (servis.getIptalKayitSayisi() < 1) {
                k.kayitIptalEt();
                servis.kayitEkle(k);
            } else {
                servis.kayitEkle(k);
                if (servis.getTedavidekiHastaSayisi() < 6 && doktorNolari.contains(doktor)
                        && servis.ornekDoktorUygun(doktor)) {
                    servis.doktorAta(kayitNo, doktor);
                    servis.tedaviBaslat(kayitNo);
                }
            }
        }
        servis.aktifTedavileriBagla();
    }

    private static long benzersizHastaSayisi(AcilServis servis) {
        return servis.getKayitlar().stream()
                .map(k -> k.getHasta().getHastaNo().toUpperCase(Locale.ROOT))
                .distinct().count();
    }

    private static String bosKayitNo(AcilServis servis, int ilk) {
        for (int i = ilk; ; i++) {
            String no = String.format(Locale.ROOT, "AC-%03d", i);
            if (servis.getKayitlar().stream().noneMatch(k -> no.equals(k.getKayitNo()))) return no;
        }
    }
}
