package com.reina_s.mediaportal.comment;

import org.springframework.stereotype.Component;
import com.reina_s.mediaportal.article.ArticleRepository;
import com.reina_s.mediaportal.common.content.ContentType;
import com.reina_s.mediaportal.common.error.NotFoundException;
import com.reina_s.mediaportal.podcast.PodcastRepository;
import com.reina_s.mediaportal.video.VideoRepository;

/**
 * Проверяет, что контент, к которому относится комментарий, существует в PostgreSQL.
 */
@Component
public class ContentReferenceValidator {

    private final ArticleRepository articleRepository;
    private final VideoRepository videoRepository;
    private final PodcastRepository podcastRepository;

    public ContentReferenceValidator(
            ArticleRepository articleRepository,
            VideoRepository videoRepository,
            PodcastRepository podcastRepository) {
        this.articleRepository = articleRepository;
        this.videoRepository = videoRepository;
        this.podcastRepository = podcastRepository;
    }

    public void ensureExists(ContentType contentType, Long contentId) {
        boolean exists = switch (contentType) {
            case ARTICLE -> articleRepository.existsById(contentId);
            case VIDEO -> videoRepository.existsById(contentId);
            case PODCAST -> podcastRepository.existsById(contentId);
        };

        if (!exists) {
            throw new NotFoundException(
                    "Content " + contentType + " with id " + contentId + " not found");
        }
    }
}
