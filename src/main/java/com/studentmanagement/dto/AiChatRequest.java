package com.studentmanagement.dto;

import java.util.List;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AiChatRequest(
        @NotBlank(message = "Message cannot be empty")
        @Size(max = 2000, message = "Message must not exceed 2000 characters")
        String message,

        List<ChatTurn> history
) {
    public record ChatTurn(
            String role,
            String text
    ) {}
}
