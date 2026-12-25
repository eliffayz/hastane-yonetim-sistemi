package org.example;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

public final class CihazYonetimi {
    private final Path dosya;
    private Map<String, CihazKaydi> cihazlar = new LinkedHashMap<>();
    private List<CihazIslemi> gecmis = new ArrayList<>();

    public CihazYonetimi(Path dosya) throws IOException {
        this.dosya = Objects.requireNonNull(dosya).toAbsolutePath();
        yukle();
    }
    public List<CihazKaydi> cihazlar() { return List.copyOf(cihazlar.values()); }
    public List<CihazIslemi> gecmis() { return List.copyOf(gecmis); }

    public void ekle(CihazKaydi c) throws IOException {
        if (cihazlar.containsKey(c.kod())) throw new IllegalArgumentException("Cihaz kodu zaten kayıtlı.");
        seriKontrol(c);
        if (c.durum() != CihazKaydi.Durum.AKTIF)
            throw new IllegalArgumentException("Yeni cihaz aktif kaydedilmeli; durum işlemleri ayrıca yapılır.");
        degistir(null,c,"Cihaz kaydı","Yeni cihaz envantere eklendi.");
    }

    public void duzenle(String kod, String ad, String seri, String birim) throws IOException {
        CihazKaydi eski = bul(kod);
        if (eski.durum() == CihazKaydi.Durum.HIZMET_DISI)
            throw new IllegalArgumentException("Hizmet dışı cihazın bilgileri değiştirilemez.");
        CihazKaydi yeni = new CihazKaydi(kod,ad,seri,birim,eski.sonBakim(),eski.sonrakiBakim(),eski.durum());
        seriKontrol(yeni);
        degistir(eski,yeni,"Bilgi güncelleme","Cihaz bilgileri güncellendi. Önceki birim: " + eski.birim()
                + " | Önceki seri: " + eski.seriNo() + " | Önceki ad: " + eski.ad());
    }

    public void arizaBildir(String kod, String not) throws IOException {
        CihazKaydi c = bul(kod);
        if (c.durum() != CihazKaydi.Durum.AKTIF)
            throw new IllegalArgumentException("Sadece aktif cihaz için yeni arıza bildirilebilir.");
        degistir(c,c.durumla(CihazKaydi.Durum.ARIZALI),"Arıza bildirimi",CihazKaydi.zorunlu(not,"Arıza açıklaması"));
    }

    public void bakimBaslat(String kod, String not) throws IOException {
        CihazKaydi c = bul(kod);
        if (c.durum() != CihazKaydi.Durum.AKTIF && c.durum() != CihazKaydi.Durum.ARIZALI)
            throw new IllegalArgumentException("Bakım sadece aktif veya arızalı cihazda başlatılabilir.");
        degistir(c,c.durumla(CihazKaydi.Durum.BAKIMDA),"Bakım başlatıldı",CihazKaydi.zorunlu(not,"Bakım açıklaması"));
    }

    public void bakimTamamla(String kod, LocalDate yeniTarih, String not) throws IOException {
        CihazKaydi c = bul(kod);
        if (c.durum() != CihazKaydi.Durum.BAKIMDA)
            throw new IllegalArgumentException("Bakım tamamlanmadan önce başlatılmalıdır.");
        if (yeniTarih == null || !yeniTarih.isAfter(LocalDate.now()))
            throw new IllegalArgumentException("Sonraki bakım tarihi bugünden sonra olmalıdır.");
        String notMetni = CihazKaydi.zorunlu(not,"Bakım sonucu");
        CihazKaydi yeni = c.tarihle(LocalDate.now(),yeniTarih,CihazKaydi.Durum.AKTIF);
        degistir(c,yeni,"Bakım tamamlandı",notMetni + " | Sonraki bakım: " + yeniTarih);
    }

