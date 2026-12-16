package de.gematik.demis.fhir_ui_data_model_translation_service.translation;

/*-
 * #%L
 * FHIR UI Data Model Translation Service
 * %%
 * Copyright (C) 2025 - 2026 gematik GmbH
 * %%
 * Licensed under the EUPL, Version 1.2 or - as soon they will be approved by the
 * European Commission – subsequent versions of the EUPL (the "Licence").
 * You may not use this work except in compliance with the Licence.
 *
 * You find a copy of the Licence in the "Licence" file or at
 * https://joinup.ec.europa.eu/collection/eupl/eupl-text-eupl-12
 *
 * Unless required by applicable law or agreed to in writing,
 * software distributed under the Licence is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either expressed or implied.
 * In case of changes by gematik find details in the "Readme" file.
 *
 * See the Licence for the specific language governing permissions and limitations under the Licence.
 *
 * *******
 *
 * For additional notes and disclaimer from gematik and in case of changes by gematik,
 * find details in the "Readme" file.
 * #L%
 */

import static org.assertj.core.api.Assertions.assertThat;

import ca.uhn.fhir.context.FhirContext;
import de.gematik.demis.fhir_ui_data_model_translation_service.FeatureFlags;
import de.gematik.demis.fhir_ui_data_model_translation_service.model.CodeDisplay;
import de.gematik.demis.fhir_ui_data_model_translation_service.model.Designation;
import de.gematik.demis.fhir_ui_data_model_translation_service.model.Use;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import org.hl7.fhir.r4.model.CodeSystem.ConceptDefinitionDesignationComponent;
import org.hl7.fhir.r4.model.Coding;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class CodeSystemsTest {

  public static final String CODE_SYSTEM_NULL_FLAVOR =
      "http://terminology.hl7.org/CodeSystem/v3-NullFlavor";
  private static final FeatureFlags DEFAULT_FEATURE_FLAGS =
      FeatureFlags.builder().addCodeDisplayVersion(true).build();
  private static final File CODE_SYSTEM_NO_CONTENT =
      new File("src/test/resources/profilesNotForIT/CodeSystem-pzn.json");

  private final File addressUseFile =
      new File("src/test/resources/profiles/CodeSystem/CodeSystem-addressUse.json");
  private final File addressUseFile2 =
      new File("src/test/resources/profiles/CodeSystem/CodeSystem-addressUse2.json");
  private final File addressUseFile3 =
      new File("src/test/resources/profilesNotForIT/CodeSystem-addressUse3.json");
  private final File unversionedCodeSystemFile =
      new File("src/test/resources/profilesNotForIT/CodeSystem-unversioned.json");
  private final File loincFile =
      new File("src/test/resources/profiles/CodeSystem/CodeSystem-loinc-2.74.json");
  private final File translationNullFlavorFile =
      new File("src/test/resources/profiles/CodeSystem/CodeSystem-translationNullFlavor.json");
  private final File v3FlavorFile =
      new File("src/test/resources/profiles/CodeSystem/CodeSystem-v3-NullFlavor.json");
  private final File v3FlavorFileReduced =
      new File("src/test/resources/profilesNotForIT/CodeSystem-v3-NullFlavor-ReducedContent.json");

  private final File fileForSorting =
      new File("src/test/resources/profilesNotForIT/CodeSystem-addressUseForSorting.json");

  @Test
  void shouldSortCodeSystemEntries() throws IOException {
    LinkedHashSet<File> files = new LinkedHashSet<>(Collections.singletonList(fileForSorting));
    CodeSystems codeSystems =
        new CodeSystems(
            files, FhirContext.forR4Cached(), Collections.emptyList(), DEFAULT_FEATURE_FLAGS);
    codeSystems.build();

    Map<String, CodeDisplay> codeSystem =
        codeSystems.getCodeSystemData().get("https://demis.rki.de/fhir/CodeSystem/addressUse");
    assertThat(codeSystem).hasSize(3);
    assertThat(codeSystem.keySet()).containsExactly("primary", "ordinary", "current");
  }

  @Test
  void shouldCreateCodeSystems() throws IOException {
    LinkedHashSet<File> files = new LinkedHashSet<>(Arrays.asList(addressUseFile, loincFile));
    CodeSystems codeSystems =
        new CodeSystems(
            files, FhirContext.forR4Cached(), Collections.emptyList(), DEFAULT_FEATURE_FLAGS);
    codeSystems.build();

    Map<String, Map<String, CodeDisplay>> codeSystemData = codeSystems.getCodeSystemData();
    assertThat(codeSystemData).hasSize(4);
    assertThat(codeSystemData.get("http://loinc.org")).isNotNull().isInstanceOf(Map.class);
    assertThat(codeSystemData.get("https://demis.rki.de/fhir/CodeSystem/addressUse"))
        .isNotNull()
        .isInstanceOf(Map.class);
  }

  @Test
  @DisplayName("should create code systems with two system with same url but different versions")
  void shouldCreateCodeSystemsWithTwoSystemWithSameUrlButDifferenVersions() throws IOException {
    LinkedHashSet<File> files =
        new LinkedHashSet<>(Arrays.asList(addressUseFile, addressUseFile2, loincFile));
    CodeSystems codeSystems =
        new CodeSystems(
            files, FhirContext.forR4Cached(), Collections.emptyList(), DEFAULT_FEATURE_FLAGS);
    codeSystems.build();

    Map<String, Map<String, CodeDisplay>> codeSystemData = codeSystems.getCodeSystemData();
    assertThat(codeSystemData).hasSize(5);
    assertThat(codeSystemData.get("http://loinc.org")).isNotNull().isInstanceOf(Map.class);
    assertThat(codeSystemData.get("https://demis.rki.de/fhir/CodeSystem/addressUse"))
        .isNotNull()
        .isInstanceOf(Map.class);
    Map<String, CodeDisplay> addressUse200 =
        codeSystemData.get("https://demis.rki.de/fhir/CodeSystem/addressUse|2.0.0");
    Map<String, CodeDisplay> addressUse =
        codeSystemData.get("https://demis.rki.de/fhir/CodeSystem/addressUse");
    Map<String, CodeDisplay> addressUse100 =
        codeSystemData.get("https://demis.rki.de/fhir/CodeSystem/addressUse|1.1.0");
    assertThat(addressUse200).isEqualTo(addressUse);
    assertThat(addressUse100).isNotEqualTo(addressUse);
  }

  @Test
  void shouldUseHighestVersionForStandardCodeSystemAndVersionMap() throws IOException {
    LinkedHashSet<File> files =
        new LinkedHashSet<>(Arrays.asList(addressUseFile, addressUseFile2, addressUseFile3));
    CodeSystems codeSystems =
        new CodeSystems(
            files, FhirContext.forR4Cached(), Collections.emptyList(), DEFAULT_FEATURE_FLAGS);
    codeSystems.build();

    String systemUrl = "https://demis.rki.de/fhir/CodeSystem/addressUse";
    assertThat(codeSystems.getCodeSystemData())
        .containsEntry(systemUrl, codeSystems.getCodeSystemData().get(systemUrl + "|3.0.0"));
    assertThat(codeSystems.getCodeSystemVersions()).containsEntry(systemUrl, "3.0.0");
  }

  @Test
  void shouldBuildUnversionedCodeSystemWithoutAddingItToVersionMap() throws IOException {
    CodeSystems codeSystems =
        new CodeSystems(
            new LinkedHashSet<>(Collections.singletonList(unversionedCodeSystemFile)),
            FhirContext.forR4Cached(),
            Collections.emptyList(),
            DEFAULT_FEATURE_FLAGS);
    codeSystems.build();

    assertThat(codeSystems.getCodeSystemData())
        .containsKey("https://demis.rki.de/fhir/CodeSystem/unversioned");
    assertThat(codeSystems.getCodeSystemVersions()).isEmpty();
  }

  @Test
  void shouldProcessSupplementDataWithMissingSupplementedCodeSystem() throws IOException {
    LinkedHashSet<File> files =
        new LinkedHashSet<>(Collections.singletonList(translationNullFlavorFile));
    CodeSystems codeSystems =
        new CodeSystems(
            files, FhirContext.forR4Cached(), Collections.emptyList(), DEFAULT_FEATURE_FLAGS);
    codeSystems.build();

    Map<String, Map<String, CodeDisplay>> codeSystemData = codeSystems.getCodeSystemData();
    assertThat(codeSystemData).hasSize(2);
    assertThat(codeSystemData.get("https://demis.rki.de/fhir/CodeSystem/translationNullFlavor"))
        .isNotNull()
        .isInstanceOf(Map.class);
  }

  @Test
  void shouldProcessSupplementDataAndAddDataToCodeSystem() throws IOException {
    LinkedHashSet<File> files =
        new LinkedHashSet<>(Arrays.asList(translationNullFlavorFile, v3FlavorFile));
    CodeSystems codeSystems =
        new CodeSystems(
            files, FhirContext.forR4Cached(), Collections.emptyList(), DEFAULT_FEATURE_FLAGS);
    codeSystems.build();

    Map<String, Map<String, CodeDisplay>> codeSystemData = codeSystems.getCodeSystemData();
    assertThat(codeSystemData).hasSize(4);
    assertThat(codeSystemData.get("https://demis.rki.de/fhir/CodeSystem/translationNullFlavor"))
        .isNotNull()
        .isInstanceOf(Map.class);
    assertThat(codeSystemData.get("http://terminology.hl7.org/CodeSystem/v3-NullFlavor"))
        .isNotNull()
        .isInstanceOf(Map.class);
    assertThat(
            codeSystemData
                .get("http://terminology.hl7.org/CodeSystem/v3-NullFlavor")
                .get("INV")
                .getDesignations())
        .contains(new Designation("de", "ungültig"));
  }

  @Test
  void shouldProcessSupplementDataAndAddDataToCodeSystemWithINVMissing() throws IOException {
    LinkedHashSet<File> files =
        new LinkedHashSet<>(Arrays.asList(translationNullFlavorFile, v3FlavorFileReduced));
    CodeSystems codeSystems =
        new CodeSystems(
            files, FhirContext.forR4Cached(), Collections.emptyList(), DEFAULT_FEATURE_FLAGS);
    codeSystems.build();

    Map<String, Map<String, CodeDisplay>> codeSystemData = codeSystems.getCodeSystemData();
    assertThat(codeSystemData).hasSize(4);
    assertThat(codeSystemData.get("https://demis.rki.de/fhir/CodeSystem/translationNullFlavor"))
        .isNotNull()
        .isInstanceOf(Map.class);
    assertThat(codeSystemData.get("http://terminology.hl7.org/CodeSystem/v3-NullFlavor"))
        .isNotNull()
        .isInstanceOf(Map.class);
    assertThat(codeSystemData.get("http://terminology.hl7.org/CodeSystem/v3-NullFlavor").get("INV"))
        .isNull();
  }

  @Test
  void shouldExcludeBreadcrumb() throws IOException {
    LinkedHashSet<File> files =
        new LinkedHashSet<>(Arrays.asList(translationNullFlavorFile, v3FlavorFileReduced));
    CodeSystems codeSystems =
        new CodeSystems(
            files,
            FhirContext.forR4Cached(),
            List.of(CODE_SYSTEM_NULL_FLAVOR),
            DEFAULT_FEATURE_FLAGS);
    codeSystems.build();

    Map<String, Map<String, CodeDisplay>> codeSystemData = codeSystems.getCodeSystemData();
    Map<String, CodeDisplay> nullFlavors =
        codeSystemData.get("http://terminology.hl7.org/CodeSystem/v3-NullFlavor");
    CodeDisplay notAsked = nullFlavors.get("NASK");
    assertThat(notAsked).isNotNull();
    assertThat(notAsked.getDesignations()).contains(new Designation("de", "nicht erhoben"));
    assertThat(notAsked.getBreadcrumb()).isNull();
    assertThat(notAsked.getVersion()).isNotNull();
  }

  @Test
  void shouldAddCodeSystemToData() throws IOException {
    LinkedHashSet<File> files = new LinkedHashSet<>(Arrays.asList(addressUseFile, loincFile));
    CodeSystems codeSystems =
        new CodeSystems(
            files, FhirContext.forR4Cached(), Collections.emptyList(), DEFAULT_FEATURE_FLAGS);
    codeSystems.build();

    Map<String, CodeDisplay> mapToAdd = new HashMap<>();
    mapToAdd.put(
        "testKey",
        CodeDisplay.builder().code("testCode").display("testDisplay").system("testSystem").build());
    CodeDisplayMapWithVersion codeDisplayMapWithVersion =
        new CodeDisplayMapWithVersion("testVersion", mapToAdd);

    codeSystems.addCodeSystem("testSystem", codeDisplayMapWithVersion);

    assertThat(codeSystems.getCodeSystemData().get("testSystem"))
        .isNotNull()
        .isInstanceOf(Map.class)
        .isEqualTo(mapToAdd);
  }

  @Test
  void shouldIgnoreCodeSystemsWithoutContent() throws IOException {
    LinkedHashSet<File> files = new LinkedHashSet<>(List.of(CODE_SYSTEM_NO_CONTENT));
    CodeSystems codeSystems =
        new CodeSystems(
            files, FhirContext.forR4Cached(), Collections.emptyList(), DEFAULT_FEATURE_FLAGS);
    codeSystems.build();

    Map<String, Map<String, CodeDisplay>> codeSystemData = codeSystems.getCodeSystemData();
    assertThat(codeSystemData).isEmpty();
  }

  @Nested
  class RegressionTests {

    @Test
    void shouldCreateCodeSystems() throws IOException {
      LinkedHashSet<File> files = new LinkedHashSet<>(Arrays.asList(addressUseFile, loincFile));
      CodeSystems codeSystems =
          new CodeSystems(
              files, FhirContext.forR4Cached(), Collections.emptyList(), DEFAULT_FEATURE_FLAGS);
      codeSystems.build();

      Map<String, Map<String, CodeDisplay>> codeSystemData = codeSystems.getCodeSystemData();
      assertThat(codeSystemData).hasSize(4);
      assertThat(codeSystemData.get("http://loinc.org")).isNotNull().isInstanceOf(Map.class);
      assertThat(codeSystemData.get("https://demis.rki.de/fhir/CodeSystem/addressUse"))
          .isNotNull()
          .isInstanceOf(Map.class);
    }

    @Test
    void shouldProcessSupplementDataWithMissingSupplementedCodeSystem() throws IOException {
      LinkedHashSet<File> files =
          new LinkedHashSet<>(Collections.singletonList(translationNullFlavorFile));
      CodeSystems codeSystems =
          new CodeSystems(
              files, FhirContext.forR4Cached(), Collections.emptyList(), DEFAULT_FEATURE_FLAGS);
      codeSystems.build();

      Map<String, Map<String, CodeDisplay>> codeSystemData = codeSystems.getCodeSystemData();
      assertThat(codeSystemData).hasSize(2);
      assertThat(codeSystemData.get("https://demis.rki.de/fhir/CodeSystem/translationNullFlavor"))
          .isNotNull()
          .isInstanceOf(Map.class);
    }

    @Test
    void shouldProcessSupplementDataAndAddDataToCodeSystem() throws IOException {
      LinkedHashSet<File> files =
          new LinkedHashSet<>(Arrays.asList(translationNullFlavorFile, v3FlavorFile));
      CodeSystems codeSystems =
          new CodeSystems(
              files, FhirContext.forR4Cached(), Collections.emptyList(), DEFAULT_FEATURE_FLAGS);
      codeSystems.build();

      Map<String, Map<String, CodeDisplay>> codeSystemData = codeSystems.getCodeSystemData();
      assertThat(codeSystemData).hasSize(4);
      assertThat(codeSystemData.get("https://demis.rki.de/fhir/CodeSystem/translationNullFlavor"))
          .isNotNull()
          .isInstanceOf(Map.class);
      assertThat(codeSystemData.get("http://terminology.hl7.org/CodeSystem/v3-NullFlavor"))
          .isNotNull()
          .isInstanceOf(Map.class);
      assertThat(
              codeSystemData
                  .get("http://terminology.hl7.org/CodeSystem/v3-NullFlavor")
                  .get("INV")
                  .getDesignations())
          .contains(new Designation("de", "ungültig"));
    }

    @Test
    void shouldProcessSupplementDataAndAddDataToCodeSystemWithINVMissing() throws IOException {
      LinkedHashSet<File> files =
          new LinkedHashSet<>(Arrays.asList(translationNullFlavorFile, v3FlavorFileReduced));
      CodeSystems codeSystems =
          new CodeSystems(
              files, FhirContext.forR4Cached(), Collections.emptyList(), DEFAULT_FEATURE_FLAGS);
      codeSystems.build();

      Map<String, Map<String, CodeDisplay>> codeSystemData = codeSystems.getCodeSystemData();
      assertThat(codeSystemData).hasSize(4);
      assertThat(codeSystemData.get("https://demis.rki.de/fhir/CodeSystem/translationNullFlavor"))
          .isNotNull()
          .isInstanceOf(Map.class);
      assertThat(codeSystemData.get("http://terminology.hl7.org/CodeSystem/v3-NullFlavor"))
          .isNotNull()
          .isInstanceOf(Map.class);
      assertThat(
              codeSystemData.get("http://terminology.hl7.org/CodeSystem/v3-NullFlavor").get("INV"))
          .isNull();
    }

    @Test
    void shouldAddCodeSystemToData() throws IOException {
      LinkedHashSet<File> files = new LinkedHashSet<>(Arrays.asList(addressUseFile, loincFile));
      CodeSystems codeSystems =
          new CodeSystems(
              files, FhirContext.forR4Cached(), Collections.emptyList(), DEFAULT_FEATURE_FLAGS);
      codeSystems.build();

      Map<String, CodeDisplay> mapToAdd = new HashMap<>();
      mapToAdd.put(
          "testKey",
          CodeDisplay.builder()
              .code("testCode")
              .display("testDisplay")
              .system("testSystem")
              .build());

      CodeDisplayMapWithVersion codeDisplayMapWithVersion =
          new CodeDisplayMapWithVersion("testVersion", mapToAdd);

      codeSystems.addCodeSystem("testSystem", codeDisplayMapWithVersion);

      assertThat(codeSystems.getCodeSystemData().get("testSystem"))
          .isNotNull()
          .isInstanceOf(Map.class)
          .isEqualTo(mapToAdd);
    }
  }

  @Nested
  @DisplayName("Multiple supplements per code system")
  class MultipleSupplementsTests {

    private static final String ISO_3166 = "urn:iso:std:iso:3166";
    private static final String ISO_3166_VERSION = "2024";
    private static final String ISO_3166_VERSIONED = ISO_3166 + "|" + ISO_3166_VERSION;

    private final Use fullySpecifiedName = new Use("http://snomed.info/sct", "900000000000003001");
    private final Use synonym = new Use("http://snomed.info/sct", "900000000000013009");

    @TempDir Path tempDir;

    @Test
    @DisplayName("should apply designations of all supplements of a code system")
    void shouldApplyDesignationsOfAllSupplements() throws IOException {
      File supplementA =
          supplement(
              "supplement-a",
              ISO_3166,
              concept("DE", null, designation("de", "Deutschland", null)));
      File supplementB =
          supplement(
              "supplement-b", ISO_3166, concept("DE", null, designation("fr", "Allemagne", null)));

      CodeSystems codeSystems = build(iso3166(), supplementA, supplementB);

      assertThat(designationsOf(codeSystems, ISO_3166, "DE"))
          .containsExactlyInAnyOrder(
              new Designation("en", "Germany"),
              new Designation("de", "Deutschland"),
              new Designation("fr", "Allemagne"));
      assertThat(designationsOf(codeSystems, ISO_3166_VERSIONED, "DE"))
          .isEqualTo(designationsOf(codeSystems, ISO_3166, "DE"));
    }

    @Test
    @DisplayName("should apply more than two supplements to different codes")
    void shouldApplyMoreThanTwoSupplementsToDifferentCodes() throws IOException {
      File supplementA =
          supplement(
              "supplement-a",
              ISO_3166,
              concept("DE", null, designation("de", "Deutschland", null)));
      File supplementB =
          supplement(
              "supplement-b", ISO_3166, concept("AT", null, designation("it", "Austria", null)));
      File supplementC =
          supplement(
              "supplement-c",
              ISO_3166,
              concept("DE", null, designation("fr", "Allemagne", null)),
              concept("AT", null, designation("fr", "Autriche", null)));

      CodeSystems codeSystems = build(iso3166(), supplementA, supplementB, supplementC);

      assertThat(designationsOf(codeSystems, ISO_3166, "DE"))
          .containsExactlyInAnyOrder(
              new Designation("en", "Germany"),
              new Designation("de", "Deutschland"),
              new Designation("fr", "Allemagne"));
      assertThat(designationsOf(codeSystems, ISO_3166, "AT"))
          .containsExactlyInAnyOrder(
              new Designation("it", "Austria"), new Designation("fr", "Autriche"));
    }

    @Test
    @DisplayName("should produce the same result regardless of file order")
    void shouldProduceSameResultRegardlessOfFileOrder() throws IOException {
      File base = iso3166();
      File supplementA =
          supplement(
              "supplement-a",
              ISO_3166,
              concept("DE", null, designation("de", "Deutschland", synonym)));
      File supplementB =
          supplement(
              "supplement-b",
              ISO_3166,
              concept("DE", null, designation("de", "Bundesrepublik Deutschland", synonym)));
      Set<Designation> expected =
          Set.of(
              new Designation("en", "Germany"),
              new Designation("de", "Deutschland", synonym),
              new Designation("de", "Bundesrepublik Deutschland", synonym));

      List<List<File>> fileOrders =
          List.of(
              List.of(base, supplementA, supplementB),
              List.of(base, supplementB, supplementA),
              List.of(supplementA, base, supplementB),
              List.of(supplementB, supplementA, base));

      for (List<File> fileOrder : fileOrders) {
        CodeSystems codeSystems = build(fileOrder.toArray(File[]::new));
        assertThat(designationsOf(codeSystems, ISO_3166, "DE"))
            .as("file order %s", fileOrder.stream().map(File::getName).toList())
            .containsExactlyInAnyOrderElementsOf(expected);
      }
    }

    @Test
    @DisplayName("should keep exact duplicate designations only once")
    void shouldKeepExactDuplicateDesignationsOnlyOnce() throws IOException {
      File supplementA =
          supplement(
              "supplement-a",
              ISO_3166,
              concept(
                  "DE",
                  null,
                  designation("de", "Deutschland", synonym),
                  designation("en", "Germany", null)));
      File supplementB =
          supplement(
              "supplement-b",
              ISO_3166,
              concept("DE", null, designation("de", "Deutschland", synonym)));

      CodeSystems codeSystems = build(iso3166(), supplementA, supplementB);

      assertThat(designationsOf(codeSystems, ISO_3166, "DE"))
          .containsExactlyInAnyOrder(
              new Designation("en", "Germany"), new Designation("de", "Deutschland", synonym));
    }

    @Test
    @DisplayName("should keep designations with same language and value but different use")
    void shouldKeepDesignationsWithDifferentUse() throws IOException {
      File supplementA =
          supplement(
              "supplement-a",
              ISO_3166,
              concept("DE", null, designation("de", "Deutschland", fullySpecifiedName)));
      File supplementB =
          supplement(
              "supplement-b",
              ISO_3166,
              concept(
                  "DE",
                  null,
                  designation("de", "Deutschland", synonym),
                  designation("de", "Deutschland", null)));

      CodeSystems codeSystems = build(iso3166(), supplementA, supplementB);

      assertThat(designationsOf(codeSystems, ISO_3166, "DE"))
          .containsExactlyInAnyOrder(
              new Designation("en", "Germany"),
              new Designation("de", "Deutschland", fullySpecifiedName),
              new Designation("de", "Deutschland", synonym),
              new Designation("de", "Deutschland", null));
    }

    @Test
    @DisplayName("should keep conflicting designations with same language and use")
    void shouldKeepConflictingDesignations() throws IOException {
      File supplementA =
          supplement(
              "supplement-a",
              ISO_3166,
              concept(
                  "DE",
                  null,
                  designation("de", "Deutschland", synonym),
                  designation("fr", "Allemagne", null)));
      File supplementB =
          supplement(
              "supplement-b",
              ISO_3166,
              concept(
                  "DE",
                  null,
                  designation("de", "Bundesrepublik Deutschland", synonym),
                  designation("fr", "République fédérale d'Allemagne", null)));

      CodeSystems codeSystems = build(iso3166(), supplementA, supplementB);

      assertThat(designationsOf(codeSystems, ISO_3166, "DE"))
          .containsExactlyInAnyOrder(
              new Designation("en", "Germany"),
              new Designation("de", "Deutschland", synonym),
              new Designation("de", "Bundesrepublik Deutschland", synonym),
              new Designation("fr", "Allemagne", null),
              new Designation("fr", "République fédérale d'Allemagne", null));
    }

    @Test
    @DisplayName(
        "should ignore unknown codes of one supplement without affecting other supplements")
    void shouldIgnoreUnknownCodesWithoutAffectingOtherSupplements() throws IOException {
      File supplementA =
          supplement(
              "supplement-a",
              ISO_3166,
              concept("XX", null, designation("de", "Unbekannt", null)),
              concept("DE", null, designation("de", "Deutschland", null)));
      File supplementB =
          supplement(
              "supplement-b", ISO_3166, concept("DE", null, designation("fr", "Allemagne", null)));

      CodeSystems codeSystems = build(iso3166(), supplementA, supplementB);

      assertThat(codeSystems.getCodeSystemData().get(ISO_3166)).containsOnlyKeys("DE", "AT");
      assertThat(designationsOf(codeSystems, ISO_3166, "DE"))
          .containsExactlyInAnyOrder(
              new Designation("en", "Germany"),
              new Designation("de", "Deutschland"),
              new Designation("fr", "Allemagne"));
    }

    @Test
    @DisplayName("should apply supplements referencing the code system with and without version")
    void shouldApplyVersionedAndUnversionedSupplementReferences() throws IOException {
      File supplementA =
          supplement(
              "supplement-a",
              ISO_3166,
              concept("DE", null, designation("de", "Deutschland", null)));
      File supplementB =
          supplement(
              "supplement-b",
              ISO_3166_VERSIONED,
              concept("DE", null, designation("fr", "Allemagne", null)));

      CodeSystems codeSystems = build(iso3166(), supplementA, supplementB);

      Set<Designation> expected =
          Set.of(
              new Designation("en", "Germany"),
              new Designation("de", "Deutschland"),
              new Designation("fr", "Allemagne"));
      assertThat(designationsOf(codeSystems, ISO_3166, "DE"))
          .containsExactlyInAnyOrderElementsOf(expected);
      assertThat(designationsOf(codeSystems, ISO_3166_VERSIONED, "DE"))
          .containsExactlyInAnyOrderElementsOf(expected);
    }

    @Test
    @DisplayName("should apply all supplements when supplemented code system is added later")
    void shouldApplyAllSupplementsWhenCodeSystemIsAddedLater() throws IOException {
      File supplementA =
          supplement(
              "supplement-a",
              ISO_3166,
              concept("DE", null, designation("de", "Deutschland", null)));
      File supplementB =
          supplement(
              "supplement-b", ISO_3166, concept("DE", null, designation("fr", "Allemagne", null)));
      CodeSystems codeSystems = build(supplementA, supplementB);

      codeSystems.addCodeSystem(ISO_3166, iso3166CodeDisplays());

      assertThat(designationsOf(codeSystems, ISO_3166, "DE"))
          .containsExactlyInAnyOrder(
              new Designation("de", "Deutschland"), new Designation("fr", "Allemagne"));
    }

    @Test
    @DisplayName(
        "should apply versioned and unversioned supplements when code system is added later")
    void shouldApplyVersionedAndUnversionedSupplementsWhenCodeSystemIsAddedLater()
        throws IOException {
      File supplementA =
          supplement(
              "supplement-a",
              ISO_3166,
              concept("DE", null, designation("de", "Deutschland", null)));
      File supplementB =
          supplement(
              "supplement-b",
              ISO_3166_VERSIONED,
              concept("DE", null, designation("fr", "Allemagne", null)));
      CodeSystems codeSystems = build(supplementA, supplementB);

      codeSystems.addCodeSystem(ISO_3166, iso3166CodeDisplays());

      assertThat(designationsOf(codeSystems, ISO_3166, "DE"))
          .containsExactlyInAnyOrder(
              new Designation("de", "Deutschland"), new Designation("fr", "Allemagne"));
    }

    private CodeDisplayMapWithVersion iso3166CodeDisplays() {
      Map<String, CodeDisplay> codeDisplays = new HashMap<>();
      codeDisplays.put(
          "DE", CodeDisplay.builder().system(ISO_3166).code("DE").display("Germany").build());
      return new CodeDisplayMapWithVersion(ISO_3166_VERSION, codeDisplays);
    }

    private CodeSystems build(File... files) throws IOException {
      CodeSystems codeSystems =
          new CodeSystems(
              new LinkedHashSet<>(List.of(files)),
              FhirContext.forR4Cached(),
              Collections.emptyList(),
              DEFAULT_FEATURE_FLAGS);
      codeSystems.build();
      return codeSystems;
    }

    private Set<Designation> designationsOf(
        CodeSystems codeSystems, String codeSystemKey, String code) {
      Map<String, CodeDisplay> codeSystem = codeSystems.getCodeSystemData().get(codeSystemKey);
      assertThat(codeSystem).as("code system %s", codeSystemKey).isNotNull();
      CodeDisplay codeDisplay = codeSystem.get(code);
      assertThat(codeDisplay).as("code %s in %s", code, codeSystemKey).isNotNull();
      return codeDisplay.getDesignations();
    }

    private File iso3166() throws IOException {
      return write(
          "CodeSystem-iso3166.json",
          """
              {
                "resourceType": "CodeSystem",
                "url": "%s",
                "version": "%s",
                "status": "active",
                "content": "complete",
                "concept": [%s, %s]
              }
              """
              .formatted(
                  ISO_3166,
                  ISO_3166_VERSION,
                  concept("DE", "Germany", designation("en", "Germany", null)),
                  concept("AT", "Austria")));
    }

    private File supplement(String name, String supplements, String... concepts)
        throws IOException {
      return write(
          "CodeSystem-" + name + ".json",
          """
              {
                "resourceType": "CodeSystem",
                "url": "https://example.org/fhir/CodeSystem/%s",
                "version": "1.0.0",
                "status": "active",
                "content": "supplement",
                "supplements": "%s",
                "concept": [%s]
              }
              """
              .formatted(name, supplements, String.join(",", concepts)));
    }

    /** Creates concept JSON; {@code display} may be null. */
    private String concept(String code, String display, String... designations) {
      StringBuilder json = new StringBuilder("{\"code\":\"").append(code).append('"');
      if (display != null) {
        json.append(",\"display\":\"").append(display).append('"');
      }
      if (designations.length > 0) {
        json.append(",\"designation\":[").append(String.join(",", designations)).append(']');
      }
      return json.append('}').toString();
    }

    /** Creates designation JSON; {@code use} may be null. */
    private String designation(String language, String value, Use use) {
      String useJson =
          use == null
              ? ""
              : ",\"use\":{\"system\":\"%s\",\"code\":\"%s\"}".formatted(use.system(), use.code());
      return "{\"language\":\"%s\",\"value\":\"%s\"%s}".formatted(language, value, useJson);
    }

    private File write(String fileName, String content) throws IOException {
      Path file = tempDir.resolve(fileName);
      Files.writeString(file, content);
      return file.toFile();
    }
  }

  @Nested
  @DisplayName("Tests for extractUseOrNull method")
  class ExtractUseOrNullTests {

    @Test
    @DisplayName("should return null when Use is null")
    void shouldReturnNullWhenUseIsNull() {
      var designation = new ConceptDefinitionDesignationComponent();
      designation.setLanguage("de");
      designation.setValue("deutscher Text");

      var result = CodeSystems.extractUseOrNull(designation);

      assertThat(result).isNull();
    }

    @Test
    @DisplayName("should return Use when Use has system and code")
    void shouldReturnUseWhenUseHasSystemAndCode() {
      var designation = new ConceptDefinitionDesignationComponent();
      designation.setLanguage("de");
      designation.setValue("deutscher Text");
      var coding = new Coding();
      coding.setSystem("http://snomed.info/sct");
      coding.setCode("900000000000013009");
      designation.setUse(coding);

      var result = CodeSystems.extractUseOrNull(designation);

      assertThat(result).isNotNull();
      assertThat(result.system()).isEqualTo("http://snomed.info/sct");
      assertThat(result.code()).isEqualTo("900000000000013009");
    }

    @Test
    @DisplayName("should return null when Use has null code")
    void shouldReturnNullWhenUseHasNullCode() {
      var designation = new ConceptDefinitionDesignationComponent();
      designation.setLanguage("de");
      designation.setValue("deutscher Text");
      var coding = new Coding();
      coding.setSystem("http://example.org/system");
      designation.setUse(coding);

      var result = CodeSystems.extractUseOrNull(designation);

      assertThat(result).isNull();
    }

    @Test
    @DisplayName("should return null when Use has null system")
    void shouldReturnNullWhenUseHasNullSystem() {
      var designation = new ConceptDefinitionDesignationComponent();
      designation.setLanguage("de");
      designation.setValue("deutscher Text");
      var coding = new Coding();
      coding.setCode("synonym");
      designation.setUse(coding);

      var result = CodeSystems.extractUseOrNull(designation);

      assertThat(result).isNull();
    }

    @Test
    @DisplayName("should return null when Use has both code and system as null")
    void shouldReturnNullWhenUseHasBothCodeAndSystemAsNull() {
      var designation = new ConceptDefinitionDesignationComponent();
      designation.setLanguage("de");
      designation.setValue("deutscher Text");
      var coding = new Coding();
      designation.setUse(coding);

      var result = CodeSystems.extractUseOrNull(designation);

      assertThat(result).isNull();
    }

    @ParameterizedTest
    @CsvSource({
      "'', '', 'both system and code are empty strings'",
      "'', 'validCode', 'system is empty string'",
      "'http://example.org/system', '', 'code is empty string'"
    })
    @DisplayName("should return null when empty strings are provided")
    void shouldReturnNullWhenEmptyStringsAreProvided(String system, String code, String scenario) {
      var designation = new ConceptDefinitionDesignationComponent();
      designation.setLanguage("de");
      designation.setValue("deutscher Text");
      var coding = new Coding();
      coding.setSystem(system);
      coding.setCode(code);
      designation.setUse(coding);

      var result = CodeSystems.extractUseOrNull(designation);

      assertThat(result).as("scenario: %s", scenario).isNull();
    }

    @Test
    @DisplayName("should handle Use with display value")
    void shouldHandleUseWithDisplayValue() {
      var designation = new ConceptDefinitionDesignationComponent();
      designation.setLanguage("en");
      designation.setValue("english text");
      var coding = new Coding();
      coding.setSystem("http://terminology.hl7.org/CodeSystem/designation-usage");
      coding.setCode("definition");
      coding.setDisplay("Definition");
      designation.setUse(coding);

      var result = CodeSystems.extractUseOrNull(designation);

      assertThat(result).isNotNull();
      assertThat(result.system())
          .isEqualTo("http://terminology.hl7.org/CodeSystem/designation-usage");
      assertThat(result.code()).isEqualTo("definition");
    }
  }
}
