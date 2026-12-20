package org.example;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Objects;

public record OdemeKaydi(String islemNo, String hastaNo, BigDecimal tutar,
                         String odemeYontemi, LocalDateTime tarih) {
    public OdemeKaydi {
        Objects.requireNonNull(islemNo); Objects.requireNonNull(hastaNo);
        Objects.requireNonNull(tutar); Objects.requireNonNull(odemeYontemi);
        Objects.requireNonNull(tarih);
        if (islemNo.isBlank() || hastaNo.isBlank() || odemeYontemi.isBlank()
                || tutar.signum() <= 0) throw new IllegalArgumentException("Geçersiz ödeme kaydı");
    }
    public String getIslemNo() { return islemNo; }
    public String getHastaNo() { return hastaNo; }
    public BigDecimal getTutar() { return tutar; }
    public String getOdemeYontemi() { return odemeYontemi; }
    public LocalDateTime getTarih() { return tarih; }
}
