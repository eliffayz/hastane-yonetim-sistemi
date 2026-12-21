package org.example;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.NoSuchElementException;

// ACIL_V5_SUNUM_YORUMLARI
// Acil kayıtların iş kurallarını, arama, sıralama ve istatistik işlemlerini yönetir.
public class AcilServis {

    private final ArrayList<AcilKayit> kayitlar;
    private java.util.function.Function<String, Doktor> doktorBulucu;

    private final java.util.Map<String, Doktor> aktifAcilDoktorlari =
            new java.util.HashMap<>();

    public void setDoktorBulucu(
            java.util.function.Function<String, Doktor> doktorBulucu) {
        this.doktorBulucu = java.util.Objects.requireNonNull(doktorBulucu);
    }

    // Kaydedilmiş aktif tedaviler ortak doktor nesnelerine yeniden bağlanır.
    // Tamamlanmış geçmiş muayeneler yeniden sayılmaz.
    public void aktifTedavileriBagla() {
        if (doktorBulucu == null) return;
        for (AcilKayit k : kayitlar) {
            if (k.getDurum() != AcilKayit.Durum.TEDAVIDE) continue;
            Doktor doktor = doktorBulucu.apply(k.getDoktorNo());
            if (doktor == null) continue;
            if (doktor.isMuayeneDevamEdiyor() && doktor.getAktifHasta() == k.getHasta()) {
                aktifAcilDoktorlari.put(k.getKayitNo(), doktor);
            } else if (doktor.isMusait() && doktor.muayeneBaslat(k.getHasta())) {
                aktifAcilDoktorlari.put(k.getKayitNo(), doktor);
            } else {
                System.err.println("Aktif acil tedavi doktorla eşleştirilemedi: " + k.getKayitNo());
            }
        }
    }

    boolean ornekDoktorUygun(String doktorNo) {
        if (kayitlar.stream().anyMatch(k -> doktorNo.equals(k.getDoktorNo())
                && (k.getDurum() == AcilKayit.Durum.BEKLIYOR
                    || k.getDurum() == AcilKayit.Durum.TEDAVIDE))) return false;
        if (doktorBulucu == null) return true;
        Doktor d = doktorBulucu.apply(doktorNo);
        return d != null && d.isMusait() && !d.isMuayeneDevamEdiyor();
    }

    void eskiOrnekKaydiDonustur(AcilKayit k, String yeniNo, String yeniSikayet, String yeniDoktor) {
        if (kayitlar.stream().anyMatch(a -> yeniNo.equals(a.getKayitNo())))
            throw new IllegalArgumentException("Kayıt numarası zaten kullanılıyor.");
        Doktor onceki = aktifAcilDoktorlari.remove(k.getKayitNo());
        k.eskiOrnekKaydiDonustur(yeniNo, yeniSikayet, yeniDoktor);
        if (onceki != null) aktifAcilDoktorlari.put(yeniNo, onceki);
    }

    public boolean acilTedavideMi(String doktorNo) {
        return kayitlar.stream().anyMatch(k ->
                k.getDurum() == AcilKayit.Durum.TEDAVIDE
                        && java.util.Objects.equals(k.getDoktorNo(), doktorNo));
    }

    // Constructor
    public AcilServis() {
        kayitlar = new ArrayList<>();
    }

    // Yeni acil kayit ekleme
    // Kayıt eklerken iş kurallarını denetler.
    public void kayitEkle(AcilKayit kayit) {

        if (kayit == null) {
            throw new IllegalArgumentException(
                    "Kayit bos olamaz!");
        }

        for (AcilKayit mevcut : kayitlar) {

            if (mevcut.getKayitNo().equals(kayit.getKayitNo())) {
                throw new IllegalArgumentException(
                        "Bu kayit numarasi zaten mevcut!");
            }

            boolean ayniHasta = java.util.Objects.equals(
                    mevcut.getHasta().getHastaNo(),
                    kayit.getHasta().getHastaNo());

            boolean aktifKayit =
                    mevcut.getDurum() == AcilKayit.Durum.BEKLIYOR ||
                            mevcut.getDurum() == AcilKayit.Durum.TEDAVIDE;

            if (ayniHasta && aktifKayit) {
                throw new IllegalStateException(
                        "Hastanin aktif acil kaydi bulunuyor!");
            }
        }

        kayitlar.add(kayit);
    }

