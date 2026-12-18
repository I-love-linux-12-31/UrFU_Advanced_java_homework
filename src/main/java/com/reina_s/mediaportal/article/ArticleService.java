package com.reina_s.mediaportal.article;

import java.util.List;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.reina_s.mediaportal.article.dto.ArticleRequest;
import com.reina_s.mediaportal.article.dto.ArticleResponse;
import com.reina_s.mediaportal.common.content.ContentType;
import com.reina_s.mediaportal.common.error.NotFoundException;
import com.reina_s.mediaportal.common.event.ContentDeletedEvent;

@Service
public class ArticleService {

    private final ArticleRepository articleRepository;
    private final ArticleMapper articleMapper;
    private final ApplicationEventPublisher eventPublisher;

    public ArticleService(
            ArticleRepository articleRepository,
            ArticleMapper articleMapper,
            ApplicationEventPublisher eventPublisher) {
        this.articleRepository = articleRepository;
        this.articleMapper = articleMapper;
        this.eventPublisher = eventPublisher;
    }

    @Transactional
    public ArticleResponse create(ArticleRequest request) {
        Article saved = articleRepository.save(articleMapper.toEntity(request));
        return articleMapper.toResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<ArticleResponse> findAll() {
        return articleRepository.findAll(Sort.by(Sort.Direction.ASC, "id")).stream()
                .map(articleMapper::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public ArticleResponse findById(Long id) {
        return articleMapper.toResponse(getArticle(id));
    }

    @Transactional
    public ArticleResponse update(Long id, ArticleRequest request) {
        Article article = getArticle(id);
        articleMapper.updateEntity(article, request);
        Article saved = articleRepository.save(article);
        return articleMapper.toResponse(saved);
    }

    @Transactional
    public void delete(Long id) {
        Article article = getArticle(id);
        articleRepository.delete(article);
        eventPublisher.publishEvent(new ContentDeletedEvent(ContentType.ARTICLE, id));
    }

    private Article getArticle(Long id) {
        return articleRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Article with id " + id + " not found"));
    }
}
