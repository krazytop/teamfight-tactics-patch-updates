package com.krazytop.teamfighttactics.batch.listener;

import com.krazytop.teamfighttactics.batch.model.PatchMetadata;
import com.krazytop.teamfighttactics.entity.Metadata;
import com.krazytop.teamfighttactics.entity.Patch;
import com.krazytop.teamfighttactics.repository.MetadataRepository;
import com.krazytop.teamfighttactics.repository.PatchRepository;
import com.krazytop.teamfighttactics.service.PatchService;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.batch.core.BatchStatus;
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
        if (jobExecution.getStatus().equals(BatchStatus.COMPLETED) && !Objects.requireNonNull(newPatchesMetadata).isEmpty()) {
            Metadata metadata = metadataRepository.findMetadata().orElse(new Metadata());
            try {
                metadata.setCurrentPatch(patchService.getCurrentPatchVersion());
                metadata.setCurrentSet(patchRepository.findLatestPatch().getSet());
            } catch (IOException | URISyntaxException e) {
                log.warn("'Current versions on live' API is unavailable");
                Patch latestPatch = patchRepository.findLatestPatch();
                metadata.setCurrentPatch(latestPatch.getPatchId());
                metadata.setCurrentSet(latestPatch.getSet());
            } finally {
                log.info("Metadata updated with current patch {} and set {}", metadata.getCurrentPatch(), metadata.getCurrentSet());
            }
            metadataRepository.save(metadata);
        }
    }
}