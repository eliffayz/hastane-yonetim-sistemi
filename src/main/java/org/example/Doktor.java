package org.example;

public class Doktor extends Personel {

    private String uzmanlikAlani;
    private String diplomaNo;
    private int deneyimYili;
    private int bakilanHastaSayisi;

    private Hasta aktifHasta;
    private boolean muayeneDevamEdiyor;

    // Unvan ve düzenlenebilir profil bilgileri
    private String unvan = "Dr.";
    private String eposta = "";
    private String poliklinik = "";
    private String oda = "";
    private int ornekProfilNo;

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

    public String getUzmanlikAlani() { return uzmanlikAlani; }
    public void setUzmanlikAlani(String uzmanlikAlani) { this.uzmanlikAlani = uzmanlikAlani; }
    public String getDiplomaNo() { return diplomaNo; }
    public void setDiplomaNo(String diplomaNo) { this.diplomaNo = diplomaNo; }
    public int getDeneyimYili() { return deneyimYili; }
    public void setDeneyimYili(int deneyimYili) {
        if (deneyimYili < 0) {
            throw new IllegalArgumentException("Deneyim yili negatif olamaz.");
        }
        this.deneyimYili = deneyimYili;
    }

    public String getUnvan() { return unvan; }
    public void setUnvan(String unvan) {
        if (unvan == null || unvan.isBlank()) {
            throw new IllegalArgumentException("Unvan boş olamaz.");
        }
        this.unvan = unvan.strip();
    }

    public String getEposta() { return eposta; }
    public void setEposta(String eposta) { this.eposta = eposta == null ? "" : eposta.strip(); }
    public String getPoliklinik() { return poliklinik; }
    public void setPoliklinik(String poliklinik) { this.poliklinik = poliklinik == null ? "" : poliklinik.strip(); }
    public String getOda() { return oda; }
    public void setOda(String oda) { this.oda = oda == null ? "" : oda.strip(); }

    // Örnek biyografiyi değiştirilebilir sicil numarasından bağımsız tutar.
    int getOrnekProfilNo() { return ornekProfilNo; }
    void setOrnekProfilNo(int no) { ornekProfilNo = no; }

    public int getBakilanHastaSayisi() { return bakilanHastaSayisi; }

    // Yerel kayıt yüklenirken kullanılır; muayene akışını başlatmaz.
    void kayitliMuayeneSayisiniYukle(int sayi) {
        if (sayi < 0) throw new IllegalArgumentException("Muayene sayısı negatif olamaz.");
        bakilanHastaSayisi = sayi;
    }
    public Hasta getAktifHasta() { return aktifHasta; }
    public boolean isMuayeneDevamEdiyor() { return muayeneDevamEdiyor; }

    public boolean muayeneBaslat() {
        if (!isMusait() || muayeneDevamEdiyor) {
            return false;
        }
        muayeneDevamEdiyor = true;
        super.setMusait(false);
        return true;
    }

    // Method overloading
    public boolean muayeneBaslat(Hasta hasta) {
        if (hasta == null) {
            throw new IllegalArgumentException("Hasta bos olamaz.");
        }
        if (!muayeneBaslat()) {
            return false;
        }
        this.aktifHasta = hasta;
        return true;
    }

    public void muayeneBitir() {
        if (!muayeneDevamEdiyor) return;
        bakilanHastaSayisi++;
        aktifHasta = null;
        muayeneDevamEdiyor = false;
        super.setMusait(true);
    }

    public void muayeneIptalEt() {
        if (!muayeneDevamEdiyor) return;
        aktifHasta = null;
        muayeneDevamEdiyor = false;
        super.setMusait(true);
    }

    @Override
    public void setMusait(boolean musait) {
        if (musait && muayeneDevamEdiyor) {
            throw new IllegalStateException("Muayene devam ediyor.");
        }
        super.setMusait(musait);
    }

    @Override
    public void musaitlikDegistir() { setMusait(!isMusait()); }

    public void hastaSayisiniSifirla() { this.bakilanHastaSayisi = 0; }

    public String getDoktorUnvani() {
        return unvan + " " + getAdSoyad();
    }

    public String getAktifHastaAdi() {
        return aktifHasta == null ? "Hasta bulunmuyor" : aktifHasta.getAdSoyad();
    }

    // Overriding
    @Override
    public void bilgiGoster() {
        super.bilgiGoster();
        System.out.println("Unvan: " + unvan);
        System.out.println("Uzmanlik: " + uzmanlikAlani);
        System.out.println("Diploma No: " + diplomaNo);
        System.out.println("Deneyim Yili: " + deneyimYili);
        System.out.println("Bakilan Hasta Sayisi: " + bakilanHastaSayisi);
        System.out.println("Aktif Hasta: " + getAktifHastaAdi());
    }
}
