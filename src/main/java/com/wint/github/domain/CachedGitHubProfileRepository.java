package com.wint.github.domain;

import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CachedGitHubProfileRepository extends JpaRepository<CachedGitHubProfile, UUID> {
}
