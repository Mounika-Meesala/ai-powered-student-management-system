package com.studentmanagement.dto;

import java.time.LocalDateTime;

import com.studentmanagement.entity.AnnouncementAudience;
import com.studentmanagement.entity.AnnouncementPriority;

public record AnnouncementDto(
        Long id,
        String title,
        String content,
        AnnouncementAudience audience,
        AnnouncementPriority priority,
        String createdBy,
        LocalDateTime createdAt
) {}
