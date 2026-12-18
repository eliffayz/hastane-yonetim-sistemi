package org.example;

public class Doktor extends Personel {

    private String uzmanlikAlani;
    private String diplomaNo;
    private int deneyimYili;
    private int bakilanHastaSayisi;

    private Hasta aktifHasta;
    private boolean muayeneDevamEdiyor;

    // Constructor
    public Doktor(String ad, String soyad,
                  String tcNo, String telefon,
                  String personelNo, String departman,
                  String vardiya, double maas,
                  String uzmanlikAlani, String diplomaNo,
                  int deneyimYili) {

        super(ad, soyad, tcNo, telefon,
                personelNo, departman, vardiya, maas);

        this.uzmanlikAlani = uzmanlikAlani;
        this.diplomaNo = diplomaNo;
        setDeneyimYili(deneyimYili);
        this.bakilanHastaSayisi = 0;
        this.aktifHasta = null;
        this.muayeneDevamEdiyor = false;
    }

    // Getter ve Setter metotlari

    public String getUzmanlikAlani() {
        return uzmanlikAlani;
    }

    public void setUzmanlikAlani(String uzmanlikAlani) {
        this.uzmanlikAlani = uzmanlikAlani;
    }

    public String getDiplomaNo() {
        return diplomaNo;
    }

    public void setDiplomaNo(String diplomaNo) {
        this.diplomaNo = diplomaNo;
    }

    public int getDeneyimYili() {
        return deneyimYili;
    }

    public void setDeneyimYili(int deneyimYili) {
        if (deneyimYili < 0) {
            throw new IllegalArgumentException(
                    "Deneyim yili negatif olamaz.");
        }

        this.deneyimYili = deneyimYili;
    }

    public int getBakilanHastaSayisi() {
        return bakilanHastaSayisi;
    }

    public Hasta getAktifHasta() {
        return aktifHasta;
    }

    public boolean isMuayeneDevamEdiyor() {
        return muayeneDevamEdiyor;
    }

    // Temel muayene baslatma
    public boolean muayeneBaslat() {
        if (!isMusait() || muayeneDevamEdiyor) {
            return false;
        }

        muayeneDevamEdiyor = true;
        super.setMusait(false);
        return true;
    }

    // Hasta nesnesi ile muayene baslatma
    // Method overloading
    public boolean muayeneBaslat(Hasta hasta) {

        if (hasta == null) {
            throw new IllegalArgumentException(
                    "Hasta bos olamaz.");
        }

        if (!muayeneBaslat()) {
            return false;
        }

        this.aktifHasta = hasta;
        return true;
    }

    // Muayeneyi tamamlama
    public void muayeneBitir() {
        if (!muayeneDevamEdiyor) {
            return;
        }

        bakilanHastaSayisi++;
        aktifHasta = null;
        muayeneDevamEdiyor = false;
        super.setMusait(true);
    }

    // Muayeneyi iptal etme
    public void muayeneIptalEt() {
        if (!muayeneDevamEdiyor) {
            return;
        }

        aktifHasta = null;
        muayeneDevamEdiyor = false;
        super.setMusait(true);
    }

    // Muayene sirasinda musaitlik kontrolu
    @Override
    public void setMusait(boolean musait) {
        if (musait && muayeneDevamEdiyor) {
            throw new IllegalStateException(
                    "Muayene devam ediyor.");
        }

        super.setMusait(musait);
    }

    @Override
    public void musaitlikDegistir() {
        setMusait(!isMusait());
    }

    // Gunluk hasta sayisini sifirlama
    public void hastaSayisiniSifirla() {
        this.bakilanHastaSayisi = 0;
    }

    public String getDoktorUnvani() {
        return "Dr. " + getAdSoyad();
    }

    public String getAktifHastaAdi() {
        if (aktifHasta == null) {
            return "Hasta bulunmuyor";
        }

        return aktifHasta.getAdSoyad();
    }

    // Overriding
    @Override
    public void bilgiGoster() {

        super.bilgiGoster();

        System.out.println("Uzmanlik: " + uzmanlikAlani);
        System.out.println("Diploma No: " + diplomaNo);
        System.out.println("Deneyim Yili: " + deneyimYili);
        System.out.println("Bakilan Hasta Sayisi: "
                + bakilanHastaSayisi);
        System.out.println("Aktif Hasta: "
                + getAktifHastaAdi());
    }
}