package com.reina_s.mediaportal.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MvcResult;
import com.reina_s.mediaportal.article.dto.ArticleRequest;

class ArticleApiTest extends AbstractIntegrationTest {

    @Test
    void articleCrudFlow_returnsExpectedStatusesAndBodies() throws Exception {
        ArticleRequest createRequest = new ArticleRequest(
                "Spring Boot и Flyway",
                "Полный текст статьи",
                "Иван Петров",
                Instant.parse("2026-01-15T10:00:00Z"));

        MvcResult created = mockMvc.perform(post("/api/v1/articles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(createRequest)))
                .andExpect(status().isCreated())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.title").value("Spring Boot и Flyway"))
                .andExpect(jsonPath("$.text").value("Полный текст статьи"))
                .andExpect(jsonPath("$.author").value("Иван Петров"))
                .andExpect(jsonPath("$.publishedAt").value("2026-01-15T10:00:00Z"))
                .andReturn();

        long id = responseId(created);
        assertThat(created.getResponse().getHeader("Location")).isEqualTo("/api/v1/articles/" + id);

        mockMvc.perform(get("/api/v1/articles/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.title").value("Spring Boot и Flyway"));

        mockMvc.perform(get("/api/v1/articles"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(id));

        ArticleRequest updateRequest = new ArticleRequest(
                "Обновлённый заголовок",
                "Обновлённый текст",
                "Мария Иванова",
                Instant.parse("2026-02-01T12:30:00Z"));

        mockMvc.perform(put("/api/v1/articles/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(updateRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Обновлённый заголовок"))
                .andExpect(jsonPath("$.author").value("Мария Иванова"))
                .andExpect(jsonPath("$.publishedAt").value("2026-02-01T12:30:00Z"));

        mockMvc.perform(get("/api/v1/articles/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.text").value("Обновлённый текст"));

        mockMvc.perform(delete("/api/v1/articles/{id}", id))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/v1/articles/{id}", id))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.title").value("Resource not found"));

        mockMvc.perform(get("/api/v1/articles"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void createArticle_withBlankTitle_returnsBadRequestWithFieldError() throws Exception {
        String request = """
                {
                  "title": "   ",
                  "text": "Текст статьи",
                  "author": "Автор",
                  "publishedAt": "2026-01-15T10:00:00Z"
                }
                """;

        mockMvc.perform(post("/api/v1/articles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.title").value("Validation failed"))
                .andExpect(jsonPath("$.instance").value("/api/v1/articles"))
                .andExpect(jsonPath("$.errors.length()").value(1))
                .andExpect(jsonPath("$.errors[0].field").value("title"));
    }

    @Test
    void createArticle_withInvalidPublishedAt_returnsMalformedRequest() throws Exception {
        String request = """
                {
                  "title": "Заголовок",
                  "text": "Текст статьи",
                  "author": "Автор",
                  "publishedAt": "not-a-date"
                }
                """;

        mockMvc.perform(post("/api/v1/articles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.title").value("Malformed request"));
    }

    @Test
    void operationsWithMissingArticle_returnNotFound() throws Exception {
        ArticleRequest request = new ArticleRequest(
                "Заголовок", "Текст", "Автор", Instant.parse("2026-01-15T10:00:00Z"));

        mockMvc.perform(put("/api/v1/articles/{id}", 9999L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(request)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));

        mockMvc.perform(delete("/api/v1/articles/{id}", 9999L))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.detail").value("Article with id 9999 not found"));
    }
}
