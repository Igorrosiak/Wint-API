package com.wint.resume.application;

import com.wint.curriculum.Portfolio;
import com.wint.shared.error.NotFoundException;
import com.wint.skill.SkillList;
import com.wint.user.PublicProfile;
import com.wint.user.UserDirectory;
import com.wint.work.WorkHistory;
import io.micrometer.core.instrument.MeterRegistry;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class ResumeService {

  private final UserDirectory users;
  private final WorkHistory work;
  private final SkillList skills;
  private final Portfolio portfolio;
  private final ResumeDocument documents;
  private final ResumeProperties properties;
  private final MeterRegistry meters;

  public ResumeService(UserDirectory users, WorkHistory work, SkillList skills, Portfolio portfolio,
    ResumeDocument documents, ResumeProperties properties, MeterRegistry meters) {
    this.users = users;
    this.work = work;
    this.skills = skills;
    this.portfolio = portfolio;
    this.documents = documents;
    this.properties = properties;
    this.meters = meters;
  }

  /** Empty when no member has this username. */
  public Optional<Resume> find(String username) {
    return users.findPublicProfile(username).map(this::resumeOf);
  }

  public byte[] pdf(String username) {
    Resume resume = find(username).orElseThrow(() -> NotFoundException.of("User", username));
    meters.counter("wint.resumes.rendered", "format", "pdf").increment();
    return documents.pdf(resume);
  }

  private Resume resumeOf(PublicProfile profile) {
    String base = properties.appUrl().replaceAll("/+$", "");
    String name = URLEncoder.encode(profile.username(), StandardCharsets.UTF_8);
    var links = new Resume.Links(base + "/u/" + name, base + "/profile/" + name,
      base + "/api/v1/users/" + name + "/resume.pdf");
    return new Resume(profile, work.ofOwner(profile.id()), skills.ofOwner(profile.id()),
      portfolio.ofOwner(profile.id()), links);
  }
}
