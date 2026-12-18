package com.reina_s.mediaportal.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.matchesPattern;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MvcResult;
import com.reina_s.mediaportal.podcast.dto.EpisodeRequest;
import com.reina_s.mediaportal.podcast.dto.PodcastRequest;

class PodcastEpisodeApiTest extends AbstractIntegrationTest {

    @Test
    void podcastAndEpisodesCrudFlow_returnsExpectedStatusesAndBodies() throws Exception {
        long podcastId = createPodcast("Подкаст о Java");

        MvcResult episodeTwoCreated = addEpisode(
                podcastId,
                new EpisodeRequest(2, "Второй выпуск", "https://example.com/audio/2.mp3", 600L));
        long episodeTwoId = responseId(episodeTwoCreated);

        MvcResult episodeOneCreated = addEpisode(
                podcastId,
                new EpisodeRequest(1, "Первый выпуск", "https://example.com/audio/1.mp3", 300L));
        long episodeOneId = responseId(episodeOneCreated);

        mockMvc.perform(get("/api/v1/podcasts/{id}", podcastId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(podcastId))
                .andExpect(jsonPath("$.title").value("Подкаст о Java"))
                .andExpect(jsonPath("$.episodes.length()").value(2))
                .andExpect(jsonPath("$.episodes[0].id").value(episodeOneId))
                .andExpect(jsonPath("$.episodes[0].number").value(1))
                .andExpect(jsonPath("$.episodes[1].id").value(episodeTwoId))
                .andExpect(jsonPath("$.episodes[1].number").value(2));

        mockMvc.perform(get("/api/v1/podcasts"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(podcastId))
                .andExpect(jsonPath("$[0].title").value("Подкаст о Java"))
                .andExpect(jsonPath("$[0].episodes").doesNotExist());

        mockMvc.perform(get("/api/v1/podcasts/{podcastId}/episodes", podcastId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].id").value(episodeOneId))
                .andExpect(jsonPath("$[0].number").value(1))
                .andExpect(jsonPath("$[1].id").value(episodeTwoId))
                .andExpect(jsonPath("$[1].number").value(2));

        mockMvc.perform(get("/api/v1/podcasts/{podcastId}/episodes/{episodeId}", podcastId, episodeOneId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Первый выпуск"))
                .andExpect(jsonPath("$.audioUrl").value("https://example.com/audio/1.mp3"))
                .andExpect(jsonPath("$.durationSeconds").value(300));

        mockMvc.perform(put("/api/v1/podcasts/{podcastId}/episodes/{episodeId}", podcastId, episodeOneId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(new EpisodeRequest(
                                1,
                                "Первый выпуск (обновлён)",
                                "https://example.com/audio/1-updated.mp3",
                                350L))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Первый выпуск (обновлён)"))
                .andExpect(jsonPath("$.durationSeconds").value(350));

        mockMvc.perform(put("/api/v1/podcasts/{podcastId}/episodes/{episodeId}", podcastId, episodeTwoId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(new EpisodeRequest(
                                1,
                                "Дубликат номера",
                                "https://example.com/audio/duplicate.mp3",
                                100L))))
                .andExpect(status().isConflict())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.title").value("Data conflict"))
                .andExpect(jsonPath("$.detail", containsString("number 1")));

        mockMvc.perform(delete("/api/v1/podcasts/{podcastId}/episodes/{episodeId}", podcastId, episodeOneId))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/v1/podcasts/{podcastId}/episodes/{episodeId}", podcastId, episodeOneId))
                .andExpect(status().isNotFound());

        mockMvc.perform(get("/api/v1/podcasts/{podcastId}/episodes", podcastId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(episodeTwoId));

        mockMvc.perform(put("/api/v1/podcasts/{id}", podcastId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(new PodcastRequest("Подкаст о Java и Spring"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Подкаст о Java и Spring"))
                .andExpect(jsonPath("$.episodes.length()").value(1));

        mockMvc.perform(delete("/api/v1/podcasts/{id}", podcastId))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/v1/podcasts/{id}", podcastId))
                .andExpect(status().isNotFound());

        mockMvc.perform(get("/api/v1/podcasts/{podcastId}/episodes", podcastId))
                .andExpect(status().isNotFound());

        assertThat(episodeRepository.count()).isZero();
        assertThat(podcastRepository.count()).isZero();
    }

    @Test
    void createPodcastAndEpisode_withInvalidData_returnsBadRequest() throws Exception {
        mockMvc.perform(post("/api/v1/podcasts")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(new PodcastRequest(" "))))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.errors[*].field", hasItem("title")));

        long podcastId = createPodcast("Подкаст");

        assertInvalidEpisode(
                podcastId,
                new EpisodeRequest(0, "Эпизод", "https://example.com/audio/1.mp3", 100L),
                "number");
        assertInvalidEpisode(
                podcastId,
                new EpisodeRequest(null, "Эпизод", "https://example.com/audio/1.mp3", 100L),
                "number");
        assertInvalidEpisode(
                podcastId,
                new EpisodeRequest(1, " ", "https://example.com/audio/1.mp3", 100L),
                "title");
        assertInvalidEpisode(
                podcastId,
                new EpisodeRequest(1, "Эпизод", "not-a-url", 100L),
                "audioUrl");
        assertInvalidEpisode(
                podcastId,
                new EpisodeRequest(1, "Эпизод", "https://example.com/audio/1.mp3", 0L),
                "durationSeconds");

        assertThat(episodeRepository.count()).isZero();
    }

    @Test
    void episodeOperations_whenPodcastOrEpisodeMissing_returnNotFound() throws Exception {
        EpisodeRequest request = new EpisodeRequest(
                1, "Эпизод", "https://example.com/audio/1.mp3", 100L);

        mockMvc.perform(post("/api/v1/podcasts/{podcastId}/episodes", 9999L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(request)))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.detail").value("Podcast with id 9999 not found"));

        long podcastId = createPodcast("Подкаст");

        mockMvc.perform(get("/api/v1/podcasts/{podcastId}/episodes", 9999L))
                .andExpect(status().isNotFound());

        mockMvc.perform(get("/api/v1/podcasts/{podcastId}/episodes/{episodeId}", podcastId, 8888L))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));

        mockMvc.perform(put("/api/v1/podcasts/{podcastId}/episodes/{episodeId}", podcastId, 8888L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(request)))
                .andExpect(status().isNotFound());

        mockMvc.perform(delete("/api/v1/podcasts/{podcastId}/episodes/{episodeId}", podcastId, 8888L))
                .andExpect(status().isNotFound());
    }

    private long createPodcast(String title) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/podcasts")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(new PodcastRequest(title))))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", matchesPattern("/api/v1/podcasts/\\d+")))
                .andExpect(jsonPath("$.title").value(title))
                .andExpect(jsonPath("$.episodes.length()").value(0))
                .andReturn();
        return responseId(result);
    }

    private MvcResult addEpisode(long podcastId, EpisodeRequest request) throws Exception {
        return mockMvc.perform(post("/api/v1/podcasts/{podcastId}/episodes", podcastId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(request)))
                .andExpect(status().isCreated())
                .andExpect(header().string(
                        "Location",
                        matchesPattern("/api/v1/podcasts/" + podcastId + "/episodes/\\d+")))
                .andExpect(jsonPath("$.number").value(request.number()))
                .andExpect(jsonPath("$.title").value(request.title()))
                .andExpect(jsonPath("$.audioUrl").value(request.audioUrl()))
                .andExpect(jsonPath("$.durationSeconds").value(request.durationSeconds()))
                .andReturn();
    }

    private void assertInvalidEpisode(long podcastId, EpisodeRequest request, String expectedField)
            throws Exception {
        mockMvc.perform(post("/api/v1/podcasts/{podcastId}/episodes", podcastId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(request)))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.errors[*].field", hasItem(expectedField)));
    }
}