    public void bakimPlanla(String kod, LocalDate tarih, String not) throws IOException {
        CihazKaydi c = bul(kod);
        if (c.durum() == CihazKaydi.Durum.HIZMET_DISI)
            throw new IllegalArgumentException("Hizmet dışı cihaz için bakım planlanamaz.");
        if (tarih == null || tarih.isBefore(LocalDate.now()))
            throw new IllegalArgumentException("Yeni bakım tarihi geçmişte olamaz.");
        String aciklama = CihazKaydi.zorunlu(not,"Plan açıklaması");
        degistir(c,c.tarihle(c.sonBakim(),tarih,c.durum()),"Bakım planı değişti",
                aciklama + " | " + c.sonrakiBakim() + " → " + tarih);
    }

    public void hizmetDisi(String kod, String not) throws IOException {
        CihazKaydi c = bul(kod);
        if (c.durum() == CihazKaydi.Durum.HIZMET_DISI)
            throw new IllegalArgumentException("Cihaz zaten hizmet dışı.");
        degistir(c,c.durumla(CihazKaydi.Durum.HIZMET_DISI),"Hizmet dışına alındı",
                CihazKaydi.zorunlu(not,"Hizmet dışına alma nedeni"));
    }

    private CihazKaydi bul(String kod) {
        CihazKaydi c = cihazlar.get(kod);
        if (c == null) throw new IllegalArgumentException("Cihaz bulunamadı.");
        return c;
    }

    private void seriKontrol(CihazKaydi yeni) {
        if (cihazlar.values().stream().anyMatch(c -> !c.kod().equals(yeni.kod()) && c.seriNo().equals(yeni.seriNo())))
            throw new IllegalArgumentException("Bu seri numarası zaten başka cihaza ait.");
    }

    private CihazIslemi islem(CihazKaydi eski,CihazKaydi yeni,String baslik,String not) {
        return new CihazIslemi(LocalDateTime.now(),yeni.kod(),yeni.ad(),yeni.birim(),baslik,
                eski == null ? "—" : eski.durum().toString(),yeni.durum().toString(),not);
    }

    private void degistir(CihazKaydi eski,CihazKaydi yeni,String baslik,String not) throws IOException {
        var liste = new LinkedHashMap<>(cihazlar);
        var hareketler = new ArrayList<>(gecmis);
        liste.put(yeni.kod(),yeni);
        hareketler.add(islem(eski,yeni,baslik,not));
        kaydet(liste,hareketler);
    }

    /** Kurgusal eğitim envanteri; mevcut kod ve seri numaraları korunur. */
    public int ornekleriEkle() throws IOException {
        LocalDate b = LocalDate.now();
        String[][] adlar = {
                {"Hasta başı monitör","Acil Servis"}, {"EKG cihazı","Poliklinikler"},
                {"İnfüzyon pompası","Genel Servis"}, {"Ultrason cihazı","Poliklinikler"},
                {"Defibrilatör","Acil Servis"}, {"Otoklav","Ameliyathane"},
                {"Santrifüj","Laboratuvar"}, {"Pulse oksimetre","Dahiliye"},
                {"Cerrahi aspiratör","Cerrahi Servis"}, {"Nebülizatör","Genel Servis"},
                {"Elektronik hasta yatağı","Özel Hasta Odaları"}, {"Laboratuvar analiz cihazı","Laboratuvar"}
        };
        long[] kalan = {65,12,92,-5,80,18,110,8,50,45,120,35};
        var liste = new LinkedHashMap<>(cihazlar);
        var hareketler = new ArrayList<>(gecmis);
        int eklenen = 0;
        for (int i=0;i<adlar.length;i++) {
            String kod = String.format(Locale.ROOT,"ORN-C%02d",i+1);
            String seri = String.format(Locale.ROOT,"DC-ORNEK-%04d",i+1);
            if (liste.containsKey(kod) || liste.values().stream().anyMatch(c->c.seriNo().equals(seri))) continue;
            CihazKaydi c = new CihazKaydi(kod,adlar[i][0],seri,adlar[i][1],
                    b.minusDays(120),b.plusDays(kalan[i]),CihazKaydi.Durum.AKTIF);
            hareketler.add(islem(null,c,"Cihaz kaydı","Örnek envanter kaydı"));
            if (i == 3 || i == 7) {
                CihazKaydi arizali = c.durumla(CihazKaydi.Durum.ARIZALI);
                hareketler.add(islem(c,arizali,"Arıza bildirimi","Örnek arıza bildirimi"));
                c=arizali;
            } else if (i == 5) {
                CihazKaydi bakimda = c.durumla(CihazKaydi.Durum.BAKIMDA);
                hareketler.add(islem(c,bakimda,"Bakım başlatıldı","Örnek planlı bakım"));
                c=bakimda;
            }
            liste.put(kod,c);
            eklenen++;
        }
        if (eklenen > 0) kaydet(liste,hareketler);
        return eklenen;
    }

