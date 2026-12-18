package com.reina_s.mediaportal.podcast.dto;

public record EpisodeResponse(
        Long id,
        Integer number,
        String title,
        String audioUrl,
        Long durationSeconds) {
}
