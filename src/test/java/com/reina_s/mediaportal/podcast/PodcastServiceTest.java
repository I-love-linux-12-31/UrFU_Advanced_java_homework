package com.reina_s.mediaportal.podcast;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import com.reina_s.mediaportal.common.content.ContentType;
import com.reina_s.mediaportal.common.error.ConflictException;
import com.reina_s.mediaportal.common.error.NotFoundException;
import com.reina_s.mediaportal.common.event.ContentDeletedEvent;
import com.reina_s.mediaportal.podcast.dto.EpisodeRequest;
import com.reina_s.mediaportal.podcast.dto.EpisodeResponse;
import com.reina_s.mediaportal.podcast.dto.PodcastRequest;

@ExtendWith(MockitoExtension.class)
class PodcastServiceTest {

    @Mock
    private PodcastRepository podcastRepository;

    @Mock
    private EpisodeRepository episodeRepository;

    @Mock
    private ApplicationEventPublisher eventPublisher;

    private PodcastService podcastService;

    @BeforeEach
    void setUp() {
        podcastService = new PodcastService(
                podcastRepository, episodeRepository, new PodcastMapper(), eventPublisher);
    }

    @Test
    void create_savesPodcastWithoutEpisodes() {
        when(podcastRepository.save(any(Podcast.class))).thenAnswer(invocation -> invocation.getArgument(0));

        var response = podcastService.create(new PodcastRequest("Java podcast"));

        assertThat(response.title()).isEqualTo("Java podcast");
        assertThat(response.episodes()).isEmpty();
    }

    @Test
    void addEpisode_whenNumberIsFree_addsEpisodeToPodcast() {
        Podcast podcast = new Podcast("Java podcast");
        when(podcastRepository.findById(1L)).thenReturn(Optional.of(podcast));
        when(episodeRepository.existsByPodcastIdAndNumber(1L, 2)).thenReturn(false);
        when(episodeRepository.save(any(Episode.class))).thenAnswer(invocation -> invocation.getArgument(0));

        EpisodeResponse response = podcastService.addEpisode(
                1L,
                new EpisodeRequest(2, "Episode two", "https://example.com/audio/2.mp3", 600L));

        assertThat(response.number()).isEqualTo(2);
        assertThat(response.title()).isEqualTo("Episode two");
        assertThat(response.audioUrl()).isEqualTo("https://example.com/audio/2.mp3");
        assertThat(response.durationSeconds()).isEqualTo(600L);
        assertThat(podcast.getEpisodes()).hasSize(1);
        assertThat(podcast.getEpisodes().getFirst().getPodcast()).isSameAs(podcast);
    }

    @Test
    void addEpisode_whenNumberIsTaken_throwsConflictException() {
        Podcast podcast = new Podcast("Java podcast");
        when(podcastRepository.findById(1L)).thenReturn(Optional.of(podcast));
        when(episodeRepository.existsByPodcastIdAndNumber(1L, 2)).thenReturn(true);

        EpisodeRequest request = new EpisodeRequest(
                2, "Episode two", "https://example.com/audio/2.mp3", 600L);

        assertThatThrownBy(() -> podcastService.addEpisode(1L, request))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("number 2");
        assertThat(podcast.getEpisodes()).isEmpty();
        verify(episodeRepository, never()).save(any());
    }

    @Test
    void addEpisode_whenPodcastIsMissing_throwsNotFoundException() {
        when(podcastRepository.findById(99L)).thenReturn(Optional.empty());
        EpisodeRequest request = new EpisodeRequest(
                1, "Episode one", "https://example.com/audio/1.mp3", 300L);

        assertThatThrownBy(() -> podcastService.addEpisode(99L, request))
                .isInstanceOf(NotFoundException.class)
                .hasMessageContaining("99");
        verifyNoInteractions(episodeRepository);
    }

    @Test
    void updateEpisode_whenNewNumberIsTaken_throwsConflictException() {
        Podcast podcast = new Podcast("Java podcast");
        Episode episode = new Episode(1, "Episode one", "https://example.com/audio/1.mp3", 300L);
        podcast.addEpisode(episode);
        when(episodeRepository.findByIdAndPodcastId(10L, 1L)).thenReturn(Optional.of(episode));
        when(episodeRepository.existsByPodcastIdAndNumberAndIdNot(1L, 2, 10L)).thenReturn(true);

        EpisodeRequest request = new EpisodeRequest(
                2, "Renamed", "https://example.com/audio/renamed.mp3", 400L);

        assertThatThrownBy(() -> podcastService.updateEpisode(1L, 10L, request))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("number 2");
        assertThat(episode.getNumber()).isEqualTo(1);
        assertThat(episode.getTitle()).isEqualTo("Episode one");
        verify(episodeRepository, never()).save(any());
    }

    @Test
    void updateEpisode_whenNumberIsUnchanged_updatesFieldsWithoutConflictCheck() {
        Podcast podcast = new Podcast("Java podcast");
        Episode episode = new Episode(1, "Episode one", "https://example.com/audio/1.mp3", 300L);
        podcast.addEpisode(episode);
        when(episodeRepository.findByIdAndPodcastId(10L, 1L)).thenReturn(Optional.of(episode));
        when(episodeRepository.save(episode)).thenReturn(episode);

        EpisodeResponse response = podcastService.updateEpisode(
                1L,
                10L,
                new EpisodeRequest(1, "Updated episode", "https://example.com/audio/new.mp3", 450L));

        assertThat(response.title()).isEqualTo("Updated episode");
        assertThat(response.audioUrl()).isEqualTo("https://example.com/audio/new.mp3");
        assertThat(response.durationSeconds()).isEqualTo(450L);
        verify(episodeRepository, never()).existsByPodcastIdAndNumberAndIdNot(any(), any(), any());
    }

    @Test
    void deleteEpisode_removesEpisodeFromPodcastAggregate() {
        Podcast podcast = new Podcast("Java podcast");
        Episode episode = new Episode(1, "Episode one", "https://example.com/audio/1.mp3", 300L);
        podcast.addEpisode(episode);
        when(episodeRepository.findByIdAndPodcastId(10L, 1L)).thenReturn(Optional.of(episode));

        podcastService.deleteEpisode(1L, 10L);

        assertThat(podcast.getEpisodes()).isEmpty();
        assertThat(episode.getPodcast()).isNull();
    }

    @Test
    void delete_whenPodcastExists_deletesAndPublishesContentDeletedEvent() {
        Podcast podcast = new Podcast("Java podcast");
        when(podcastRepository.findById(5L)).thenReturn(Optional.of(podcast));

        podcastService.delete(5L);

        verify(podcastRepository).delete(podcast);
        verify(eventPublisher).publishEvent(new ContentDeletedEvent(ContentType.PODCAST, 5L));
    }
}
