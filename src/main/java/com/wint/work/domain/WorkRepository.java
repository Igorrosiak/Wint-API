package com.wint.work.domain;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface WorkRepository extends JpaRepository<Work, UUID> {

  List<Work> findAllByOwnerIdOrderByStartDateDesc(UUID ownerId);
}
