package com.reina_s.mediaportal.article.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;

public record ArticleRequest(
        @NotBlank @Size(max = 255) String title,
        @NotBlank @Size(max = 50_000) String text,
        @NotBlank @Size(max = 255) String author,
        @NotNull Instant publishedAt) {
}
