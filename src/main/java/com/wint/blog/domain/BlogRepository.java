package com.wint.blog.domain;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BlogRepository extends JpaRepository<Blog, UUID> {

  List<Blog> findAllByOwnerIdOrderByPublishedAtDesc(UUID ownerId);
}
