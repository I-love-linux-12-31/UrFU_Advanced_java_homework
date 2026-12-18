package com.reina_s.mediaportal.comment.dto;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import com.reina_s.mediaportal.common.content.ContentType;

public record CommentResponse(
        String id,
        ContentType contentType,
        Long contentId,
        String parentId,
        String author,
        String text,
        Instant createdAt,
        Map<String, Object> metadata,
        List<CommentResponse> replies) {
}
