package com.arktall.architecture;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;
import org.springframework.data.repository.Repository;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import static com.tngtech.archunit.base.DescribedPredicate.not;
import static com.tngtech.archunit.core.domain.JavaClass.Predicates.assignableTo;
import static com.tngtech.archunit.core.domain.JavaClass.Predicates.resideInAPackage;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

/**
 * Regras de arquitetura verificadas no build (DEC-RH-73), em vez de só disciplina: cada módulo organizado por assunto,
 * com a borda HTTP em {@code web/} (controllers, montadores de resposta e {@code web/dto/}), as exceções em
 * {@code exception/} e o domínio (entidades, serviços, repositórios) na raiz do assunto — onde o que é de pacote
 * continua protegido.
 */
@AnalyzeClasses(packages = "com.arktall", importOptions = ImportOption.DoNotIncludeTests.class)
class ArchitectureTest {

    private static final String SHARED_WEB = "com.arktall.shared.web..";

    @ArchTest
    static final ArchRule controllersLiveInWeb = classes()
            .that().areAnnotatedWith(RestController.class)
            .should().resideInAPackage("..web..")
            .because("a borda HTTP de cada assunto fica em web/");

    @ArchTest
    static final ArchRule dtosAreRecordsInWebDto = classes()
            .that().resideInAPackage("..web.dto..")
            .should().beRecords()
            .because("DTOs são records imutáveis, um por arquivo, em web/dto/");

    @ArchTest
    static final ArchRule webNeverTouchesRepositories = noClasses()
            .that().resideInAPackage("com.arktall..web..")
            .should().dependOnClassesThat().areAssignableTo(Repository.class)
            .because("controller sem acesso direto a repository (CLAUDE.md, regra 35)");

    @ArchTest
    static final ArchRule onlyWebUsesWeb = noClasses()
            .that().resideOutsideOfPackage("com.arktall..web..")
            .should().dependOnClassesThat(resideInAPackage("com.arktall..web..").and(not(resideInAPackage(SHARED_WEB))))
            .because("o domínio não conhece a borda HTTP; a dependência é sempre web → domínio");

    @ArchTest
    static final ArchRule exceptionsLiveInException = classes()
            .that().areAssignableTo(RuntimeException.class)
            .and().resideInAPackage("com.arktall..")
            .and().resideOutsideOfPackage(SHARED_WEB)
            .and().areNotPrivate()
            .should().resideInAPackage("..exception..")
            .because("as exceções de cada assunto ficam em exception/");

    @ArchTest
    static final ArchRule coreNeverDependsOnModules = noClasses()
            .that().resideInAnyPackage("com.arktall.core..", "com.arktall.membership..", "com.arktall.identity..",
                    "com.arktall.company..", "com.arktall.platform..", "com.arktall.shared..")
            .should().dependOnClassesThat().resideInAPackage("com.arktall.admission..")
            .because("o núcleo não aponta para módulo; o módulo se pendura no núcleo e fala por evento (P-9)");

    @ArchTest
    static final ArchRule exceptionHandlerIsShared = classes()
            .that().areAnnotatedWith(RestControllerAdvice.class)
            .should().resideInAPackage(SHARED_WEB);

    /** Sanidade: as regras acima olham classes de verdade (um pacote vazio faria tudo passar). */
    @ArchTest
    static void importsTheApplication(JavaClasses classes) {
        if (classes.that(assignableTo(Repository.class)).size() < 10) {
            throw new AssertionError("ArchUnit não encontrou as classes do projeto");
        }
    }
}
