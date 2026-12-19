package org.example;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public class AcilTarihFiltrelemeTest {

    private static int basarili = 0;

    public static void main(String[] args) {

        AcilServis servis = new AcilServis();

        Hasta h1 = hasta("Ali", "H001");
        Hasta h2 = hasta("Ayse", "H002");
        Hasta h3 = hasta("Mehmet", "H003");
        Hasta h4 = hasta("Zeynep", "H004");

        servis.kayitEkle(kayit(
                "A001", h1, 10, 12));

        servis.kayitEkle(kayit(
                "A002", h2, 15, 12));

        servis.kayitEkle(kayit(
                "A003", h3, 20, 12));

        servis.kayitEkle(kayit(
                "A004", h4, 25, 11));

        LocalDate baslangic =
                LocalDate.of(2026, 12, 10);

        LocalDate bitis =
                LocalDate.of(2026, 12, 20);

        List<AcilKayit> sonuc = servis.getKayitlar()
                .stream()
                .filter(k -> {
                    LocalDate tarih =
                            k.getKayitZamani().toLocalDate();

                    return !tarih.isBefore(baslangic)
                            && !tarih.isAfter(bitis);
                })
                .toList();

        kontrol(sonuc.size() == 3,
                "Tarih araliginda 3 acil kayit bulunmali.");

        kontrol(sonuc.stream().noneMatch(
                k -> k.getKayitNo().equals("A004")),
                "Aralik disindaki kayit elenmeli.");

        servis.doktorAta("A001", "D001");
        servis.tedaviBaslat("A001");

        servis.doktorAta("A002", "D002");
        servis.tedaviBaslat("A002");
        servis.tedaviTamamla("A002");

        servis.kayitIptalEt("A004");

        kontrol(sonuc.stream().filter(
                k -> k.getDurum() == AcilKayit.Durum.BEKLIYOR
        ).count() == 1,
                "Bekleyen kayit sayisi dogru olmali.");

        kontrol(sonuc.stream().filter(
                k -> k.getDurum() == AcilKayit.Durum.TEDAVIDE
        ).count() == 1,
                "Tedavideki kayit sayisi dogru olmali.");

        kontrol(sonuc.stream().filter(
                k -> k.getDurum() == AcilKayit.Durum.TAMAMLANDI
        ).count() == 1,
                "Tamamlanan kayit sayisi dogru olmali.");

        kontrol(sonuc.stream().filter(
                k -> k.getDurum() == AcilKayit.Durum.IPTAL
        ).count() == 0,
                "Aralik disindaki iptal kaydi sayilmamali.");

        System.out.println("\n==============================");
        System.out.println(" ACIL TARIH FILTRELEME TESTI");
        System.out.println("==============================");
        System.out.println("Basarili: " + basarili);
        System.out.println("Basarisiz: 0");
        System.out.println("==============================");
    }

    private static Hasta hasta(String ad, String no) {
        return new Hasta(
                ad, "Test", "11111111111",
                "05000000000", no, 25, "A+", "Test"
        );
    }

    private static AcilKayit kayit(
            String no, Hasta hasta, int gun, int ay) {

        return new AcilKayit(
                no, hasta, "Kontrol",
                AcilKayit.Oncelik.SARI,
                LocalDateTime.of(2026, ay, gun, 12, 0)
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
