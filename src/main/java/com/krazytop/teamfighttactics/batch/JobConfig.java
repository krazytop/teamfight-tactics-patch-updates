package com.krazytop.teamfighttactics.batch;

import com.krazytop.teamfighttactics.batch.listener.PatchJobListener;
import com.krazytop.teamfighttactics.batch.model.PatchMetadata;
import com.krazytop.teamfighttactics.batch.step.FilterPatchesVersionTasklet;
import com.krazytop.teamfighttactics.batch.step.PatchItemProcessor;
import com.krazytop.teamfighttactics.batch.step.PatchItemReader;
import com.krazytop.teamfighttactics.batch.step.PatchItemWriter;
import com.krazytop.teamfighttactics.entity.Patch;
import org.springframework.batch.core.Job;
import org.springframework.batch.core.Step;
import org.springframework.batch.core.job.builder.JobBuilder;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.batch.core.step.builder.StepBuilder;
import org.springframework.batch.core.step.tasklet.TaskletStep;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.mongodb.MongoTransactionManager;

import java.io.FileNotFoundException;

import static com.krazytop.teamfighttactics.service.PatchService.SUPPORTED_LANGUAGES;

@Configuration
public class JobConfig {

    private static final int CHUNK_SIZE = SUPPORTED_LANGUAGES.size();

    @Bean
    public Step updatePatchesStep(JobRepository jobRepository, MongoTransactionManager mongoTransactionManager, PatchItemReader patchItemReader, PatchItemProcessor patchItemProcessor, PatchItemWriter patchItemWriter) {
        return new StepBuilder("updatePatchesStep", jobRepository)
                .<PatchMetadata, Patch>chunk(CHUNK_SIZE, mongoTransactionManager)
                .reader(patchItemReader)
                .processor(patchItemProcessor)
                .writer(patchItemWriter)
                .faultTolerant()
                .skip(FileNotFoundException.class)
                .skipLimit(1)
                .build();
    }

    @Bean
    public TaskletStep filterPatchesVersionTaskletStep(JobRepository jobRepository, MongoTransactionManager mongoTransactionManager, FilterPatchesVersionTasklet filterPatchesVersionTasklet) {
        return new StepBuilder("filterPatchesVersionTasklet", jobRepository)
                .tasklet(filterPatchesVersionTasklet, mongoTransactionManager)
                .build();
    }

    @Bean
    public Job job(JobRepository jobRepository, PatchJobListener patchJobListener, TaskletStep filterPatchesVersionTaskletStep, Step updatePatchesStep) {
        return new JobBuilder("checkAndUpdatePatchesJob", jobRepository)
                .listener(patchJobListener)
                .start(filterPatchesVersionTaskletStep)
                .next(updatePatchesStep)
                .build();
    }

}