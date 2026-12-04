package de.gematik.demis.fhir_ui_data_model_translation_service.laboratory;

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

import static java.util.Arrays.asList;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

import ca.uhn.fhir.context.FhirContext;
import de.gematik.demis.fhir_ui_data_model_translation_service.model.CodeDisplay;
import de.gematik.demis.fhir_ui_data_model_translation_service.model.Designation;
import de.gematik.demis.fhir_ui_data_model_translation_service.model.StaticSystemVersion;
import de.gematik.demis.fhir_ui_data_model_translation_service.objects.TestObjects;
import de.gematik.demis.fhir_ui_data_model_translation_service.translation.DataLoaderSrv;
import de.gematik.demis.fhir_ui_data_model_translation_service.utils.SnapshotFilesService;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.SequencedCollection;
import java.util.Set;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class LabDataPreparationSrvTest {

  private static List<File> methodFiles;
  private static List<File> materialFiles;
  private static List<File> answerSetFiles;
  private static List<File> substanceFiles;

  private static File methodFile1;
  private static File methodFile2;
  private static File methodFile3;
  private static File materialFile1;
  private static File materialFile2;
  private static File materialFile3;

  private static File answerSetFile1;
  private static File answerSetFile2;
  private static File answerSetFile3;
  private static File substanceFile3;
  @Mock private SnapshotFilesService snapshotFilesServiceMock;
  @Mock private PathogenNotificationCategoryList pathogenNotificationCategoryListMock;
  @Mock private DataLoaderSrv dataLoaderSrvMock;

  @BeforeAll
  static void setUp() {
    materialFile1 = new File("src/test/resources/profiles/ValueSet/ValueSet-materialINVP.json");
    materialFile2 = new File("src/test/resources/profiles/ValueSet/ValueSet-materialLEGP.json");
    materialFile3 = new File("src/test/resources/profiles/ValueSet/ValueSet-materialHBVP.json");

    answerSetFile1 = new File("src/test/resources/profiles/ValueSet/ValueSet-answerSetINVP.json");
    answerSetFile2 = new File("src/test/resources/profiles/ValueSet/ValueSet-answerSetLEGP.json");
    answerSetFile3 = new File("src/test/resources/profiles/ValueSet/ValueSet-answerSetHBVP.json");

    substanceFile3 = new File("src/test/resources/profiles/ValueSet/ValueSet-substanceHBVP.json");

    methodFile1 = new File("src/test/resources/profiles/ValueSet/ValueSet-methodINVP.json");
    methodFile2 = new File("src/test/resources/profiles/ValueSet/ValueSet-methodLEGP.json");
    methodFile3 = new File("src/test/resources/profiles/ValueSet/ValueSet-methodHBVP.json");
  }

  private static void verifyInvpMethods(Map<String, LabNotificationData> laboratoryJsonDataMap) {
    assertThat(laboratoryJsonDataMap.get("invp").methods())
        .as("the method list should contain 30 codes after filtering")
        .hasSize(5)
        .contains(
            CodeDisplay.builder()
                .code("121276004")
                .display("Antigen assay (procedure)")
                .designations(
                    Set.of(
                        new Designation("en-US", "Antigen assay (procedure)"),
                        new Designation("de-DE", "Antigennachweis")))
                .order(100)
                .system(
                    "http://snomed.info/sct|http://snomed.info/sct/900000000000207008/version/20230901")
                .build())
        .doesNotContain(
            CodeDisplay.builder()
                .code("127785005")
                .display(
                    "Administration of substance to produce immunity, either active or passive (procedure)")
                .designations(
                    Set.of(
                        new Designation(
                            "en-US",
                            "Administration of substance to produce immunity, either active or passive (procedure)"),
                        new Designation("de-DE", "Aktive oder passive Immunisierung")))
                .order(0)
                .build());
  }

  @Test
  void shouldNotInitializeOnOldProfiles() {
    LabDataPreparationSrv labDataPreparationSrv =
        new LabDataPreparationSrv(
            FhirContext.forR4Cached(),
            snapshotFilesServiceMock,
            pathogenNotificationCategoryListMock,
            dataLoaderSrvMock,
            true,
            false);
    labDataPreparationSrv.initializeData();
    assertThat(labDataPreparationSrv.getLaboratoryDataMap()).isEmpty();
  }

  @ParameterizedTest(name = "Capitalized category names: {0}")
  @ValueSource(booleans = {false, true})
  @DisplayName("Laboratory data is loaded regardless of filename category capitalization")
  void shouldLoadLaboratoryDataRegardlessOfFilenameCase(
      boolean capitalized, @TempDir Path directory) throws IOException {
    // preparation
    ValueSetFileCategorizer categorizer = prepareCategorizedValueSets(directory, capitalized);
    when(snapshotFilesServiceMock.getMethods())
        .thenReturn(categorizer.getFilesForCategory("method"));
    when(snapshotFilesServiceMock.getMaterials())
        .thenReturn(categorizer.getFilesForCategory("material"));
    when(snapshotFilesServiceMock.getAnswerSets())
        .thenReturn(categorizer.getFilesForCategory("answerSet"));
    when(snapshotFilesServiceMock.getSubstances())
        .thenReturn(categorizer.getFilesForCategory("substance"));
    when(snapshotFilesServiceMock.getResistances())
        .thenReturn(categorizer.getFilesForCategory("resistance"));
    when(snapshotFilesServiceMock.getResistanceGenes())
        .thenReturn(categorizer.getFilesForCategory("resistanceGene"));
    when(pathogenNotificationCategoryListMock.getPathogenNotificationCategories())
        .thenReturn(
            Map.of(
                PathogenNotificationCategory.P_7_1,
                List.of(TestObjects.notificationCategoryCodeDisplay().invp())));
    LabDataPreparationSrv service =
        new LabDataPreparationSrv(
            FhirContext.forR4Cached(),
            snapshotFilesServiceMock,
            pathogenNotificationCategoryListMock,
            dataLoaderSrvMock,
            false,
            false);

    // execution
    service.initializeData();

    // assertion
    assertThat(service.getLaboratoryDataMap()).containsOnlyKeys("invp");
    LabNotificationData data = service.getLaboratoryDataMap().get("invp");
    assertThat(data.methods()).hasSize(1);
    assertThat(data.materials()).hasSize(1);
    assertThat(data.answerSet()).hasSize(1);
    assertThat(data.substances()).hasSize(1);
    assertThat(data.resistances()).hasSize(1);
    assertThat(data.resistanceGenes()).hasSize(1);
  }

  private static ValueSetFileCategorizer prepareCategorizedValueSets(
      Path directory, boolean capitalized) throws IOException {
    ValueSetFileCategorizer categorizer = new ValueSetFileCategorizer();
    for (String category :
        List.of("method", "material", "answerSet", "substance", "resistance", "resistanceGene")) {
      String name =
          capitalized
              ? Character.toUpperCase(category.charAt(0)) + category.substring(1)
              : category;
      Path file = directory.resolve("ValueSet-" + name + "INVP.json");
      Files.writeString(
          file,
          """
          {
            "resourceType": "ValueSet",
            "compose": {
              "include": [{
                "system": "http://snomed.info/sct",
                "concept": [{
                  "code": "test-code",
                  "display": "Test concept",
                  "extension": [{
                    "url": "http://hl7.org/fhir/StructureDefinition/valueset-conceptOrder",
                    "valueInteger": 1
                  }]
                }]
              }]
            }
          }
          """);
      categorizer.categorizeFile(file.toFile());
    }
    return categorizer;
  }

  @Nested
  @DisplayName("unfiltered and unsorted testcases")
  class UnfilteredAndUnsorted {
    @Test
    void shouldAddAllDataInMapWithCorrespondingCodeAsKey() {
      materialFiles = asList(materialFile1, materialFile2, materialFile3);
      methodFiles = asList(methodFile1, methodFile2, methodFile3);
      answerSetFiles = asList(answerSetFile1, answerSetFile2, answerSetFile3);
      substanceFiles = Collections.singletonList(substanceFile3);
      when(snapshotFilesServiceMock.getMaterials()).thenReturn(materialFiles);
      when(snapshotFilesServiceMock.getMethods()).thenReturn(methodFiles);
      when(snapshotFilesServiceMock.getAnswerSets()).thenReturn(answerSetFiles);
      when(snapshotFilesServiceMock.getSubstances()).thenReturn(substanceFiles);
      when(pathogenNotificationCategoryListMock.getPathogenNotificationCategories())
          .thenReturn(
              Map.of(
                  PathogenNotificationCategory.P_7_1,
                  List.of(
                      TestObjects.notificationCategoryCodeDisplay().invp(),
                      TestObjects.notificationCategoryCodeDisplay().hbvp(),
                      TestObjects.notificationCategoryCodeDisplay().legp())));

      LabDataPreparationSrv labDataPreparationSrv = initTestObject();

      Map<String, LabNotificationData> laboratoryJsonDataMap =
          labDataPreparationSrv.getLaboratoryDataMap();
      assertThat(laboratoryJsonDataMap)
          .as("the map should contain invp, hpvb and legp as keys as set in the mock")
          .hasSize(3)
          .containsKey("invp")
          .containsKey("hbvp")
          .containsKey("legp");
      assertThat(laboratoryJsonDataMap.get("invp"))
          .as("the key invp should lead to data.")
          .isNotNull();
      assertThat(laboratoryJsonDataMap.get("hbvp"))
          .as("the key invp should lead to data.")
          .isNotNull();
      assertThat(laboratoryJsonDataMap.get("legp"))
          .as("the key legp should lead to data.")
          .isNotNull();
      assertThat(laboratoryJsonDataMap.get("invp").codeDisplay())
          .as(
              "the value found through the key invp should contain the specific test data from the test objects.")
          .isEqualTo(TestObjects.notificationCategoryCodeDisplay().invp());

      verifyInvpMethods(laboratoryJsonDataMap);

      assertThat(laboratoryJsonDataMap.get("invp").materials())
          .as(
              "the material list should contain the set of 9 codes that are saved in the test data info model with order != 0.")
          .hasSize(9)
          .containsAll(List.of(TestObjects.codeDisplay().invpMaterialCodes().snomed_258607008()));

      assertThat(laboratoryJsonDataMap.get("invp").answerSet())
          .as(
              "the answerset list should contain the set of 22 codes that are saved in the test data info model")
          .hasSize(22)
          .contains(TestObjects.codeDisplay().invpAnswerSetCodeTOs().snomed_715350001());

      assertThat(laboratoryJsonDataMap.get("hbvp").substances())
          .as(
              "the substance list should contain the set of 3 codes that are saved in the test data info model")
          .hasSize(3)
          .containsExactlyInAnyOrder(
              TestObjects.codeDisplay().hbvpSubstanceCodeTOs().snomed_22290004(),
              TestObjects.codeDisplay().hbvpSubstanceCodeTOs().snomed_60605004(),
              TestObjects.codeDisplay().hbvpSubstanceCodeTOs().snomed_39082004());
    }

    @Test
    void shouldAddNoDataIfOneFileIsMissing() {
      materialFiles = Collections.singletonList(materialFile1);
      methodFiles = Collections.singletonList(methodFile1);
      answerSetFiles = Collections.singletonList(answerSetFile1);
      when(snapshotFilesServiceMock.getMaterials()).thenReturn(materialFiles);
      when(snapshotFilesServiceMock.getMethods()).thenReturn(methodFiles);
      when(snapshotFilesServiceMock.getAnswerSets()).thenReturn(answerSetFiles);

      LabDataPreparationSrv labDataPreparationSrv = initTestObject();

      Map<String, LabNotificationData> laboratoryJsonDataMap =
          labDataPreparationSrv.getLaboratoryDataMap();
      assertThat(laboratoryJsonDataMap).isEmpty();
    }

    @Test
    void shouldAddNoDataIfAFileDoesNotExist() {
      File notExistingFile = new File("src/test/resource/pathNotExisting/materialINVP.json");
      materialFiles = List.of(notExistingFile);
      methodFiles = Collections.singletonList(methodFile1);
      answerSetFiles = Collections.singletonList(answerSetFile1);
      when(snapshotFilesServiceMock.getMaterials()).thenReturn(materialFiles);
      when(snapshotFilesServiceMock.getMethods()).thenReturn(methodFiles);
      when(snapshotFilesServiceMock.getAnswerSets()).thenReturn(answerSetFiles);

      LabDataPreparationSrv labDataPreparationSrv = initTestObject();

      Map<String, LabNotificationData> laboratoryJsonDataMap =
          labDataPreparationSrv.getLaboratoryDataMap();
      assertThat(laboratoryJsonDataMap).isEmpty();
    }

    private LabDataPreparationSrv initTestObject() {
      LabDataPreparationSrv labDataPreparationSrv =
          new LabDataPreparationSrv(
              FhirContext.forR4Cached(),
              snapshotFilesServiceMock,
              pathogenNotificationCategoryListMock,
              dataLoaderSrvMock,
              false,
              false);
      labDataPreparationSrv.initializeData();
      return labDataPreparationSrv;
    }
  }

  @Nested
  @DisplayName("filtered lists tests")
  class FilteredTestcases {
    @Test
    void shouldAddAllDataInMapWithCorrespondingCodeAsKey() {
      var materialFile = new File("src/test/resources/sortedValueSets/ValueSet-materialINVP.json");
      var answerSet = new File("src/test/resources/sortedValueSets/ValueSet-answerSetINVP.json");
      materialFiles = asList(materialFile, materialFile2, materialFile3);
      methodFiles = asList(methodFile1, methodFile2, methodFile3);
      answerSetFiles = asList(answerSet, answerSetFile2, answerSetFile3);
      substanceFiles = Collections.singletonList(substanceFile3);
      when(snapshotFilesServiceMock.getMaterials()).thenReturn(materialFiles);
      when(snapshotFilesServiceMock.getMethods()).thenReturn(methodFiles);
      when(snapshotFilesServiceMock.getAnswerSets()).thenReturn(answerSetFiles);
      when(snapshotFilesServiceMock.getSubstances()).thenReturn(substanceFiles);
      when(pathogenNotificationCategoryListMock.getPathogenNotificationCategories())
          .thenReturn(
              Map.of(
                  PathogenNotificationCategory.P_7_1,
                  List.of(
                      TestObjects.notificationCategoryCodeDisplay().invp(),
                      TestObjects.notificationCategoryCodeDisplay().hbvp(),
                      TestObjects.notificationCategoryCodeDisplay().legp())));

      LabDataPreparationSrv labDataPreparationSrv = initTestObject();

      Map<String, LabNotificationData> laboratoryJsonDataMap =
          labDataPreparationSrv.getLaboratoryDataMap();
      assertThat(laboratoryJsonDataMap)
          .as("the map should contain invp, hbpv and legp as keys as set in the mock")
          .hasSize(3)
          .containsKey("invp")
          .containsKey("hbvp")
          .containsKey("legp");
      assertThat(laboratoryJsonDataMap.get("invp"))
          .as("the key invp should lead to data.")
          .isNotNull();
      assertThat(laboratoryJsonDataMap.get("hbvp"))
          .as("the key invp should lead to data.")
          .isNotNull();
      assertThat(laboratoryJsonDataMap.get("legp"))
          .as("the key legp should lead to data.")
          .isNotNull();
      assertThat(laboratoryJsonDataMap.get("invp").codeDisplay())
          .as(
              "the value found through the key invp should contain the specific test data from the test objects.")
          .isEqualTo(TestObjects.notificationCategoryCodeDisplay().invp());

      verifyInvpMethods(laboratoryJsonDataMap);

      assertThat(laboratoryJsonDataMap.get("invp").materials())
          .as(
              "the material list should contain the set of 5 codes that are saved in the test data info model.")
          .hasSize(5)
          .doesNotContain(TestObjects.codeDisplay().invpMaterialCodes().snomed_258607008())
          .contains(TestObjects.codeDisplay().invpMaterialCodes().snomed_309174004());

      assertThat(laboratoryJsonDataMap.get("invp").answerSet())
          .as(
              "the answerset list should contain the set of 4 codes that are saved in the test data info model")
          .hasSize(4)
          .containsAll(
              List.of(
                  TestObjects.codeDisplay().invpAnswerSetCodeTOs().snomed_407479009(),
                  TestObjects.codeDisplay().invpAnswerSetCodeTOs().snomed_715350001()));

      assertThat(laboratoryJsonDataMap.get("hbvp").substances())
          .as(
              "the substance list should contain the set of 3 codes that are saved in the test data info model")
          .hasSize(3)
          .containsExactlyInAnyOrder(
              TestObjects.codeDisplay().hbvpSubstanceCodeTOs().snomed_22290004(),
              TestObjects.codeDisplay().hbvpSubstanceCodeTOs().snomed_60605004(),
              TestObjects.codeDisplay().hbvpSubstanceCodeTOs().snomed_39082004());
    }

    @Test
    void shouldAddNoDataIfOneFileIsMissing() {
      materialFiles = Collections.singletonList(materialFile1);
      methodFiles = Collections.singletonList(methodFile1);
      answerSetFiles = Collections.singletonList(answerSetFile1);
      when(snapshotFilesServiceMock.getMaterials()).thenReturn(materialFiles);
      when(snapshotFilesServiceMock.getMethods()).thenReturn(methodFiles);
      when(snapshotFilesServiceMock.getAnswerSets()).thenReturn(answerSetFiles);

      LabDataPreparationSrv labDataPreparationSrv = initTestObject();

      Map<String, LabNotificationData> laboratoryJsonDataMap =
          labDataPreparationSrv.getLaboratoryDataMap();
      assertThat(laboratoryJsonDataMap).isEmpty();
    }

    @Test
    void shouldAddNoDataIfAFileDoesNotExist() {
      File notExistingFile = new File("src/test/resource/pathNotExisting/materialINVP.json");
      materialFiles = List.of(notExistingFile);
      methodFiles = Collections.singletonList(methodFile1);
      answerSetFiles = Collections.singletonList(answerSetFile1);
      when(snapshotFilesServiceMock.getMaterials()).thenReturn(materialFiles);
      when(snapshotFilesServiceMock.getMethods()).thenReturn(methodFiles);
      when(snapshotFilesServiceMock.getAnswerSets()).thenReturn(answerSetFiles);

      LabDataPreparationSrv labDataPreparationSrv = initTestObject();

      Map<String, LabNotificationData> laboratoryJsonDataMap =
          labDataPreparationSrv.getLaboratoryDataMap();
      assertThat(laboratoryJsonDataMap).isEmpty();
    }

    private LabDataPreparationSrv initTestObject() {
      LabDataPreparationSrv labDataPreparationSrv =
          new LabDataPreparationSrv(
              FhirContext.forR4Cached(),
              snapshotFilesServiceMock,
              pathogenNotificationCategoryListMock,
              dataLoaderSrvMock,
              false,
              false);
      labDataPreparationSrv.initializeData();
      return labDataPreparationSrv;
    }
  }

  @Nested
  @DisplayName("filtered and sorted lists tests")
  class FilteredAndSortedTestcases {
    @Test
    void shouldAddAllDataInMapWithCorrespondingCodeAsKey() {
      var materialFile = new File("src/test/resources/sortedValueSets/ValueSet-materialINVP.json");
      var answerSet = new File("src/test/resources/sortedValueSets/ValueSet-answerSetINVP.json");
      materialFiles = asList(materialFile, materialFile2, materialFile3);
      methodFiles = asList(methodFile1, methodFile2, methodFile3);
      answerSetFiles = asList(answerSet, answerSetFile2, answerSetFile3);
      substanceFiles = Collections.singletonList(substanceFile3);
      when(snapshotFilesServiceMock.getMaterials()).thenReturn(materialFiles);
      when(snapshotFilesServiceMock.getMethods()).thenReturn(methodFiles);
      when(snapshotFilesServiceMock.getAnswerSets()).thenReturn(answerSetFiles);
      when(snapshotFilesServiceMock.getSubstances()).thenReturn(substanceFiles);
      when(pathogenNotificationCategoryListMock.getPathogenNotificationCategories())
          .thenReturn(
              Map.of(
                  PathogenNotificationCategory.P_7_1,
                  List.of(
                      TestObjects.notificationCategoryCodeDisplay().invp(),
                      TestObjects.notificationCategoryCodeDisplay().hbvp(),
                      TestObjects.notificationCategoryCodeDisplay().legp())));

      LabDataPreparationSrv labDataPreparationSrv = initTestObject();

      Map<String, LabNotificationData> laboratoryJsonDataMap =
          labDataPreparationSrv.getLaboratoryDataMap();
      assertThat(laboratoryJsonDataMap)
          .as("the map should contain invp, hpvp and legp as keys as set in the mock")
          .hasSize(3)
          .containsKey("invp")
          .containsKey("hbvp")
          .containsKey("legp");
      assertThat(laboratoryJsonDataMap.get("invp"))
          .as("the key invp should lead to data.")
          .isNotNull();
      assertThat(laboratoryJsonDataMap.get("hbvp"))
          .as("the key invp should lead to data.")
          .isNotNull();
      assertThat(laboratoryJsonDataMap.get("legp"))
          .as("the key legp should lead to data.")
          .isNotNull();
      assertThat(laboratoryJsonDataMap.get("invp").codeDisplay())
          .as(
              "the value found through the key invp should contain the specific test data from the test objects.")
          .isEqualTo(TestObjects.notificationCategoryCodeDisplay().invp());

      verifyInvpMethods(laboratoryJsonDataMap);

      assertThat(laboratoryJsonDataMap.get("invp").materials())
          .as(
              "the material list should contain the set of 5 codes that are saved in the test data info model.")
          .hasSize(5)
          .extracting("code")
          .containsExactlyElementsOf(
              List.of("258500001", "258498002", "258450006", "119303007", "309174004"));

      assertThat(laboratoryJsonDataMap.get("invp").answerSet())
          .as(
              "the answerset list should contain the set of 4 codes that are saved in the test data info model")
          .hasSize(4)
          .containsExactly(
              TestObjects.codeDisplay().invpAnswerSetCodeTOs().snomed_700350009(),
              TestObjects.codeDisplay().invpAnswerSetCodeTOs().snomed_442352004(),
              TestObjects.codeDisplay().invpAnswerSetCodeTOs().snomed_407479009(),
              TestObjects.codeDisplay().invpAnswerSetCodeTOs().snomed_715350001());

      assertThat(laboratoryJsonDataMap.get("hbvp").substances())
          .as(
              "the substance list should contain the set of 3 codes that are saved in the test data info model")
          .hasSize(3)
          .containsExactlyInAnyOrder(
              TestObjects.codeDisplay().hbvpSubstanceCodeTOs().snomed_39082004(),
              TestObjects.codeDisplay().hbvpSubstanceCodeTOs().snomed_60605004(),
              TestObjects.codeDisplay().hbvpSubstanceCodeTOs().snomed_22290004());
    }

    @Test
    void shouldAddNoDataIfOneFileIsMissing() {
      materialFiles = Collections.singletonList(materialFile1);
      methodFiles = Collections.singletonList(methodFile1);
      answerSetFiles = Collections.singletonList(answerSetFile1);
      when(snapshotFilesServiceMock.getMaterials()).thenReturn(materialFiles);
      when(snapshotFilesServiceMock.getMethods()).thenReturn(methodFiles);
      when(snapshotFilesServiceMock.getAnswerSets()).thenReturn(answerSetFiles);

      LabDataPreparationSrv labDataPreparationSrv = initTestObject();

      Map<String, LabNotificationData> laboratoryJsonDataMap =
          labDataPreparationSrv.getLaboratoryDataMap();
      assertThat(laboratoryJsonDataMap).isEmpty();
    }

    @Test
    void shouldAddNoDataIfAFileDoesNotExist() {
      File notExistingFile = new File("src/test/resource/pathNotExisting/materialINVP.json");
      materialFiles = List.of(notExistingFile);
      methodFiles = Collections.singletonList(methodFile1);
      answerSetFiles = Collections.singletonList(answerSetFile1);
      when(snapshotFilesServiceMock.getMaterials()).thenReturn(materialFiles);
      when(snapshotFilesServiceMock.getMethods()).thenReturn(methodFiles);
      when(snapshotFilesServiceMock.getAnswerSets()).thenReturn(answerSetFiles);

      LabDataPreparationSrv labDataPreparationSrv = initTestObject();

      Map<String, LabNotificationData> laboratoryJsonDataMap =
          labDataPreparationSrv.getLaboratoryDataMap();
      assertThat(laboratoryJsonDataMap).isEmpty();
    }

    @Test
    void shouldReturnEmptyList() {
      when(pathogenNotificationCategoryListMock.getPathogenNotificationCategories())
          .thenReturn(Collections.emptyMap());

      LabDataPreparationSrv labDataPreparationSrv =
          new LabDataPreparationSrv(
              FhirContext.forR4Cached(),
              snapshotFilesServiceMock,
              pathogenNotificationCategoryListMock,
              dataLoaderSrvMock,
              true,
              true);
      labDataPreparationSrv.initializeData();

      SequencedCollection<CodeDisplay> notificationCategories =
          labDataPreparationSrv.getNotificationCategories(PathogenNotificationCategory.P_7_3);
      assertThat(notificationCategories).isEmpty();
    }

    private LabDataPreparationSrv initTestObject() {
      LabDataPreparationSrv labDataPreparationSrv =
          new LabDataPreparationSrv(
              FhirContext.forR4Cached(),
              snapshotFilesServiceMock,
              pathogenNotificationCategoryListMock,
              dataLoaderSrvMock,
              false,
              false);
      labDataPreparationSrv.initializeData();
      return labDataPreparationSrv;
    }
  }

  @Nested
  @DisplayName("snomed and loinc version should be added to pathogen data set for front end")
  class PathogenDataSetWithCodeSystemVersions {
    @Test
    void shouldReturnSnomedAndLoincVersion() {
      materialFiles = asList(materialFile1, materialFile2, materialFile3);
      methodFiles = asList(methodFile1, methodFile2, methodFile3);
      answerSetFiles = asList(answerSetFile1, answerSetFile2, answerSetFile3);
      substanceFiles = Collections.singletonList(substanceFile3);
      when(snapshotFilesServiceMock.getMaterials()).thenReturn(materialFiles);
      when(snapshotFilesServiceMock.getMethods()).thenReturn(methodFiles);
      when(snapshotFilesServiceMock.getAnswerSets()).thenReturn(answerSetFiles);
      when(snapshotFilesServiceMock.getSubstances()).thenReturn(substanceFiles);
      when(pathogenNotificationCategoryListMock.getPathogenNotificationCategories())
          .thenReturn(
              Map.of(
                  PathogenNotificationCategory.P_7_1,
                  List.of(
                      TestObjects.notificationCategoryCodeDisplay().invp(),
                      TestObjects.notificationCategoryCodeDisplay().hbvp(),
                      TestObjects.notificationCategoryCodeDisplay().legp())));
      when(dataLoaderSrvMock.getVersion("http://snomed.info/sct")).thenReturn("SNOMED_VERSION");
      when(dataLoaderSrvMock.getVersion("http://loinc.org")).thenReturn("LOINC_VERSION");

      LabDataPreparationSrv labDataPreparationSrv =
          new LabDataPreparationSrv(
              FhirContext.forR4Cached(),
              snapshotFilesServiceMock,
              pathogenNotificationCategoryListMock,
              dataLoaderSrvMock,
              false,
              false);
      labDataPreparationSrv.initializeData();
      List<StaticSystemVersion> versions =
          labDataPreparationSrv.getLaboratoryDataMap().get("invp").staticSystemVersions();
      assertThat(versions)
          .isNotNull()
          .contains(new StaticSystemVersion("http://snomed.info/sct", "SNOMED_VERSION"))
          .contains(new StaticSystemVersion("http://loinc.org", "LOINC_VERSION"));
    }
  }
}
