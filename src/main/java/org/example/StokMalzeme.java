package org.example;

import java.time.LocalDate;
import java.util.Locale;

/** Bir stok kodu tek bir malzeme partisini temsil eder. */
public record StokMalzeme(String kod, String ad, String kategori, String parti,
                          String olcuBirimi, LocalDate sonKullanma, int kritikSeviye, int miktar) {
    public StokMalzeme {
        kod = zorunlu(kod, "Stok kodu").toUpperCase(Locale.ROOT);
        ad = zorunlu(ad, "Malzeme adı");
        kategori = zorunlu(kategori, "Kategori");
        parti = zorunlu(parti, "Parti / lot");
        olcuBirimi = zorunlu(olcuBirimi, "Ölçü birimi");
        if (kritikSeviye < 0 || miktar < 0)
            throw new IllegalArgumentException("Stok ve kritik seviye negatif olamaz.");
    }

    static String zorunlu(String metin, String alan) {
        if (metin == null || metin.isBlank())
            throw new IllegalArgumentException(alan + " boş bırakılamaz.");
        if (metin.strip().length() > 150)
            throw new IllegalArgumentException(alan + " en fazla 150 karakter olabilir.");
        return metin.strip();
    }

    public boolean kritik() { return miktar <= kritikSeviye; }
    public boolean tarihiGecmis() {
        return sonKullanma != null && sonKullanma.isBefore(LocalDate.now());
    }
    public boolean tarihiYaklasan() {
        return sonKullanma != null && !tarihiGecmis()
                && !sonKullanma.isAfter(LocalDate.now().plusDays(30));
    }
    public String durum() {
        if (miktar == 0) return "Tükendi";
        if (tarihiGecmis()) return "Tarihi geçti";
        if (kritik()) return "Kritik stok";
        if (tarihiYaklasan()) return "SKT yaklaşıyor";
        return "Normal";
    }

    public StokMalzeme miktarla(int yeni) {
        return new StokMalzeme(kod, ad, kategori, parti, olcuBirimi,
                sonKullanma, kritikSeviye, yeni);
    }
}
