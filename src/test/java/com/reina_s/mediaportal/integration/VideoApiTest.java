package com.reina_s.mediaportal.integration;

import static org.hamcrest.Matchers.hasItem;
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
import com.reina_s.mediaportal.video.dto.VideoRequest;

class VideoApiTest extends AbstractIntegrationTest {

    @Test
    void videoCrudFlow_returnsExpectedStatusesAndBodies() throws Exception {
        VideoRequest createRequest = new VideoRequest(
                "Лекция по Spring Data JPA",
                "https://example.com/video/lecture.mp4",
                3600L);

        MvcResult created = mockMvc.perform(post("/api/v1/videos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(createRequest)))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", org.hamcrest.Matchers.matchesPattern("/api/v1/videos/\\d+")))
                .andExpect(jsonPath("$.title").value("Лекция по Spring Data JPA"))
                .andExpect(jsonPath("$.url").value("https://example.com/video/lecture.mp4"))
                .andExpect(jsonPath("$.durationSeconds").value(3600))
                .andReturn();

        long id = responseId(created);

        mockMvc.perform(get("/api/v1/videos/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id));

        mockMvc.perform(get("/api/v1/videos"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(id));

        VideoRequest updateRequest = new VideoRequest(
                "Обновлённая лекция",
                "https://example.com/video/updated.mp4",
                1800L);

        mockMvc.perform(put("/api/v1/videos/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(updateRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Обновлённая лекция"))
                .andExpect(jsonPath("$.url").value("https://example.com/video/updated.mp4"))
                .andExpect(jsonPath("$.durationSeconds").value(1800));

        mockMvc.perform(delete("/api/v1/videos/{id}", id))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/v1/videos/{id}", id))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void createVideo_withInvalidFields_returnsBadRequestWithFieldErrors() throws Exception {
        String invalidUrl = """
                {
                  "title": "Видео",
                  "url": "ftp://example.com/video.mp4",
                  "durationSeconds": 100
                }
                """;

        mockMvc.perform(post("/api/v1/videos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidUrl))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.errors[*].field", hasItem("url")));

        String nonPositiveDuration = """
                {
                  "title": "Видео",
                  "url": "https://example.com/video.mp4",
                  "durationSeconds": 0
                }
                """;

        mockMvc.perform(post("/api/v1/videos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(nonPositiveDuration))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[*].field", hasItem("durationSeconds")));

        String blankTitle = """
                {
                  "title": "",
                  "url": "https://example.com/video.mp4",
                  "durationSeconds": 10
                }
                """;

        mockMvc.perform(post("/api/v1/videos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(blankTitle))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[*].field", hasItem("title")));
    }

    @Test
    void operationsWithMissingVideo_returnNotFound() throws Exception {
        mockMvc.perform(get("/api/v1/videos/{id}", 12345L))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Video with id 12345 not found"));

        mockMvc.perform(delete("/api/v1/videos/{id}", 12345L))
                .andExpect(status().isNotFound());
    }
}
