package com.reina_s.mediaportal.comment;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Sort;
import com.reina_s.mediaportal.comment.dto.CommentCreateRequest;
import com.reina_s.mediaportal.comment.dto.CommentResponse;
import com.reina_s.mediaportal.comment.dto.ReplyRequest;
import com.reina_s.mediaportal.common.content.ContentType;
import com.reina_s.mediaportal.common.error.NotFoundException;

@ExtendWith(MockitoExtension.class)
class CommentServiceTest {

    private static final Instant NOW = Instant.parse("2026-01-15T10:00:00Z");

    @Mock
    private CommentRepository commentRepository;

    @Mock
    private ContentReferenceValidator contentReferenceValidator;

    private CommentService commentService;

    @BeforeEach
    void setUp() {
        Clock clock = Clock.fixed(NOW, ZoneOffset.UTC);
        commentService = new CommentService(commentRepository, contentReferenceValidator, clock);
    }

    @Test
    void create_whenContentExists_savesRootCommentWithMetadata() {
        Map<String, Object> metadata = Map.of("source", "web", "rating", 5);
        CommentCreateRequest request = new CommentCreateRequest(
                ContentType.ARTICLE, 5L, "Alice", "Great article", metadata);
        when(commentRepository.save(any(Comment.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        CommentResponse response = commentService.create(request);

        assertThat(response.id()).isNotBlank();
        assertThat(response.contentType()).isEqualTo(ContentType.ARTICLE);
        assertThat(response.contentId()).isEqualTo(5L);
        assertThat(response.parentId()).isNull();
        assertThat(response.author()).isEqualTo("Alice");
        assertThat(response.text()).isEqualTo("Great article");
        assertThat(response.createdAt()).isEqualTo(NOW);
        assertThat(response.metadata()).containsEntry("source", "web").containsEntry("rating", 5);
        assertThat(response.replies()).isEmpty();

        verify(contentReferenceValidator).ensureExists(ContentType.ARTICLE, 5L);
        ArgumentCaptor<Comment> captor = ArgumentCaptor.forClass(Comment.class);
        verify(commentRepository).save(captor.capture());
        assertThat(captor.getValue().getParentId()).isNull();
    }

    @Test
    void reply_whenParentExists_createsReplyInheritingContentReference() {
        Comment parent = comment("parent-1", ContentType.VIDEO, 5L, null, "Parent", NOW.minusSeconds(30));
        when(commentRepository.findById("parent-1")).thenReturn(Optional.of(parent));
        when(commentRepository.save(any(Comment.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        CommentResponse response = commentService.reply(
                "parent-1",
                new ReplyRequest("Bob", "Thanks for the comment", Map.of("pinned", true)));

        assertThat(response.id()).isNotBlank().isNotEqualTo("parent-1");
        assertThat(response.parentId()).isEqualTo("parent-1");
        assertThat(response.contentType()).isEqualTo(ContentType.VIDEO);
        assertThat(response.contentId()).isEqualTo(5L);
        assertThat(response.author()).isEqualTo("Bob");
        assertThat(response.text()).isEqualTo("Thanks for the comment");
        assertThat(response.createdAt()).isEqualTo(NOW);
        assertThat(response.metadata()).containsEntry("pinned", true);

        verify(contentReferenceValidator).ensureExists(ContentType.VIDEO, 5L);
    }

    @Test
    void reply_whenParentIsMissing_throwsNotFoundException() {
        when(commentRepository.findById("missing")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> commentService.reply("missing", new ReplyRequest("Bob", "Reply", null)))
                .isInstanceOf(NotFoundException.class)
                .hasMessageContaining("missing");

        verify(contentReferenceValidator, never()).ensureExists(any(), any());
        verify(commentRepository, never()).save(any());
    }

    @Test
    void getTree_buildsMultiLevelTreeInStableOrder() {
        Instant base = NOW.minusSeconds(100);
        List<Comment> comments = List.of(
                comment("root-1", ContentType.ARTICLE, 7L, null, "First root", base),
                comment("reply-1", ContentType.ARTICLE, 7L, "root-1", "Reply to first", base.plusSeconds(1)),
                comment("nested-1", ContentType.ARTICLE, 7L, "reply-1", "Nested reply", base.plusSeconds(2)),
                comment("root-2", ContentType.ARTICLE, 7L, null, "Second root", base.plusSeconds(10)),
                comment("reply-2", ContentType.ARTICLE, 7L, "root-2", "Reply to second", base.plusSeconds(11)));

        when(commentRepository.findAllByContentTypeAndContentId(
                eq(ContentType.ARTICLE), eq(7L), any(Sort.class)))
                .thenReturn(comments);

        List<CommentResponse> tree = commentService.getTree(ContentType.ARTICLE, 7L);

        assertThat(tree).extracting(CommentResponse::id).containsExactly("root-1", "root-2");
        assertThat(tree.get(0).replies()).extracting(CommentResponse::id).containsExactly("reply-1");
        assertThat(tree.get(0).replies().getFirst().replies())
                .extracting(CommentResponse::id)
                .containsExactly("nested-1");
        assertThat(tree.get(1).replies()).extracting(CommentResponse::id).containsExactly("reply-2");
        assertThat(tree.get(0).replies().getFirst().replies().getFirst().replies()).isEmpty();

        ArgumentCaptor<Sort> sortCaptor = ArgumentCaptor.forClass(Sort.class);
        verify(commentRepository).findAllByContentTypeAndContentId(
                eq(ContentType.ARTICLE), eq(7L), sortCaptor.capture());
        assertThat(sortCaptor.getValue().getOrderFor("createdAt")).isNotNull();
        assertThat(sortCaptor.getValue().getOrderFor("createdAt").getDirection())
                .isEqualTo(Sort.Direction.ASC);
    }

    @Test
    void getTree_whenContentIsMissing_throwsNotFoundExceptionWithoutQueryingComments() {
        doThrow(new NotFoundException("Content ARTICLE with id 99 not found"))
                .when(contentReferenceValidator)
                .ensureExists(ContentType.ARTICLE, 99L);

        assertThatThrownBy(() -> commentService.getTree(ContentType.ARTICLE, 99L))
                .isInstanceOf(NotFoundException.class)
                .hasMessageContaining("99");

        verifyNoInteractions(commentRepository);
    }

    @Test
    void getTree_whenParentIsNotInResultSet_treatsCommentAsRoot() {
        Instant base = NOW.minusSeconds(100);
        Comment orphan = comment("orphan", ContentType.PODCAST, 2L, "missing-parent", "Orphan", base);
        when(commentRepository.findAllByContentTypeAndContentId(
                eq(ContentType.PODCAST), eq(2L), any(Sort.class)))
                .thenReturn(List.of(orphan));

        List<CommentResponse> tree = commentService.getTree(ContentType.PODCAST, 2L);

        assertThat(tree).extracting(CommentResponse::id).containsExactly("orphan");
        assertThat(tree.getFirst().replies()).isEmpty();
    }

    private static Comment comment(
            String id,
            ContentType contentType,
            Long contentId,
            String parentId,
            String text,
            Instant createdAt) {
        return new Comment(
                id,
                contentType,
                contentId,
                parentId,
                "Author",
                text,
                createdAt,
                Map.of("source", "test"));
    }
}