    // Overloading - Hasta bilgileriyle kayit olusturma
    public AcilKayit kayitEkle(String kayitNo, Hasta hasta,
                               String sikayet,
                               AcilKayit.Oncelik oncelik) {
        return kayitEkle(kayitNo, hasta, sikayet, oncelik, java.time.LocalDateTime.now());
    }

    // ACIL_V52_KABUL: aynı iş kuralları ile zaman verilmiş örnek kayıt oluşturur.
    public AcilKayit kayitEkle(String kayitNo, Hasta hasta, String sikayet,
            AcilKayit.Oncelik oncelik, java.time.LocalDateTime kabulZamani) {

        AcilKayit kayit = new AcilKayit(kayitNo, hasta, sikayet, oncelik, kabulZamani);

        kayitEkle(kayit);

        return kayit;
    }

    // Kayit numarasina gore hasta arama
    public AcilKayit kayitBul(String kayitNo) {

        for (AcilKayit kayit : kayitlar) {

            if (kayit.getKayitNo().equals(kayitNo)) {
                return kayit;
            }
        }

        throw new NoSuchElementException(
                "Acil hasta kaydi bulunamadi!");
    }

    // Doktor atama
    // İstenen kayıt üzerinden doktor atama metodunu çağırır.
    public void doktorAta(String kayitNo, String doktorNo) {
        AcilKayit k = kayitBul(kayitNo);
        if (k.getDoktorNo() != null && !k.getDoktorNo().isBlank())
            throw new IllegalStateException("Doktor zaten atanmış; doktor değiştirme işlemini kullanın.");
        doktorMusaitliginiDogrula(k, doktorNo);
        k.doktorAta(doktorNo);
    }


    private void doktorMusaitliginiDogrula(
            AcilKayit secili, String doktorNo) {

        if (doktorNo == null || doktorNo.isBlank()) {
            throw new IllegalStateException(
                    "Önce doktor atanmalıdır.");
        }

        // Ortak personel sistemindeki doktoru kontrol et.
        if (doktorBulucu != null) {
            Doktor doktor = doktorBulucu.apply(doktorNo);

            if (doktor == null) {
                throw new IllegalStateException(
                        "Seçilen doktor personel sisteminde bulunamadı.");
            }

            if (!doktor.isMusait()
                    || doktor.isMuayeneDevamEdiyor()) {
                throw new IllegalStateException(
                        "Doktor şu anda müsait değil.");
            }
        }

        // Başka bir aktif acil kayda atanmış mı?
        for (AcilKayit k : kayitlar) {
            if (k != secili
                    && doktorNo.equals(k.getDoktorNo())
                    && (k.getDurum() == AcilKayit.Durum.BEKLIYOR
                    || k.getDurum() == AcilKayit.Durum.TEDAVIDE)) {

                throw new IllegalStateException(
                        "Doktor başka bir aktif hastaya atanmış.");
            }
        }
    }


    public void doktorDegistir(String kayitNo, String doktorNo) {
        AcilKayit k = kayitBul(kayitNo);
        doktorMusaitliginiDogrula(k, doktorNo);
        k.doktorDegistir(doktorNo);
    }

    // Tedavi baslatma
    // Seçilen kayıt üzerinde tedavi başlangıcını gerçekleştirir.
    public void tedaviBaslat(String kayitNo) {
        AcilKayit k = kayitBul(kayitNo);

        doktorMusaitliginiDogrula(k, k.getDoktorNo());

        if (k.getDurum() != AcilKayit.Durum.BEKLIYOR) {
            throw new IllegalStateException("Hasta bekleme durumunda değil.");
        }

        if (doktorBulucu == null) {
            k.tedaviBaslat();
            return;
        }

        Doktor doktor = doktorBulucu.apply(k.getDoktorNo());

        if (doktor == null) {
            throw new IllegalStateException("Atanan doktor bulunamadı.");
        }

        if (!doktor.muayeneBaslat(k.getHasta())) {
            throw new IllegalStateException("Doktor şu anda müsait değil.");
        }

        try {
            k.tedaviBaslat();
            aktifAcilDoktorlari.put(kayitNo, doktor);
        } catch (RuntimeException e) {
            doktor.muayeneIptalEt();
            throw e;
        }
    }

