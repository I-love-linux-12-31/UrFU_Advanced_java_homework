package com.reina_s.mediaportal.article.dto;

import java.time.Instant;

public record ArticleResponse(
        Long id,
        String title,
        String text,
        String author,
        Instant publishedAt) {
}
