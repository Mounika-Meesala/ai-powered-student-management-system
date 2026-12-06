package com.studentmanagement.repository;

import java.util.Collection;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.studentmanagement.entity.Announcement;
import com.studentmanagement.entity.AnnouncementAudience;

public interface AnnouncementRepository extends JpaRepository<Announcement, Long> {

    List<Announcement> findAllByOrderByCreatedAtDescIdDesc();

    List<Announcement> findByAudienceInOrderByCreatedAtDescIdDesc(
            Collection<AnnouncementAudience> audiences);
}