    // Tedavi tamamlama
    // Seçilen kaydın tedavi sürecini bitirir.
    public void tedaviTamamla(String kayitNo) {
        AcilKayit k = kayitBul(kayitNo);

        k.tedaviTamamla();

        Doktor doktor = aktifAcilDoktorlari.remove(kayitNo);

        if (doktor != null
                && doktor.isMuayeneDevamEdiyor()
                && doktor.getAktifHasta() == k.getHasta()) {
            doktor.muayeneBitir();
        }
    }

    // Kayit iptal etme
    // Kayıt üzerinde iptal işlemini uygular.
    public void kayitIptalEt(String kayitNo) {
        kayitBul(kayitNo).kayitIptalEt();
    }

    // Butun kayitlari getirme
    // Arayüzün kullandığı mevcut acil kayıt listesini döndürür.
    public List<AcilKayit> getKayitlar() {
        return new ArrayList<>(kayitlar);
    }

    // Duruma gore listeleme
    public List<AcilKayit> durumaGoreListele(
            AcilKayit.Durum durum) {

        List<AcilKayit> sonuc = new ArrayList<>();

        for (AcilKayit kayit : kayitlar) {

            if (kayit.getDurum() == durum) {
                sonuc.add(kayit);
            }
        }

        return sonuc;
    }

    // Bekleyen hastalari oncelige gore siralama
    // Bekleyen kayıtları öncelik kuralına göre listeler.
    public List<AcilKayit> bekleyenHastalar() {

        List<AcilKayit> bekleyenler =
                durumaGoreListele(AcilKayit.Durum.BEKLIYOR);

        bekleyenler.sort(
                Comparator.comparing(AcilKayit::getOncelik)
                        .thenComparing(AcilKayit::getKayitZamani)
        );

        return bekleyenler;
    }

    // Toplam kayit sayisi
    public int getToplamKayitSayisi() {
        return kayitlar.size();
    }

    // Bekleyen hasta sayisi
    public int getBekleyenHastaSayisi() {
        return durumaGoreListele(
                AcilKayit.Durum.BEKLIYOR).size();
    }

    // Tedavideki hasta sayisi
    public int getTedavidekiHastaSayisi() {
        return durumaGoreListele(
                AcilKayit.Durum.TEDAVIDE).size();
    }

    // Tamamlanan tedavi sayisi
    public int getTamamlananHastaSayisi() {
        return durumaGoreListele(
                AcilKayit.Durum.TAMAMLANDI).size();
    }

    // Iptal edilen kayit sayisi
    public int getIptalKayitSayisi() {
        return durumaGoreListele(
                AcilKayit.Durum.IPTAL).size();
    }

    // Acil servis istatistiklerini gosterme
    public void istatistikGoster() {

        System.out.println("=== ACIL SERVIS ISTATISTIKLERI ===");
        System.out.println("Toplam kayit: " + getToplamKayitSayisi());
        System.out.println("Bekleyen hasta: " + getBekleyenHastaSayisi());
        System.out.println("Tedavideki hasta: " + getTedavidekiHastaSayisi());
        System.out.println("Tamamlanan: " + getTamamlananHastaSayisi());
        System.out.println("Iptal edilen: " + getIptalKayitSayisi());
    }

    // ACIL_V4_SERVIS_ISLEMLERI
    private AcilKayit cikisKaydiBul(String kayitNo) {
        return getKayitlar().stream()
                .filter(k -> k.getKayitNo().equals(kayitNo))
                .findFirst()
                .orElseThrow(() -> new java.util.NoSuchElementException("Acil kayıt bulunamadı."));
    }

    // Model nesnesindeki güncelleme kurallarını kullanır.
    public void kayitGuncelle(String kayitNo, String sikayet, AcilKayit.Oncelik oncelik) {
        cikisKaydiBul(kayitNo).kayitGuncelle(sikayet, oncelik);
    }

    // İstenen kaydın taburcu işlemini model sınıfına iletir.
    public void taburcuEt(String kayitNo) {
        cikisKaydiBul(kayitNo).taburcuEt();
    }

    // Sevk hedefiyle birlikte kayıt üzerinde sevk işlemi yapar.
    public void sevkEt(String kayitNo, String hedef) {
        AcilKayit k = cikisKaydiBul(kayitNo);

        k.sevkEt(hedef);

        Doktor doktor = aktifAcilDoktorlari.remove(kayitNo);

        if (doktor != null
                && doktor.isMuayeneDevamEdiyor()
                && doktor.getAktifHasta() == k.getHasta()) {
            doktor.muayeneIptalEt();
        }
    }

}