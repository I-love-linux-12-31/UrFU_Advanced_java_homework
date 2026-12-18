package com.reina_s.mediaportal.podcast.dto;

import java.util.List;

public record PodcastResponse(
        Long id,
        String title,
        List<EpisodeResponse> episodes) {
}
