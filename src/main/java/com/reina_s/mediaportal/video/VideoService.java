package com.reina_s.mediaportal.video;

import java.util.List;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.reina_s.mediaportal.common.content.ContentType;
import com.reina_s.mediaportal.common.error.NotFoundException;
import com.reina_s.mediaportal.common.event.ContentDeletedEvent;
import com.reina_s.mediaportal.video.dto.VideoRequest;
import com.reina_s.mediaportal.video.dto.VideoResponse;

@Service
public class VideoService {

    private final VideoRepository videoRepository;
    private final VideoMapper videoMapper;
    private final ApplicationEventPublisher eventPublisher;

    public VideoService(
            VideoRepository videoRepository,
            VideoMapper videoMapper,
            ApplicationEventPublisher eventPublisher) {
        this.videoRepository = videoRepository;
        this.videoMapper = videoMapper;
        this.eventPublisher = eventPublisher;
    }

    @Transactional
    public VideoResponse create(VideoRequest request) {
        Video saved = videoRepository.save(videoMapper.toEntity(request));
        return videoMapper.toResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<VideoResponse> findAll() {
        return videoRepository.findAll(Sort.by(Sort.Direction.ASC, "id")).stream()
                .map(videoMapper::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public VideoResponse findById(Long id) {
        return videoMapper.toResponse(getVideo(id));
    }

    @Transactional
    public VideoResponse update(Long id, VideoRequest request) {
        Video video = getVideo(id);
        videoMapper.updateEntity(video, request);
        Video saved = videoRepository.save(video);
        return videoMapper.toResponse(saved);
    }

    @Transactional
    public void delete(Long id) {
        Video video = getVideo(id);
        videoRepository.delete(video);
        eventPublisher.publishEvent(new ContentDeletedEvent(ContentType.VIDEO, id));
    }

    private Video getVideo(Long id) {
        return videoRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Video with id " + id + " not found"));
    }
}
