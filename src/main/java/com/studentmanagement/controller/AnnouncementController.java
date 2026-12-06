package com.studentmanagement.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import com.studentmanagement.dto.AnnouncementDto;
import com.studentmanagement.dto.AnnouncementRequest;
import com.studentmanagement.service.AnnouncementService;

import jakarta.validation.Valid;

@RestController
public class AnnouncementController {

    private final AnnouncementService announcementService;

    public AnnouncementController(AnnouncementService announcementService) {
        this.announcementService = announcementService;
    }

    @GetMapping("/api/announcements")
    public List<AnnouncementDto> getAnnouncements(Authentication authentication) {
        boolean isAdmin = authentication != null && authentication.getAuthorities().stream()
                .anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()));
        return announcementService.getAnnouncementsForRole(isAdmin);
    }

    @PostMapping("/api/admin/announcements")
    public AnnouncementDto createAnnouncement(
            @Valid @RequestBody AnnouncementRequest request,
            Authentication authentication) {
        String createdBy = authentication != null ? authentication.getName() : "admin";
        return announcementService.createAnnouncement(request, createdBy);
    }

    @PutMapping("/api/admin/announcements/{id}")
    public AnnouncementDto updateAnnouncement(
            @PathVariable Long id,
            @Valid @RequestBody AnnouncementRequest request) {
        return announcementService.updateAnnouncement(id, request);
    }

    @DeleteMapping("/api/admin/announcements/{id}")
    public ResponseEntity<Void> deleteAnnouncement(@PathVariable Long id) {
        announcementService.deleteAnnouncement(id);
        return ResponseEntity.noContent().build();
    }
}
