package com.krazytop.teamfighttactics.patch.step;

import com.krazytop.teamfighttactics.batch.step.PatchItemWriter;
import com.krazytop.teamfighttactics.entity.Metadata;
import com.krazytop.teamfighttactics.entity.Patch;
import com.krazytop.teamfighttactics.repository.MetadataRepository;
import com.krazytop.teamfighttactics.repository.PatchRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.batch.item.Chunk;

import java.util.HashSet;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PatchItemWriterTest {

    @InjectMocks
    private PatchItemWriter writer;

    @Mock
    private PatchRepository patchRepository;
    @Mock
    private MetadataRepository metadataRepository;

    @Test
    void write() {
        Patch patch1 = Patch.builder().patchId("14.1").build();
        Patch patch2 = Patch.builder().patchId("14.2").build();

        Metadata metadata = Metadata.builder().allPatches(new HashSet<>()).build();

        when(metadataRepository.findMetadata()).thenReturn(Optional.of(metadata));

        Chunk<Patch> chunk = new Chunk<>(List.of(patch1, patch2));

        writer.write(chunk);

        verify(patchRepository).saveAll(chunk);
        verify(metadataRepository).findMetadata();

        assertThat(metadata.getAllPatches()).containsExactlyInAnyOrder("14.2", "14.1");
        verify(metadataRepository).save(metadata);
    }

}
