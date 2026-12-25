package org.example;

import java.time.LocalDate;
import java.util.Locale;
import java.util.Objects;

/** Bir fiziksel cihaz, kendine ait kod ve seri numarasıyla izlenir. */
public record CihazKaydi(String kod, String ad, String seriNo, String birim,
                         LocalDate sonBakim, LocalDate sonrakiBakim, Durum durum) {
    public enum Durum {
        AKTIF("Aktif"), ARIZALI("Arızalı"), BAKIMDA("Bakımda"), HIZMET_DISI("Hizmet dışı");
        private final String ad;
        Durum(String ad) { this.ad = ad; }
        @Override public String toString() { return ad; }
    }

    public CihazKaydi {
        kod = zorunlu(kod, "Cihaz kodu").toUpperCase(Locale.ROOT);
        ad = zorunlu(ad, "Cihaz adı");
        seriNo = zorunlu(seriNo, "Seri numarası").toUpperCase(Locale.ROOT);
        birim = zorunlu(birim, "Birim");
        if (sonrakiBakim == null) throw new IllegalArgumentException("Planlanan bakım tarihi seçilmelidir.");
        if (sonBakim != null && sonBakim.isAfter(LocalDate.now()))
            throw new IllegalArgumentException("Son bakım tarihi gelecekte olamaz.");
        if (sonBakim != null && !sonrakiBakim.isAfter(sonBakim))
            throw new IllegalArgumentException("Planlanan bakım tarihi son bakımdan sonra olmalıdır.");
        Objects.requireNonNull(durum, "Cihaz durumu");
    }

    static String zorunlu(String s, String alan) {
        if (s == null || s.isBlank()) throw new IllegalArgumentException(alan + " boş bırakılamaz.");
        if (s.strip().length() > 200) throw new IllegalArgumentException(alan + " en fazla 200 karakter olabilir.");
        return s.strip();
    }

    public boolean gecikmis() {
        return durum != Durum.HIZMET_DISI && sonrakiBakim.isBefore(LocalDate.now());
    }

    public boolean yaklasan() {
        return durum != Durum.HIZMET_DISI && !gecikmis() &&
                !sonrakiBakim.isAfter(LocalDate.now().plusDays(30));
    }

    public String bakimDurumu() {
        if (durum == Durum.HIZMET_DISI) return "Hizmet dışı";
        if (gecikmis()) return "Gecikmiş";
        if (yaklasan()) return "30 gün içinde";
        return "Planlandı";
    }

    CihazKaydi durumla(Durum yeni) {
        return new CihazKaydi(kod, ad, seriNo, birim, sonBakim, sonrakiBakim, yeni);
    }

    CihazKaydi tarihle(LocalDate son, LocalDate sonraki, Durum yeni) {
        return new CihazKaydi(kod, ad, seriNo, birim, son, sonraki, yeni);
    }
}
