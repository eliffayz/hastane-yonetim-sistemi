package org.example;

import java.text.Normalizer;
import java.util.List;
import java.util.Locale;

public final class DoktorProfilVerisi {

    private DoktorProfilVerisi() {}

    public record Profil(
            String eposta,
            String telefon,
            String poliklinik,
            String oda,
            String biyografi,
            List<String> ilgiAlanlari,
            List<String> egitim,
            List<String> deneyim,
            List<String> sertifikalar,
            List<String> yayinlar,
            List<String> uyelikler
    ) {}

    // 43 doktora özel biyografiler
    private static final String[] BIYOGRAFILAR = {

            "Kardiyoloji alanında çalışan Dr. Reyhan Oğurlu, "
                    + "kalp sağlığının korunması, kardiyovasküler risklerin "
                    + "değerlendirilmesi ve hastaların uzun dönem takibi üzerine "
                    + "odaklanan örnek bir klinik profile sahiptir.",

            "Dr. İrem Oruç, kalp ve damar hastalıklarının "
                    + "değerlendirilmesi, dolaşım sistemi sağlığı ve "
                    + "kardiyovasküler hastalıkların önlenmesi alanlarına "
                    + "odaklanan örnek bir uzman profilidir.",

            "Dr. Zeynep Sude Koyuncu, nörolojik hastalıkların "
                    + "tanı ve takibi, sinir sistemi sağlığı ve "
                    + "nörolojik rehabilitasyon süreçleriyle ilgilenen "
                    + "örnek bir hekim profilidir.",

            "Dr. Elif Ayaz, çocuk sağlığı, büyüme ve gelişme "
                    + "takibi, koruyucu pediatri ve ailelerin bilgilendirilmesi "
                    + "konularında çalışan örnek bir hekimdir.",

            "Dr. Şükran Nur Sungur, beyin ve sinir cerrahisi "
                    + "alanında nöroşirürjik değerlendirme, omurga sağlığı "
                    + "ve ameliyat sonrası hasta takibi üzerine odaklanan "
                    + "örnek bir hekim profilidir.",

            "Dr. Burak Aydın, dermatolojik hastalıkların "
                    + "değerlendirilmesi, cilt sağlığının korunması ve "
                    + "dermatolojik tedavi süreçleriyle ilgilenen "
                    + "örnek bir uzman profilidir.",

            "Dr. Merve Cevizci Pınar, klinik dermatoloji, "
                    + "cilt hastalıklarının tanısı ve dermatolojik "
                    + "hasta takibi alanlarında çalışan örnek bir hekimdir.",

            "Dr. Kazım Yıldız, romatizmal hastalıkların "
                    + "değerlendirilmesi, eklem sağlığı ve kronik "
                    + "kas-iskelet sistemi hastalıklarının takibi üzerine "
                    + "odaklanan örnek bir hekimdir.",

            "Dr. Damla Mengüş, böbrek sağlığı, böbrek fonksiyonlarının "
                    + "takibi ve nefrolojik hastalıkların klinik "
                    + "değerlendirilmesi alanlarında çalışan örnek bir uzmandır.",

            "Dr. Fatma Bayhan Oğurlu, kadın sağlığı, "
                    + "gebelik takibi, jinekolojik değerlendirme ve "
                    + "koruyucu kadın sağlığı hizmetlerine odaklanan "
                    + "örnek bir hekim profilidir.",

            "Dr. Selin Karaca, iç hastalıkları alanında "
                    + "kronik hastalıkların takibi, metabolik sağlık "
                    + "ve genel dahili değerlendirme süreçleriyle ilgilenen "
                    + "örnek bir hekimdir.",

            "Dr. Mert Demir, solunum sistemi hastalıkları, "
                    + "akciğer sağlığı ve kronik solunum sorunlarının "
                    + "izlenmesi alanlarında çalışan örnek bir uzmandır.",

            "Dr. Ece Korkmaz, göz sağlığının korunması, "
                    + "görme bozukluklarının değerlendirilmesi ve "
                    + "oftalmolojik hasta takibi üzerine odaklanan "
                    + "örnek bir hekimdir.",

            "Dr. Emre Yalçın, radyolojik görüntüleme, "
                    + "tanısal değerlendirme ve görüntüleme yöntemlerinin "
                    + "klinik süreçlerde kullanımı üzerine çalışan "
                    + "örnek bir uzman profilidir.",

            "Dr. Deniz Aksoy, kulak burun boğaz hastalıkları, "
                    + "işitme ve denge sağlığı ile üst solunum yolu "
                    + "hastalıklarının değerlendirilmesi alanlarında çalışır.",

            "Dr. Kerem Yıldız, gastroenteroloji alanında "
                    + "sindirim sistemi sağlığı, karaciğer hastalıkları "
                    + "ve endoskopik değerlendirme süreçleriyle ilgilenen "
                    + "örnek bir hekimdir.",

            "Dr. Onur Demir, ürolojik hastalıkların "
                    + "değerlendirilmesi, böbrek ve mesane sağlığı "
                    + "ile hasta takip süreçlerine odaklanan "
                    + "örnek bir uzman profilidir.",

            "Dr. Aslı Yılmaz, endokrin sistem hastalıkları, "
                    + "hormonal denge, tiroid sağlığı ve metabolik "
                    + "hastalıkların takibi alanlarında çalışır.",

            "Dr. Eylül Aydın, psikiyatri alanında ruh sağlığının "
                    + "korunması, psikiyatrik değerlendirme ve "
                    + "bireysel tedavi takip süreçlerine odaklanan "
                    + "örnek bir hekimdir.",

            "Dr. Barış Çelik, genel cerrahi alanında "
                    + "cerrahi değerlendirme, ameliyat öncesi hazırlık "
                    + "ve ameliyat sonrası hasta takibi konularıyla "
                    + "ilgilenen örnek bir uzmandır.",

            "Dr. Derya Akın, ortopedi ve travmatoloji "
                    + "alanında eklem sağlığı, hareket sistemi "
                    + "hastalıkları ve travma sonrası rehabilitasyon "
                    + "süreçlerine odaklanır.",

            "Dr. Ceren Şahin, fizik tedavi ve rehabilitasyon "
                    + "alanında hareket kabiliyetinin geliştirilmesi, "
                    + "kas-iskelet sistemi sağlığı ve fonksiyonel "
                    + "iyileşme süreçleriyle ilgilenir.",

            "Dr. Tolga Arslan, enfeksiyon hastalıklarının "
                    + "tanısal değerlendirilmesi, enfeksiyon kontrolü "
                    + "ve koruyucu sağlık uygulamaları üzerine "
                    + "odaklanan örnek bir hekimdir.",

            "Dr. Ayşe Demir, kardiyoloji alanında "
                    + "kardiyovasküler risk değerlendirmesi, "
                    + "kalp ritmi ve koruyucu kalp sağlığı "
                    + "uygulamalarıyla ilgilenir.",

            "Dr. Mehmet Kaya, kalp hastalıklarının "
                    + "klinik takibi, hipertansiyon yönetimi ve "
                    + "kardiyovasküler koruma süreçlerine odaklanan "
                    + "örnek bir hekimdir.",

            "Dr. Sude Ergin, acil tıp alanında acil hasta "
                    + "değerlendirmesi, ilk müdahale süreçleri ve "
                    + "acil servis hasta yönetimiyle ilgilenen "
                    + "örnek bir hekim profilidir.",

            "Dr. Can Yılmaz, nöroloji alanında sinir sistemi "
                    + "hastalıklarının değerlendirilmesi, nörolojik "
                    + "muayene ve hasta takip süreçleriyle ilgilenir.",

            "Dr. Melis Acar, pediatri alanında çocukların "
                    + "büyüme ve gelişme takibi, çocuk sağlığı "
                    + "ve koruyucu hekimlik uygulamalarına odaklanır.",

            "Dr. Ahmet Şahin, beyin ve sinir cerrahisi "
                    + "alanında nöroşirürjik değerlendirme ve "
                    + "omurga sağlığı üzerine çalışan "
                    + "örnek bir uzman profilidir.",

            "Dr. İrem Koç, kadın hastalıkları ve doğum "
                    + "alanında jinekolojik sağlık, gebelik takibi "
                    + "ve koruyucu kadın sağlığı hizmetleriyle ilgilenir.",

            "Dr. Eda Yıldırım, dermatoloji alanında "
                    + "cilt sağlığı, dermatolojik hastalıkların "
                    + "tanısı ve klinik hasta takibi üzerine çalışır.",

            "Dr. Berk Öztürk, romatoloji alanında "
                    + "eklem hastalıkları, inflamatuvar süreçler "
                    + "ve kronik romatizmal hastalıkların "
                    + "takibine odaklanır.",

            "Dr. Esra Çetin, nefroloji alanında "
                    + "böbrek fonksiyonları, kronik böbrek "
                    + "hastalıkları ve hipertansiyon takibiyle ilgilenir.",

            "Dr. Burcu Arslan, iç hastalıkları alanında "
                    + "metabolik hastalıklar, diyabet ve "
                    + "kronik hastalık yönetimi üzerine çalışır.",

            "Dr. Oğuz Demir, göğüs hastalıkları alanında "
                    + "solunum sistemi değerlendirmesi, akciğer "
                    + "sağlığı ve kronik solunum hastalıklarının "
                    + "takibiyle ilgilenir.",

            "Dr. Nazlı Korkmaz, göz hastalıkları alanında "
                    + "görme sağlığı, retina değerlendirmesi ve "
                    + "oftalmolojik hasta takibi üzerine odaklanır.",

            "Dr. Selim Aydın, radyoloji alanında "
                    + "tanısal görüntüleme, radyolojik inceleme "
                    + "ve klinik görüntüleme süreçleriyle ilgilenir.",

            "Dr. Merve Aksoy, kulak burun boğaz alanında "
                    + "işitme sağlığı, sinüs hastalıkları ve "
                    + "üst solunum yolu değerlendirmelerine odaklanır.",

            "Dr. Elif Yalçın, gastroenteroloji alanında "
                    + "sindirim sistemi hastalıkları, karaciğer "
                    + "sağlığı ve klinik takip süreçleriyle ilgilenir.",

            "Dr. Deniz Kaya, üroloji alanında "
                    + "üriner sistem sağlığı, böbrek taşları "
                    + "ve ürolojik değerlendirme süreçlerine odaklanır.",

            "Dr. Zeynep Erdem, endokrinoloji alanında "
                    + "hormonal hastalıklar, tiroid sağlığı "
                    + "ve metabolik süreçlerin takibiyle ilgilenir.",

            "Dr. Eren Çelik, genel cerrahi alanında "
                    + "cerrahi hasta değerlendirmesi, ameliyat "
                    + "öncesi hazırlık ve ameliyat sonrası "
                    + "takip süreçlerine odaklanır.",

            "Dr. Dila Şahin, ortopedi ve travmatoloji "
                    + "alanında kas-iskelet sistemi sağlığı, "
                    + "eklem hastalıkları ve hareket rehabilitasyonu "
                    + "süreçleriyle ilgilenir."
    };

