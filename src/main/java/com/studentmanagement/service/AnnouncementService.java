package com.studentmanagement.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.studentmanagement.dto.AnnouncementDto;
import com.studentmanagement.dto.AnnouncementRequest;
import com.studentmanagement.entity.Announcement;
import com.studentmanagement.entity.AnnouncementAudience;
import com.studentmanagement.exception.ResourceNotFoundException;
import com.studentmanagement.repository.AnnouncementRepository;

@Service
public class AnnouncementService {

    private final AnnouncementRepository announcementRepository;

    public AnnouncementService(AnnouncementRepository announcementRepository) {
        this.announcementRepository = announcementRepository;
    }

    @Transactional(readOnly = true)
    public List<AnnouncementDto> getAnnouncementsForRole(boolean isAdmin) {
        List<Announcement> announcements = isAdmin
                ? announcementRepository.findAllByOrderByCreatedAtDescIdDesc()
                : announcementRepository.findByAudienceInOrderByCreatedAtDescIdDesc(
                        List.of(AnnouncementAudience.ALL, AnnouncementAudience.STUDENT));

        return announcements.stream().map(this::toDto).toList();
    }

    @Transactional
    public AnnouncementDto createAnnouncement(AnnouncementRequest request, String createdBy) {
        Announcement announcement = new Announcement();
        announcement.setTitle(request.title().trim());
        announcement.setContent(request.content().trim());
        announcement.setAudience(request.audience());
        announcement.setPriority(request.priority());
        announcement.setCreatedBy(createdBy);
        return toDto(announcementRepository.save(announcement));
    }

    @Transactional
    public AnnouncementDto updateAnnouncement(Long id, AnnouncementRequest request) {
        Announcement announcement = announcementRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Announcement not found with id: " + id));
        announcement.setTitle(request.title().trim());
        announcement.setContent(request.content().trim());
        announcement.setAudience(request.audience());
        announcement.setPriority(request.priority());
        return toDto(announcementRepository.save(announcement));
    }

    @Transactional
    public void deleteAnnouncement(Long id) {
        if (!announcementRepository.existsById(id)) {
            throw new ResourceNotFoundException("Announcement not found with id: " + id);
        }
        announcementRepository.deleteById(id);
    }

    private AnnouncementDto toDto(Announcement a) {
        return new AnnouncementDto(
                a.getId(),
                a.getTitle(),
                a.getContent(),
                a.getAudience(),
                a.getPriority(),
                a.getCreatedBy(),
                a.getCreatedAt()
        );
    }
}
