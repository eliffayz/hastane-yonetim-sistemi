package org.example;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

// ACIL_V5_SUNUM_YORUMLARI
// Bir acil servis başvurusunun bilgilerini ve durum geçişlerini temsil eden model sınıfıdır.
public class AcilKayit {

    public enum Oncelik {
        KIRMIZI, SARI, YESIL
    }

    public enum Durum {
        BEKLIYOR, TEDAVIDE, TAMAMLANDI, IPTAL
    }

    private String kayitNo;
    private final Hasta hasta;
    private String sikayet;
    private Oncelik oncelik;
    private String doktorNo;
    private String sorumluDoktorNo;

    public String getSorumluDoktorNo() { return sorumluDoktorNo; }
    void sorumluDoktorYukle(String no) { sorumluDoktorNo = no; }
    private Durum durum;
    private final LocalDateTime kayitZamani;

    // Acil servis islem gecmisi
    private final java.util.List<String> islemGecmisi =
            new java.util.ArrayList<>();

    private String cikisSonucu;
    private String sevkHedefi;
    private String sevkDoktorNo;
    private String sevkDoktorAdi;
    private LocalDateTime sevkZamani;
    public String getSevkDoktorNo() { return sevkDoktorNo; }
    public String getSevkDoktorAdi() { return sevkDoktorAdi; }
    public LocalDateTime getSevkZamani() { return sevkZamani; }
    void sevkDoktorunuKaydet(String no, String ad) { sevkDoktorNo = no; sevkDoktorAdi = ad; }
    void cikisBilgileriniYukle(String sonuc, String hedef, String no, String ad, LocalDateTime zaman, java.util.List<String> gecmis) {
        cikisSonucu = sonuc; sevkHedefi = hedef; sevkDoktorNo = no; sevkDoktorAdi = ad; sevkZamani = zaman;
        if (!gecmis.isEmpty()) { islemGecmisi.clear(); islemGecmisi.addAll(gecmis); }
    }

    // Normal constructor
    public AcilKayit(String kayitNo, Hasta hasta,
                     String sikayet, Oncelik oncelik) {
        this(kayitNo, hasta, sikayet, oncelik,
                LocalDateTime.now());
    }