    private static final String[] ORNEK_ADLAR = {
            "Reyhan Oğurlu",
            "İrem Oruç",
            "Zeynep Sude Koyuncu",
            "Elif Ayaz",
            "Şükran Nur Sungur",
            "Burak Aydın",
            "Merve Cevizci Pınar",
            "Kazım Yıldız",
            "Damla Mengüş",
            "Fatma Bayhan Oğurlu",
            "Selin Karaca",
            "Mert Demir",
            "Ece Korkmaz",
            "Emre Yalçın",
            "Deniz Aksoy",
            "Kerem Yıldız",
            "Onur Demir",
            "Aslı Yılmaz",
            "Eylül Aydın",
            "Barış Çelik",
            "Derya Akın",
            "Ceren Şahin",
            "Tolga Arslan",
            "Ayşe Demir",
            "Mehmet Kaya",
            "Sude Ergin",
            "Can Yılmaz",
            "Melis Acar",
            "Ahmet Şahin",
            "İrem Koç",
            "Eda Yıldırım",
            "Berk Öztürk",
            "Esra Çetin",
            "Burcu Arslan",
            "Oğuz Demir",
            "Nazlı Korkmaz",
            "Selim Aydın",
            "Merve Aksoy",
            "Elif Yalçın",
            "Deniz Kaya",
            "Zeynep Erdem",
            "Eren Çelik",
            "Dila Şahin"
    };

