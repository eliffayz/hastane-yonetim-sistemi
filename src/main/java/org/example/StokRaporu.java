package org.example;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType0Font;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

final class StokRaporu {
    private static final DateTimeFormatter TARIH = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm");
    private StokRaporu() {}

    static void csv(Path dosya, StokYonetimi stok) throws IOException {
        StringBuilder b = new StringBuilder("\uFEFF");
        satir(b, "STOK KAYITLARI");
        satir(b, "Kod", "Malzeme", "Kategori", "Parti", "Birim", "Miktar", "Kritik seviye", "SKT", "Durum");
        for (var m : stok.malzemeler())
            satir(b, m.kod(), m.ad(), m.kategori(), m.parti(), m.olcuBirimi(), m.miktar(),
                    m.kritikSeviye(), m.sonKullanma(), m.durum());
        b.append("\r\n");
        satir(b, "STOK HAREKETLERI");
        satir(b, "Tarih", "İşlem", "Kod", "Malzeme", "Miktar", "Ölçü birimi", "Önceki stok",
                "Sonraki stok", "Hedef", "Açıklama");
        for (var h : stok.hareketler())
            satir(b, h.zaman().format(TARIH), h.tur(), h.kod(), h.malzeme(), h.miktar(), h.olcuBirimi(),
                    h.onceki(), h.sonraki(), h.hedef(), h.aciklama());
        Files.writeString(dosya, b.toString(), StandardCharsets.UTF_8);
    }

    private static void satir(StringBuilder b, Object... degerler) {
        for (int i = 0; i < degerler.length; i++) {
            if (i > 0) b.append(';');
            String s = degerler[i] == null ? "" : degerler[i].toString();
            // CSV metin değerlerinin hesap tablosunda formül olarak çalışmasını engelle.
            String kontrol = s.stripLeading();
            if (degerler[i] instanceof String && !kontrol.isEmpty()
                    && "=+-@\t\r\n".indexOf(kontrol.charAt(0)) >= 0) s = "'" + s;
            b.append('"').append(s.replace("\"", "\"\"")).append('"');
        }
        b.append("\r\n");
    }

    static void pdf(Path dosya, StokYonetimi stok) throws IOException {
        List<String> satirlar = new ArrayList<>();
        satirlar.add("Stok ve Malzeme Yönetimi | " + LocalDate.now());
        satirlar.add("Malzeme partisi: " + stok.malzemeler().size());
        satirlar.add("Kritik / tükenen: " + stok.malzemeler().stream().filter(StokMalzeme::kritik).count());
        satirlar.add("");
        satirlar.add("STOK KAYITLARI");
        for (var m : stok.malzemeler()) {
            satirlar.add(m.kod() + " | " + m.ad() + " | " + m.kategori() + " | Parti: " + m.parti());
            satirlar.add("Mevcut: " + m.miktar() + " " + m.olcuBirimi()
                    + " | Kritik: " + m.kritikSeviye() + " | SKT: "
                    + (m.sonKullanma() == null ? "-" : m.sonKullanma()) + " | " + m.durum());
        }
        if (stok.malzemeler().isEmpty()) satirlar.add("Henüz stok kaydı yok.");
        satirlar.add("");
        satirlar.add("STOK HAREKETLERİ");
        for (var h : stok.hareketler()) {
            satirlar.add(h.zaman().format(TARIH) + " | " + h.tur() + " | " + h.kod() + " | " + h.malzeme());
            satirlar.add("Miktar: " + h.miktar() + " " + h.olcuBirimi()
                    + " | Stok: " + h.onceki() + " -> " + h.sonraki() + " | Hedef: " + h.hedef());
            satirlar.add("Açıklama: " + h.aciklama());
        }
        if (stok.hareketler().isEmpty()) satirlar.add("Henüz hareket kaydı yok.");
        try (PDDocument doc = new PDDocument(); var in = Files.newInputStream(fontYolu())) {
            PDType0Font font = PDType0Font.load(doc, in);
            List<String> duzenli = new ArrayList<>();
            for (String s : satirlar) duzenli.addAll(satirBol(s, font));
            int sayfaSayisi = Math.max(1, (duzenli.size() + 43) / 44);
            for (int i = 0; i < sayfaSayisi; i++) {
                PDPage sayfa = new PDPage(PDRectangle.A4);
                doc.addPage(sayfa);
                try (PDPageContentStream c = new PDPageContentStream(doc, sayfa)) {
                    metin(c, font, 20, 42, 790, "DC MEDICA");
                    metin(c, font, 10, 42, 770, "Stok ve Malzeme Raporu");
                    float y = 742;
                    for (int j = i * 44; j < Math.min(duzenli.size(), (i + 1) * 44); j++) {
                        metin(c, font, 10, 42, y, duzenli.get(j));
                        y -= 15;
                    }
                    metin(c, font, 9, 42, 40, "Sayfa " + (i + 1) + " / " + sayfaSayisi);
                }
            }
            doc.save(dosya.toFile());
        }
    }

    private static void metin(PDPageContentStream c, PDType0Font font, float boyut,
                              float x, float y, String s) throws IOException {
        c.beginText();
        c.setFont(font, boyut);
        c.newLineAtOffset(x, y);
        c.showText(s);
        c.endText();
    }

    private static List<String> satirBol(String s, PDType0Font font) throws IOException {
        List<String> satirlar = new ArrayList<>();
        StringBuilder mevcut = new StringBuilder();
        for (int cp : s.codePoints().toArray()) {
            String harf = Character.isISOControl(cp) ? " " : new String(Character.toChars(cp));
            // Kullanıcının fontta bulunmayan emoji vb. karakteri PDF'yi engellemesin.
            try { font.getStringWidth(harf); } catch (IllegalArgumentException e) { harf = "?"; }
            if (font.getStringWidth(mevcut + harf) * 10 / 1000 > 505 && !mevcut.isEmpty()) {
                satirlar.add(mevcut.toString());
                mevcut.setLength(0);
            }
            mevcut.append(harf);
        }
        satirlar.add(mevcut.toString());
        return satirlar;
    }

    private static Path fontYolu() throws IOException {
        String windows = System.getenv("WINDIR");
        List<Path> adaylar = new ArrayList<>(List.of(
                Path.of("/System/Library/Fonts/Supplemental/Arial.ttf"),
                Path.of("/Library/Fonts/Arial.ttf"),
                Path.of("/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf"),
                Path.of("/usr/share/fonts/truetype/liberation2/LiberationSans-Regular.ttf")));
        if (windows != null) adaylar.add(Path.of(windows, "Fonts", "arial.ttf"));
        for (Path p : adaylar) if (Files.isRegularFile(p)) return p;
        throw new IOException("Türkçe karakter destekli Arial veya DejaVu Sans yazı tipi bulunamadı.");
    }
}
