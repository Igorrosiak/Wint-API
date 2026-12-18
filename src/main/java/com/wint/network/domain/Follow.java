package com.wint.network.domain;

import com.wint.shared.persistence.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Entity
@Table(name = "follows")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Follow extends BaseEntity {

  @Column(name = "follower_id", nullable = false, updatable = false)
  private UUID followerId;

  @Column(name = "followee_id", nullable = false, updatable = false)
  private UUID followeeId;

  public static Follow of(UUID followerId, UUID followeeId) {
    Follow follow = new Follow();
    follow.followerId = followerId;
    follow.followeeId = followeeId;
    return follow;
  }
}