    private static final String[] ORNEK_BRANSLAR = {
            "Kardiyoloji",
            "Kalp ve Damar Hastalıkları",
            "Nöroloji",
            "Çocuk Sağlığı",
            "Beyin ve Sinir Cerrahisi",
            "Dermatoloji",
            "Dermatoloji",
            "Romatoloji",
            "Nefroloji",
            "Kadın Hastalıkları ve Doğum",
            "İç Hastalıkları",
            "Göğüs Hastalıkları",
            "Göz Hastalıkları",
            "Radyoloji",
            "Kulak Burun Boğaz",
            "Gastroenteroloji",
            "Üroloji",
            "Endokrinoloji",
            "Psikiyatri",
            "Genel Cerrahi",
            "Ortopedi ve Travmatoloji",
            "Fizik Tedavi ve Rehabilitasyon",
            "Enfeksiyon Hastalıkları",
            "Kardiyoloji",
            "Kardiyoloji",
            "Acil Tıp",
            "Nöroloji",
            "Çocuk Sağlığı",
            "Beyin ve Sinir Cerrahisi",
            "Kadın Hastalıkları ve Doğum",
            "Dermatoloji",
            "Romatoloji",
            "Nefroloji",
            "İç Hastalıkları",
            "Göğüs Hastalıkları",
            "Göz Hastalıkları",
            "Radyoloji",
            "Kulak Burun Boğaz",
            "Gastroenteroloji",
            "Üroloji",
            "Endokrinoloji",
            "Genel Cerrahi",
            "Ortopedi ve Travmatoloji"
    };

