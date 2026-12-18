package com.reina_s.mediaportal.video;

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
import com.reina_s.mediaportal.video.dto.VideoRequest;
import com.reina_s.mediaportal.video.dto.VideoResponse;

@Tag(name = "Videos", description = "Управление видео")
@RestController
@RequestMapping("/api/v1/videos")
public class VideoController {

    private final VideoService videoService;

    public VideoController(VideoService videoService) {
        this.videoService = videoService;
    }

    @Operation(summary = "Создать видео")
    @ApiResponses({
            @ApiResponse(responseCode = "400", description = "Некорректные данные запроса")
    })
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ResponseEntity<VideoResponse> create(@Valid @RequestBody VideoRequest request) {
        VideoResponse created = videoService.create(request);
        return ResponseEntity.created(URI.create("/api/v1/videos/" + created.id())).body(created);
    }

    @Operation(summary = "Получить все видео")
    @GetMapping
    public List<VideoResponse> findAll() {
        return videoService.findAll();
    }

    @Operation(summary = "Получить видео по идентификатору")
    @ApiResponses({
            @ApiResponse(responseCode = "404", description = "Видео не найдено")
    })
    @GetMapping("/{id}")
    public VideoResponse findById(@PathVariable Long id) {
        return videoService.findById(id);
    }

    @Operation(summary = "Обновить видео")
    @ApiResponses({
            @ApiResponse(responseCode = "400", description = "Некорректные данные запроса"),
            @ApiResponse(responseCode = "404", description = "Видео не найдено")
    })
    @PutMapping("/{id}")
    public VideoResponse update(@PathVariable Long id, @Valid @RequestBody VideoRequest request) {
        return videoService.update(id, request);
    }

    @Operation(summary = "Удалить видео")
    @ApiResponses({
            @ApiResponse(responseCode = "404", description = "Видео не найдено")
    })
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        videoService.delete(id);
    }
}
