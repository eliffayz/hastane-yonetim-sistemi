package org.example;

import java.time.LocalDateTime;

public record CihazIslemi(LocalDateTime zaman, String kod, String ad, String birim,
                          String islem, String onceki, String sonraki, String aciklama) { }
