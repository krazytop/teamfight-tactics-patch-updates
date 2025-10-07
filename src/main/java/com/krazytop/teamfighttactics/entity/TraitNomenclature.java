package com.krazytop.teamfighttactics.entity;

import com.fasterxml.jackson.annotation.JsonAlias;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class TraitNomenclature {

    @JsonAlias("apiName")
    private String id;
    @JsonAlias("desc")
    private String description;
    private String name;
    @JsonAlias("icon")
    private String image;
    private List<EffectEntity> effects;

    @Data
    @Builder
    @AllArgsConstructor
    @NoArgsConstructor
    public static class EffectEntity {

        private Integer maxUnits;
        private Integer minUnits;
        private Integer style;
        private Map<String, Float> variables;
    }
}