package com.wint.resume.application;

import com.wint.curriculum.Portfolio;
import com.wint.skill.SkillList;
import com.wint.user.PublicProfile;
import com.wint.work.WorkHistory;
import java.util.List;

/** Everything a résumé shows. Only public data: never the email or birth date. */
public record Resume(
  PublicProfile profile,
  List<WorkHistory.Entry> experience,
  List<SkillList.Entry> skills,
  List<Portfolio.Entry> projects,
  Links links
) {

  /** Absolute URLs: a PDF or a link preview has no page to resolve relative ones against. */
  public record Links(String publicPage, String fullProfile, String pdf) {
  }
}
