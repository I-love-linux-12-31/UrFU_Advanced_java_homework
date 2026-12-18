package com.reina_s.mediaportal.integration;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.testcontainers.containers.MongoDBContainer;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;
import com.reina_s.mediaportal.article.ArticleRepository;
import com.reina_s.mediaportal.comment.CommentRepository;
import com.reina_s.mediaportal.podcast.EpisodeRepository;
import com.reina_s.mediaportal.podcast.PodcastRepository;
import com.reina_s.mediaportal.video.VideoRepository;

/**
 * Базовый класс интеграционных тестов. Контейнеры PostgreSQL и MongoDB запускаются
 * один раз на JVM и переиспользуются всеми тестовыми классами.
 */
@SpringBootTest
@AutoConfigureMockMvc
public abstract class AbstractIntegrationTest {

    private static final PostgreSQLContainer<?> POSTGRES =
            new PostgreSQLContainer<>(DockerImageName.parse("postgres:17-alpine"));
    private static final MongoDBContainer MONGO =
            new MongoDBContainer(DockerImageName.parse("mongo:7"));

    static {
        POSTGRES.start();
        MONGO.start();
    }

    @DynamicPropertySource
    static void registerDatabases(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
        registry.add("spring.data.mongodb.uri", MONGO::getConnectionString);
        registry.add("spring.data.mongodb.database", () -> "media_portal_test");
    }

    @Autowired
    protected MockMvc mockMvc;

    @Autowired
    protected ObjectMapper objectMapper;

    @Autowired
    protected ArticleRepository articleRepository;

    @Autowired
    protected VideoRepository videoRepository;

    @Autowired
    protected PodcastRepository podcastRepository;

    @Autowired
    protected EpisodeRepository episodeRepository;

    @Autowired
    protected CommentRepository commentRepository;

    @BeforeEach
    void cleanDatabases() {
        commentRepository.deleteAll();
        episodeRepository.deleteAll();
        podcastRepository.deleteAll();
        articleRepository.deleteAll();
        videoRepository.deleteAll();
    }

    protected String json(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Failed to serialize test object", exception);
        }
    }

    protected JsonNode responseBody(MvcResult result) {
        try {
            return objectMapper.readTree(result.getResponse().getContentAsString());
        } catch (Exception exception) {
            throw new IllegalStateException("Failed to parse response body", exception);
        }
    }

    protected long responseId(MvcResult result) {
        return responseBody(result).get("id").asLong();
    }

    protected String responseStringId(MvcResult result) {
        return responseBody(result).get("id").asText();
    }
}
