package org.example;

public class Doktor extends Personel {

    private String uzmanlikAlani;
    private String diplomaNo;
    private int deneyimYili;
    private int bakilanHastaSayisi;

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

    // Hasta muayenesini baslatma
    public boolean muayeneBaslat() {
        if (!isMusait()) {
            return false;
        }

        setMusait(false);
        return true;
    }

    // Muayeneyi bitirme
    public void muayeneBitir() {
        if (!isMusait()) {
            bakilanHastaSayisi++;
            setMusait(true);
        }
    }

    // Gunluk hasta sayisini sifirlama
    public void hastaSayisiniSifirla() {
        this.bakilanHastaSayisi = 0;
    }

    // Doktorun unvanli adini getirme
    public String getDoktorUnvani() {
        return "Dr. " + getAdSoyad();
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
    }
}