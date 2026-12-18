package com.reina_s.mediaportal.comment.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.Map;

public record ReplyRequest(
        @NotBlank @Size(max = 255) String author,
        @NotBlank @Size(max = 5000) String text,
        Map<String, Object> metadata) {
}
