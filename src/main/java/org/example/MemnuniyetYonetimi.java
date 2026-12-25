package org.example;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.LocalDateTime;
import java.util.*;

public final class MemnuniyetYonetimi {
    private final Path dosya;
    private Map<String,GeriBildirimKaydi> kayitlar=new LinkedHashMap<>();
    private List<GeriBildirimIslemi> gecmis=new ArrayList<>();

    public MemnuniyetYonetimi(Path dosya)throws IOException{
        this.dosya=Objects.requireNonNull(dosya).toAbsolutePath();yukle();
    }
    public List<GeriBildirimKaydi> kayitlar(){return List.copyOf(kayitlar.values());}
    public List<GeriBildirimIslemi> gecmis(){return List.copyOf(gecmis);}

    public GeriBildirimKaydi ekle(String hastaNo,String birim,GeriBildirimKaydi.Tur tur,int puan,
                                  String konu,String aciklama)throws IOException{
        return ekle(hastaNo,"",birim,tur,puan,konu,aciklama);
    }

    public GeriBildirimKaydi ekle(String hastaNo,String doktorNo,String birim,GeriBildirimKaydi.Tur tur,int puan,
                                  String konu,String aciklama)throws IOException{
        String no;
        do{no="GB-"+UUID.randomUUID().toString().substring(0,8).toUpperCase(Locale.ROOT);}
        while(kayitlar.containsKey(no));
        var g=new GeriBildirimKaydi(no,LocalDateTime.now(),hastaNo,birim,tur,puan,konu,aciklama,
                tur==GeriBildirimKaydi.Tur.SIKAYET?GeriBildirimKaydi.Durum.BEKLIYOR:GeriBildirimKaydi.Durum.KAYDEDILDI,"",false,doktorNo);
        degistir(null,g,"Yeni geri bildirim","Kayıt oluşturuldu.");
        return g;
    }

    public void yonlendir(String no,String birim,String not)throws IOException{
        var eski=acikSikayet(no);
        String hedef=GeriBildirimKaydi.zorunlu(birim,"Hedef birim",150);
        if(eski.birim().equals(hedef))throw new IllegalArgumentException("Farklı bir birim seçin.");
        String neden=GeriBildirimKaydi.zorunlu(not,"Yönlendirme açıklaması",1000);
        // Yeni birim şikâyeti yeniden kendi inceleme kuyruğuna alır.
        var yeni=eski.guncelle(hedef,GeriBildirimKaydi.Durum.BEKLIYOR,"");
        degistir(eski,yeni,"Birime yönlendirildi",eski.birim()+" → "+hedef+" | "+neden);
    }

    public void incelemeyeAl(String no,String not)throws IOException{
        var eski=acikSikayet(no);
        if(eski.durum()!=GeriBildirimKaydi.Durum.BEKLIYOR)
            throw new IllegalArgumentException("Sadece bekleyen şikâyet incelemeye alınabilir.");
        degistir(eski,eski.guncelle(eski.birim(),GeriBildirimKaydi.Durum.INCELENIYOR,""),
                "İnceleme başlatıldı",GeriBildirimKaydi.zorunlu(not,"İnceleme açıklaması",1000));
    }

    public void coz(String no,String not)throws IOException{
        var eski=acikSikayet(no);
        if(eski.durum()!=GeriBildirimKaydi.Durum.INCELENIYOR)
            throw new IllegalArgumentException("Şikâyet çözülmeden önce incelemeye alınmalıdır.");
        String cozum=GeriBildirimKaydi.zorunlu(not,"Çözüm açıklaması",1000);
        degistir(eski,eski.guncelle(eski.birim(),GeriBildirimKaydi.Durum.COZULDU,cozum),"Şikâyet çözüldü",cozum);
    }

    public void yenidenAc(String no,String not)throws IOException{
        var eski=bul(no);
        if(eski.tur()!=GeriBildirimKaydi.Tur.SIKAYET||eski.durum()!=GeriBildirimKaydi.Durum.COZULDU)
            throw new IllegalArgumentException("Sadece çözülen şikâyet yeniden açılabilir.");
        String neden=GeriBildirimKaydi.zorunlu(not,"Yeniden açma nedeni",1000);
        degistir(eski,eski.guncelle(eski.birim(),GeriBildirimKaydi.Durum.BEKLIYOR,""),"Şikâyet yeniden açıldı",neden);
    }

