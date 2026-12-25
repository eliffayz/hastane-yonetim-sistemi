package org.example;

import java.time.LocalDateTime;
import java.util.Objects;

public record GeriBildirimKaydi(String no, LocalDateTime zaman, String hastaNo, String birim,
                               Tur tur, int puan, String konu, String aciklama, Durum durum,
                               String cozumNotu, boolean ornek, String doktorNo) {
    public enum Tur {
        DEGERLENDIRME("Değerlendirme"), SIKAYET("Şikâyet"), ONERI("Öneri");
        private final String ad;
        Tur(String ad){this.ad=ad;}
        @Override public String toString(){return ad;}
    }
    public enum Durum {
        KAYDEDILDI("Kaydedildi"), BEKLIYOR("Bekliyor"), INCELENIYOR("İnceleniyor"), COZULDU("Çözüldü");
        private final String ad;
        Durum(String ad){this.ad=ad;}
        @Override public String toString(){return ad;}
    }
    public GeriBildirimKaydi {
        no=zorunlu(no,"Kayıt no",80);
        Objects.requireNonNull(zaman,"Kayıt tarihi");
        hastaNo=hastaNo==null?"":hastaNo.strip();
        doktorNo=doktorNo==null?"":doktorNo.strip();
        birim=zorunlu(birim,"Birim",150);
        Objects.requireNonNull(tur,"Geri bildirim türü");
        Objects.requireNonNull(durum,"Durum");
        if(puan<0||puan>5||(tur==Tur.DEGERLENDIRME&&puan==0))
            throw new IllegalArgumentException("Değerlendirme için 1–5 puan zorunludur; diğer türlerde puan isteğe bağlıdır.");
        konu=zorunlu(konu,"Konu",150);
        aciklama=zorunlu(aciklama,"Açıklama",1000);
        cozumNotu=cozumNotu==null?"":cozumNotu.strip();
        if(cozumNotu.length()>1000) throw new IllegalArgumentException("Çözüm notu en fazla 1000 karakter olmalıdır.");
        if((tur==Tur.SIKAYET)==(durum==Durum.KAYDEDILDI))
            throw new IllegalArgumentException("Şikâyet ve kayıt türüne uygun durum seçilmelidir.");
        if(durum==Durum.COZULDU&&cozumNotu.isBlank())
            throw new IllegalArgumentException("Çözüm notu gereklidir.");
        if(durum!=Durum.COZULDU&&!cozumNotu.isBlank())
            throw new IllegalArgumentException("Çözüm notu sadece çözülen şikâyette bulunabilir.");
        if(ornek&&(!hastaNo.isBlank()||!doktorNo.isBlank()))
            throw new IllegalArgumentException("Örnek geri bildirim gerçek hasta veya doktora bağlanamaz.");
    }
    public GeriBildirimKaydi(String no,LocalDateTime zaman,String hastaNo,String birim,Tur tur,int puan,
                              String konu,String aciklama,Durum durum,String cozumNotu,boolean ornek){
        this(no,zaman,hastaNo,birim,tur,puan,konu,aciklama,durum,cozumNotu,ornek,"");
    }
    public boolean acikSikayet(){return tur==Tur.SIKAYET&&durum!=Durum.COZULDU;}
    static String zorunlu(String s,String alan,int max) {
        if(s==null||s.isBlank())throw new IllegalArgumentException(alan+" boş bırakılamaz.");
        if(s.strip().length()>max)throw new IllegalArgumentException(alan+" en fazla "+max+" karakter olmalıdır.");
        return s.strip();
    }
    GeriBildirimKaydi guncelle(String yeniBirim,Durum yeniDurum,String cozum){
        return new GeriBildirimKaydi(no,zaman,hastaNo,yeniBirim,tur,puan,konu,aciklama,yeniDurum,cozum,ornek,doktorNo);
    }
}
