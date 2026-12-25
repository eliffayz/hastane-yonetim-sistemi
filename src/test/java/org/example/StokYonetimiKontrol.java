package org.example;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;

/** Bağımsız stok iş kuralları ve veri kalıcılığı kontrolü. */
public class StokYonetimiKontrol {
    public static void main(String[] args) throws Exception {
        Path dizin = Files.createTempDirectory("dc-stock-test");
        Path dosya = dizin.resolve("stok.properties");
        try {
            StokYonetimi stok = new StokYonetimi(dosya);
            stok.ekle(new StokMalzeme("A-1","Steril gazlı bez","Sarf","P1","Kutu",
                    LocalDate.now().plusDays(20),5,10));
            kontrol(stok.malzemeler().getFirst().tarihiYaklasan(), "SKT uyarısı");
            kontrol(stok.hareketler().size() == 2, "başlangıç stoku geçmişi");
            reddet(() -> stok.ekle(stok.malzemeler().getFirst()));
            stok.hareketEkle("A-1",StokHareketi.Tur.DAGITIM,6,"Genel Servis","Servis talebi");
            kontrol(stok.malzemeler().getFirst().kritik(), "kritik stok");
            reddet(() -> stok.hareketEkle("A-1",StokHareketi.Tur.CIKIS,5,null,"Yetersiz miktar"));
            reddet(() -> stok.hareketEkle("A-1",StokHareketi.Tur.DAGITIM,1,null,"Eksik hedef"));
            reddet(() -> stok.hareketEkle("A-1",StokHareketi.Tur.GIRIS,0,null,"Sıfır miktar"));
            reddet(() -> stok.sil("A-1"));
            kontrol(stok.malzemeler().getFirst().miktar() == 4, "reddedilen işlemler stoğu değiştirmedi");
            StokYonetimi tekrar = new StokYonetimi(dosya);
            kontrol(tekrar.malzemeler().getFirst().ad().equals("Steril gazlı bez"), "Türkçe kalıcılık");
            kontrol(tekrar.malzemeler().getFirst().miktar() == 4, "kaydedilmiş miktar");
            kontrol(tekrar.hareketler().getLast().hedef().equals("Genel Servis"), "dağıtım geçmişi");
            tekrar.duzenle(new StokMalzeme("A-1","Gazlı bez","Sarf","P1","Kutu",
                    LocalDate.now().minusDays(1),5,4));
            reddet(() -> tekrar.hareketEkle("A-1",StokHareketi.Tur.DAGITIM,1,"Genel Servis","SKT geçmiş"));
            reddet(() -> tekrar.hareketEkle("A-1",StokHareketi.Tur.GIRIS,1,null,"SKT geçmiş"));
            tekrar.hareketEkle("A-1",StokHareketi.Tur.CIKIS,4,null,"İmha");
            tekrar.sil("A-1");
            StokYonetimi son = new StokYonetimi(dosya);
            kontrol(son.malzemeler().isEmpty(), "silme kalıcılığı");
            kontrol(son.hareketler().size() == 6, "silme geçmişi korundu");
            reddet(() -> son.ekle(new StokMalzeme("A-1","Yeni","Sarf","P2","Adet",null,1,0)));
            Files.writeString(dosya,"surum=0\n");
            try { new StokYonetimi(dosya); throw new AssertionError("Bozuk dosya kabul edildi"); }
            catch (IOException beklenen) { }
            kontrol(Files.readString(dosya).equals("surum=0\n"),"bozuk dosya korunuyor");
            System.out.println("STOK KONTROLLERİ BAŞARILI");
        } finally {
            Files.deleteIfExists(dosya);
            Files.deleteIfExists(dizin);
        }
    }

    private static void kontrol(boolean kosul,String ad) {
        if (!kosul) throw new AssertionError(ad);
    }

    @FunctionalInterface interface Islem { void yap() throws IOException; }
    private static void reddet(Islem islem) throws IOException {
        try { islem.yap(); throw new AssertionError("Geçersiz işlem kabul edildi"); }
        catch (IllegalArgumentException beklenen) { }
    }
}
