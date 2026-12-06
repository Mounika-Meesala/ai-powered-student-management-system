package com.studentmanagement.dto;

public record AiChatResponse(
        String reply,
        boolean aiConfigured,
        String model
) {}
