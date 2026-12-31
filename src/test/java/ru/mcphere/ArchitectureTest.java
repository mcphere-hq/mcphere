package ru.mcphere;

import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import org.junit.jupiter.api.Test;
import org.springframework.modulith.core.ApplicationModules;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

class ArchitectureTest {
    @Test
    void modulesAreAcyclic() {
        ApplicationModules.of(MCPHere.class).verify();
    }

    @Test
    void entryPointsUseTheQueryLayer() {
        var production = new ClassFileImporter()
                .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
                .importPackages("ru.mcphere");
        var adapters = java.util.List.of("ru.mcphere.web..", "ru.mcphere.rest..", "ru.mcphere.mcp..");
        for (String adapter : adapters) {
            var others = adapters.stream().filter(name -> !name.equals(adapter)).toArray(String[]::new);
            noClasses().that().resideInAPackage(adapter)
                    .should().dependOnClassesThat().resideInAnyPackage(others)
                    .check(production);
        }
        noClasses().that().resideInAnyPackage(adapters.toArray(String[]::new))
                .should().dependOnClassesThat().resideInAnyPackage(
                        "ru.mcphere.catalog..", "ru.mcphere.sources..", "java.sql..",
                        "javax.sql..", "org.springframework.jdbc..")
                .check(production);
    }
}
