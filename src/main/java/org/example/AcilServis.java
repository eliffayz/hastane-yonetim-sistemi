package org.example;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.NoSuchElementException;

// ACIL_V5_SUNUM_YORUMLARI
// Acil kayıtların iş kurallarını, arama, sıralama ve istatistik işlemlerini yönetir.
public class AcilServis {

    private final ArrayList<AcilKayit> kayitlar;
    private boolean baslangicTamamlandi;
    public boolean baslangicTamamlandi() { return baslangicTamamlandi; }
    public void baslangicTamamlandiIsaretle() { baslangicTamamlandi = true; }
    public void doktorAtamasiniKaldir(String kayitNo) {
        kayitBul(kayitNo).doktorAtamasiniKaldir();
    }
    private java.util.function.Function<String, Doktor> doktorBulucu;
    private java.util.function.Supplier<List<Doktor>> ortakDoktorlar = List::of;
    public void setOrtakDoktorlar(java.util.function.Supplier<List<Doktor>> kaynak) {
        ortakDoktorlar = java.util.Objects.requireNonNull(kaynak);
    }
    public List<Doktor> nobetciDoktorlar() {
        return ortakDoktorlar.get().stream()
                .filter(d -> "Acil Servis".equalsIgnoreCase(d.getDepartman()))
                .filter(d -> "Nöbet".equalsIgnoreCase(d.getVardiya()))
                .sorted(Comparator.comparing(Doktor::getPersonelNo)).toList();
    }
    public AcilKayit nobetciIleKayitEkle(String no, Hasta hasta, String sikayet, AcilKayit.Oncelik oncelik) {
        AcilKayit k = kayitEkle(no, hasta, sikayet, oncelik);
        for (Doktor d : nobetciDoktorlar().stream()
                .sorted(Comparator.comparingLong((Doktor aday) -> bekleyenDoktorYuku(aday.getPersonelNo()))
                        .thenComparing(Doktor::getPersonelNo)).toList()) {
            if (d.isMusait() && !acilTedavideMi(d.getPersonelNo())) {
                doktorAta(k.getKayitNo(), d.getPersonelNo());
                break;
            }
        }
        return k;
    }

    private long bekleyenDoktorYuku(String doktorNo) {
        return kayitlar.stream().filter(k -> k.getDurum() == AcilKayit.Durum.BEKLIYOR
                && (doktorNo.equalsIgnoreCase(k.getDoktorNo())
                    || doktorNo.equalsIgnoreCase(k.getSorumluDoktorNo()))).count();
    }

    public void aktifTedavileriBagla() {
        for (AcilKayit k : kayitlar) {
            if (k.getDurum() == AcilKayit.Durum.BEKLIYOR
                    || k.getDurum() == AcilKayit.Durum.TEDAVIDE) {
                doktorBul(k.getDoktorNo());
            }
        }
    }

    boolean ornekDoktorUygun(String doktorNo) {
        if (doktorNo == null || doktorNo.isBlank()) return false;
        if (aktifDoktorKaydi(doktorNo) != null) return false;

        if (doktorBulucu == null) return true;

        Doktor d = doktorBul(doktorNo);
        return d != null && d.acilTedaviyeHazir();
    }

    void eskiOrnekKaydiDonustur(
            AcilKayit k, String yeniNo,
            String yeniSikayet, String yeniDoktor) {
        if (kayitlar.stream().anyMatch(a ->
                yeniNo.equals(a.getKayitNo()))) {
            throw new IllegalArgumentException(
                    "Kayit numarasi zaten kullaniliyor.");
        }

        k.eskiOrnekKaydiDonustur(
                yeniNo, yeniSikayet, yeniDoktor);
    }

    public void setDoktorBulucu(java.util.function.Function<String, Doktor> doktorBulucu) {
        this.doktorBulucu = java.util.Objects.requireNonNull(doktorBulucu);
    }

    private Doktor doktorBul(String no) {
        if (doktorBulucu == null || no == null || no.isBlank()) return null;
        Doktor doktor = doktorBulucu.apply(no);
        if (doktor != null) doktor.setAcilServis(this);
        return doktor;
    }

    public AcilKayit aktifDoktorKaydi(String doktorNo) {
        return kayitlar.stream().filter(k -> doktorNo != null
                && doktorNo.equalsIgnoreCase(k.getDoktorNo() == null ? "" : k.getDoktorNo())
                && (k.getDurum() == AcilKayit.Durum.BEKLIYOR || k.getDurum() == AcilKayit.Durum.TEDAVIDE))
                .sorted(java.util.Comparator.comparing(k -> k.getDurum() != AcilKayit.Durum.TEDAVIDE))
                .findFirst().orElse(null);
    }

    public boolean acilTedavideMi(String doktorNo) {
        return kayitlar.stream().anyMatch(k -> k.getDurum() == AcilKayit.Durum.TEDAVIDE
                && doktorNo != null && doktorNo.equalsIgnoreCase(k.getDoktorNo()));
    }

