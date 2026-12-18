package com.reina_s.mediaportal.podcast;

import java.util.List;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.reina_s.mediaportal.common.content.ContentType;
import com.reina_s.mediaportal.common.error.ConflictException;
import com.reina_s.mediaportal.common.error.NotFoundException;
import com.reina_s.mediaportal.common.event.ContentDeletedEvent;
import com.reina_s.mediaportal.podcast.dto.EpisodeRequest;
import com.reina_s.mediaportal.podcast.dto.EpisodeResponse;
import com.reina_s.mediaportal.podcast.dto.PodcastRequest;
import com.reina_s.mediaportal.podcast.dto.PodcastResponse;
import com.reina_s.mediaportal.podcast.dto.PodcastSummaryResponse;

@Service
public class PodcastService {

    private final PodcastRepository podcastRepository;
    private final EpisodeRepository episodeRepository;
    private final PodcastMapper podcastMapper;
    private final ApplicationEventPublisher eventPublisher;

    public PodcastService(
            PodcastRepository podcastRepository,
            EpisodeRepository episodeRepository,
            PodcastMapper podcastMapper,
            ApplicationEventPublisher eventPublisher) {
        this.podcastRepository = podcastRepository;
        this.episodeRepository = episodeRepository;
        this.podcastMapper = podcastMapper;
        this.eventPublisher = eventPublisher;
    }

    @Transactional
    public PodcastResponse create(PodcastRequest request) {
        Podcast saved = podcastRepository.save(new Podcast(request.title()));
        return podcastMapper.toResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<PodcastSummaryResponse> findAll() {
        return podcastRepository.findAll(Sort.by(Sort.Direction.ASC, "id")).stream()
                .map(podcastMapper::toSummary)
                .toList();
    }

    @Transactional(readOnly = true)
    public PodcastResponse findById(Long id) {
        return podcastMapper.toResponse(getPodcast(id));
    }

    @Transactional
    public PodcastResponse update(Long id, PodcastRequest request) {
        Podcast podcast = getPodcast(id);
        podcast.setTitle(request.title());
        Podcast saved = podcastRepository.save(podcast);
        return podcastMapper.toResponse(saved);
    }

    @Transactional
    public void delete(Long id) {
        Podcast podcast = getPodcast(id);
        podcastRepository.delete(podcast);
        eventPublisher.publishEvent(new ContentDeletedEvent(ContentType.PODCAST, id));
    }

    @Transactional
    public EpisodeResponse addEpisode(Long podcastId, EpisodeRequest request) {
        Podcast podcast = getPodcast(podcastId);
        if (episodeRepository.existsByPodcastIdAndNumber(podcastId, request.number())) {
            throw new ConflictException(
                    "Episode with number " + request.number() + " already exists in podcast " + podcastId);
        }

        Episode episode = new Episode(
                request.number(),
                request.title(),
                request.audioUrl(),
                request.durationSeconds());
        podcast.addEpisode(episode);
        Episode saved = episodeRepository.save(episode);
        return podcastMapper.toEpisodeResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<EpisodeResponse> findEpisodes(Long podcastId) {
        getPodcast(podcastId);
        return episodeRepository.findByPodcastIdOrderByNumberAsc(podcastId).stream()
                .map(podcastMapper::toEpisodeResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public EpisodeResponse findEpisode(Long podcastId, Long episodeId) {
        return podcastMapper.toEpisodeResponse(getEpisode(podcastId, episodeId));
    }

    @Transactional
    public EpisodeResponse updateEpisode(Long podcastId, Long episodeId, EpisodeRequest request) {
        Episode episode = getEpisode(podcastId, episodeId);
        boolean numberChanged = !episode.getNumber().equals(request.number());
        if (numberChanged
                && episodeRepository.existsByPodcastIdAndNumberAndIdNot(
                        podcastId, request.number(), episodeId)) {
            throw new ConflictException(
                    "Episode with number " + request.number() + " already exists in podcast " + podcastId);
        }

        podcastMapper.updateEntity(episode, request);
        Episode saved = episodeRepository.save(episode);
        return podcastMapper.toEpisodeResponse(saved);
    }

    @Transactional
    public void deleteEpisode(Long podcastId, Long episodeId) {
        Episode episode = getEpisode(podcastId, episodeId);
        episode.getPodcast().removeEpisode(episode);
    }

    private Podcast getPodcast(Long id) {
        return podcastRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Podcast with id " + id + " not found"));
    }

    private Episode getEpisode(Long podcastId, Long episodeId) {
        return episodeRepository.findByIdAndPodcastId(episodeId, podcastId)
                .orElseThrow(() -> new NotFoundException(
                        "Episode with id " + episodeId + " not found in podcast " + podcastId));
    }
}
