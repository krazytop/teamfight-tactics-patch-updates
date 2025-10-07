package com.krazytop.teamfighttactics.batch.step;

import com.krazytop.teamfighttactics.batch.model.PatchMetadata;
import com.krazytop.teamfighttactics.entity.Patch;
import com.krazytop.teamfighttactics.service.PatchService;
import lombok.AllArgsConstructor;
import org.springframework.batch.item.ItemProcessor;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.net.URISyntaxException;

@AllArgsConstructor
@Component
public class PatchItemProcessor  implements ItemProcessor<PatchMetadata, Patch> {

    private final PatchService patchService;

    @Override
    public Patch process(PatchMetadata patchMetadata) throws IOException, URISyntaxException {
        return patchService.getPatch(patchMetadata);
    }

}
