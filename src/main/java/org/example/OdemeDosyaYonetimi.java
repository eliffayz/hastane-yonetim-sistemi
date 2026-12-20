package org.example;

import java.io.*;
import java.math.BigDecimal;
import java.nio.file.*;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Stream;

public final class OdemeDosyaYonetimi {
    private OdemeDosyaYonetimi() {}
    private static Path dizin() {
        return Path.of(System.getProperty("user.home"), ".dc-medica-demo", "odemeler");
    }
    private static Path yol(OdemeKaydi k, String uzanti) {
        if (!k.islemNo().matches("DC-[A-F0-9-]+")) throw new IllegalArgumentException("Geçersiz işlem no");
        return dizin().resolve(k.islemNo() + uzanti);
    }
    static synchronized void hazirla(OdemeKaydi k) throws IOException {
        Files.createDirectories(dizin());
        if (Files.exists(yol(k, ".properties"))) throw new IOException("İşlem zaten kayıtlı");
        Properties p = new Properties();
        p.setProperty("islemNo", k.islemNo()); p.setProperty("hastaNo", k.hastaNo());
        p.setProperty("tutar", k.tutar().toPlainString());
        p.setProperty("odemeYontemi", k.odemeYontemi()); p.setProperty("tarih", k.tarih().toString());
        Path gecici = Files.createTempFile(dizin(), "odeme-", ".tmp");
        try {
            try (OutputStream out = Files.newOutputStream(gecici)) { p.store(out, "DC MEDICA demo"); }
            Files.move(gecici, yol(k, ".bekleyen"), StandardCopyOption.ATOMIC_MOVE);
        } finally { Files.deleteIfExists(gecici); }
    }
    static synchronized void tamamla(OdemeKaydi k) throws IOException {
        Files.move(yol(k, ".bekleyen"), yol(k, ".properties"), StandardCopyOption.ATOMIC_MOVE);
    }
    static synchronized void iptal(OdemeKaydi k) throws IOException {
        Files.deleteIfExists(yol(k, ".bekleyen"));
    }
    public static synchronized List<OdemeKaydi> getOdemeKayitlari() throws IOException {
        if (Files.notExists(dizin())) return List.of();
        List<OdemeKaydi> sonuc = new ArrayList<>();
        try (Stream<Path> yollar = Files.list(dizin())) {
            for (Path dosya : yollar.filter(p -> p.toString().endsWith(".properties")).toList()) {
                Properties p = new Properties();
                try (InputStream in = Files.newInputStream(dosya)) { p.load(in); }
                try {
                    sonuc.add(new OdemeKaydi(p.getProperty("islemNo"), p.getProperty("hastaNo"),
                        new BigDecimal(p.getProperty("tutar")), p.getProperty("odemeYontemi"),
                        LocalDateTime.parse(p.getProperty("tarih"))));
                } catch (RuntimeException ex) { throw new IOException("Ödeme kaydı okunamadı: " + dosya.getFileName(), ex); }
            }
        }
        sonuc.sort(Comparator.comparing(OdemeKaydi::tarih).thenComparing(OdemeKaydi::islemNo));
        return List.copyOf(sonuc);
    }
}
