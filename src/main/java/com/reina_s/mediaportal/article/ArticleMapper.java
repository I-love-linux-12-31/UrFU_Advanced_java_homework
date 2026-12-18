package com.reina_s.mediaportal.article;

import org.springframework.stereotype.Component;
import com.reina_s.mediaportal.article.dto.ArticleRequest;
import com.reina_s.mediaportal.article.dto.ArticleResponse;

@Component
public class ArticleMapper {

    public Article toEntity(ArticleRequest request) {
        return new Article(
                request.title(),
                request.text(),
                request.author(),
                request.publishedAt());
    }

    public void updateEntity(Article article, ArticleRequest request) {
        article.setTitle(request.title());
        article.setText(request.text());
        article.setAuthor(request.author());
        article.setPublishedAt(request.publishedAt());
    }

    public ArticleResponse toResponse(Article article) {
        return new ArticleResponse(
                article.getId(),
                article.getTitle(),
                article.getText(),
                article.getAuthor(),
                article.getPublishedAt());
    }
}
