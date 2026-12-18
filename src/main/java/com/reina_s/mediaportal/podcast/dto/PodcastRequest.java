package com.reina_s.mediaportal.podcast.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record PodcastRequest(
        @NotBlank @Size(max = 255) String title) {
}
