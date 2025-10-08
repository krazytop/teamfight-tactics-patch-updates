package com.krazytop.teamfighttactics.batch.listener;

import com.krazytop.teamfighttactics.batch.model.PatchMetadata;
import com.krazytop.teamfighttactics.entity.Metadata;
import com.krazytop.teamfighttactics.repository.MetadataRepository;
import com.krazytop.teamfighttactics.repository.PatchRepository;
import com.krazytop.teamfighttactics.service.PatchService;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.batch.core.JobExecution;
import org.springframework.batch.core.JobExecutionListener;
import org.springframework.batch.item.ExecutionContext;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.net.URISyntaxException;
import java.util.List;
import java.util.Objects;

@Slf4j
@AllArgsConstructor
@Component
public class PatchJobListener implements JobExecutionListener {

    private final MetadataRepository metadataRepository;
    private final PatchRepository patchRepository;
    private final PatchService patchService;

    @Override
    public void afterJob(JobExecution jobExecution) {
        ExecutionContext jobContext = jobExecution.getExecutionContext();
        List<PatchMetadata> newPatchesMetadata = (List<PatchMetadata>) jobContext.get("newPatchesMetadata");
        if (!Objects.requireNonNull(newPatchesMetadata).isEmpty()) {
            Metadata metadata = metadataRepository.findMetadata().orElse(new Metadata());
            try {//TODO trouver un moyen d'avoir le set courant
                String currentPatchVersion = patchService.getCurrentPatchVersion();
                metadata.setCurrentPatch(currentPatchVersion);
                metadata.setCurrentSet(patchRepository.findLatestPatch().getSet());
                metadataRepository.save(metadata);
                log.info("Metadata updated with current patch {} and set {}", metadata.getCurrentPatch(), metadata.getCurrentSet());
            } catch (IOException | URISyntaxException e) {
                log.error("'Current versions on live' API is unavailable");
            }
        }
    }
}