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
import com.reina_s.mediaportal.podcast.dto.PodcastRequest;
import com.reina_s.mediaportal.podcast.dto.PodcastResponse;
import com.reina_s.mediaportal.podcast.dto.PodcastSummaryResponse;

@Tag(name = "Podcasts", description = "Управление подкастами")
@RestController
@RequestMapping("/api/v1/podcasts")
public class PodcastController {

    private final PodcastService podcastService;

    public PodcastController(PodcastService podcastService) {
        this.podcastService = podcastService;
    }

    @Operation(summary = "Создать подкаст")
    @ApiResponses({
            @ApiResponse(responseCode = "400", description = "Некорректные данные запроса")
    })
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ResponseEntity<PodcastResponse> create(@Valid @RequestBody PodcastRequest request) {
        PodcastResponse created = podcastService.create(request);
        return ResponseEntity.created(URI.create("/api/v1/podcasts/" + created.id())).body(created);
    }

    @Operation(summary = "Получить все подкасты")
    @GetMapping
    public List<PodcastSummaryResponse> findAll() {
        return podcastService.findAll();
    }

    @Operation(summary = "Получить подкаст с эпизодами")
    @ApiResponses({
            @ApiResponse(responseCode = "404", description = "Подкаст не найден")
    })
    @GetMapping("/{id}")
    public PodcastResponse findById(@PathVariable Long id) {
        return podcastService.findById(id);
    }

    @Operation(summary = "Обновить подкаст")
    @ApiResponses({
            @ApiResponse(responseCode = "400", description = "Некорректные данные запроса"),
            @ApiResponse(responseCode = "404", description = "Подкаст не найден")
    })
    @PutMapping("/{id}")
    public PodcastResponse update(@PathVariable Long id, @Valid @RequestBody PodcastRequest request) {
        return podcastService.update(id, request);
    }

    @Operation(summary = "Удалить подкаст вместе с эпизодами")
    @ApiResponses({
            @ApiResponse(responseCode = "404", description = "Подкаст не найден")
    })
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        podcastService.delete(id);
    }
}
