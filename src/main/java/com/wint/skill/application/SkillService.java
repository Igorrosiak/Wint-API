package com.wint.skill.application;

import com.wint.shared.error.NotFoundException;
import com.wint.shared.error.Ownership;
import com.wint.skill.SkillList;
import com.wint.skill.domain.Skill;
import com.wint.skill.domain.SkillRepository;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
@RequiredArgsConstructor
public class SkillService implements SkillList {

  private final SkillRepository skills;

  @Transactional(readOnly = true)
  public List<SkillResponse> listByOwner(UUID ownerId) {
    return skills.findAllByOwnerIdOrderByCreatedAtAsc(ownerId).stream().map(SkillResponse::from).toList();
  }

  @Override
  @Transactional(readOnly = true)
  public List<SkillList.Entry> ofOwner(UUID ownerId) {
    return listByOwner(ownerId).stream().map(skill -> new SkillList.Entry(skill.name(), skill.description())).toList();
  }

  public SkillResponse create(UUID currentUserId, SkillRequest request) {
    Skill skill = Skill.create(currentUserId, request.name(), request.description(), request.icon());
    return SkillResponse.from(skills.save(skill));
  }

  public SkillResponse update(UUID id, UUID currentUserId, SkillRequest request) {
    Skill skill = loadOwned(id, currentUserId);
    skill.update(request.name(), request.description(), request.icon());
    return SkillResponse.from(skill);
  }

  public void delete(UUID id, UUID currentUserId) {
    skills.delete(loadOwned(id, currentUserId));
  }

  private Skill loadOwned(UUID id, UUID currentUserId) {
    Skill skill = skills.findById(id).orElseThrow(() -> NotFoundException.of("Skill", id));
    Ownership.require(skill.getOwnerId(), currentUserId);
    return skill;
  }
}