    private GeriBildirimKaydi bul(String no){
        var g=kayitlar.get(no);
        if(g==null)throw new IllegalArgumentException("Geri bildirim bulunamadı.");
        return g;
    }
    private GeriBildirimKaydi acikSikayet(String no){
        var g=bul(no);
        if(!g.acikSikayet())throw new IllegalArgumentException("Sadece açık şikâyetler üzerinde işlem yapılabilir.");
        return g;
    }
    private GeriBildirimIslemi islem(GeriBildirimKaydi eski,GeriBildirimKaydi yeni,String ad,String not){
        return new GeriBildirimIslemi(LocalDateTime.now(),yeni.no(),ad,eski==null?"—":eski.durum().toString(),
                yeni.durum().toString(),yeni.birim(),not);
    }
    private void degistir(GeriBildirimKaydi eski,GeriBildirimKaydi yeni,String ad,String not)throws IOException{
        var liste=new LinkedHashMap<>(kayitlar);var h=new ArrayList<>(gecmis);
        liste.put(yeni.no(),yeni);h.add(islem(eski,yeni,ad,not));kaydet(liste,h);
    }

    /** Kurgusal kayıtlar gerçek hasta veya doktor numarası ile ilişkilendirilmez. */
    public int ornekleriEkle()throws IOException{
        record Ornek(String birim,GeriBildirimKaydi.Tur tur,int puan,String konu,String aciklama,int asama){}
        var d=GeriBildirimKaydi.Tur.DEGERLENDIRME;var s=GeriBildirimKaydi.Tur.SIKAYET;var o=GeriBildirimKaydi.Tur.ONERI;
        List<Ornek> ornekler=List.of(
                new Ornek("Genel Servis",d,5,"Personel iletişimi","Bilgilendirme açık ve anlaşılırdı.",0),
                new Ornek("Acil Servis",d,4,"Karşılama","Kayıt sırasında gerekli yönlendirmeler yapıldı.",0),
                new Ornek("Poliklinikler",d,5,"Randevu süreci","Randevu akışı düzenliydi.",0),
                new Ornek("Dahiliye",d,4,"Servis deneyimi","Personel iletişiminden memnun kaldım.",0),
                new Ornek("Cerrahi Servis",d,5,"Genel memnuniyet","Oda düzeni ve iletişim olumluydu.",0),
                new Ornek("Laboratuvar",d,3,"Bilgilendirme","Sonuçlara erişim hakkında daha net bilgi verilebilir.",0),
                new Ornek("Acil Servis",s,2,"Bekleme süreci","Bekleme süresi konusunda bilgilendirme talep edildi.",1),
                new Ornek("Poliklinikler",s,2,"Randevu yönlendirmesi","Kayıt sırasında birim yönlendirmesi anlaşılır değildi.",2),
                new Ornek("Genel Servis",s,3,"Oda düzeni","Oda içindeki bir malzemenin değiştirilmesi istendi.",3),
                new Ornek("Laboratuvar",s,0,"Sonuç bilgilendirmesi","Sonuçların ne zaman hazır olacağı hakkında bilgi istendi.",1),
                new Ornek("Özel Hasta Odaları",o,4,"Konfor","Odalarda daha görünür yönlendirme kartları önerildi.",0),
                new Ornek("Dahiliye",o,0,"İletişim","Birim iletişim bilgilerinin görünür olması önerildi.",0)
        );
        var liste=new LinkedHashMap<>(kayitlar);var h=new ArrayList<>(gecmis);
        int eklenen=0;
        for(int i=0;i<ornekler.size();i++){
            String no=String.format(Locale.ROOT,"ORN-GB%02d",i+1);
            if(liste.containsKey(no))continue;
            Ornek x=ornekler.get(i);
            LocalDateTime zaman=LocalDateTime.now().minusDays(ornekler.size()-i);
            var g=new GeriBildirimKaydi(no,zaman,"",x.birim(),x.tur(),x.puan(),x.konu(),x.aciklama(),
                    x.tur()==s?GeriBildirimKaydi.Durum.BEKLIYOR:GeriBildirimKaydi.Durum.KAYDEDILDI,"",true);
            h.add(new GeriBildirimIslemi(zaman,no,"Yeni geri bildirim","—",g.durum().toString(),g.birim(),"Kurgusal örnek kayıt"));
            if(x.asama()>=2){
                var yeni=g.guncelle(g.birim(),GeriBildirimKaydi.Durum.INCELENIYOR,"");
                h.add(new GeriBildirimIslemi(zaman.plusHours(2),no,"İnceleme başlatıldı",g.durum().toString(),
                        yeni.durum().toString(),g.birim(),"Örnek inceleme"));g=yeni;
            }
            if(x.asama()==3){
                String not="Örnek çözüm: Talep ilgili birim tarafından karşılandı.";
                var yeni=g.guncelle(g.birim(),GeriBildirimKaydi.Durum.COZULDU,not);
                h.add(new GeriBildirimIslemi(zaman.plusHours(5),no,"Şikâyet çözüldü",g.durum().toString(),
                        yeni.durum().toString(),g.birim(),not));g=yeni;
            }
            liste.put(no,g);eklenen++;
        }
        if(eklenen>0)kaydet(liste,h);
        return eklenen;
    }

