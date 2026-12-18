package com.wint.curriculum.application;

import com.wint.shared.error.NotFoundException;
import com.wint.shared.error.Ownership;
import com.wint.curriculum.domain.Curriculum;
import com.wint.curriculum.domain.CurriculumRepository;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
@RequiredArgsConstructor
public class CurriculumService {

  private final CurriculumRepository curriculums;

  @Transactional(readOnly = true)
  public List<CurriculumResponse> listByOwner(UUID ownerId) {
    return curriculums.findAllByOwnerIdOrderByCreatedAtAsc(ownerId).stream().map(CurriculumResponse::from).toList();
  }

  public CurriculumResponse create(UUID currentUserId, CurriculumRequest request) {
    Curriculum curriculum = Curriculum.create(currentUserId, request.name(), request.tag(), request.image());
    return CurriculumResponse.from(curriculums.save(curriculum));
  }

  public CurriculumResponse update(UUID id, UUID currentUserId, CurriculumRequest request) {
    Curriculum curriculum = loadOwned(id, currentUserId);
    curriculum.update(request.name(), request.tag(), request.image());
    return CurriculumResponse.from(curriculum);
  }

  public void delete(UUID id, UUID currentUserId) {
    curriculums.delete(loadOwned(id, currentUserId));
  }

  private Curriculum loadOwned(UUID id, UUID currentUserId) {
    Curriculum curriculum = curriculums.findById(id).orElseThrow(() -> NotFoundException.of("Curriculum", id));
    Ownership.require(curriculum.getOwnerId(), currentUserId);
    return curriculum;
  }
}
