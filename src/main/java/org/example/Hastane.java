package org.example;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class Hastane {

    private String hastaneAdi;
    private String adres;
    private String telefon;
    private int yatakKapasitesi;

    private final List<Hasta> hastalar;
    private boolean hastaYonetimAktarildi;

    public boolean isHastaYonetimAktarildi() { return hastaYonetimAktarildi; }
    public void setHastaYonetimAktarildi(boolean deger) { hastaYonetimAktarildi = deger; }

    // Kurgusal sistemdeki boş / sıfır kimlik numaraları gerçek kimlik sayılmaz.
    public static boolean gecerliHastaKimligi(String tc) {
        return tc != null && tc.trim().matches("[0-9]{11}")
                && !tc.trim().equals("00000000000");
    }

    public Hasta hastaKimlikAra(String tc) {
        if (!gecerliHastaKimligi(tc)) return null;
        return hastalar.stream()
                .filter(h -> h.getTcNo() != null && tc.trim().equals(h.getTcNo().trim()))
                .findFirst().orElse(null);
    }

    // Yalnızca başarısız işlemden geri dönmek için; nesne kimlikleri korunur.
    void hastaListesiniGeriYukle(List<Hasta> eski) {
        hastalar.clear();
        hastalar.addAll(eski);
    }


    public enum YatakDurumu {
        BOS, DOLU, TEMIZLIKTE, BAKIMDA
    }

    private final java.util.Map<Integer, YatakDurumu> yatakDurumlari =
            new java.util.TreeMap<>();

    public YatakDurumu getYatakDurumu(int yatakNo) {

        if (yatakNo < 1 || yatakNo > yatakKapasitesi) {
            throw new IllegalArgumentException("Geçersiz yatak numarası!");
        }

        if (yatakKayitlari.containsKey(yatakNo)) {
            return YatakDurumu.DOLU;
        }

        return yatakDurumlari.getOrDefault(
                yatakNo, YatakDurumu.BOS
        );
    }

    public int getTemizlikYatakSayisi() {
        return (int) yatakDurumlari.values().stream()
                .filter(d -> d == YatakDurumu.TEMIZLIKTE)
                .count();
    }

    public int getBakimYatakSayisi() {
        return (int) yatakDurumlari.values().stream()
                .filter(d -> d == YatakDurumu.BAKIMDA)
                .count();
    }

    public void yatakDurumuDegistir(
            int yatakNo, YatakDurumu durum) {

        if (yatakNo < 1 || yatakNo > yatakKapasitesi) {
            throw new IllegalArgumentException("Geçersiz yatak!");
        }

        if (durum == null || durum == YatakDurumu.DOLU) {
            throw new IllegalArgumentException("Geçersiz yatak durumu!");
        }

        if (yatakKayitlari.containsKey(yatakNo)) {
            throw new IllegalArgumentException(
                    "Hasta bulunan yatağın durumu değiştirilemez!"
            );
        }

        if (durum == YatakDurumu.BOS) {
            yatakDurumlari.remove(yatakNo);
        } else {
            yatakDurumlari.put(yatakNo, durum);
        }
    }

    public enum YatakIslemTuru {
        YATIS, TRANSFER, BOSALTMA
    }

    public record YatakIslem(
            java.time.LocalDateTime zaman,
            YatakIslemTuru tur,
            String hastaNo,
            String hastaAdi,
            int eskiYatak,
            int yeniYatak
    ) {}

    private final List<YatakIslem> yatakGecmisi =
            new ArrayList<>();


    public java.util.Optional<java.time.LocalDateTime>
            getAktifYatisZamani(String hastaNo) {

        Hasta hasta = hastaAra(hastaNo);

        if (hasta == null
                || !yatakKayitlari.containsValue(hasta.getHastaNo())) {
            return java.util.Optional.empty();
        }

        for (int i = yatakGecmisi.size() - 1; i >= 0; i--) {

            YatakIslem islem = yatakGecmisi.get(i);

            if (!islem.hastaNo().equalsIgnoreCase(hasta.getHastaNo())) {
                continue;
            }

            if (islem.tur() == YatakIslemTuru.BOSALTMA) {
                return java.util.Optional.empty();
            }

            if (islem.tur() == YatakIslemTuru.YATIS) {
                return java.util.Optional.of(islem.zaman());
            }
        }

        return java.util.Optional.empty();
    }

    public List<YatakIslem> getYatakGecmisi() {
        return List.copyOf(yatakGecmisi);
    }

    void yatakGecmisiniYukle(List<YatakIslem> kayitlar) {
        yatakGecmisi.clear();
        yatakGecmisi.addAll(kayitlar);
    }

    private void yatakIslemiKaydet(
            YatakIslemTuru tur, String hastaNo,
            int eskiYatak, int yeniYatak) {

        Hasta hasta = hastaAra(hastaNo);

        yatakGecmisi.add(new YatakIslem(
                java.time.LocalDateTime.now(),
                tur,
                hastaNo,
                hasta == null ? hastaNo : hasta.getAdSoyad(),
                eskiYatak,
                yeniYatak
        ));
    }


    // Yatak numarası ve yatağa atanan hasta
    private final java.util.Map<Integer, String> yatakKayitlari =
            new java.util.TreeMap<>();

    // Constructor
    public Hastane(String hastaneAdi, String adres,
                   String telefon, int yatakKapasitesi) {

        setHastaneAdi(hastaneAdi);
        setAdres(adres);
        setTelefon(telefon);
        setYatakKapasitesi(yatakKapasitesi);

        this.hastalar = new ArrayList<>();
    }

    // Getter ve Setter metotlari
    public String getHastaneAdi() {
        return hastaneAdi;
    }

    public void setHastaneAdi(String hastaneAdi) {
        if (hastaneAdi == null || hastaneAdi.trim().isEmpty()) {
            throw new IllegalArgumentException(
                    "Hastane adi bos olamaz!"
            );
        }
        this.hastaneAdi = hastaneAdi.trim();
    }

    public String getAdres() {
        return adres;
    }

    public void setAdres(String adres) {
        this.adres = adres;
    }

    public String getTelefon() {
        return telefon;
    }

    public void setTelefon(String telefon) {
        this.telefon = telefon;
    }

    public int getYatakKapasitesi() {
        return yatakKapasitesi;
    }


    public void setYatakKapasitesi(int yatakKapasitesi) {

        if (yatakKapasitesi < 0) {
            throw new IllegalArgumentException(
                    "Yatak kapasitesi negatif olamaz!"
            );
        }

        for (int yatakNo : yatakKayitlari.keySet()) {

            if (yatakNo > yatakKapasitesi) {
                throw new IllegalArgumentException(
                        "Kapasite azaltılamaz! "
                                + yatakNo + " numaralı yatak dolu."
                );
            }
        }

        for (int yatakNo : yatakDurumlari.keySet()) {
            if (yatakNo > yatakKapasitesi) {
                throw new IllegalArgumentException(
                        "Temizlikte veya bakımda bulunan yatak silinemez!"
                );
            }
        }

        this.yatakKapasitesi = yatakKapasitesi;
    }

    // Hasta ekleme
    public void hastaEkle(Hasta hasta) {

        if (hasta == null) {
            throw new IllegalArgumentException(
                    "Hasta bilgisi bos olamaz!"
            );
        }

        if (hasta.getHastaNo() == null ||
                hasta.getHastaNo().trim().isEmpty()) {
            throw new IllegalArgumentException(
                    "Hasta numarasi bos olamaz!"
            );
        }

        if (hastaAra(hasta.getHastaNo()) != null) {
            throw new IllegalArgumentException(
                    "Bu hasta zaten kayitli!"
            );
        }

        if (hastaKimlikAra(hasta.getTcNo()) != null) {
            throw new IllegalArgumentException("Bu kimlik numarasıyla kayıtlı hasta var!");
        }
        hastalar.add(hasta);
    }

    // Hasta numarasina gore arama
    public Hasta hastaAra(String hastaNo) {

        if (hastaNo == null) {
            return null;
        }

        for (Hasta hasta : hastalar) {
            if (hastaNo.trim().equalsIgnoreCase(
                    hasta.getHastaNo().trim())) {
                return hasta;
            }
        }

        return null;
    }

    // Hasta silme

    public boolean hastaSil(String hastaNo) {

        Hasta hasta = hastaAra(hastaNo);

        if (hasta != null) {

            yatakBosalt(hasta.getHastaNo());

            return hastalar.remove(hasta);
        }

        return false;
    }


    // Hasta listesini getirme
    public List<Hasta> getHastalar() {
        return Collections.unmodifiableList(
                new ArrayList<>(hastalar)
        );
    }

    // Toplam hasta sayisi
    public int getToplamHastaSayisi() {
        return hastalar.size();
    }

    // Dolu yatak sayısı
    public int getDoluYatakSayisi() {
        return yatakKayitlari.size();
    }

    // Boş yatak sayısı
    public int getBosYatakSayisi() {
        return yatakKapasitesi
                - getDoluYatakSayisi()
                - getTemizlikYatakSayisi()
                - getBakimYatakSayisi();
    }

    // Yatak doluluk yüzdesi
    public double getYatakDolulukOrani() {
        if (yatakKapasitesi == 0) {
            return 0;
        }

        return (getDoluYatakSayisi() * 100.0)
                / yatakKapasitesi;
    }


    // Hastaya yatak atama
    public void yatakAta(int yatakNo, String hastaNo) {

        if (hastaNo == null || hastaNo.trim().isEmpty()) {
            throw new IllegalArgumentException("Hasta numarası boş olamaz!");
        }

        if (yatakNo < 1 || yatakNo > yatakKapasitesi) {
            throw new IllegalArgumentException("Geçersiz yatak numarası!");
        }

        Hasta hasta = hastaAra(hastaNo);

        if (hasta == null) {
            throw new IllegalArgumentException("Hasta kayıtlı değil!");
        }

        if (yatakKayitlari.containsKey(yatakNo)) {
            throw new IllegalArgumentException("Bu yatak zaten dolu!");
        }

        if (yatakKayitlari.containsValue(hasta.getHastaNo())) {
            throw new IllegalArgumentException("Bu hastaya zaten yatak atanmış!");
        }

        if (getYatakDurumu(yatakNo) != YatakDurumu.BOS) {
            throw new IllegalArgumentException(
                    "Temizlikteki veya bakımdaki yatağa hasta atanamaz!"
            );
        }

        yatakKayitlari.put(yatakNo, hasta.getHastaNo());

        yatakIslemiKaydet(YatakIslemTuru.YATIS,
                hasta.getHastaNo(), 0, yatakNo);
    }

    // Hastanın yatağını boşaltma
    public boolean yatakBosalt(String hastaNo) {

        if (hastaNo == null) {
            return false;
        }

        Integer silinecekYatak = null;

        for (var kayit : yatakKayitlari.entrySet()) {
            if (kayit.getValue().equalsIgnoreCase(hastaNo.trim())) {
                silinecekYatak = kayit.getKey();
                break;
            }
        }

        if (silinecekYatak == null) {
            return false;
        }

        String kayitliNo =
                yatakKayitlari.remove(silinecekYatak);

        yatakDurumlari.put(
                silinecekYatak, YatakDurumu.TEMIZLIKTE
        );

        yatakIslemiKaydet(YatakIslemTuru.BOSALTMA,
                kayitliNo, silinecekYatak, 0);
        return true;
    }

    // Yatakta kalan hastayı bulma

    public void yatakTransferEt(int mevcutYatak, int hedefYatak) {

        if (mevcutYatak < 1 || mevcutYatak > yatakKapasitesi) {
            throw new IllegalArgumentException("Mevcut yatak geçersiz!");
        }

        if (hedefYatak < 1 || hedefYatak > yatakKapasitesi) {
            throw new IllegalArgumentException("Hedef yatak geçersiz!");
        }

        if (mevcutYatak == hedefYatak) {
            throw new IllegalArgumentException("Farklı bir yatak seçmelisiniz!");
        }

        String hastaNo = yatakKayitlari.get(mevcutYatak);

        if (hastaNo == null) {
            throw new IllegalArgumentException("Mevcut yatak boş!");
        }

        if (yatakKayitlari.containsKey(hedefYatak)) {
            throw new IllegalArgumentException("Hedef yatak zaten dolu!");
        }

        if (getYatakDurumu(hedefYatak) != YatakDurumu.BOS) {
            throw new IllegalArgumentException(
                    "Hedef yatak kullanıma hazır değil!"
            );
        }

        yatakKayitlari.put(hedefYatak, hastaNo);
        yatakKayitlari.remove(mevcutYatak);

        yatakDurumlari.put(
                mevcutYatak, YatakDurumu.TEMIZLIKTE
        );

        yatakIslemiKaydet(YatakIslemTuru.TRANSFER,
                hastaNo, mevcutYatak, hedefYatak);
    }

    public String yataktakiHasta(int yatakNo) {
        return yatakKayitlari.get(yatakNo);
    }

    // Hastane bilgilerini guncelleme
    public void bilgiGuncelle(String hastaneAdi,
                              String adres,
                              String telefon,
                              int yatakKapasitesi) {

        setHastaneAdi(hastaneAdi);
        setAdres(adres);
        setTelefon(telefon);
        setYatakKapasitesi(yatakKapasitesi);
    }

    // Hastane bilgilerini gosterme
    public void bilgiGoster() {

        System.out.println("===== HASTANE BILGILERI =====");
        System.out.println("Hastane: " + hastaneAdi);
        System.out.println("Adres: " + adres);
        System.out.println("Telefon: " + telefon);
        System.out.println("Yatak Kapasitesi: " + yatakKapasitesi);
        System.out.println("Toplam Hasta: " + getToplamHastaSayisi());
    }


    public void verileriAktar(Hastane kaynak) {

        if (kaynak == this) {
            return;
        }

        List<Hasta> yeniHastalar =
                new ArrayList<>(kaynak.getHastalar());

        yatakKayitlari.clear();
        yatakDurumlari.clear();

        bilgiGuncelle(
                kaynak.getHastaneAdi(),
                kaynak.getAdres(),
                kaynak.getTelefon(),
                kaynak.getYatakKapasitesi()
        );

        hastalar.clear();
        hastalar.addAll(yeniHastalar);
        hastaYonetimAktarildi = kaynak.isHastaYonetimAktarildi();

        // Yedekteki yatak kayıtlarını aktar
        yatakKayitlari.putAll(kaynak.yatakKayitlari);
        yatakDurumlari.putAll(kaynak.yatakDurumlari);

        yatakGecmisiniYukle(kaynak.getYatakGecmisi());
    }
}