    public record BirimOzeti(String birim,int toplam,int puanli,double ortalama,long acik,long cozuldu){}
    public static List<BirimOzeti> birimOzetleri(List<GeriBildirimKaydi> liste){
        Map<String,List<GeriBildirimKaydi>> gruplar=new TreeMap<>();
        liste.forEach(g->gruplar.computeIfAbsent(g.birim(),k->new ArrayList<>()).add(g));
        List<BirimOzeti> sonuc=new ArrayList<>();
        gruplar.forEach((b,k)->{
            int puanli=(int)k.stream().filter(g->g.puan()>0).count();
            double ortalama=k.stream().filter(g->g.puan()>0).mapToInt(GeriBildirimKaydi::puan).average().orElse(0);
            sonuc.add(new BirimOzeti(b,k.size(),puanli,ortalama,
                    k.stream().filter(GeriBildirimKaydi::acikSikayet).count(),
                    k.stream().filter(g->g.durum()==GeriBildirimKaydi.Durum.COZULDU).count()));
        });return List.copyOf(sonuc);
    }

    private void kaydet(Map<String,GeriBildirimKaydi> liste,List<GeriBildirimIslemi> islemListesi)throws IOException{
        Properties p=new Properties();p.setProperty("surum","1");p.setProperty("kayit.sayisi",Integer.toString(liste.size()));int i=0;
        for(var g:liste.values())yaz(p,"g."+i+++".",g.no(),g.zaman().toString(),g.hastaNo(),g.birim(),g.tur().name(),
                Integer.toString(g.puan()),g.konu(),g.aciklama(),g.durum().name(),g.cozumNotu(),Boolean.toString(g.ornek()),g.doktorNo());
        p.setProperty("islem.sayisi",Integer.toString(islemListesi.size()));i=0;
        for(var h:islemListesi)yaz(p,"h."+i+++".",h.zaman().toString(),h.kayitNo(),h.islem(),h.onceki(),h.sonraki(),h.birim(),h.aciklama());
        Files.createDirectories(dosya.getParent());Path tmp=Files.createTempFile(dosya.getParent(),"memnuniyet-",".tmp");
        try{
            try(Writer w=Files.newBufferedWriter(tmp,StandardCharsets.UTF_8)){p.store(w,"DC MEDICA Memnuniyet Yönetimi");}
            try{Files.move(tmp,dosya,StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);}
            catch(AtomicMoveNotSupportedException e){Files.move(tmp,dosya,StandardCopyOption.REPLACE_EXISTING);}
            kayitlar=liste;gecmis=islemListesi;
        }finally{Files.deleteIfExists(tmp);}
    }
    private static void yaz(Properties p,String a,String... v){for(int i=0;i<v.length;i++)p.setProperty(a+i,v[i]);}
    private static String oku(Properties p,String a,int i){return Objects.requireNonNull(p.getProperty(a+i),"Eksik geri bildirim alanı.");}
    private void yukle()throws IOException{
        if(Files.notExists(dosya))return;Properties p=new Properties();
        try(Reader r=Files.newBufferedReader(dosya,StandardCharsets.UTF_8)){
            p.load(r);if(!"1".equals(p.getProperty("surum")))throw new IllegalArgumentException("Dosya sürümü desteklenmiyor.");
            int n=Integer.parseInt(p.getProperty("kayit.sayisi")),h=Integer.parseInt(p.getProperty("islem.sayisi"));
            if(n<0||h<0)throw new IllegalArgumentException("Geçersiz kayıt sayısı.");
            for(int i=0;i<n;i++){
                String a="g."+i+".";
                String ornek=oku(p,a,10);if(!ornek.equals("true")&&!ornek.equals("false"))throw new IllegalArgumentException("Geçersiz örnek kaydı.");
                var g=new GeriBildirimKaydi(oku(p,a,0),LocalDateTime.parse(oku(p,a,1)),oku(p,a,2),oku(p,a,3),
                        GeriBildirimKaydi.Tur.valueOf(oku(p,a,4)),Integer.parseInt(oku(p,a,5)),oku(p,a,6),oku(p,a,7),
                        GeriBildirimKaydi.Durum.valueOf(oku(p,a,8)),oku(p,a,9),Boolean.parseBoolean(ornek),p.getProperty(a+11,""));
                if(kayitlar.putIfAbsent(g.no(),g)!=null)throw new IllegalArgumentException("Yinelenen geri bildirim numarası.");
            }
            for(int i=0;i<h;i++){
                String a="h."+i+".";
                var x=new GeriBildirimIslemi(LocalDateTime.parse(oku(p,a,0)),oku(p,a,1),oku(p,a,2),oku(p,a,3),
                        oku(p,a,4),oku(p,a,5),oku(p,a,6));
                if(!kayitlar.containsKey(x.kayitNo()))throw new IllegalArgumentException("Geçmiş kaydının geri bildirimi yok.");
                gecmis.add(x);
            }
        }catch(RuntimeException e){throw new IOException("Geri bildirim verisi okunamadı; mevcut dosya korunuyor.",e);}
    }
}
