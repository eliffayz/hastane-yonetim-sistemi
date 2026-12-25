package org.example;

import java.time.LocalDateTime;

public record GeriBildirimIslemi(LocalDateTime zaman,String kayitNo,String islem,
                                 String onceki,String sonraki,String birim,String aciklama) { }
