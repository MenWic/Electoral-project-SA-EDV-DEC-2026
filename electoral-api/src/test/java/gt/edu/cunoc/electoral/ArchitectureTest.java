package gt.edu.cunoc.electoral;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import java.util.Arrays;
import java.util.Set;
import org.junit.jupiter.api.Test;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.library.dependencies.SlicesRuleDefinition.slices;
import static org.assertj.core.api.Assertions.assertThat;

class ArchitectureTest {
    private static final String ROOT = "gt.edu.cunoc.electoral.";
    private static final Set<String> MODULES = Set.of("elections", "partidos", "padron", "voting",
            "results", "identity", "civilregistry", "notifications");
    private static final JavaClasses CODE = new ClassFileImporter()
            .withImportOption(new ImportOption.DoNotIncludeTests())
            .importPackages("gt.edu.cunoc.electoral");

    @Test
    void layersPointInward() {
        forbid("..domain..", "org.springframework..", "jakarta.persistence..", "jakarta.validation..",
                "..core..", "..usecases..", "..infrastructure..");
        forbid("..usecases..core..", "org.springframework.web..", "..infrastructure..", "jakarta.persistence..");
        forbid("..http..", "..port.out..", "..infrastructure..");
        forbid(ROOT + "shared..", MODULES.stream().map(m -> ROOT + m + "..").toArray(String[]::new));
    }

    private void forbid(String source, String... targets) {
        noClasses().that().resideInAPackage(source).should().dependOnClassesThat()
                .resideInAnyPackage(targets).allowEmptyShould(true).check(CODE);
    }

    @Test
    void moduleDependenciesAreAcyclic() {
        var modules = CODE.that(com.tngtech.archunit.core.domain.JavaClass.Predicates
                .resideInAnyPackage(MODULES.stream().map(m -> ROOT + m + "..").toArray(String[]::new)));
        slices().matching(ROOT + "(*)..").should().beFreeOfCycles().allowEmptyShould(true).check(modules);
    }

    @Test
    void onlyPublishedContractsCrossModuleBoundaries() {
        for (var source : CODE) {
            String from = source.getPackageName();
            for (var dependency : source.getDirectDependenciesFromSelf()) {
                String to = dependency.getTargetClass().getPackageName();
                if (!to.startsWith(ROOT)) {
                    continue;
                }
                String owner = to.substring(ROOT.length()).split("\\.", 2)[0];
                String prefix = ROOT + owner + ".";
                if (MODULES.contains(owner) && !from.startsWith(prefix) && !from.equals(ROOT + owner)) {
                    assertThat(to + ".").as(dependency.getDescription()).startsWith(prefix + "core.moduleapi.");
                }
                if (from.contains(".usecases.") && to.contains(".usecases.")) {
                    assertThat(slice(from)).as(dependency.getDescription()).isEqualTo(slice(to));
                }
            }
        }
    }

    private String slice(String name) {
        var parts = Arrays.asList(name.split("\\."));
        return String.join(".", parts.subList(0, parts.indexOf("usecases") + 2));
    }
}
