package org.example;

import java.io.IOException;
import java.nio.file.*;
import java.util.List;

public class MemnuniyetYonetimiKontrol {
    public static void main(String[] args)throws Exception{
        Path d=Files.createTempDirectory("dc-memnuniyet-test"), p=d.resolve("memnuniyet.properties");
        try{
            var y=new MemnuniyetYonetimi(p);
            var t=GeriBildirimKaydi.Tur.SIKAYET;
            reddet(()->y.ekle("H-01","Acil Servis",GeriBildirimKaydi.Tur.DEGERLENDIRME,0,"Test","Puan yok"));
            var g=y.ekle("H-01","D-01","Acil Servis",t,2,"Bilgilendirme","Test şikâyeti");
            kontrol(g.durum()==GeriBildirimKaydi.Durum.BEKLIYOR,"ilk durum");
            reddet(()->y.coz(g.no(),"İnceleme yok"));
            reddet(()->y.yonlendir(g.no(),"Acil Servis","Aynı birim"));
            y.incelemeyeAl(g.no(),"İnceleme başlatıldı");
            y.yonlendir(g.no(),"Genel Servis","Sorumlu birim");
            kontrol(y.kayitlar().getFirst().durum()==GeriBildirimKaydi.Durum.BEKLIYOR,"yeni birim kuyruğu");
            y.incelemeyeAl(g.no(),"Talep incelendi");
            reddet(()->y.coz(g.no(),""));
            y.coz(g.no(),"Talep karşılandı");
            kontrol(y.kayitlar().getFirst().cozumNotu().equals("Talep karşılandı"),"çözüm notu");
            reddet(()->y.yonlendir(g.no(),"Dahiliye","Kapalı şikâyet"));
            y.yenidenAc(g.no(),"Ek inceleme");
            kontrol(y.kayitlar().getFirst().cozumNotu().isEmpty(),"yeniden açma");
            y.ekle("","Genel Servis",GeriBildirimKaydi.Tur.DEGERLENDIRME,4,"Test","Olumlu");
            y.ekle("","Genel Servis",GeriBildirimKaydi.Tur.ONERI,0,"Test","Puansız");
            var o=MemnuniyetYonetimi.birimOzetleri(y.kayitlar()).getFirst();
            kontrol(o.toplam()==3&&o.puanli()==2&&o.ortalama()==3.0&&o.acik()==1,"puan ve açık şikâyet analizi");
            kontrol(y.ornekleriEkle()==12&&y.ornekleriEkle()==0,"örnekler bir kez eklenir");
            kontrol(y.kayitlar().stream().filter(GeriBildirimKaydi::ornek).allMatch(x->x.hastaNo().isBlank()&&x.doktorNo().isBlank()),"anonim örnekler");
            var tekrar=new MemnuniyetYonetimi(p);
            kontrol(tekrar.kayitlar().size()==15,"kalıcılık");
            kontrol(tekrar.kayitlar().getFirst().hastaNo().equals("H-01"),"hasta bağlantısı");
            kontrol(tekrar.kayitlar().getFirst().birim().equals("Genel Servis"),"yönlendirme kalıcılığı");
            kontrol(tekrar.gecmis().stream().anyMatch(x->x.islem().equals("Şikâyet çözüldü")&&x.kayitNo().equals(g.no())),"çözüm geçmişi korundu");
            kontrol(tekrar.kayitlar().getFirst().doktorNo().equals("D-01"),"doktor bağlantısı ve süreç boyunca kalıcılık");
            // Önceki sürümün kayıtlarında doktor alanı yoktur.
            var eski=new java.util.Properties();
            try(var r=Files.newBufferedReader(p)){eski.load(r);}
            eski.keySet().removeIf(k->k.toString().matches("g\\.\\d+\\.11"));
            try(var w=Files.newBufferedWriter(p)){eski.store(w,"Eski sürüm");}
            var eskiYukleme=new MemnuniyetYonetimi(p);
            kontrol(eskiYukleme.kayitlar().size()==15&&eskiYukleme.kayitlar().getFirst().doktorNo().isEmpty()
                    &&eskiYukleme.kayitlar().getFirst().hastaNo().equals("H-01"),"eski dosya uyumluluğu");
            Files.writeString(p,"surum=0\n");
            try{new MemnuniyetYonetimi(p);throw new AssertionError("Bozuk dosya kabul edildi");}catch(IOException beklenen){}
            kontrol(Files.readString(p).equals("surum=0\n"),"bozuk dosya korunuyor");
            System.out.println("MEMNUNİYET KONTROLLERİ BAŞARILI");
        }finally{Files.deleteIfExists(p);Files.deleteIfExists(d);}
    }
    private static void kontrol(boolean kosul,String ad){if(!kosul)throw new AssertionError(ad);}
    @FunctionalInterface interface Islem {void yap()throws IOException;}
    private static void reddet(Islem i)throws IOException{
        try{i.yap();throw new AssertionError("Geçersiz işlem kabul edildi");}catch(IllegalArgumentException beklenen){}
    }
}
