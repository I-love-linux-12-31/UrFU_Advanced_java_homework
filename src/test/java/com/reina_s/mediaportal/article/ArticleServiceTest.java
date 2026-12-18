package com.reina_s.mediaportal.article;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import com.reina_s.mediaportal.article.dto.ArticleRequest;
import com.reina_s.mediaportal.article.dto.ArticleResponse;
import com.reina_s.mediaportal.common.content.ContentType;
import com.reina_s.mediaportal.common.error.NotFoundException;
import com.reina_s.mediaportal.common.event.ContentDeletedEvent;

@ExtendWith(MockitoExtension.class)
class ArticleServiceTest {

    private static final Instant PUBLISHED_AT = Instant.parse("2026-01-15T10:00:00Z");

    @Mock
    private ArticleRepository articleRepository;

    @Mock
    private ApplicationEventPublisher eventPublisher;

    private ArticleService articleService;

    @BeforeEach
    void setUp() {
        articleService = new ArticleService(articleRepository, new ArticleMapper(), eventPublisher);
    }

    @Test
    void create_savesArticleAndReturnsMappedResponse() {
        ArticleRequest request = new ArticleRequest("Title", "Article text", "Author", PUBLISHED_AT);
        when(articleRepository.save(any(Article.class))).thenAnswer(invocation -> invocation.getArgument(0));

        ArticleResponse response = articleService.create(request);

        assertThat(response.title()).isEqualTo("Title");
        assertThat(response.text()).isEqualTo("Article text");
        assertThat(response.author()).isEqualTo("Author");
        assertThat(response.publishedAt()).isEqualTo(PUBLISHED_AT);

        ArgumentCaptor<Article> captor = ArgumentCaptor.forClass(Article.class);
        verify(articleRepository).save(captor.capture());
        assertThat(captor.getValue().getTitle()).isEqualTo("Title");
        assertThat(captor.getValue().getText()).isEqualTo("Article text");
    }

    @Test
    void findById_whenArticleMissing_throwsNotFoundException() {
        when(articleRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> articleService.findById(99L))
                .isInstanceOf(NotFoundException.class)
                .hasMessageContaining("99");
    }

    @Test
    void update_whenArticleExists_updatesFieldsAndReturnsResponse() {
        Article existing = new Article("Old title", "Old text", "Old author", PUBLISHED_AT.minusSeconds(60));
        when(articleRepository.findById(7L)).thenReturn(Optional.of(existing));
        when(articleRepository.save(existing)).thenReturn(existing);

        Instant newPublishedAt = PUBLISHED_AT.plusSeconds(60);
        ArticleResponse response = articleService.update(
                7L,
                new ArticleRequest("New title", "New text", "New author", newPublishedAt));

        assertThat(response.title()).isEqualTo("New title");
        assertThat(response.text()).isEqualTo("New text");
        assertThat(response.author()).isEqualTo("New author");
        assertThat(response.publishedAt()).isEqualTo(newPublishedAt);
        assertThat(existing.getTitle()).isEqualTo("New title");
    }

    @Test
    void delete_whenArticleExists_deletesAndPublishesContentDeletedEvent() {
        Article existing = new Article("Title", "Text", "Author", PUBLISHED_AT);
        when(articleRepository.findById(42L)).thenReturn(Optional.of(existing));

        articleService.delete(42L);

        InOrder order = inOrder(articleRepository, eventPublisher);
        order.verify(articleRepository).delete(existing);
        order.verify(eventPublisher).publishEvent(new ContentDeletedEvent(ContentType.ARTICLE, 42L));
    }

    @Test
    void delete_whenArticleMissing_throwsNotFoundAndPublishesNothing() {
        when(articleRepository.findById(42L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> articleService.delete(42L))
                .isInstanceOf(NotFoundException.class);

        verify(articleRepository).findById(42L);
        verifyNoInteractions(eventPublisher);
    }
}
