package com.studentmanagement.dto;

import com.studentmanagement.entity.AnnouncementAudience;
import com.studentmanagement.entity.AnnouncementPriority;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record AnnouncementRequest(
        @NotBlank(message = "Announcement title is required")
        @Size(max = 150, message = "Title must not exceed 150 characters")
        String title,

        @NotBlank(message = "Announcement content is required")
        @Size(max = 4000, message = "Content must not exceed 4000 characters")
        String content,

        @NotNull(message = "Audience is required")
        AnnouncementAudience audience,

        @NotNull(message = "Priority is required")
        AnnouncementPriority priority
) {}
