package com.wint.blog.application;

import com.wint.blog.domain.Blog;
import com.wint.blog.domain.BlogRepository;
import com.wint.shared.error.NotFoundException;
import com.wint.shared.error.Ownership;
import com.wint.user.UserDirectory;
import java.time.Clock;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
@RequiredArgsConstructor
public class BlogService {

  private final BlogRepository blogs;
  private final UserDirectory users;
  private final Clock clock;

  @Transactional(readOnly = true)
  public List<BlogSummary> listByOwner(UUID ownerId) {
    return blogs.findAllByOwnerIdOrderByPublishedAtDesc(ownerId).stream().map(BlogSummary::from).toList();
  }

  @Transactional(readOnly = true)
  public BlogResponse get(UUID id) {
    Blog blog = load(id);
    if (!users.exists(blog.getOwnerId())) {
      throw NotFoundException.of("Blog", id);
    }
    return BlogResponse.from(blog);
  }

  public BlogResponse publish(UUID currentUserId, BlogRequest request) {
    return BlogResponse.from(blogs.save(Blog.publish(currentUserId, request.toContent(), clock.instant())));
  }

  public BlogResponse edit(UUID id, UUID currentUserId, BlogRequest request) {
    Blog blog = loadOwned(id, currentUserId);
    blog.edit(request.toContent());
    return BlogResponse.from(blog);
  }

  public void delete(UUID id, UUID currentUserId) {
    blogs.delete(loadOwned(id, currentUserId));
  }

  private Blog load(UUID id) {
    return blogs.findById(id).orElseThrow(() -> NotFoundException.of("Blog", id));
  }

  private Blog loadOwned(UUID id, UUID currentUserId) {
    Blog blog = load(id);
    Ownership.require(blog.getOwnerId(), currentUserId);
    return blog;
  }
}
