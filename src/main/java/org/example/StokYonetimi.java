package org.example;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

/** Hastane hasta dosyasından bağımsız, bütün stok işlemlerini tek dosyada saklar. */
public final class StokYonetimi {
    private final Path dosya;
    private Map<String, StokMalzeme> malzemeler = new LinkedHashMap<>();
    private List<StokHareketi> hareketler = new ArrayList<>();

    public StokYonetimi(Path dosya) throws IOException {
        this.dosya = Objects.requireNonNull(dosya).toAbsolutePath();
        yukle();
    }

    public List<StokMalzeme> malzemeler() { return List.copyOf(malzemeler.values()); }
    public List<StokHareketi> hareketler() { return List.copyOf(hareketler); }

    public void ekle(StokMalzeme m) throws IOException {
        if (malzemeler.containsKey(m.kod())
                || hareketler.stream().anyMatch(h -> h.kod().equals(m.kod())))
            throw new IllegalArgumentException("Bu stok kodu daha önce kullanılmış.");
        if (m.miktar() > 0 && m.tarihiGecmis())
            throw new IllegalArgumentException("Son kullanma tarihi geçmiş malzeme depoya alınamaz.");
        var yeni = new LinkedHashMap<>(malzemeler);
        yeni.put(m.kod(), m);
        kaydet(yeni, hareket(m, StokHareketi.Tur.KAYIT, 0, 0, 0, "Depo", "Malzeme kaydı"));
        // İlk miktar ile kayıt aynı atomik işlemde kalıcı hale gelir.
    }

    public void duzenle(StokMalzeme m) throws IOException {
        StokMalzeme eski = bul(m.kod());
        if (eski.miktar() != m.miktar())
            throw new IllegalArgumentException("Miktarı giriş veya çıkış işlemiyle değiştirin.");
        if (!eski.olcuBirimi().equals(m.olcuBirimi()) || !eski.parti().equals(m.parti()))
            throw new IllegalArgumentException("Parti ve ölçü birimi değiştirilemez; yeni stok kodu açın.");
        var yeni = new LinkedHashMap<>(malzemeler);
        yeni.put(m.kod(), m);
        kaydet(yeni, hareket(m, StokHareketi.Tur.DUZENLEME, 0,
                m.miktar(), m.miktar(), "Depo", "Malzeme bilgileri güncellendi"));
    }

    public void sil(String kod) throws IOException {
        StokMalzeme m = bul(kod);
        if (m.miktar() != 0)
            throw new IllegalArgumentException("Stokta miktar bulunan malzeme silinemez. Önce stok çıkışı yapın.");
        var yeni = new LinkedHashMap<>(malzemeler);
        yeni.remove(kod);
        kaydet(yeni, hareket(m, StokHareketi.Tur.SILME, 0, 0, 0, "Depo", "Malzeme kaydı silindi"));
    }

    public void hareketEkle(String kod, StokHareketi.Tur tur, int miktar,
                            String hedef, String aciklama) throws IOException {
        StokMalzeme m = bul(kod);
        if (miktar <= 0)
            throw new IllegalArgumentException("İşlem miktarı sıfırdan büyük olmalıdır.");
        if (tur != StokHareketi.Tur.GIRIS && tur != StokHareketi.Tur.CIKIS
                && tur != StokHareketi.Tur.DAGITIM)
            throw new IllegalArgumentException("Geçersiz stok işlemi.");
        if (m.tarihiGecmis() && tur != StokHareketi.Tur.CIKIS)
            throw new IllegalArgumentException("Tarihi geçmiş malzeme depoya alınamaz veya dağıtılamaz.");
        String hedefMetni = tur == StokHareketi.Tur.DAGITIM
                ? StokMalzeme.zorunlu(hedef, "Hedef birim") : "Depo";
        String not = StokMalzeme.zorunlu(aciklama, "İşlem açıklaması");
        long sonuc = tur == StokHareketi.Tur.GIRIS
                ? (long) m.miktar() + miktar : (long) m.miktar() - miktar;
        if (sonuc < 0) throw new IllegalArgumentException("Yetersiz stok. Mevcut: " + m.miktar());
        if (sonuc > Integer.MAX_VALUE) throw new IllegalArgumentException("Miktar çok büyük.");
        var yeni = new LinkedHashMap<>(malzemeler);
        yeni.put(kod, m.miktarla((int) sonuc));
        kaydet(yeni, hareket(m, tur, miktar, m.miktar(), (int) sonuc, hedefMetni, not));
    }

