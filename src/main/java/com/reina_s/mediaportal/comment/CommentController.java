package com.reina_s.mediaportal.comment;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import com.reina_s.mediaportal.comment.dto.CommentCreateRequest;
import com.reina_s.mediaportal.comment.dto.CommentResponse;
import com.reina_s.mediaportal.comment.dto.ReplyRequest;
import com.reina_s.mediaportal.common.content.ContentType;

@Tag(name = "Comments", description = "Комментарии и вложенные ответы (MongoDB)")
@RestController
@RequestMapping("/api/v1/comments")
public class CommentController {

    private final CommentService commentService;

    public CommentController(CommentService commentService) {
        this.commentService = commentService;
    }

    @Operation(summary = "Создать корневой комментарий для контента")
    @ApiResponses({
            @ApiResponse(responseCode = "400", description = "Некорректные данные запроса"),
            @ApiResponse(responseCode = "404", description = "Контент не найден")
    })
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ResponseEntity<CommentResponse> create(@Valid @RequestBody CommentCreateRequest request) {
        CommentResponse created = commentService.create(request);
        return ResponseEntity.created(treeLocation(created)).body(created);
    }

    @Operation(summary = "Добавить вложенный ответ на комментарий")
    @ApiResponses({
            @ApiResponse(responseCode = "400", description = "Некорректные данные запроса"),
            @ApiResponse(responseCode = "404", description = "Комментарий или связанный контент не найден")
    })
    @PostMapping("/{commentId}/replies")
    @ResponseStatus(HttpStatus.CREATED)
    public ResponseEntity<CommentResponse> reply(
            @PathVariable String commentId,
            @Valid @RequestBody ReplyRequest request) {
        CommentResponse created = commentService.reply(commentId, request);
        return ResponseEntity.created(treeLocation(created)).body(created);
    }

    @Operation(summary = "Получить дерево комментариев для контента")
    @ApiResponses({
            @ApiResponse(responseCode = "400", description = "Некорректные параметры запроса"),
            @ApiResponse(responseCode = "404", description = "Контент не найден")
    })
    @GetMapping
    public List<CommentResponse> getTree(
            @Parameter(description = "Тип контента", example = "ARTICLE")
            @RequestParam ContentType contentType,
            @Parameter(description = "Идентификатор контента в PostgreSQL", example = "1")
            @RequestParam Long contentId) {
        return commentService.getTree(contentType, contentId);
    }

    private URI treeLocation(CommentResponse comment) {
        return URI.create("/api/v1/comments?contentType="
                + comment.contentType()
                + "&contentId="
                + comment.contentId());
    }
}
