package com.wint.post.domain;

import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CommentRepository extends JpaRepository<Comment, UUID> {

  List<Comment> findByPostIdAndIdLessThanOrderByIdDesc(UUID postId, UUID before, Limit limit);
}