    public boolean doktorKaydiVar(String doktorNo) {
        return kayitlar.stream().anyMatch(k -> doktorNo != null && doktorNo.equalsIgnoreCase(k.getDoktorNo()));
    }

    public int tamamlananDoktorMuayeneleri(String doktorNo) {
        return (int) kayitlar.stream().filter(k -> k.getDurum() == AcilKayit.Durum.TAMAMLANDI
                && doktorNo != null && doktorNo.equalsIgnoreCase(k.getDoktorNo())).count();
    }

    public boolean hastaAcilAtamasiVar(String hastaNo) {
        return kayitlar.stream().anyMatch(k -> k.getDoktorNo() != null && !k.getDoktorNo().isBlank()
                && (k.getDurum() == AcilKayit.Durum.BEKLIYOR || k.getDurum() == AcilKayit.Durum.TEDAVIDE)
                && java.util.Objects.equals(hastaNo, k.getHasta().getHastaNo()));
    }

    public boolean tedaviBaslatilabilir(String kayitNo) {
        try {
            AcilKayit k = kayitBul(kayitNo);
            if (k.getDurum() != AcilKayit.Durum.BEKLIYOR) return false;
            doktorMusaitliginiDogrula(k, k.getDoktorNo());
            return true;
        } catch (IllegalStateException | java.util.NoSuchElementException e) {
            return false;
        }
    }

    // Constructor
    public AcilServis() {
        kayitlar = new ArrayList<>();
    }

    // Kimlik kontrolü isimden bağımsızdır.
    private static boolean ayniKimlik(String a, String b) {
        return a != null && b != null && !a.isBlank() && a.trim().equalsIgnoreCase(b.trim());
    }

    public static boolean ayniHasta(Hasta a, Hasta b) {
        return a != null && b != null && (ayniKimlik(a.getHastaNo(), b.getHastaNo())
                || ayniKimlik(a.getTcNo(), b.getTcNo()));
    }

    public boolean aktifHastaKaydiVar(Hasta hasta) {
        return kayitlar.stream().anyMatch(k -> ayniHasta(k.getHasta(), hasta)
                && (k.getDurum() == AcilKayit.Durum.BEKLIYOR
                || k.getDurum() == AcilKayit.Durum.TEDAVIDE
                || (k.getDurum() == AcilKayit.Durum.TAMAMLANDI && k.getCikisSonucu() == null)));
    }

    // Dosyadan yüklenen eski kayıtlar korunur; yeni başvurular bu yolu kullanmaz.
    void kayitlariDosyadanEkle(List<AcilKayit> gelen) {
        java.util.Set<String> numaralar = new java.util.HashSet<>();
        for (AcilKayit k : kayitlar) numaralar.add(k.getKayitNo());
        for (AcilKayit k : gelen) {
            if (!numaralar.add(k.getKayitNo()))
                throw new IllegalArgumentException("Tekrarlanan kayıt numarası: " + k.getKayitNo());
        }
        kayitlar.addAll(gelen);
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

        }
        if (aktifHastaKaydiVar(kayit.getHasta())) {
            throw new IllegalStateException("Bu hastanın açık acil servis kaydı bulunmaktadır.");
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
            Doktor doktor = doktorBul(doktorNo);

            if (doktor == null) {
                throw new IllegalStateException(
                        "Seçilen doktor personel sisteminde bulunamadı.");
            }

            if (!doktor.acilTedaviyeHazir()) {
                throw new IllegalStateException(
                        "Doktor şu anda müsait değil.");
            }
        }

        // Başka bir aktif acil kayda atanmış mı?
        for (AcilKayit k : kayitlar) {
            if (k != secili
                    && doktorNo.equalsIgnoreCase(k.getDoktorNo())
                    && k.getDurum() == AcilKayit.Durum.TEDAVIDE) {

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

        k.tedaviBaslat();
    }

    public void tedaviTamamla(String kayitNo) {
        AcilKayit k = kayitBul(kayitNo);
        k.tedaviTamamla();
        Doktor doktor = doktorBul(k.getDoktorNo());
        if (doktor != null) doktor.acilTedaviSonlandi();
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
    public void sevkEt(String kayitNo, String hedef, String doktorNo) {
        Doktor hedefDoktor = doktorBul(doktorNo);
        if (hedefDoktor == null || !hedef.equalsIgnoreCase(hedefDoktor.getUzmanlikAlani()))
            throw new IllegalArgumentException("Sevk için geçerli bir klinik doktoru seçiniz.");
        AcilKayit kayit = cikisKaydiBul(kayitNo);
        sevkEt(kayitNo, hedef);
        kayit.sevkDoktorunuKaydet(doktorNo, hedefDoktor.getAdSoyad());
    }

    public void sevkEt(String kayitNo, String hedef) {
        AcilKayit k = cikisKaydiBul(kayitNo);

        boolean aktif = k.getDurum() == AcilKayit.Durum.TEDAVIDE;
        k.sevkEt(hedef);
        Doktor doktor = doktorBul(k.getDoktorNo());
        if (aktif && doktor != null) doktor.acilTedaviSonlandi();
    }

}
