package com.krazytop.teamfighttactics.patch.listener;

import com.krazytop.teamfighttactics.batch.listener.PatchJobListener;
import com.krazytop.teamfighttactics.batch.model.PatchMetadata;
import com.krazytop.teamfighttactics.entity.Metadata;
import com.krazytop.teamfighttactics.entity.Patch;
import com.krazytop.teamfighttactics.repository.MetadataRepository;
import com.krazytop.teamfighttactics.repository.PatchRepository;
import com.krazytop.teamfighttactics.service.PatchService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.batch.core.BatchStatus;
import org.springframework.batch.core.JobExecution;
import org.springframework.batch.item.ExecutionContext;

import java.io.IOException;
import java.net.URISyntaxException;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PatchJobListenerTest {

    @InjectMocks
    private PatchJobListener patchJobListener;

    @Mock
    private MetadataRepository metadataRepository;
    @Mock
    private PatchRepository patchRepository;
    @Mock
    private PatchService patchService;
    @Mock
    private JobExecution jobExecution;
    @Mock
    private ExecutionContext executionContext;
    @Mock
    private PatchMetadata newPatchMetadata;

    @Test
    void afterJob_NewPatches() throws IOException, URISyntaxException {
        Patch latestPatch = Patch.builder().patchId("15.1").set(15).build();

        when(jobExecution.getExecutionContext()).thenReturn(executionContext);
        when(executionContext.get("newPatchesMetadata")).thenReturn(List.of(newPatchMetadata));
        when(jobExecution.getStatus()).thenReturn(BatchStatus.COMPLETED);
        when(patchService.getCurrentPatchVersion()).thenReturn("15.1");
        when(patchRepository.findLatestPatch()).thenReturn(latestPatch);

        patchJobListener.afterJob(jobExecution);

        ArgumentCaptor<Metadata> captor = ArgumentCaptor.forClass(Metadata.class);
        verify(metadataRepository).save(captor.capture());

        Metadata savedMetadata = captor.getValue();
        assertThat(savedMetadata.getCurrentPatch()).isEqualTo("15.1");
        assertThat(savedMetadata.getCurrentSet()).isEqualTo(15);
    }

    @Test
    void afterJob_Exception() throws IOException, URISyntaxException {
        Patch latestPatch = Patch.builder().patchId("15.1").set(15).build();

        when(jobExecution.getExecutionContext()).thenReturn(executionContext);
        when(executionContext.get("newPatchesMetadata")).thenReturn(List.of(newPatchMetadata));
        when(jobExecution.getStatus()).thenReturn(BatchStatus.COMPLETED);
        when(patchService.getCurrentPatchVersion()).thenThrow(new IOException());
        when(patchRepository.findLatestPatch()).thenReturn(latestPatch);

        patchJobListener.afterJob(jobExecution);

        ArgumentCaptor<Metadata> captor = ArgumentCaptor.forClass(Metadata.class);
        verify(metadataRepository).save(captor.capture());

        Metadata savedMetadata = captor.getValue();
        assertThat(savedMetadata.getCurrentPatch()).isEqualTo("15.1");
        assertThat(savedMetadata.getCurrentSet()).isEqualTo(15);
    }

    @Test
    void afterJob_NotCompleted() {
        when(jobExecution.getExecutionContext()).thenReturn(executionContext);
        when(jobExecution.getStatus()).thenReturn(BatchStatus.FAILED);

        patchJobListener.afterJob(jobExecution);

        verifyNoInteractions(metadataRepository);
        verifyNoInteractions(patchRepository);
        verifyNoInteractions(patchService);
    }

    @Test
    void afterJob_NoNewPatches() {
        when(jobExecution.getExecutionContext()).thenReturn(executionContext);
        when(executionContext.get("newPatchesMetadata")).thenReturn(List.of());
        when(jobExecution.getStatus()).thenReturn(BatchStatus.COMPLETED);

        patchJobListener.afterJob(jobExecution);

        verifyNoInteractions(metadataRepository);
        verifyNoInteractions(patchRepository);
        verifyNoInteractions(patchService);
    }
}
