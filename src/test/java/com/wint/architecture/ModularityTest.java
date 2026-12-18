package com.wint.architecture;

import com.wint.WintApplication;
import org.junit.jupiter.api.Test;
import org.springframework.modulith.core.ApplicationModules;
import org.springframework.modulith.docs.Documenter;

/**
 * R5: modules only talk through each other's public API (the types in the module's root
 * package) and have no cycles. Also regenerates the module diagrams in target/spring-modulith-docs.
 */
class ModularityTest {

  private static final ApplicationModules MODULES = ApplicationModules.of(WintApplication.class);

  @Test
  void modulesRespectTheirBoundaries() {
    MODULES.verify();
  }

  @Test
  void writeModuleDocumentation() {
    new Documenter(MODULES).writeDocumentation();
  }
}