    /**
     * Sadece örnek kodları ekler. Var olan veya geçmişte silinmiş kodlara dokunmaz.
     * Tüm örneklerin ve hareketlerin tek kayıtta kalıcı hale gelmesini sağlar.
     */
    public int ornekleriEkle() throws IOException {
        LocalDate bugun = LocalDate.now();
        List<StokMalzeme> ornekler = List.of(
                new StokMalzeme("ORN-001", "Steril gazlı bez", "Pansuman", "GB-01", "Paket", bugun.plusMonths(9), 40, 240),
                new StokMalzeme("ORN-002", "Nitril muayene eldiveni M", "Koruyucu ekipman", "EL-02", "Kutu", bugun.plusMonths(14), 25, 126),
                new StokMalzeme("ORN-003", "Cerrahi maske", "Koruyucu ekipman", "MS-03", "Kutu", bugun.plusMonths(18), 20, 85),
                new StokMalzeme("ORN-004", "Enjektör 5 ml", "Sarf malzemesi", "EN-04", "Adet", bugun.plusMonths(16), 100, 480),
                new StokMalzeme("ORN-005", "İntravenöz kanül 22G", "Sarf malzemesi", "KN-05", "Adet", bugun.plusMonths(12), 30, 18),
                new StokMalzeme("ORN-006", "Serum seti", "Sarf malzemesi", "SS-06", "Adet", bugun.plusMonths(10), 35, 125),
                new StokMalzeme("ORN-007", "El antiseptiği 500 ml", "Hijyen", "HJ-07", "Şişe", bugun.plusDays(18), 15, 42),
                new StokMalzeme("ORN-008", "Steril yara örtüsü", "Pansuman", "YO-08", "Paket", bugun.plusDays(24), 25, 76),
                new StokMalzeme("ORN-009", "Flaster 2,5 cm", "Pansuman", "FL-09", "Rulo", bugun.plusMonths(11), 20, 14),
                new StokMalzeme("ORN-010", "Numune kabı", "Laboratuvar", "NK-10", "Adet", bugun.plusMonths(20), 40, 180),
                new StokMalzeme("ORN-011", "Tek kullanımlık önlük", "Koruyucu ekipman", "ON-11", "Adet", bugun.plusMonths(24), 20, 92),
                new StokMalzeme("ORN-012", "Soğuk kompres paketi", "Sarf malzemesi", "SK-12", "Adet", bugun.plusMonths(15), 10, 0),
                new StokMalzeme("ORN-013", "Yatak koruyucu örtü", "Hasta bakım", "KO-13", "Paket", null, 25, 110),
                new StokMalzeme("ORN-014", "Tıbbi atık torbası", "Hijyen", "AT-14", "Paket", null, 15, 64),
                new StokMalzeme("ORN-015", "Steril pamuk", "Pansuman", "PM-15", "Paket", bugun.plusMonths(8), 20, 57)
        );
        Map<String, Integer> dagitilan = Map.of("ORN-001", 40, "ORN-002", 24, "ORN-006", 25, "ORN-010", 30);
        Map<String, String> hedefler = Map.of("ORN-001", "Genel Servis", "ORN-002", "Acil Servis",
                "ORN-006", "Dahiliye", "ORN-010", "Laboratuvar");
        Map<String, StokMalzeme> yeni = new LinkedHashMap<>(malzemeler);
        List<StokHareketi> gecmis = new ArrayList<>(hareketler);
        Set<String> kullanilmis = new HashSet<>(malzemeler.keySet());
        hareketler.forEach(h -> kullanilmis.add(h.kod()));
        int eklenen = 0;
        for (StokMalzeme m : ornekler) {
            if (!kullanilmis.add(m.kod())) continue;
            yeni.put(m.kod(), m);
            int dagitim = dagitilan.getOrDefault(m.kod(), 0);
            int giris = m.miktar() + dagitim;
            gecmis.add(hareket(m, StokHareketi.Tur.KAYIT, 0, 0, 0, "Depo", "Örnek malzeme kaydı"));
            if (giris > 0) gecmis.add(hareket(m, StokHareketi.Tur.GIRIS, giris, 0, giris, "Depo", "Örnek başlangıç stoku"));
            if (dagitim > 0) gecmis.add(hareket(m, StokHareketi.Tur.DAGITIM, dagitim, giris,
                    m.miktar(), hedefler.get(m.kod()), "Örnek birim dağıtımı"));
            eklenen++;
        }
        if (eklenen > 0) durumuKaydet(yeni, gecmis);
        return eklenen;
    }

    private StokMalzeme bul(String kod) {
        StokMalzeme m = malzemeler.get(kod);
        if (m == null) throw new IllegalArgumentException("Malzeme bulunamadı.");
        return m;
    }

    private StokHareketi hareket(StokMalzeme m, StokHareketi.Tur tur, int miktar,
                                    int onceki, int sonraki, String hedef, String not) {
        return new StokHareketi(LocalDateTime.now(), tur, m.kod(), m.ad(),
                miktar, m.olcuBirimi(), onceki, sonraki, hedef, not);
    }

