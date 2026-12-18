package com.reina_s.mediaportal.podcast;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import com.reina_s.mediaportal.podcast.dto.EpisodeRequest;
import com.reina_s.mediaportal.podcast.dto.EpisodeResponse;

@Tag(name = "Episodes", description = "Управление эпизодами подкастов")
@RestController
@RequestMapping("/api/v1/podcasts/{podcastId}/episodes")
public class EpisodeController {

    private final PodcastService podcastService;

    public EpisodeController(PodcastService podcastService) {
        this.podcastService = podcastService;
    }

    @Operation(summary = "Добавить эпизод в подкаст")
    @ApiResponses({
            @ApiResponse(responseCode = "400", description = "Некорректные данные запроса"),
            @ApiResponse(responseCode = "404", description = "Подкаст не найден"),
            @ApiResponse(responseCode = "409", description = "Эпизод с таким номером уже существует")
    })
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ResponseEntity<EpisodeResponse> addEpisode(
            @PathVariable Long podcastId,
            @Valid @RequestBody EpisodeRequest request) {
        EpisodeResponse created = podcastService.addEpisode(podcastId, request);
        return ResponseEntity
                .created(URI.create("/api/v1/podcasts/" + podcastId + "/episodes/" + created.id()))
                .body(created);
    }

    @Operation(summary = "Получить эпизоды подкаста")
    @ApiResponses({
            @ApiResponse(responseCode = "404", description = "Подкаст не найден")
    })
    @GetMapping
    public List<EpisodeResponse> findEpisodes(@PathVariable Long podcastId) {
        return podcastService.findEpisodes(podcastId);
    }

    @Operation(summary = "Получить эпизод подкаста")
    @ApiResponses({
            @ApiResponse(responseCode = "404", description = "Подкаст или эпизод не найден")
    })
    @GetMapping("/{episodeId}")
    public EpisodeResponse findEpisode(
            @PathVariable Long podcastId,
            @PathVariable Long episodeId) {
        return podcastService.findEpisode(podcastId, episodeId);
    }

    @Operation(summary = "Обновить эпизод подкаста")
    @ApiResponses({
            @ApiResponse(responseCode = "400", description = "Некорректные данные запроса"),
            @ApiResponse(responseCode = "404", description = "Подкаст или эпизод не найден"),
            @ApiResponse(responseCode = "409", description = "Эпизод с таким номером уже существует")
    })
    @PutMapping("/{episodeId}")
    public EpisodeResponse updateEpisode(
            @PathVariable Long podcastId,
            @PathVariable Long episodeId,
            @Valid @RequestBody EpisodeRequest request) {
        return podcastService.updateEpisode(podcastId, episodeId, request);
    }

    @Operation(summary = "Удалить эпизод подкаста")
    @ApiResponses({
            @ApiResponse(responseCode = "404", description = "Подкаст или эпизод не найден")
    })
    @DeleteMapping("/{episodeId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteEpisode(
            @PathVariable Long podcastId,
            @PathVariable Long episodeId) {
        podcastService.deleteEpisode(podcastId, episodeId);
    }
}
