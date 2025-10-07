package com.krazytop.teamfighttactics.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.krazytop.teamfighttactics.batch.model.PatchMetadata;
import com.krazytop.teamfighttactics.entity.*;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.net.URI;
import java.net.URISyntaxException;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
public class PatchService {

    public static final List<String> SUPPORTED_LANGUAGES = List.of("fr_FR", "en_GB");
    private static final ObjectMapper MAPPER = new ObjectMapper();

    public Set<String> getAllVersions() throws IOException, URISyntaxException {
        String uri = "https://ddragon.leagueoflegends.com/api/versions.json";
        Set<String> allPatchesVersion = MAPPER.convertValue(MAPPER.readTree(new URI(uri).toURL()), new TypeReference<>() {});
        return allPatchesVersion.stream()
                .filter(version -> !version.contains("lol"))
                .filter(version -> !version.startsWith("0."))
                .filter(version -> isVersionAfterAnOther(getWithoutFixVersion(version), "9.13"))
                .collect(Collectors.toSet());
    }

    public Patch getPatch(PatchMetadata patchMetadata) throws IOException, URISyntaxException {
        Patch patch = new Patch(patchMetadata);
        log.info("Update patch {} for language {}", patch.getPatchId(), patch.getLanguage());
        String uri = String.format("https://raw.communitydragon.org/%s/cdragon/tft/%s.json", patch.getPatchId(), patch.getLanguage().toLowerCase());
        JsonNode data = MAPPER.readTree(new URI(uri).toURL());
        List<ItemNomenclature> itemNomenclatures = MAPPER.convertValue(data.get("items"), new TypeReference<>() {});
        if (isVersionAfterAnOther(patch.getPatchId(), "10.11")) {
            updateRecentPatchData(itemNomenclatures, patch, data.get("setData"));
        } else {
            updateOldPatchData(itemNomenclatures, patch, data.get("sets"));
        }
        addPatchQueues(patch);
        return patch;
    }

    private void updateOldPatchData(List<ItemNomenclature> itemNomenclatures, Patch patch, JsonNode data) {
        Map<Integer, JsonNode> dataMap = MAPPER.convertValue(data, new TypeReference<>() {});
        Map.Entry<Integer, JsonNode> mostRecentSet = dataMap.entrySet().stream()
                .max(Map.Entry.comparingByKey())
                .orElseThrow(() -> new NoSuchElementException("No entries found in the map"));
        patch.setSet(mostRecentSet.getKey());
        patch.setUnits(MAPPER.convertValue(mostRecentSet.getValue().get("champions"), new TypeReference<>() {}));
        modifyImageForOldPatches(patch);
        patch.setItems(itemNomenclatures);
    }

    private void updateRecentPatchData(List<ItemNomenclature> itemNomenclatures, Patch patch, JsonNode data) {
        JsonNode setData = findCorrectRecentSetDataNode(MAPPER.convertValue(data, new TypeReference<>() {}));

        patch.setSet(setData.get("number").asInt());
        patch.setUnits(MAPPER.convertValue(setData.get("champions"), new TypeReference<>() {}));
        patch.setTraits(MAPPER.convertValue(setData.get("traits"), new TypeReference<>() {}));
        if (isVersionAfterAnOther(patch.getPatchId(), "13.9")) {
            patch.setAugments(findItemNomenclature(setData.get("augments"), itemNomenclatures));
            patch.setItems(findItemNomenclature(setData.get("items"), itemNomenclatures));
        } else {
            patch.setItems(itemNomenclatures);
            modifyImageForOldPatches(patch);
        }
    }

    private List<ItemNomenclature> findItemNomenclature(JsonNode data, List<ItemNomenclature> itemNomenclatures) {
        return Optional.ofNullable(MAPPER.convertValue(data, new TypeReference<List<String>>() {}))
                .orElse(List.of())
                .stream()
                .map(id -> itemNomenclatures.stream()
                        .filter(item -> Objects.equals(item.getId(), id))
                        .findFirst()
                        .orElseThrow(() -> new NoSuchElementException("Not found: " + id)))
                .toList();
    }

    private JsonNode findCorrectRecentSetDataNode(List<JsonNode> nodes) {
        int higherSet = nodes.stream()
                .mapToInt(node -> node.get("number").asInt())
                .max()
                .orElseThrow(() -> new NoSuchElementException("No nodes available"));

        String[] prioritizedPatterns = {"TFTSet%d_Evolved", "TFTSet%d_Stage2", "TFT_Set%d_Stage2", "TFTSet%d", "TFT_Set%d"};

        for (String pattern : prioritizedPatterns) {
            String mutator = String.format(pattern, higherSet);
            Optional<JsonNode> node = nodes.stream()
                    .filter(n -> Objects.equals(n.get("mutator").asText(), mutator))
                    .findFirst();
            if (node.isPresent()) {
                return node.get();
            }
        }
        throw new NoSuchElementException(String.format("Data node is not found for set %d", higherSet));
    }

    private void modifyImageForOldPatches(Patch patch) {
        patch.getUnits().forEach(unit -> {
            if (unit.getImage() == null && unit.getOldImage() != null) {
                String regex = "ASSETS/UX/TFT/ChampionSplashes/([^/]+)\\.([^.]+)\\.dds";
                String replacement = "ASSETS/Characters/$1/HUD/$1_Square.$2.tex";
                unit.setImage(unit.getOldImage().replaceAll(regex, replacement));
            }
        });
    }

    private void addPatchQueues(Patch patch) throws IOException, URISyntaxException {
        String version = isVersionAfterAnOther(patch.getPatchId(), "13.13") ? patch.getPatchId() : "13.14";
        String queueUri = String.format("https://raw.communitydragon.org/%s/plugins/rcp-be-lol-game-data/global/%s/v1/queues.json", version, patch.getLanguage().toLowerCase());
        if (isVersionAfterAnOther(version, "14.12")) {
            patch.setQueues(MAPPER.convertValue(MAPPER.convertValue(MAPPER.readTree(new URI(queueUri).toURL()), new TypeReference<>() {}), new TypeReference<>() {}));
        } else {
            Map<String, QueueNomenclature> nomenclaturesMap = MAPPER.convertValue(MAPPER.readTree(new URI(queueUri).toURL()), new TypeReference<>() {});
            nomenclaturesMap.forEach((id, nomenclature) -> nomenclature.setId(id));
            patch.setQueues(nomenclaturesMap.values().stream().toList());
        }
    }

    public String getCurrentPatchVersion() throws IOException, URISyntaxException {
        String uri = "https://ddragon.leagueoflegends.com/realms/euw.json";
        return MAPPER.readTree(new URI(uri).toURL()).get("v").asText().replaceAll("^(\\d+\\.\\d+).*", "$1");
    }

    public static String getWithoutFixVersion(String version) {
        return version.substring(0, version.lastIndexOf('.'));
    }

    public static boolean isVersionAfterAnOther(String versionToCheck, String compareToVersion) {
        String[] v1 = versionToCheck.split("\\.");
        String[] v2 = compareToVersion.split("\\.");

        int majorDiff = Integer.parseInt(v1[0]) - Integer.parseInt(v2[0]);
        return majorDiff != 0 ? majorDiff > 0 : Integer.parseInt(v1[1]) > Integer.parseInt(v2[1]);
    }

}