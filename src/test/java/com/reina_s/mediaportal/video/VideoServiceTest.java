package com.reina_s.mediaportal.video;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import com.reina_s.mediaportal.common.content.ContentType;
import com.reina_s.mediaportal.common.error.NotFoundException;
import com.reina_s.mediaportal.common.event.ContentDeletedEvent;
import com.reina_s.mediaportal.video.dto.VideoRequest;
import com.reina_s.mediaportal.video.dto.VideoResponse;

@ExtendWith(MockitoExtension.class)
class VideoServiceTest {

    @Mock
    private VideoRepository videoRepository;

    @Mock
    private ApplicationEventPublisher eventPublisher;

    private VideoService videoService;

    @BeforeEach
    void setUp() {
        videoService = new VideoService(videoRepository, new VideoMapper(), eventPublisher);
    }

    @Test
    void create_savesVideoAndReturnsMappedResponse() {
        VideoRequest request = new VideoRequest("Lecture", "https://example.com/video.mp4", 120L);
        when(videoRepository.save(any(Video.class))).thenAnswer(invocation -> invocation.getArgument(0));

        VideoResponse response = videoService.create(request);

        assertThat(response.title()).isEqualTo("Lecture");
        assertThat(response.url()).isEqualTo("https://example.com/video.mp4");
        assertThat(response.durationSeconds()).isEqualTo(120L);

        ArgumentCaptor<Video> captor = ArgumentCaptor.forClass(Video.class);
        verify(videoRepository).save(captor.capture());
        assertThat(captor.getValue().getTitle()).isEqualTo("Lecture");
        assertThat(captor.getValue().getDurationSeconds()).isEqualTo(120L);
    }

    @Test
    void findById_whenVideoMissing_throwsNotFoundException() {
        when(videoRepository.findById(5L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> videoService.findById(5L))
                .isInstanceOf(NotFoundException.class)
                .hasMessageContaining("5");
    }

    @Test
    void update_whenVideoExists_updatesFields() {
        Video existing = new Video("Old", "https://example.com/old.mp4", 10L);
        when(videoRepository.findById(3L)).thenReturn(Optional.of(existing));
        when(videoRepository.save(existing)).thenReturn(existing);

        VideoResponse response = videoService.update(
                3L,
                new VideoRequest("New", "https://example.com/new.mp4", 99L));

        assertThat(response.title()).isEqualTo("New");
        assertThat(response.url()).isEqualTo("https://example.com/new.mp4");
        assertThat(response.durationSeconds()).isEqualTo(99L);
    }

    @Test
    void delete_whenVideoExists_publishesContentDeletedEvent() {
        Video existing = new Video("Video", "https://example.com/video.mp4", 15L);
        when(videoRepository.findById(8L)).thenReturn(Optional.of(existing));

        videoService.delete(8L);

        verify(videoRepository).delete(existing);
        verify(eventPublisher).publishEvent(new ContentDeletedEvent(ContentType.VIDEO, 8L));
    }
}
