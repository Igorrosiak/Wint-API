package com.wint.curriculum;

import java.util.List;
import java.util.UUID;

/** Public API of the curriculum module: a member's portfolio projects, in the order they added them. */
public interface Portfolio {

  List<Entry> ofOwner(UUID ownerId);

  record Entry(String name, String tag) {
  }
}
