package com.reina_s.mediaportal.podcast;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EpisodeRepository extends JpaRepository<Episode, Long> {

    boolean existsByPodcastIdAndNumber(Long podcastId, Integer number);

    boolean existsByPodcastIdAndNumberAndIdNot(Long podcastId, Integer number, Long id);

    List<Episode> findByPodcastIdOrderByNumberAsc(Long podcastId);

    Optional<Episode> findByIdAndPodcastId(Long id, Long podcastId);
}
