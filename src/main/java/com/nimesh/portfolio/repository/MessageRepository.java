package com.nimesh.portfolio.repository;

import com.nimesh.portfolio.entity.ContactMessage;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MessageRepository extends JpaRepository<ContactMessage, Long> {
  Page<ContactMessage> findAllByOrderByReceivedAtDesc(Pageable pageable);

  long countByHandledFalse();
}