    private void kaydet(Map<String,CihazKaydi> liste,List<CihazIslemi> hareketler) throws IOException {
        Properties p=new Properties();
        p.setProperty("surum","1");
        p.setProperty("cihaz.sayisi",Integer.toString(liste.size()));
        int i=0;
        for(var c:liste.values()) {
            yaz(p,"c."+i+++".",c.kod(),c.ad(),c.seriNo(),c.birim(),
                    c.sonBakim()==null?"":c.sonBakim().toString(),c.sonrakiBakim().toString(),c.durum().name());
        }
        p.setProperty("islem.sayisi",Integer.toString(hareketler.size()));
        i=0;
        for(var h:hareketler) {
            yaz(p,"h."+i+++".",h.zaman().toString(),h.kod(),h.ad(),h.birim(),h.islem(),h.onceki(),h.sonraki(),h.aciklama());
        }
        Files.createDirectories(dosya.getParent());
        Path tmp=Files.createTempFile(dosya.getParent(),"cihaz-",".tmp");
        try {
            try(Writer w=Files.newBufferedWriter(tmp,StandardCharsets.UTF_8)) { p.store(w,"DC MEDICA Cihaz Yönetimi"); }
            try { Files.move(tmp,dosya,StandardCopyOption.REPLACE_EXISTING,StandardCopyOption.ATOMIC_MOVE); }
            catch(AtomicMoveNotSupportedException e) { Files.move(tmp,dosya,StandardCopyOption.REPLACE_EXISTING); }
            cihazlar=liste; gecmis=hareketler;
        } finally { Files.deleteIfExists(tmp); }
    }
    private static void yaz(Properties p,String a,String... v) {
        for(int i=0;i<v.length;i++) p.setProperty(a+i,v[i]);
    }
    private static String oku(Properties p,String a,int i) {
        return Objects.requireNonNull(p.getProperty(a+i),"Eksik cihaz alanı: "+a+i);
    }

    private void yukle() throws IOException {
        if(Files.notExists(dosya)) return;
        Properties p=new Properties();
        try(Reader r=Files.newBufferedReader(dosya,StandardCharsets.UTF_8)) {
            p.load(r);
            if(!"1".equals(p.getProperty("surum"))) throw new IllegalArgumentException("Cihaz dosya sürümü desteklenmiyor.");
            int n=Integer.parseInt(p.getProperty("cihaz.sayisi")), h=Integer.parseInt(p.getProperty("islem.sayisi"));
            if(n<0||h<0) throw new IllegalArgumentException("Geçersiz kayıt sayısı.");
            for(int i=0;i<n;i++){
                String a="c."+i+".", son=oku(p,a,4);
                var c=new CihazKaydi(oku(p,a,0),oku(p,a,1),oku(p,a,2),oku(p,a,3),
                        son.isBlank()?null:LocalDate.parse(son),LocalDate.parse(oku(p,a,5)),CihazKaydi.Durum.valueOf(oku(p,a,6)));
                seriKontrol(c);
                if(cihazlar.putIfAbsent(c.kod(),c)!=null) throw new IllegalArgumentException("Yinelenen cihaz kodu.");
            }
            for(int i=0;i<h;i++){
                String a="h."+i+".";
                gecmis.add(new CihazIslemi(LocalDateTime.parse(oku(p,a,0)),oku(p,a,1),oku(p,a,2),oku(p,a,3),
                        oku(p,a,4),oku(p,a,5),oku(p,a,6),oku(p,a,7)));
            }
        } catch(RuntimeException e) { throw new IOException("Cihaz verisi okunamadı; mevcut dosya korunuyor.",e); }
    }
}
