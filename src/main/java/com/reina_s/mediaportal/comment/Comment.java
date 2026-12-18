package com.reina_s.mediaportal.comment;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
import com.reina_s.mediaportal.common.content.ContentType;

/**
 * Комментарий хранится отдельным документом. Вложенность задаётся ссылкой parentId,
 * а дерево ответов собирается при чтении. Поле metadata не имеет фиксированной схемы.
 */
@Document(collection = "comments")
@CompoundIndex(
        name = "comments_content_created_idx",
        def = "{'contentType': 1, 'contentId': 1, 'createdAt': 1}")
public class Comment {

    @Id
    private String id;

    private ContentType contentType;

    private Long contentId;

    @Indexed
    private String parentId;

    private String author;

    private String text;

    private Instant createdAt;

    private Map<String, Object> metadata;

    protected Comment() {
    }

    public Comment(
            ContentType contentType,
            Long contentId,
            String parentId,
            String author,
            String text,
            Instant createdAt,
            Map<String, Object> metadata) {
        this(UUID.randomUUID().toString(), contentType, contentId, parentId, author, text, createdAt, metadata);
    }

    Comment(
            String id,
            ContentType contentType,
            Long contentId,
            String parentId,
            String author,
            String text,
            Instant createdAt,
            Map<String, Object> metadata) {
        this.id = id;
        this.contentType = contentType;
        this.contentId = contentId;
        this.parentId = parentId;
        this.author = author;
        this.text = text;
        this.createdAt = createdAt;
        this.metadata = metadata == null ? null : new LinkedHashMap<>(metadata);
    }

    public String getId() {
        return id;
    }

    public ContentType getContentType() {
        return contentType;
    }

    public Long getContentId() {
        return contentId;
    }

    public String getParentId() {
        return parentId;
    }

    public String getAuthor() {
        return author;
    }

    public String getText() {
        return text;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Map<String, Object> getMetadata() {
        return metadata;
    }
}
