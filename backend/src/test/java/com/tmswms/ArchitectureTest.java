package com.tmswms;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

@AnalyzeClasses(packages = "com.tmswms", importOptions = ImportOption.DoNotIncludeTests.class)
public class ArchitectureTest {

    @ArchTest
    static final ArchRule commonMustNotDependOnBusinessModules =
            noClasses().that().resideInAPackage("..common..")
                    .should().dependOnClassesThat().resideInAnyPackage(
                            "..identity..", "..warehouse..", "..inventory..",
                            "..fleet..", "..transport..", "..tracking..",
                            "..iot..", "..reporting..", "..audit.."
                    );

    @ArchTest
    static final ArchRule controllersMustNotAccessRepositoriesDirectly =
            noClasses().that().resideInAPackage("..api..")
                    .should().dependOnClassesThat().resideInAPackage("..infrastructure..");

    @ArchTest
    static final ArchRule masterDataModulesMustNotDependOnOperationalModules =
            noClasses().that().resideInAnyPackage("..identity..", "..warehouse..", "..fleet..")
                    .should().dependOnClassesThat().resideInAnyPackage(
                            "..inventory..", "..transport..", "..tracking..", "..iot..", "..reporting.."
                    );
}
