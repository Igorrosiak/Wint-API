package com.wint.curriculum.domain;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CurriculumRepository extends JpaRepository<Curriculum, UUID> {

  List<Curriculum> findAllByOwnerIdOrderByCreatedAtAsc(UUID ownerId);
}
