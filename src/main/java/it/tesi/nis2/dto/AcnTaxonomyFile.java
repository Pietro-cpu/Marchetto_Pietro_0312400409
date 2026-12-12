
package it.tesi.nis2.dto;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record AcnTaxonomyFile(
    String namespace,
    String description,
    Integer version,
    List<PredicateGroup> predicates,
    List<ValueGroup> values
) {
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record PredicateGroup(
        String value,
        String expanded,
        String uuid
    ) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record ValueGroup(
        String predicate,
        List<Entry> entry
    ) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Entry(
        String value,
        String expanded,
        String description,
        String colour,
        String uuid
    ) {}
}
