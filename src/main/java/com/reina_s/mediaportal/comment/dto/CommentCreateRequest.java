package com.reina_s.mediaportal.comment.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.util.Map;
import com.reina_s.mediaportal.common.content.ContentType;

public record CommentCreateRequest(
        @NotNull ContentType contentType,
        @NotNull @Positive Long contentId,
        @NotBlank @Size(max = 255) String author,
        @NotBlank @Size(max = 5000) String text,
        Map<String, Object> metadata) {
}
