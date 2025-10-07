package com.krazytop.teamfighttactics.service;

import com.krazytop.teamfighttactics.batch.model.PatchMetadata;
import com.krazytop.teamfighttactics.entity.*;
import com.krazytop.teamfighttactics.entity.TraitNomenclature.EffectEntity;
import com.krazytop.teamfighttactics.entity.UnitNomenclature.AbilityEntity;
import com.krazytop.teamfighttactics.entity.UnitNomenclature.AbilityEntity.VariableEntity;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.InjectMocks;
import org.mockito.MockedConstruction;
import org.mockito.junit.jupiter.MockitoExtension;

import java.io.File;
import java.io.IOException;
import java.net.MalformedURLException;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.URL;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mockConstruction;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PatchServiceTest {

    @InjectMocks
    private PatchService patchService;

    @ParameterizedTest
    @MethodSource("getPatchProvider")
    void getPatch(String version, boolean augmentsAreExpected, boolean traitsAreExpected, boolean oldQueuesExpected) throws IOException, URISyntaxException {
        PatchMetadata patchMetadata = new PatchMetadata(version, "fr_FR");

        AtomicInteger urlConstructorCount = new AtomicInteger();
        try (MockedConstruction<URI> uriMock = mockConstruction(URI.class, (urlConstructor, context) -> {
            String fileName = urlConstructorCount.getAndIncrement() == 0
                    ? String.format("patch-%s", version.replace(".", "_"))
                    : oldQueuesExpected ? "old-queues" : "queues";

            when(urlConstructor.toURL()).thenReturn(getJson(fileName));
        })) {
            Patch patch = patchService.getPatch(patchMetadata);

            if (traitsAreExpected) {
                assertThat(patch.getTraits()).first().isEqualTo(getExpectedTraitNomenclature());
                if (augmentsAreExpected) {
                    assertThat(patch.getAugments()).first().isEqualTo(getExpectedAugmentNomenclature());
                } else {
                    assertThat(patch.getAugments()).isNull();
                    assertThat(patch.getItems()).containsExactlyInAnyOrder(getExpectedAugmentNomenclature(), getExpectedItemNomenclature());

                }
            } else {
                assertThat(patch.getTraits()).isNull();
                assertThat(patch.getItems()).first().isEqualTo(getExpectedOldItemNomenclature());
            }
            assertThat(patch.getUnits()).first().usingRecursiveComparison().ignoringFields("oldImage").isEqualTo(getExpectedUnitNomenclature());
            assertThat(patch.getQueues()).first().isEqualTo(getExpectedQueueNomenclature());
            assertThat(uriMock.constructed()).hasSize(2);
        }
    }

    private static Stream<Arguments> getPatchProvider() {
        return Stream.of(
                Arguments.of("15.19.1", true, true, false),
                Arguments.of("13.8.1", false, true, true),
                Arguments.of("10.8.1", false, false, true)
        );
    }

    @Test
    void getWithoutFixVersion() {
        assertThat(PatchService.getWithoutFixVersion("14.13.4")).isEqualTo("14.13");
    }

    @ParameterizedTest
    @MethodSource("isVersionAfterAnOtherProvider")
    void isVersionAfterAnOther(String versionToCheck, String compareToVersion, boolean expected) {
        assertThat(PatchService.isVersionAfterAnOther(versionToCheck, compareToVersion)).isEqualTo(expected);
    }

    private static Stream<Arguments> isVersionAfterAnOtherProvider() {
        return Stream.of(
                Arguments.of("14.13", "14.12", true),
                Arguments.of("14.11", "14.12", false),
                Arguments.of("13.13", "14.12", false),
                Arguments.of("15.13", "14.12", true)
        );
    }

    @Test
    void getAllVersions() throws IOException, URISyntaxException {
        try (MockedConstruction<URI> uriMock = mockConstruction(URI.class, (urlConstructor, context) -> when(urlConstructor.toURL()).thenReturn(getJson("all-versions")))) {
            assertThat(patchService.getAllVersions()).containsExactly("15.18.1");
            assertThat(uriMock.constructed()).hasSize(1);
        }
    }

    @Test
    void getCurrentPatchVersion() throws IOException, URISyntaxException {
        try (MockedConstruction<URI> uriMock = mockConstruction(URI.class, (urlConstructor, context) -> when(urlConstructor.toURL()).thenReturn(getJson("current-version")))) {
            assertThat(patchService.getCurrentPatchVersion()).isEqualTo("14.19");
            assertThat(uriMock.constructed()).hasSize(1);
        }
    }

    private URL getJson(String nomFichier) throws MalformedURLException {
        return new File(String.format("%s/src/test/resources/data/%s.json", System.getProperty("user.dir"), nomFichier)).toURI().toURL();
    }

    private UnitNomenclature getExpectedUnitNomenclature() {
        return UnitNomenclature.builder()
                .id("TFT15_Naafiri")
                .name("Naafiri")
                .image("ASSETS/Characters/TFT15_Naafiri/HUD/TFT15_Naafiri_Square.TFT_Set15.tex")
                .cost(1)
                .traits(List.of("Combattant spirituel", "Colosse"))
                .ability(AbilityEntity.builder()
                        .name("Mort tournoyante")
                        .image("ASSETS/Characters/TFT15_Naafiri/HUD/Icons2D/Icons_TFT15_Naafiri_E.TFT_Set15.tex")
                        .description("Naafiri gagne un bouclier de <TFTBonus>@FinalShield@ (%i:scaleAP%)</TFTBonus> PV.")
                        .variables(List.of(
                                VariableEntity.builder()
                                        .name("ADDamage")
                                        .value(List.of(4.0F, 150.0F, 225.0F, 340.0F, 475.0F))
                                        .build()))
                        .build())
                .build();
    }

    private ItemNomenclature getExpectedItemNomenclature() {
        return ItemNomenclature.builder()
                .id("TFT_Item_Deathblade")
                .name("Lame funeste")
                .image("ASSETS/Maps/TFT/Icons/Items/Hexcore/TFT_Item_Deathblade.TFT_Set13.tex")
                .description("<tftitemrules>Elle procure un sentiment de paix à son porteur...")
                .variables(Map.of("AD", 0.550000011920929F))
                .composition(List.of("TFT_Item_BFSword", "TFT_Item_BFSword"))
                .build();
    }

    private ItemNomenclature getExpectedOldItemNomenclature() {
        return ItemNomenclature.builder()
                .id("33")
                .name("Coiffe de Rabadon")
                .image("ASSETS/Maps/Particles/TFT/TFT_Item_RabadonsDeathcap.dds")
                .description("Octroie +@APPercentAmp@% d'amplification de la puissance des sorts.")
                .variables(Map.of("AP", 40F))
                .composition(List.of("3", "3"))
                .build();
    }

    private ItemNomenclature getExpectedAugmentNomenclature() {
        return ItemNomenclature.builder()
                .id("TFT10_Augment_FullyAdapted")
                .name("Adaptation totale")
                .image("ASSETS/Maps/TFT/Icons/Augments/Hexcore/Fully-Adapted-II.tex")
                .description("Vous gagnez un Casque adaptatif. Les champions équipés de cet objet gagnent les deux effets.")
                .variables(Map.of())
                .composition(List.of())
                .build();
    }

    private TraitNomenclature getExpectedTraitNomenclature() {
        return TraitNomenclature.builder()
                .id("TFT15_Destroyer")
                .name("Exécuteur")
                .image("ASSETS/UX/TraitIcons/Trait_Icon_15_Destroyer.TFT_Set15.tex")
                .description("Les Exécuteurs gagnent des chances de coup critique et des dégâts critiques.")
                .effects(List.of(
                        EffectEntity.builder()
                                .maxUnits(3)
                                .minUnits(2)
                                .style(1)
                                .variables(Map.of("CritAmpPercent", 10.0F))
                                .build()
                ))
                .build();
    }

    private QueueNomenclature getExpectedQueueNomenclature() {
        return QueueNomenclature.builder()
                .id("420")
                .name("Classé en solo/duo")
                .description("Classé en solo/duo desc")
                .build();
    }
}