    private static final String[] UNIVERSITELER = {
            "İstanbul Üniversitesi",
            "Marmara Üniversitesi",
            "Hacettepe Üniversitesi",
            "Ankara Üniversitesi",
            "Ege Üniversitesi",
            "Dokuz Eylül Üniversitesi",
            "Gazi Üniversitesi",
            "İstanbul Medeniyet Üniversitesi",
            "Koç Üniversitesi",
            "Acıbadem Üniversitesi"
    };

    private static final String[] HASTANELER = {
            "İstanbul Eğitim ve Araştırma Hastanesi",
            "Marmara Üniversitesi Hastanesi",
            "Ankara Şehir Hastanesi",
            "Ege Üniversitesi Hastanesi",
            "İstanbul Üniversitesi Hastanesi",
            "Göztepe Eğitim ve Araştırma Hastanesi",
            "Kartal Eğitim ve Araştırma Hastanesi",
            "Şişli Etfal Eğitim ve Araştırma Hastanesi",
            "Ümraniye Eğitim ve Araştırma Hastanesi",
            "Bakırköy Eğitim ve Araştırma Hastanesi"
    };

    public static Profil getir(Doktor doktor) {

        if (doktor == null) {
            throw new IllegalArgumentException(
                    "Doktor bilgisi boş olamaz."
            );
        }

        int no = doktor.getOrnekProfilNo();
        int index = no - 1;

        String brans = doktor.getUzmanlikAlani();
        String eposta = gorunen(doktor.getEposta());
        String telefon = gorunen(doktor.getTelefon());
        String poliklinik = gorunen(doktor.getPoliklinik());
        String oda = gorunen(doktor.getOda());

        String biyografi = doktor.getDoktorUnvani() + ", DC MEDICA öğrenci projesinde "
                + brans + " alanında kayıtlı bir doktor profilidir. "
                + "Deneyim: " + doktor.getDeneyimYili() + " yıl.";

        if (index < 0 || index >= BIYOGRAFILAR.length
                || !ORNEK_BRANSLAR[index].equals(brans)) {
            List<String> bos = List.of("Henüz bilgi eklenmedi.");
            return new Profil(eposta, telefon, poliklinik, oda, biyografi,
                    ilgiAlanlari(brans), bos, bos, bos, bos, bos);
        }

        biyografi = BIYOGRAFILAR[index].replace(
                "Dr. " + ORNEK_ADLAR[index], doktor.getDoktorUnvani());

        String universite = UNIVERSITELER[index
                % UNIVERSITELER.length];

        String hastane = HASTANELER[index
                % HASTANELER.length];

        int mezuniyetYili = 2000 + (no % 15);
        int uzmanlikYili = mezuniyetYili + 5;

        List<String> egitim = List.of(
                universite
                        + " – Tıp Fakültesi, "
                        + mezuniyetYili
                        + " (Örnek eğitim geçmişi)",

                universite
                        + " – "
                        + brans
                        + " Uzmanlık Eğitimi, "
                        + uzmanlikYili
                        + " (Örnek)",

                "Sürekli Tıp Eğitimi ve Mesleki Gelişim "
                        + "Programı (Örnek)"
        );

        List<String> deneyim = List.of(
                hastane
                        + " – Asistan Hekim, "
                        + uzmanlikYili
                        + "–"
                        + (uzmanlikYili + 4)
                        + " (Örnek)",

                HASTANELER[(index + 3)
                        % HASTANELER.length]
                        + " – Uzmanlık Alanında Klinik Çalışma "
                        + "(Örnek)",

                "DC MEDICA – "
                        + brans
                        + " Bölümü, Uzman Doktor "
                        + "(Örnek görev)"
        );

        List<String> sertifikalar = List.of(
                brans + " Alanında İleri Klinik Değerlendirme "
                        + "(Örnek sertifika)",

                "Hasta Güvenliği ve Kalite Yönetimi "
                        + "(Örnek sertifika)",

                "Klinik Araştırma ve Bilimsel Çalışma "
                        + "(Örnek eğitim)",

                "İlk Yardım ve Acil Durum Yönetimi "
                        + "(Örnek eğitim)"
        );

        List<String> yayinlar = yayinlariGetir(brans, no);
        List<String> uyelikler = uyelikleriGetir(brans);

        return new Profil(
                eposta,
                telefon,
                poliklinik,
                oda,
                biyografi,
                ilgiAlanlari(brans),
                egitim,
                deneyim,
                sertifikalar,
                yayinlar,
                uyelikler
        );
    }

