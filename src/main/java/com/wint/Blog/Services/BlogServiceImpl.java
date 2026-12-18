package com.wint.Blog.Services;

import com.wint.Blog.Dtos.BlogRequestDTO;
import com.wint.Blog.Entitys.Blog;
import com.wint.Blog.Repositories.BlogRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.wint.User.Entitys.User;
import com.wint.User.Repositories.UserRepository;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class BlogServiceImpl implements BlogService {

  @Autowired
  BlogRepository blogRepository;

  @Autowired
  UserRepository userRepository;

  @Override
  public ResponseEntity<List<Blog>> findAll() {
    try {
      List<Blog> blogsList = blogRepository.findAll();
      if (blogsList.isEmpty()) {
        return ResponseEntity.noContent().build();
      }
      return ResponseEntity.status(HttpStatus.OK).body(blogsList);
    } catch (Exception e) {
      return ResponseEntity.internalServerError().build();
    }
  }

  @Override
  public ResponseEntity<Optional<Blog>> findById(UUID id) {
    try {
      Optional<Blog> blogOptional = blogRepository.findById(id);
      if (blogOptional.isEmpty()) {
        return ResponseEntity.notFound().build();
      }
      return ResponseEntity.status(HttpStatus.OK).body(blogOptional);
    } catch (Exception e) {
      return ResponseEntity.internalServerError().build();
    }
  }

  @Override
  public ResponseEntity<Blog> create(BlogRequestDTO blogRequestDTO) {
    try {
      User user = userRepository.findById(blogRequestDTO.userId())
        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found with Id " + blogRequestDTO.userId()));

      var blog = new Blog();
      BeanUtils.copyProperties(blogRequestDTO, blog);
      blog.setUser(user);

      return ResponseEntity
        .status(HttpStatus.CREATED)
        .body(blogRepository.save(blog));
    } catch (Exception e) {
      return ResponseEntity.badRequest().build();
    }
  }

  @Override
  public ResponseEntity<Blog> update(UUID id, BlogRequestDTO blogRequestDTO) {
    try {
      Optional<Blog> blogOptional = blogRepository.findById(id);
      if (blogOptional.isEmpty()) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).build();
      }
      var blog = blogOptional.get();
      BeanUtils.copyProperties(blogRequestDTO, blog);
      return ResponseEntity
        .status(HttpStatus.OK)
        .body(blogRepository.save(blog));
    } catch (Exception e) {
      return ResponseEntity.internalServerError().build();
    }
  }

  @Override
  public ResponseEntity<Object> delete(UUID id) {
    try {
      Optional<Blog> blogOptional = blogRepository.findById(id);
      if (blogOptional.isEmpty()) {
        return ResponseEntity
          .status(HttpStatus.NOT_FOUND)
          .body("Blog not found");
      }
      blogRepository.deleteById(id);
      return ResponseEntity.status(HttpStatus.OK).body("Blog was Deleted");
    } catch (Exception e) {
      return ResponseEntity.internalServerError().build();
    }
  }
}
