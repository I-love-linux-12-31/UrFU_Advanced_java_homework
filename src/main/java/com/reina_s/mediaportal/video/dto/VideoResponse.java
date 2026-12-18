package com.reina_s.mediaportal.video.dto;

public record VideoResponse(
        Long id,
        String title,
        String url,
        Long durationSeconds) {
}