    private static String gorunen(String metin) {
        return metin == null || metin.isBlank() ? "Belirtilmedi" : metin;
    }

    static String ornekEposta(Doktor doktor) {
        return slug(doktor.getAd() + "." + doktor.getSoyad()) + "@dcmedica.com";
    }

    private static String slug(String metin) {

        return Normalizer.normalize(
                        metin.toLowerCase(Locale.forLanguageTag("tr")),
                        Normalizer.Form.NFD
                )
                .replaceAll("\\p{M}", "")
                .replace("ı", "i")
                .replaceAll("[^a-z0-9.]", "");
    }

    private static List<String> yayinlariGetir(
            String brans, int no) {

        // Bu kayıtlar gerçek yayın iddiası taşımaz; demo profilinde
        // akademik yayın alanının nasıl görüneceğini göstermek için üretilir.
        return List.of(
                "[Proje örneği] " + brans
                        + " Alanında Güncel Tanı ve Tedavi Yaklaşımlarının "
                        + "Değerlendirilmesi — Akademik çalışma taslağı " + no,

                "[Proje örneği] " + brans
                        + " Hastalarında Uzun Dönem Takip ve Hasta Odaklı "
                        + "Bakım Süreçleri — Araştırma taslağı " + no,

                "[Proje örneği] Klinik Uygulamalarda "
                        + brans + " Alanındaki Yeni Yöntemlerin "
                        + "İncelenmesi — Derleme taslağı " + no
        );
    }

    private static List<String> uyelikleriGetir(
            String brans) {

        return List.of(
                brans + " Alanında Mesleki Uzmanlık Derneği "
                        + "(Örnek üyelik)",

                "Türk Tabipleri Birliği "
                        + "(Örnek üyelik)",

                "Sağlık Bilimleri ve Klinik Araştırmalar "
                        + "Platformu (Örnek üyelik)"
        );
    }

