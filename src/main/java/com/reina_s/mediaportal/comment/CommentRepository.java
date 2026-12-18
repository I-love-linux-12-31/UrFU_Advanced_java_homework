package com.reina_s.mediaportal.comment;

import java.util.List;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.repository.MongoRepository;
import com.reina_s.mediaportal.common.content.ContentType;

public interface CommentRepository extends MongoRepository<Comment, String> {

    List<Comment> findAllByContentTypeAndContentId(
            ContentType contentType, Long contentId, Sort sort);

    void deleteByContentTypeAndContentId(ContentType contentType, Long contentId);
}
