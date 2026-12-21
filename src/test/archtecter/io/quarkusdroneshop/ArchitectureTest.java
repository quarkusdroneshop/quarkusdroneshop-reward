package io.quarkusdroneshop;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

/**
 * ArchUnit によるアーキテクチャ適合性テスト (Pipeline の maven-arch-test が実行する)。
 * パッケージ構造:
 *   io.quarkusdroneshop.domain.*          - ドメイン (値オブジェクト)
 *   io.quarkusdroneshop.application.*     - アプリケーション層 (業務ロジック)
 *   io.quarkusdroneshop.infrastructure.*  - インフラ層 (Kafka / シリアライズ)
 */
@AnalyzeClasses(
        packages = "io.quarkusdroneshop",
        importOptions = ImportOption.DoNotIncludeTests.class)
public class ArchitectureTest {

    @ArchTest
    static final ArchRule Deserializerの命名規則 =
        classes()
            .that().implement("org.apache.kafka.common.serialization.Deserializer")
            .should().haveSimpleNameEndingWith("Deserializer")
            .allowEmptyShould(true);

    @ArchTest
    static final ArchRule Serializerの命名規則 =
        classes()
            .that().implement("org.apache.kafka.common.serialization.Serializer")
            .should().haveSimpleNameEndingWith("Serializer")
            .allowEmptyShould(true);

    @ArchTest
    static final ArchRule Deserializerはinfrastructureに置く =
        classes()
            .that().haveSimpleNameEndingWith("Deserializer")
            .should().resideInAPackage("..infrastructure..")
            .allowEmptyShould(true);

    @ArchTest
    static final ArchRule ドメインはインフラに依存しない =
        noClasses()
            .that().resideInAPackage("..domain..")
            .should().dependOnClassesThat().resideInAPackage("..infrastructure..")
            .allowEmptyShould(true);

    @ArchTest
    static final ArchRule ドメインはアプリケーション層に依存しない =
        noClasses()
            .that().resideInAPackage("..domain..")
            .should().dependOnClassesThat().resideInAPackage("..application..")
            .allowEmptyShould(true);
}
