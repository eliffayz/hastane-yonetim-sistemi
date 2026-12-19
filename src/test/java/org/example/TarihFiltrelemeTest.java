package org.example;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public class TarihFiltrelemeTest {

    private static int basarili = 0;

    public static void main(String[] args) {

        LocalDate baslangic = LocalDate.of(2026, 12, 1);
        LocalDate bitis = LocalDate.of(2026, 12, 18);

        List<Hasta> hastalar = List.of(
                hasta("Ali", "H001", 20, 2026, 12, 1),
                hasta("Ayse", "H002", 40, 2026, 12, 10),
                hasta("Mehmet", "H003", 60, 2026, 12, 18),
                hasta("Zeynep", "H004", 25, 2026, 11, 30),
                hasta("Elif", "H005", 35, 2026, 12, 19)
        );

        List<Hasta> sonuc = hastalar.stream()
                .filter(h -> {
                    LocalDate tarih =
                            h.getKayitTarihi().toLocalDate();

                    return !tarih.isBefore(baslangic)
                            && !tarih.isAfter(bitis);
                })
                .toList();

        kontrol(sonuc.size() == 3,
                "Tarih araliginda 3 hasta bulunmali.");

        kontrol(sonuc.stream()
                        .noneMatch(h -> h.getHastaNo().equals("H004")),
                "Baslangic tarihinden onceki hasta disarida kalmali.");

        kontrol(sonuc.stream()
                        .noneMatch(h -> h.getHastaNo().equals("H005")),
                "Bitis tarihinden sonraki hasta disarida kalmali.");

        double ortalama = sonuc.stream()
                .mapToInt(Hasta::getYas)
                .average()
                .orElse(0);

        kontrol(ortalama == 40,
                "Filtrelenmis hastalarin ortalama yasi dogru olmali.");

        kontrol(sonuc.get(0).getKayitTarihi()
                        .toLocalDate().equals(baslangic),
                "Baslangic gunundeki kayit dahil edilmeli.");

        kontrol(sonuc.get(2).getKayitTarihi()
                        .toLocalDate().equals(bitis),
                "Bitis gunundeki kayit dahil edilmeli.");

        System.out.println("\n==============================");
        System.out.println(" TARIH FILTRELEME TEST SONUCU");
        System.out.println("==============================");
        System.out.println("Basarili: " + basarili);
        System.out.println("Basarisiz: 0");
        System.out.println("==============================");
    }

    private static Hasta hasta(
            String ad, String no, int yas,
            int yil, int ay, int gun) {

        return new Hasta(
                ad, "Test", "11111111111",
                "05000000000", no, yas, "A+", "Test",
                LocalDateTime.of(yil, ay, gun, 12, 0)
        );
    }

    private static void kontrol(boolean sonuc, String mesaj) {
        if (!sonuc) {
            throw new AssertionError(mesaj);
        }

        basarili++;
        System.out.println("BASARILI: " + mesaj);
    }
}
