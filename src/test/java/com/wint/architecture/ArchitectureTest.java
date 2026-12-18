package com.wint.architecture;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.library.Architectures.layeredArchitecture;
import static com.tngtech.archunit.library.GeneralCodingRules.NO_CLASSES_SHOULD_ACCESS_STANDARD_STREAMS;
import static com.tngtech.archunit.library.GeneralCodingRules.NO_CLASSES_SHOULD_USE_FIELD_INJECTION;
import static com.tngtech.archunit.library.GeneralCodingRules.NO_CLASSES_SHOULD_USE_JAVA_UTIL_LOGGING;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;
import jakarta.persistence.Entity;
import org.springframework.data.repository.Repository;
import org.springframework.stereotype.Service;
import org.springframework.web.bind.annotation.RestController;

/** Layering and coding rules. Each rule maps to an entry in docs/architecture-rules.md. */
@AnalyzeClasses(packages = "com.wint", importOptions = ImportOption.DoNotIncludeTests.class)
class ArchitectureTest {

  /** R2/R3: web -> application -> domain, never backwards. */
  @ArchTest
  static final ArchRule layers = layeredArchitecture().consideringOnlyDependenciesInLayers()
    .layer("Web").definedBy("com.wint.*.web..")
    .layer("Application").definedBy("com.wint.*.application..")
    .layer("Domain").definedBy("com.wint.*.domain..")
    .whereLayer("Web").mayNotBeAccessedByAnyLayer()
    .whereLayer("Application").mayOnlyBeAccessedByLayers("Web")
    .whereLayer("Domain").mayOnlyBeAccessedByLayers("Application");

  /** R3: business logic does not know about HTTP. */
  @ArchTest
  static final ArchRule applicationIsHttpAgnostic = noClasses()
    .that().resideInAPackage("..application..")
    .should().dependOnClassesThat().resideInAnyPackage(
      "org.springframework.http..", "org.springframework.web..", "jakarta.servlet.."
    );

  /** R4: controllers never touch repositories or entities directly. */
  @ArchTest
  static final ArchRule controllersDoNotUseRepositories = noClasses()
    .that().areAnnotatedWith(RestController.class)
    .should().dependOnClassesThat().areAssignableTo(Repository.class)
    .orShould().dependOnClassesThat().areAnnotatedWith(Entity.class);

  @ArchTest
  static final ArchRule controllersLiveInWeb = classes()
    .that().areAnnotatedWith(RestController.class)
    .should().resideInAPackage("..web..")
    .andShould().haveSimpleNameEndingWith("Controller");

  @ArchTest
  static final ArchRule servicesLiveInApplication = classes()
    .that().areAnnotatedWith(Service.class)
    .should().resideInAPackage("..application..");

  @ArchTest
  static final ArchRule entitiesLiveInDomain = classes()
    .that().areAnnotatedWith(Entity.class)
    .should().resideInAPackage("..domain..");

  /** R6: constructor injection only. */
  @ArchTest
  static final ArchRule noFieldInjection = NO_CLASSES_SHOULD_USE_FIELD_INJECTION;

  @ArchTest
  static final ArchRule noJavaUtilLogging = NO_CLASSES_SHOULD_USE_JAVA_UTIL_LOGGING;

  @ArchTest
  static final ArchRule noStandardStreams = NO_CLASSES_SHOULD_ACCESS_STANDARD_STREAMS;
}
