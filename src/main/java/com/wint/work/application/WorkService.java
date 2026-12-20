package com.wint.work.application;

import com.wint.shared.error.BusinessRuleException;
import com.wint.shared.error.NotFoundException;
import com.wint.shared.error.Ownership;
import com.wint.work.WorkHistory;
import com.wint.work.domain.Work;
import com.wint.work.domain.WorkDetails;
import com.wint.work.domain.WorkRepository;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
@RequiredArgsConstructor
public class WorkService implements WorkHistory {

  private final WorkRepository works;

  @Transactional(readOnly = true)
  public List<WorkResponse> listByOwner(UUID ownerId) {
    return works.findAllByOwnerIdOrderByStartDateDesc(ownerId).stream().map(WorkResponse::from).toList();
  }

  @Override
  @Transactional(readOnly = true)
  public List<WorkHistory.Entry> ofOwner(UUID ownerId) {
    return listByOwner(ownerId).stream().map(work -> new WorkHistory.Entry(work.role(), work.localization(),
      work.startDate(), work.endDate(), work.occupations(), work.tags())).toList();
  }

  public WorkResponse create(UUID currentUserId, WorkRequest request) {
    return WorkResponse.from(works.save(Work.create(currentUserId, validated(request))));
  }

  public WorkResponse update(UUID id, UUID currentUserId, WorkRequest request) {
    Work work = loadOwned(id, currentUserId);
    work.update(validated(request));
    return WorkResponse.from(work);
  }

  public void delete(UUID id, UUID currentUserId) {
    works.delete(loadOwned(id, currentUserId));
  }

  private WorkDetails validated(WorkRequest request) {
    WorkDetails details = request.toDetails();
    if (!details.hasValidPeriod()) {
      throw new BusinessRuleException("work.period-invalid", "End date must not be before start date");
    }
    return details;
  }

  private Work loadOwned(UUID id, UUID currentUserId) {
    Work work = works.findById(id).orElseThrow(() -> NotFoundException.of("Work", id));
    Ownership.require(work.getOwnerId(), currentUserId);
    return work;
  }
}
