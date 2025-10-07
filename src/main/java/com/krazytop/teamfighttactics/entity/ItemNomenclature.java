package com.krazytop.teamfighttactics.entity;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;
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
@JsonPropertyOrder({"apiName", "id"})
@JsonIgnoreProperties(ignoreUnknown = true)
public class ItemNomenclature {

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private String id;
    private String name;
    @JsonAlias("icon")
    private String image;
    @JsonAlias("desc")
    private String description;
    @JsonAlias("effects")
    private Map<String, Float> variables;
    private List<String> composition;

    @JsonProperty("apiName")
    private void unpackId(String id) {
        this.id = id;
    }

    @JsonProperty("id")
    private void unpackOldId(String id) {
        if (this.id == null) this.id = id;
    }

    @JsonProperty("from")
    private void unpackOldComposition(List<String> composition) {
        if (composition != null)  this.composition = composition;
    }
}