    private void kaydet(Map<String, StokMalzeme> yeni, StokHareketi hareket) throws IOException {
        var gecmis = new ArrayList<>(hareketler);
        gecmis.add(hareket);
        if (hareket.tur() == StokHareketi.Tur.KAYIT) {
            StokMalzeme m = yeni.get(hareket.kod());
            if (m.miktar() > 0)
                gecmis.add(hareket(m, StokHareketi.Tur.GIRIS, m.miktar(), 0,
                        m.miktar(), "Depo", "Başlangıç stoku"));
        }
        durumuKaydet(yeni, gecmis);
    }

    private void durumuKaydet(Map<String, StokMalzeme> yeni, List<StokHareketi> gecmis) throws IOException {
        Properties p = new Properties();
        p.setProperty("surum", "1");
        p.setProperty("malzeme.sayisi", Integer.toString(yeni.size()));
        int i = 0;
        for (var m : yeni.values()) {
            String a = "m." + i++ + ".";
            yaz(p, a, m.kod(), m.ad(), m.kategori(), m.parti(), m.olcuBirimi(),
                    m.sonKullanma() == null ? "" : m.sonKullanma().toString(),
                    Integer.toString(m.kritikSeviye()), Integer.toString(m.miktar()));
        }
        p.setProperty("hareket.sayisi", Integer.toString(gecmis.size()));
        i = 0;
        for (var h : gecmis) {
            String a = "h." + i++ + ".";
            yaz(p, a, h.zaman().toString(), h.tur().name(), h.kod(), h.malzeme(),
                    Integer.toString(h.miktar()), h.olcuBirimi(), Integer.toString(h.onceki()),
                    Integer.toString(h.sonraki()), h.hedef(), h.aciklama());
        }
        Files.createDirectories(dosya.getParent());
        Path gecici = Files.createTempFile(dosya.getParent(), "stok-", ".tmp");
        try {
            try (Writer w = Files.newBufferedWriter(gecici, StandardCharsets.UTF_8)) {
                p.store(w, "DC MEDICA Stok Yönetimi");
            }
            try {
                Files.move(gecici, dosya, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(gecici, dosya, StandardCopyOption.REPLACE_EXISTING);
            }
            malzemeler = yeni;
            hareketler = gecmis;
        } finally {
            Files.deleteIfExists(gecici);
        }
    }

    private static void yaz(Properties p, String a, String... degerler) {
        for (int i = 0; i < degerler.length; i++) p.setProperty(a + i, degerler[i]);
    }

    private static String oku(Properties p, String a, int i) {
        return Objects.requireNonNull(p.getProperty(a + i), "Eksik stok alanı " + a + i);
    }

    private void yukle() throws IOException {
        if (Files.notExists(dosya)) return;
        Properties p = new Properties();
        try (Reader r = Files.newBufferedReader(dosya, StandardCharsets.UTF_8)) {
            p.load(r);
            if (!"1".equals(p.getProperty("surum")))
                throw new IllegalArgumentException("Desteklenmeyen stok dosya sürümü.");
            int adet = Integer.parseInt(p.getProperty("malzeme.sayisi"));
            int hAdet = Integer.parseInt(p.getProperty("hareket.sayisi"));
            if (adet < 0 || hAdet < 0) throw new IllegalArgumentException("Geçersiz kayıt sayısı.");
            for (int i = 0; i < adet; i++) {
                String a = "m." + i + ".";
                String tarih = oku(p, a, 5);
                var m = new StokMalzeme(oku(p,a,0), oku(p,a,1), oku(p,a,2),
                        oku(p,a,3), oku(p,a,4), tarih.isBlank() ? null : LocalDate.parse(tarih),
                        Integer.parseInt(oku(p,a,6)), Integer.parseInt(oku(p,a,7)));
                if (malzemeler.putIfAbsent(m.kod(), m) != null)
                    throw new IllegalArgumentException("Yinelenen stok kodu.");
            }
            for (int i = 0; i < hAdet; i++) {
                String a = "h." + i + ".";
                hareketler.add(new StokHareketi(LocalDateTime.parse(oku(p,a,0)),
                        StokHareketi.Tur.valueOf(oku(p,a,1)), oku(p,a,2), oku(p,a,3),
                        Integer.parseInt(oku(p,a,4)), oku(p,a,5), Integer.parseInt(oku(p,a,6)),
                        Integer.parseInt(oku(p,a,7)), oku(p,a,8), oku(p,a,9)));
            }
        } catch (RuntimeException e) {
            throw new IOException("Stok verisi okunamadı; mevcut dosya korunuyor.", e);
        }
    }
}
