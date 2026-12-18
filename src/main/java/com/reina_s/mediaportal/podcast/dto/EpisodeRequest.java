package com.reina_s.mediaportal.podcast.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record EpisodeRequest(
        @NotNull @Min(1) Integer number,
        @NotBlank @Size(max = 255) String title,
        @NotBlank
        @Size(max = 2048)
        @Pattern(regexp = "^https?://\\S+$", message = "must be a valid http(s) URL")
        String audioUrl,
        @NotNull @Positive Long durationSeconds) {
}
