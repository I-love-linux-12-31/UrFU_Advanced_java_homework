package com.reina_s.mediaportal.common.event;

import com.reina_s.mediaportal.common.content.ContentType;

public record ContentDeletedEvent(ContentType contentType, Long contentId) {
}
