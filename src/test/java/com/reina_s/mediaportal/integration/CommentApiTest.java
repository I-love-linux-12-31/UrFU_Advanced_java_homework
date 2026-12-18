package com.reina_s.mediaportal.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.matchesPattern;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MvcResult;
import com.reina_s.mediaportal.article.Article;
import com.reina_s.mediaportal.article.dto.ArticleRequest;
import com.reina_s.mediaportal.comment.dto.CommentCreateRequest;
import com.reina_s.mediaportal.comment.dto.ReplyRequest;
import com.reina_s.mediaportal.common.content.ContentType;
import com.reina_s.mediaportal.podcast.Podcast;
import com.reina_s.mediaportal.podcast.dto.PodcastRequest;
import com.reina_s.mediaportal.video.Video;
import com.reina_s.mediaportal.video.dto.VideoRequest;

class CommentApiTest extends AbstractIntegrationTest {

    @Test
    void createComment_addNestedReplies_andFetchTree() throws Exception {
        long articleId = createArticle();

        CommentCreateRequest rootRequest = new CommentCreateRequest(
                ContentType.ARTICLE,
                articleId,
                "Алиса",
                "Отличная статья",
                Map.of(
                        "source", "web",
                        "tags", List.of("java", "spring"),
                        "reactions", Map.of("likes", 3)));

        MvcResult rootResult = mockMvc.perform(post("/api/v1/comments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(rootRequest)))
                .andExpect(status().isCreated())
                .andExpect(header().string(
                        "Location",
                        "/api/v1/comments?contentType=ARTICLE&contentId=" + articleId))
                .andExpect(jsonPath("$.id").isString())
                .andExpect(jsonPath("$.contentType").value("ARTICLE"))
                .andExpect(jsonPath("$.contentId").value(articleId))
                .andExpect(jsonPath("$.parentId").value(nullValue()))
                .andExpect(jsonPath("$.author").value("Алиса"))
                .andExpect(jsonPath("$.text").value("Отличная статья"))
                .andExpect(jsonPath("$.createdAt").isNotEmpty())
                .andExpect(jsonPath("$.metadata.source").value("web"))
                .andExpect(jsonPath("$.metadata.tags.length()").value(2))
                .andExpect(jsonPath("$.metadata.tags[0]").value("java"))
                .andExpect(jsonPath("$.metadata.reactions.likes").value(3))
                .andExpect(jsonPath("$.replies.length()").value(0))
                .andReturn();
        String rootId = responseStringId(rootResult);

        MvcResult replyResult = mockMvc.perform(post("/api/v1/comments/{commentId}/replies", rootId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(new ReplyRequest(
                                "Борис", "Спасибо за обзор", Map.of("pinned", true)))))
                .andExpect(status().isCreated())
                .andExpect(header().string(
                        "Location",
                        "/api/v1/comments?contentType=ARTICLE&contentId=" + articleId))
                .andExpect(jsonPath("$.parentId").value(rootId))
                .andExpect(jsonPath("$.contentType").value("ARTICLE"))
                .andExpect(jsonPath("$.contentId").value(articleId))
                .andExpect(jsonPath("$.author").value("Борис"))
                .andExpect(jsonPath("$.metadata.pinned").value(true))
                .andExpect(jsonPath("$.replies.length()").value(0))
                .andReturn();
        String replyId = responseStringId(replyResult);

        MvcResult nestedResult = mockMvc.perform(post("/api/v1/comments/{commentId}/replies", replyId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(new ReplyRequest("Вера", "Вложенный ответ", null))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.parentId").value(replyId))
                .andExpect(jsonPath("$.metadata").isEmpty())
                .andReturn();
        String nestedId = responseStringId(nestedResult);

        Thread.sleep(20);
        MvcResult secondRootResult = postRootComment(
                ContentType.ARTICLE, articleId, "Гость", "Второй корневой комментарий");
        String secondRootId = responseStringId(secondRootResult);

        mockMvc.perform(get("/api/v1/comments")
                        .param("contentType", "ARTICLE")
                        .param("contentId", String.valueOf(articleId)))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].id").value(rootId))
                .andExpect(jsonPath("$[0].parentId").value(nullValue()))
                .andExpect(jsonPath("$[0].metadata.tags[1]").value("spring"))
                .andExpect(jsonPath("$[0].replies.length()").value(1))
                .andExpect(jsonPath("$[0].replies[0].id").value(replyId))
                .andExpect(jsonPath("$[0].replies[0].parentId").value(rootId))
                .andExpect(jsonPath("$[0].replies[0].replies.length()").value(1))
                .andExpect(jsonPath("$[0].replies[0].replies[0].id").value(nestedId))
                .andExpect(jsonPath("$[0].replies[0].replies[0].parentId").value(replyId))
                .andExpect(jsonPath("$[0].replies[0].replies[0].replies.length()").value(0))
                .andExpect(jsonPath("$[1].id").value(secondRootId))
                .andExpect(jsonPath("$[1].text").value("Второй корневой комментарий"))
                .andExpect(jsonPath("$[1].replies.length()").value(0));
    }

    @Test
    void createComment_supportsAllContentTypes() throws Exception {
        Article article = articleRepository.save(
                new Article("Статья", "Текст", "Автор", Instant.parse("2026-01-15T10:00:00Z")));
        Video video = videoRepository.save(
                new Video("Видео", "https://example.com/video.mp4", 120L));
        Podcast podcast = podcastRepository.save(new Podcast("Подкаст"));

        assertRootCommentCreated(ContentType.ARTICLE, article.getId());
        assertRootCommentCreated(ContentType.VIDEO, video.getId());
        assertRootCommentCreated(ContentType.PODCAST, podcast.getId());

        assertThat(commentRepository.count()).isEqualTo(3);
    }

    @Test
    void invalidCommentRequests_returnBadRequest() throws Exception {
        long articleId = createArticle();

        mockMvc.perform(post("/api/v1/comments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(new CommentCreateRequest(
                                ContentType.ARTICLE, articleId, " ", "Текст", null))))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.errors[*].field", hasItem("author")));

        mockMvc.perform(post("/api/v1/comments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(new CommentCreateRequest(
                                ContentType.ARTICLE, articleId, "Автор", " ", null))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[*].field", hasItem("text")));

        mockMvc.perform(post("/api/v1/comments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(new CommentCreateRequest(
                                ContentType.ARTICLE, 0L, "Автор", "Текст", null))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[*].field", hasItem("contentId")));

        String unknownContentType = """
                {
                  "contentType": "EPISODE",
                  "contentId": 1,
                  "author": "Автор",
                  "text": "Текст"
                }
                """;

        mockMvc.perform(post("/api/v1/comments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(unknownContentType))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Malformed request"));

        mockMvc.perform(post("/api/v1/comments/some-id/replies")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(new ReplyRequest(" ", "Ответ", null))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[*].field", hasItem("author")));

        mockMvc.perform(get("/api/v1/comments")
                        .param("contentType", "ARTICLE"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Missing parameter"));

        mockMvc.perform(get("/api/v1/comments")
                        .param("contentType", "UNKNOWN")
                        .param("contentId", "1"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Invalid parameter"));
    }

    @Test
    void missingContentOrParentComment_returnNotFound() throws Exception {
        mockMvc.perform(post("/api/v1/comments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(new CommentCreateRequest(
                                ContentType.ARTICLE, 9999L, "Автор", "Текст", null))))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.title").value("Resource not found"))
                .andExpect(jsonPath("$.detail").value("Content ARTICLE with id 9999 not found"));

        mockMvc.perform(get("/api/v1/comments")
                        .param("contentType", "VIDEO")
                        .param("contentId", "9999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Content VIDEO with id 9999 not found"));

        mockMvc.perform(post("/api/v1/comments/{commentId}/replies", "missing-comment")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(new ReplyRequest("Автор", "Ответ", null))))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Comment with id missing-comment not found"));

        assertThat(commentRepository.count()).isZero();
    }

    @Test
    void deletingContent_removesItsCommentsFromMongo() throws Exception {
        long articleId = createArticle();
        MvcResult articleComment = postRootComment(
                ContentType.ARTICLE, articleId, "Алиса", "Комментарий к статье");
        String articleCommentId = responseStringId(articleComment);
        mockMvc.perform(post("/api/v1/comments/{commentId}/replies", articleCommentId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(new ReplyRequest("Борис", "Ответ", null))))
                .andExpect(status().isCreated());
        assertThat(commentRepository.count()).isEqualTo(2);

        mockMvc.perform(delete("/api/v1/articles/{id}", articleId))
                .andExpect(status().isNoContent());
        assertThat(commentRepository.count()).isZero();
        mockMvc.perform(get("/api/v1/comments")
                        .param("contentType", "ARTICLE")
                        .param("contentId", String.valueOf(articleId)))
                .andExpect(status().isNotFound());

        long videoId = createVideo();
        postRootComment(ContentType.VIDEO, videoId, "Алиса", "Комментарий к видео");
        assertThat(commentRepository.count()).isEqualTo(1);
        mockMvc.perform(delete("/api/v1/videos/{id}", videoId))
                .andExpect(status().isNoContent());
        assertThat(commentRepository.count()).isZero();

        long podcastId = createPodcast();
        postRootComment(ContentType.PODCAST, podcastId, "Алиса", "Комментарий к подкасту");
        assertThat(commentRepository.count()).isEqualTo(1);
        mockMvc.perform(delete("/api/v1/podcasts/{id}", podcastId))
                .andExpect(status().isNoContent());
        assertThat(commentRepository.count()).isZero();
    }

    private void assertRootCommentCreated(ContentType contentType, long contentId) throws Exception {
        mockMvc.perform(post("/api/v1/comments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(new CommentCreateRequest(
                                contentType, contentId, "Автор", "Комментарий", null))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.contentType").value(contentType.name()))
                .andExpect(jsonPath("$.contentId").value(contentId));
    }

    private MvcResult postRootComment(
            ContentType contentType, long contentId, String author, String text) throws Exception {
        return mockMvc.perform(post("/api/v1/comments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(new CommentCreateRequest(
                                contentType, contentId, author, text, null))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.contentType").value(contentType.name()))
                .andExpect(jsonPath("$.contentId").value(contentId))
                .andExpect(jsonPath("$.author").value(author))
                .andReturn();
    }

    private long createArticle() throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/articles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(new ArticleRequest(
                                "Статья для комментариев",
                                "Текст статьи",
                                "Автор",
                                Instant.parse("2026-01-15T10:00:00Z")))))
                .andExpect(status().isCreated())
                .andReturn();
        return responseId(result);
    }

    private long createVideo() throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/videos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(new VideoRequest(
                                "Видео для комментариев",
                                "https://example.com/video.mp4",
                                120L))))
                .andExpect(status().isCreated())
                .andReturn();
        return responseId(result);
    }

    private long createPodcast() throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/podcasts")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(new PodcastRequest("Подкаст для комментариев"))))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", matchesPattern("/api/v1/podcasts/\\d+")))
                .andReturn();
        return responseId(result);
    }
}