    // Tarihli constructor
    public AcilKayit(String kayitNo, Hasta hasta,
                     String sikayet, Oncelik oncelik,
                     LocalDateTime kayitZamani) {

        if (kayitNo == null || kayitNo.isBlank()) {
            throw new IllegalArgumentException(
                    "Kayit numarasi bos olamaz!");
        }

        if (hasta == null) {
            throw new IllegalArgumentException(
                    "Hasta secilmelidir!");
        }

        if (kayitZamani == null) {
            throw new IllegalArgumentException(
                    "Kayit zamani bos olamaz!");
        }

        this.kayitNo = kayitNo;
        this.hasta = hasta;
        setSikayet(sikayet);
        setOncelik(oncelik);

        this.durum = Durum.BEKLIYOR;
        this.kayitZamani = java.util.Objects.requireNonNull(
                kayitZamani, "Kabul zamanı zorunludur.");

        if (kayitZamani.isAfter(LocalDateTime.now()))
            throw new IllegalArgumentException("Kabul zamanı gelecekte olamaz.");
        islemGecmisi.add(kayitZamani.format(DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm:ss"))
                + " · Acil kayıt oluşturuldu.");
    }

    // Sadece eski, bilinen sentetik başlangıç kaydı için bir defalık veri geçişi.
    void eskiOrnekKaydiDonustur(String yeniNo, String yeniSikayet, String yeniDoktor) {
        if (!kayitNo.matches("DEMO-A00[1-6]"))
            throw new IllegalStateException("Yalnızca eski örnek kayıt dönüştürülebilir.");
        kayitNo = java.util.Objects.requireNonNull(yeniNo);
        if (yeniSikayet != null) setSikayet(yeniSikayet);
        if (yeniDoktor != null && doktorNo != null && doktorNo.startsWith("DR-DEMO-")) {
            String oncekiDoktor = doktorNo;
            doktorNo = yeniDoktor;
            if (java.util.Objects.equals(sorumluDoktorNo, oncekiDoktor)) sorumluDoktorNo = yeniDoktor;
            islemGecmisi.replaceAll(satir -> satir.endsWith("Doktor atandı: " + oncekiDoktor)
                    ? satir.substring(0, satir.length() - oncekiDoktor.length()) + yeniDoktor : satir);
        }
    }

    // Getter metotlari

    public String getKayitNo() {
        return kayitNo;
    }

    public Hasta getHasta() {
        return hasta;
    }

    public String getSikayet() {
        return sikayet;
    }

    public Oncelik getOncelik() {
        return oncelik;
    }

    public String getDoktorNo() {
        return doktorNo;
    }

    public Durum getDurum() {
        return durum;
    }

    public LocalDateTime getKayitZamani() {
        return kayitZamani;
    }

    // Setter metotlari

    // Şikâyet alanının boş bırakılmasını engeller.
    public void setSikayet(String sikayet) {
        if (sikayet == null || sikayet.isBlank()) {
            throw new IllegalArgumentException(
                    "Sikayet bos olamaz!");
        }

        this.sikayet = sikayet;
    }

    // Yetkili kullanıcının belirlediği önceliği doğrular.
    public void setOncelik(Oncelik oncelik) {
        if (oncelik == null) {
            throw new IllegalArgumentException(
                    "Oncelik seviyesi secilmelidir!");
        }

        this.oncelik = oncelik;
    }

    // Doktor atama

    // Aktif kayda doktor numarası atar ve işlem geçmişini kaydeder.
    public void doktorAta(String doktorNo) {

        if (durum != Durum.BEKLIYOR ||
                durum == Durum.IPTAL) {
            throw new IllegalStateException(
                    "Kapali kayda doktor atanamaz!");
        }

        if (doktorNo == null || doktorNo.isBlank()) {
            throw new IllegalArgumentException(
                    "Doktor numarasi bos olamaz!");
        }

        if (this.doktorNo != null && !this.doktorNo.isBlank())
            throw new IllegalStateException("Doktor zaten atanmış.");
        this.doktorNo = doktorNo;
        if (sorumluDoktorNo == null) sorumluDoktorNo = doktorNo;
        gecmiseEkle("Doktor atandı: " + doktorNo);
    }

    public void doktorAtamasiniKaldir() {
        if ((durum != Durum.BEKLIYOR && durum != Durum.TEDAVIDE) || doktorNo == null || doktorNo.isBlank())
            throw new IllegalStateException("Kaldırılabilecek doktor ataması yok.");
        String eski = doktorNo;
        doktorNo = null;
        durum = Durum.BEKLIYOR;
        gecmiseEkle("Doktor ataması kaldırıldı: " + eski);
    }

    public void doktorDegistir(String yeniDoktorNo) {
        if (durum != Durum.BEKLIYOR || doktorNo == null || doktorNo.isBlank())
            throw new IllegalStateException("Doktor değişikliği yapılamaz.");
        if (yeniDoktorNo == null || yeniDoktorNo.isBlank() || yeniDoktorNo.equals(doktorNo))
            throw new IllegalArgumentException("Farklı bir doktor seçin.");
        String eski = doktorNo;
        doktorNo = yeniDoktorNo;
        gecmiseEkle("Doktor değiştirildi: " + eski + " → " + doktorNo);
    }

    // Tedavi baslatma

    // İzin verilen durum geçişinde hastayı tedavi sürecine alır.
    public void tedaviBaslat() {

        if (durum != Durum.BEKLIYOR) {
            throw new IllegalStateException(
                    "Hasta bekleme durumunda degil!");
        }

        if (doktorNo == null || doktorNo.isBlank()) {
            throw new IllegalStateException(
                    "Once doktor atanmalidir!");
        }

        durum = Durum.TEDAVIDE;
        gecmiseEkle("Tedavi başlatıldı.");
    }

    // Tedavi tamamlama

    // Tedavi aşamasını tamamlar.
    public void tedaviTamamla() {

        if (durum != Durum.TEDAVIDE) {
            throw new IllegalStateException(
                    "Hasta tedavi durumunda degil!");
        }

        durum = Durum.TAMAMLANDI;
        gecmiseEkle("Tedavi tamamlandı.");
    }

    // Kayit iptal etme

    // Kaydı silmeden iptal durumuna getirir.
    public void kayitIptalEt() {

        if (durum != Durum.BEKLIYOR) {
            throw new IllegalStateException(
                    "Sadece bekleyen kayit iptal edilebilir!");
        }

        durum = Durum.IPTAL;
        gecmiseEkle("Kayıt iptal edildi.");
    }

    // Kayit bilgilerini gosterme

    public void bilgiGoster() {

        DateTimeFormatter formatter =
                DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm");

        System.out.println("Ac il Kayit No: " + kayitNo);
        System.out.println("Hasta No: " + hasta.getHastaNo());
        System.out.println("Hasta: " + hasta.getAdSoyad());
        System.out.println("Sikayet: " + sikayet);
        System.out.println("Oncelik: " + oncelik);

        System.out.println("Doktor No: " +
                (doktorNo == null ? "Atanmadi" : doktorNo));

        System.out.println("Durum: " + durum);

        System.out.println("Kayit Zamani: " +
                kayitZamani.format(formatter));
    }

    // Geçmişin dışarıdan değiştirilmesini önlemek için liste kopyası döndürür.
    public java.util.List<String> getIslemGecmisi() {
        return java.util.List.copyOf(islemGecmisi);
    }

    public String getCikisSonucu() { return cikisSonucu; }
    public String getSevkHedefi() { return sevkHedefi; }

    private void gecmiseEkle(String islem) {
        islemGecmisi.add(LocalDateTime.now().format(
                DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm:ss"))
                + " · " + islem);
    }

    // Aktif kayıttaki şikâyet ve öncelik değişikliğini doğrulayıp geçmişe ekler.
    public void kayitGuncelle(String yeniSikayet, Oncelik yeniOncelik) {
        if (durum != Durum.BEKLIYOR && durum != Durum.TEDAVIDE)
            throw new IllegalStateException("Kapalı kayıt düzenlenemez.");
        if (yeniSikayet == null || yeniSikayet.isBlank() || yeniOncelik == null)
            throw new IllegalArgumentException("Şikâyet ve öncelik zorunludur.");
        if (!this.sikayet.equals(yeniSikayet.trim())) {
            this.sikayet = yeniSikayet.trim();
            gecmiseEkle("Şikâyet bilgisi güncellendi.");
        }
        if (this.oncelik != yeniOncelik) {
            Oncelik eski = this.oncelik;
            this.oncelik = yeniOncelik;
            gecmiseEkle("Öncelik değiştirildi: " + eski + " → " + yeniOncelik);
        }
    }

    // Tedavisi tamamlanan ve çıkışı olmayan kayıt için taburcu sonucunu kaydeder.
    public void taburcuEt() {
        if (durum != Durum.TAMAMLANDI || cikisSonucu != null)
            throw new IllegalStateException("Taburcu için tedavi tamamlanmış ve çıkış kaydı açık olmalıdır.");
        cikisSonucu = "TABURCU";
        gecmiseEkle("Taburcu işlemi kaydedildi.");
    }

    // Sevk hedefini ve çıkış sonucunu kayda işler.
    public void sevkEt(String hedef) {
        if ((durum != Durum.TEDAVIDE && durum != Durum.TAMAMLANDI) || cikisSonucu != null)
            throw new IllegalStateException("Bu kayıt için sevk işlemi yapılamaz.");
        if (hedef == null || hedef.isBlank())
            throw new IllegalArgumentException("Sevk edilen birim veya kurum zorunludur.");
        sevkHedefi = hedef.trim();
        cikisSonucu = "SEVK";
        sevkZamani = LocalDateTime.now();
        durum = Durum.TAMAMLANDI;
        gecmiseEkle("Sevk işlemi kaydedildi: " + sevkHedefi);
    }

}