    private static List<String> ilgiAlanlari(String brans) {

        return switch (brans) {

            case "Kardiyoloji" -> List.of(
                    "Kalp Sağlığı",
                    "Ritim Bozuklukları",
                    "Hipertansiyon",
                    "Ekokardiyografi",
                    "Koruyucu Kardiyoloji"
            );

            case "Kalp ve Damar Hastalıkları" -> List.of(
                    "Damar Hastalıkları",
                    "Aort Hastalıkları",
                    "Varis",
                    "Dolaşım Sistemi",
                    "Damar Cerrahisi"
            );

            case "Nöroloji" -> List.of(
                    "Migren",
                    "Epilepsi",
                    "Hareket Bozuklukları",
                    "Sinir Sistemi",
                    "Nörolojik Rehabilitasyon"
            );

            case "Çocuk Sağlığı", "Pediatri" -> List.of(
                    "Çocuk Gelişimi",
                    "Yenidoğan",
                    "Aşılama",
                    "Çocuk Sağlığı",
                    "Koruyucu Pediatri"
            );

            case "Beyin ve Sinir Cerrahisi" -> List.of(
                    "Beyin Cerrahisi",
                    "Omurga Cerrahisi",
                    "Sinir Sıkışması",
                    "Omurilik Hastalıkları",
                    "Nöroşirürji"
            );

            case "Dermatoloji" -> List.of(
                    "Akne",
                    "Egzama",
                    "Saç Hastalıkları",
                    "Cilt Sağlığı",
                    "Klinik Dermatoloji"
            );

            case "Romatoloji" -> List.of(
                    "Eklem Hastalıkları",
                    "Romatoid Artrit",
                    "Vaskülit",
                    "Bağ Dokusu Hastalıkları",
                    "İnflamatuvar Hastalıklar"
            );

            case "Nefroloji" -> List.of(
                    "Böbrek Hastalıkları",
                    "Diyaliz",
                    "Hipertansiyon",
                    "Böbrek Fonksiyonları",
                    "Kronik Böbrek Hastalığı"
            );

            case "Kadın Hastalıkları ve Doğum" -> List.of(
                    "Gebelik Takibi",
                    "Kadın Sağlığı",
                    "Jinekoloji",
                    "Menopoz",
                    "Koruyucu Kadın Sağlığı"
            );

            case "İç Hastalıkları" -> List.of(
                    "Diyabet",
                    "Hipertansiyon",
                    "Kansızlık",
                    "Metabolik Hastalıklar",
                    "Kronik Hastalık Takibi"
            );

            case "Göğüs Hastalıkları" -> List.of(
                    "Astım",
                    "KOAH",
                    "Solunum Hastalıkları",
                    "Akciğer Sağlığı",
                    "Solunum Fonksiyon Testleri"
            );

            case "Göz Hastalıkları" -> List.of(
                    "Katarakt",
                    "Glokom",
                    "Retina",
                    "Görme Sağlığı",
                    "Oftalmolojik Muayene"
            );

            case "Radyoloji" -> List.of(
                    "MR Görüntüleme",
                    "Ultrasonografi",
                    "Tomografi",
                    "Röntgen",
                    "Tanısal Görüntüleme"
            );

            case "Kulak Burun Boğaz" -> List.of(
                    "Sinüzit",
                    "İşitme Sağlığı",
                    "Denge Bozuklukları",
                    "Ses Hastalıkları",
                    "Üst Solunum Yolu"
            );

            case "Gastroenteroloji" -> List.of(
                    "Mide Hastalıkları",
                    "Karaciğer",
                    "Endoskopi",
                    "Bağırsak Sağlığı",
                    "Sindirim Sistemi"
            );

            case "Üroloji" -> List.of(
                    "Böbrek Taşları",
                    "Prostat",
                    "Mesane Sağlığı",
                    "Ürolojik Cerrahi",
                    "Üriner Sistem"
            );

            case "Endokrinoloji" -> List.of(
                    "Tiroid",
                    "Diyabet",
                    "Hormon Hastalıkları",
                    "Metabolizma",
                    "Endokrin Sistem"
            );

            case "Psikiyatri" -> List.of(
                    "Kaygı Bozuklukları",
                    "Uyku Sorunları",
                    "Duygudurum",
                    "Ruh Sağlığı",
                    "Psikiyatrik Değerlendirme"
            );

            case "Genel Cerrahi" -> List.of(
                    "Karın Cerrahisi",
                    "Fıtık",
                    "Safra Kesesi",
                    "Meme Cerrahisi",
                    "Ameliyat Sonrası Takip"
            );

            case "Ortopedi ve Travmatoloji" -> List.of(
                    "Eklem Hastalıkları",
                    "Spor Yaralanmaları",
                    "Kırık ve Çıkıklar",
                    "Protez Cerrahisi",
                    "Kas-İskelet Sistemi"
            );

            case "Fizik Tedavi ve Rehabilitasyon" -> List.of(
                    "Hareket Rehabilitasyonu",
                    "Kas-İskelet Sistemi",
                    "Ağrı Rehabilitasyonu",
                    "Egzersiz Programları",
                    "Fonksiyonel İyileşme"
            );

            case "Enfeksiyon Hastalıkları" -> List.of(
                    "Enfeksiyon Takibi",
                    "Viral Hastalıklar",
                    "Bakteriyel Enfeksiyonlar",
                    "Bağışıklama",
                    "Enfeksiyon Kontrolü"
            );

            case "Acil Tıp" -> List.of(
                    "Acil Hasta Yönetimi",
                    "İlk Müdahale",
                    "Travma Değerlendirmesi",
                    "Acil Klinik Değerlendirme",
                    "Hasta Stabilizasyonu"
            );

            default -> List.of(
                    brans,
                    "Klinik Değerlendirme",
                    "Hasta Takibi",
                    "Koruyucu Sağlık"
            );
        };
    }
}
