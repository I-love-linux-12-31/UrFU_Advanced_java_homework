package com.reina_s.mediaportal.comment;

import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import com.reina_s.mediaportal.comment.dto.CommentCreateRequest;
import com.reina_s.mediaportal.comment.dto.CommentResponse;
import com.reina_s.mediaportal.comment.dto.ReplyRequest;
import com.reina_s.mediaportal.common.content.ContentType;
import com.reina_s.mediaportal.common.error.NotFoundException;

@Service
public class CommentService {

    private static final Sort TREE_SORT = Sort.by(
            Sort.Order.asc("createdAt"),
            Sort.Order.asc("id"));

    private final CommentRepository commentRepository;
    private final ContentReferenceValidator contentReferenceValidator;
    private final Clock clock;

    public CommentService(
            CommentRepository commentRepository,
            ContentReferenceValidator contentReferenceValidator,
            Clock clock) {
        this.commentRepository = commentRepository;
        this.contentReferenceValidator = contentReferenceValidator;
        this.clock = clock;
    }

    public CommentResponse create(CommentCreateRequest request) {
        contentReferenceValidator.ensureExists(request.contentType(), request.contentId());

        Comment comment = new Comment(
                request.contentType(),
                request.contentId(),
                null,
                request.author(),
                request.text(),
                Instant.now(clock),
                request.metadata());
        return toResponse(commentRepository.save(comment));
    }

    public CommentResponse reply(String parentId, ReplyRequest request) {
        Comment parent = commentRepository.findById(parentId)
                .orElseThrow(() -> new NotFoundException("Comment with id " + parentId + " not found"));

        contentReferenceValidator.ensureExists(parent.getContentType(), parent.getContentId());

        Comment reply = new Comment(
                parent.getContentType(),
                parent.getContentId(),
                parent.getId(),
                request.author(),
                request.text(),
                Instant.now(clock),
                request.metadata());
        return toResponse(commentRepository.save(reply));
    }

    public List<CommentResponse> getTree(ContentType contentType, Long contentId) {
        contentReferenceValidator.ensureExists(contentType, contentId);

        List<Comment> comments = commentRepository.findAllByContentTypeAndContentId(
                contentType, contentId, TREE_SORT);

        Map<String, Node> nodes = new LinkedHashMap<>();
        for (Comment comment : comments) {
            nodes.put(comment.getId(), new Node(comment));
        }

        List<Node> roots = new ArrayList<>();
        for (Node node : nodes.values()) {
            String parentId = node.comment.getParentId();
            Node parent = parentId == null ? null : nodes.get(parentId);
            if (parent == null) {
                roots.add(node);
            } else {
                parent.children.add(node);
            }
        }

        return roots.stream().map(this::toResponse).toList();
    }

    private CommentResponse toResponse(Comment comment) {
        return toResponse(comment, List.of());
    }

    private CommentResponse toResponse(Node node) {
        List<CommentResponse> replies = node.children.stream()
                .map(this::toResponse)
                .toList();
        return toResponse(node.comment, replies);
    }

    private CommentResponse toResponse(Comment comment, List<CommentResponse> replies) {
        return new CommentResponse(
                comment.getId(),
                comment.getContentType(),
                comment.getContentId(),
                comment.getParentId(),
                comment.getAuthor(),
                comment.getText(),
                comment.getCreatedAt(),
                comment.getMetadata() == null ? Map.of() : comment.getMetadata(),
                replies);
    }

    private static final class Node {

        private final Comment comment;
        private final List<Node> children = new ArrayList<>();

        private Node(Comment comment) {
            this.comment = comment;
        }
    }
}
