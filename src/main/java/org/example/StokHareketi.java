package org.example;

import java.time.LocalDateTime;

/** Hareket geçmişi, malzeme silinse bile korunur. */
public record StokHareketi(LocalDateTime zaman, Tur tur, String kod, String malzeme,
                            int miktar, String olcuBirimi, int onceki, int sonraki,
                            String hedef, String aciklama) {
    public enum Tur {
        KAYIT("Yeni kayıt"), GIRIS("Stok girişi"), CIKIS("Stok çıkışı"),
        DAGITIM("Birime dağıtım"), DUZENLEME("Düzenleme"), SILME("Silme");
        private final String ad;
        Tur(String ad) { this.ad = ad; }
        @Override public String toString() { return ad; }
    }
}
