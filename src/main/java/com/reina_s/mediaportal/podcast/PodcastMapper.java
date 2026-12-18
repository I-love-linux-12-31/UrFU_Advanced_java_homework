package com.reina_s.mediaportal.podcast;

import java.util.List;
import org.springframework.stereotype.Component;
import com.reina_s.mediaportal.podcast.dto.EpisodeRequest;
import com.reina_s.mediaportal.podcast.dto.EpisodeResponse;
import com.reina_s.mediaportal.podcast.dto.PodcastResponse;
import com.reina_s.mediaportal.podcast.dto.PodcastSummaryResponse;

@Component
public class PodcastMapper {

    public PodcastResponse toResponse(Podcast podcast) {
        List<EpisodeResponse> episodes = podcast.getEpisodes().stream()
                .map(this::toEpisodeResponse)
                .toList();
        return new PodcastResponse(podcast.getId(), podcast.getTitle(), episodes);
    }

    public PodcastSummaryResponse toSummary(Podcast podcast) {
        return new PodcastSummaryResponse(podcast.getId(), podcast.getTitle());
    }

    public EpisodeResponse toEpisodeResponse(Episode episode) {
        return new EpisodeResponse(
                episode.getId(),
                episode.getNumber(),
                episode.getTitle(),
                episode.getAudioUrl(),
                episode.getDurationSeconds());
    }

    public void updateEntity(Episode episode, EpisodeRequest request) {
        episode.setNumber(request.number());
        episode.setTitle(request.title());
        episode.setAudioUrl(request.audioUrl());
        episode.setDurationSeconds(request.durationSeconds());
    }
}
