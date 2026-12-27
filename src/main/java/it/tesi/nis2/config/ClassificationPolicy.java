package it.tesi.nis2.config;

import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.stereotype.Component;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

/**
 * Tassonomie ammesse per la classificazione degli incidenti e descrizioni
 * brevi delle voci.
 *
 * <p>Tutte le tassonomie restano caricate come dati (versioni, conteggi,
 * discrepanze); la proprietà {@code nis2.classification.taxonomies} decide
 * quali si possono usare per classificare. Cambiarla non richiede modifiche
 * al codice né al database.
 *
 * <p>Le descrizioni brevi stanno in {@code taxonomies/summaries/*.json},
 * separate dai file ufficiali, che restano identici alla fonte (SHA-256).
 */
@Component
public class ClassificationPolicy {

    private static final Logger log = LoggerFactory.getLogger(ClassificationPolicy.class);

    private final Set<String> allowed;
    private final Map<String, Map<String, String>> summaries = new HashMap<>();

    public ClassificationPolicy(
            @Value("${nis2.classification.taxonomies}") List<String> allowed,
            ObjectMapper objectMapper) throws IOException {

        this.allowed = new LinkedHashSet<>();
        allowed.stream().map(String::trim).filter(s -> !s.isEmpty()).forEach(this.allowed::add);

        Resource[] files = new PathMatchingResourcePatternResolver()
            .getResources("classpath*:taxonomies/summaries/*.json");
        for (Resource file : files) {
            try (InputStream in = file.getInputStream()) {
                JsonNode root = objectMapper.readTree(in);
                Map<String, String> map = new HashMap<>();
                root.path("summaries").properties()
                    .forEach(e -> map.put(e.getKey(), e.getValue().asString()));
                summaries.put(root.path("taxonomyId").asString(), map);
            }
        }
        log.info("Tassonomie ammesse per la classificazione: {}", this.allowed);
    }

    /**
     * Indica se la tassonomia può essere usata per classificare un incidente.
     */
    public boolean isAllowed(String taxonomyId) {
        return allowed.contains(taxonomyId);
    }

    /**
     * Elenco delle tassonomie ammesse, usato nei messaggi di errore.
     */
    public Set<String> allowedTaxonomies() {
        return Set.copyOf(allowed);
    }

    /** Descrizione breve (non ufficiale) della voce, se disponibile. */
    public String summary(String taxonomyId, String entryCode) {
        return summaries.getOrDefault(taxonomyId, Map.of()).get(entryCode);
    }
}
