package com.betwarrior.trainer;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;
import org.springframework.data.relational.core.mapping.Table;
import org.springframework.web.bind.annotation.RestController;

@AnalyzeClasses(packagesOf = TrainerServiceApplication.class, importOptions = ImportOption.DoNotIncludeTests.class)
class ArchitectureTest {

    private static final String DOMAIN = "com.betwarrior.trainer.domain..";
    private static final String APPLICATION = "com.betwarrior.trainer.application..";
    private static final String INFRASTRUCTURE = "com.betwarrior.trainer.infrastructure..";

    @ArchTest
    static final ArchRule THE_DOMAIN_IS_PLAIN_JAVA = classes()
            .that().resideInAPackage(DOMAIN)
            .should().onlyDependOnClassesThat().resideInAnyPackage(DOMAIN, "java..");

    @ArchTest
    static final ArchRule THE_APPLICATION_ONLY_KNOWS_THE_DOMAIN_AND_REACTOR = classes()
            .that().resideInAPackage(APPLICATION)
            .should().onlyDependOnClassesThat()
            .resideInAnyPackage(APPLICATION, DOMAIN, "java..", "reactor..", "org.reactivestreams..");

    @ArchTest
    static final ArchRule ONLY_THE_POKEAPI_ADAPTER_KNOWS_THE_CLIENT = noClasses()
            .that().resideOutsideOfPackages("..infrastructure.pokeapi..", "..infrastructure.config..")
            .should().dependOnClassesThat().resideInAPackage("skaro.pokeapi..");

    @ArchTest
    static final ArchRule ADAPTERS_DO_NOT_KNOW_EACH_OTHER = noClasses()
            .that().resideInAPackage("..infrastructure.web..")
            .should().dependOnClassesThat()
            .resideInAnyPackage("..infrastructure.persistence..", "..infrastructure.pokeapi..");

    @ArchTest
    static final ArchRule CONTROLLERS_LIVE_IN_THE_CONTROLLER_PACKAGE = classes()
            .that().areAnnotatedWith(RestController.class)
            .should().resideInAPackage("..infrastructure.web.controller");

    @ArchTest
    static final ArchRule REQUESTS_AND_RESPONSES_LIVE_IN_THE_DTO_PACKAGE = classes()
            .that().haveSimpleNameEndingWith("Request").or().haveSimpleNameEndingWith("Response")
            .or().haveSimpleNameEndingWith("Dto")
            .should().resideInAPackage("..infrastructure.web.dto");

    @ArchTest
    static final ArchRule TABLE_ROWS_LIVE_IN_THE_ENTITY_PACKAGE = classes()
            .that().areAnnotatedWith(Table.class)
            .should().resideInAPackage("..infrastructure.persistence.entity")
            .andShould().haveSimpleNameEndingWith("Row");

    @ArchTest
    static final ArchRule EXCEPTIONS_LIVE_IN_AN_EXCEPTION_PACKAGE = classes()
            .that().areAssignableTo(RuntimeException.class).and().resideOutsideOfPackage(INFRASTRUCTURE)
            .should().resideInAPackage("..exception");

    @ArchTest
    static final ArchRule NOTHING_DEPENDS_ON_THE_INFRASTRUCTURE = noClasses()
            .that().resideOutsideOfPackage(INFRASTRUCTURE)
            .should().dependOnClassesThat().resideInAPackage(INFRASTRUCTURE);
}
