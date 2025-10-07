package com.krazytop.teamfighttactics.batch.step;

import com.krazytop.teamfighttactics.entity.Metadata;
import com.krazytop.teamfighttactics.entity.Patch;
import com.krazytop.teamfighttactics.repository.MetadataRepository;
import com.krazytop.teamfighttactics.repository.PatchRepository;
import lombok.AllArgsConstructor;
import org.springframework.batch.item.Chunk;
import org.springframework.batch.item.ItemWriter;
import org.springframework.stereotype.Component;

import java.util.stream.Collectors;

@AllArgsConstructor
@Component
public class PatchItemWriter implements ItemWriter<Patch> {

    private final PatchRepository patchRepository;
    private final MetadataRepository metadataRepository;

    @Override
    public void write(Chunk<? extends Patch> newPatches) {
        patchRepository.saveAll(newPatches);
        Metadata metadata = metadataRepository.findMetadata().orElse(new Metadata());
        metadata.getAllPatches().addAll(newPatches.getItems().stream().map(Patch::getPatchId).collect(Collectors.toSet()));
        metadata.sortPatches();
        metadataRepository.save(metadata);
    }

}
