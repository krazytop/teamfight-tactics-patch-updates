package com.krazytop.teamfighttactics.entity;

import com.krazytop.teamfighttactics.batch.model.PatchMetadata;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Transient;
import org.springframework.data.mongodb.core.mapping.Document;

import java.util.List;

import static com.krazytop.teamfighttactics.service.PatchService.getWithoutFixVersion;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@Document(collection = "Patch")
public class Patch {

    public Patch(PatchMetadata patchMetadata) {
        this.fullPatchId = patchMetadata.getVersion();
        this.patchId = getWithoutFixVersion(fullPatchId);
        this.language = patchMetadata.getLanguage();
        this.id = patchId + "_" + language;
    }

    private String id;
    private String patchId;
    private String language;
    private Integer set;
    @Transient
    private String fullPatchId;
    private List<UnitNomenclature> units;
    private List<TraitNomenclature> traits;
    private List<ItemNomenclature> items;
    private List<ItemNomenclature> augments;
    private List<QueueNomenclature> queues;
}
