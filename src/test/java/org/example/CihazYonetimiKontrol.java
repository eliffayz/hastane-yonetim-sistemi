package org.example;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;

public class CihazYonetimiKontrol {
    public static void main(String[] args) throws Exception {
        Path d=Files.createTempDirectory("dc-cihaz-test"), f=d.resolve("cihazlar.properties");
        try {
            LocalDate bugun=LocalDate.now();
            var y=new CihazYonetimi(f);
            y.ekle(new CihazKaydi("C1","Monitör","SER1","Acil Servis",bugun.minusDays(20),
                    bugun.plusDays(5),CihazKaydi.Durum.AKTIF));
            kontrol(y.cihazlar().getFirst().yaklasan(),"yaklaşan bakım");
            reddet(()->y.ekle(new CihazKaydi("C2","Monitör","SER1","Genel Servis",null,
                    bugun.plusDays(30),CihazKaydi.Durum.AKTIF)));
            reddet(()->y.bakimTamamla("C1",bugun.plusDays(60),"Başlatılmadı"));
            y.arizaBildir("C1","Test arıza kaydı");
            kontrol(y.cihazlar().getFirst().durum()==CihazKaydi.Durum.ARIZALI,"arıza bildirimi");
            reddet(()->y.arizaBildir("C1","Tekrar arıza"));
            y.bakimBaslat("C1","Teknik inceleme");
            reddet(()->y.bakimTamamla("C1",bugun,"Geçersiz tarih"));
            y.bakimTamamla("C1",bugun.plusDays(90),"Test bakım tamamlandı");
            kontrol(y.cihazlar().getFirst().durum()==CihazKaydi.Durum.AKTIF,"bakım sonrası durum");
            kontrol(y.cihazlar().getFirst().sonBakim().equals(bugun),"son bakım tarihi");
            y.bakimPlanla("C1",bugun.plusDays(70),"Test planı");
            y.duzenle("C1","Hasta monitörü","SER1","Genel Servis");
            kontrol(y.ornekleriEkle()==12,"örnek cihaz sayısı");
            kontrol(y.ornekleriEkle()==0,"örnek tekrar engeli");
            var t=new CihazYonetimi(f);
            kontrol(t.cihazlar().size()==13,"kalıcılık");
            kontrol(t.cihazlar().getFirst().birim().equals("Genel Servis"),"Türkçe birim kalıcılığı");
            kontrol(t.cihazlar().getFirst().sonrakiBakim().equals(bugun.plusDays(70)),"plan kalıcılığı");
            kontrol(t.cihazlar().stream().anyMatch(CihazKaydi::gecikmis),"gecikmiş örnek");
            kontrol(t.cihazlar().stream().filter(c->c.durum()==CihazKaydi.Durum.ARIZALI).count()==2,"örnek arızalar");
            t.hizmetDisi("C1","Örnek envanterden çıkarma");
            reddet(()->t.bakimBaslat("C1","Hizmet dışı"));
            kontrol(new CihazYonetimi(f).cihazlar().getFirst().durum()==CihazKaydi.Durum.HIZMET_DISI,"hizmet dışı kalıcılığı");
            Files.writeString(f,"surum=0\n");
            try{new CihazYonetimi(f);throw new AssertionError("Bozuk dosya kabul edildi");}catch(IOException beklenen){}
            kontrol(Files.readString(f).equals("surum=0\n"),"bozuk dosya korunuyor");
            System.out.println("CİHAZ KONTROLLERİ BAŞARILI");
        } finally {Files.deleteIfExists(f);Files.deleteIfExists(d);}
    }
    private static void kontrol(boolean kosul,String ad){if(!kosul)throw new AssertionError(ad);}
    @FunctionalInterface interface Islem{void yap()throws IOException;}
    private static void reddet(Islem i)throws IOException{
        try{i.yap();throw new AssertionError("Geçersiz işlem kabul edildi");}catch(IllegalArgumentException beklenen){}
    }
}
