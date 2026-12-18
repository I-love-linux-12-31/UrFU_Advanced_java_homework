package com.reina_s.mediaportal.comment;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import com.reina_s.mediaportal.common.event.ContentDeletedEvent;

/**
 * Удаляет комментарии после успешного коммита удаления контента в PostgreSQL.
 * Ошибка MongoDB не откатывает уже завершённое удаление контента.
 */
@Component
public class CommentCleanupListener {

    private static final Logger log = LoggerFactory.getLogger(CommentCleanupListener.class);

    private final CommentRepository commentRepository;

    public CommentCleanupListener(CommentRepository commentRepository) {
        this.commentRepository = commentRepository;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void handleContentDeleted(ContentDeletedEvent event) {
        try {
            commentRepository.deleteByContentTypeAndContentId(event.contentType(), event.contentId());
        } catch (RuntimeException exception) {
            log.warn(
                    "Failed to delete comments for {} {}: {}",
                    event.contentType(),
                    event.contentId(),
                    exception.getMessage());
        }
    }
}
