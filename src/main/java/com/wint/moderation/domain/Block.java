package com.wint.moderation.domain;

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
@Table(name = "blocks")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Block extends BaseEntity {

  @Column(name = "blocker_id", nullable = false, updatable = false)
  private UUID blockerId;

  @Column(name = "blocked_id", nullable = false, updatable = false)
  private UUID blockedId;

  public static Block of(UUID blockerId, UUID blockedId) {
    Block block = new Block();
    block.blockerId = blockerId;
    block.blockedId = blockedId;
    return block;
  }
}
