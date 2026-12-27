package it.tesi.nis2.api;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import javax.sql.DataSource;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/**
 * Coerenza fra documentazione e DDL effettivo (applicato da Flyway).
 *
 * <ul>
 *   <li>Le entità e gli attributi di {@code docs/er-diagram.md} coincidono con
 *       tabelle e colonne del database;</li>
 *   <li>{@code docs/data-dictionary.md} è generato dai metadati del database
 *       (tipi, vincoli, commenti della migrazione V4) e deve essere aggiornato.
 *       Rigenerarlo con {@code mvn test -Dtest=SchemaDocumentationTest -Ddictionary.update=true}.</li>
 * </ul>
 */
@DisplayName("Documentazione dello schema: ER e data dictionary")
class SchemaDocumentationTest extends ApiTestSupport {

    private static final Path ER_FILE = Path.of("docs", "er-diagram.md");
    private static final Path DICTIONARY_FILE = Path.of("docs", "data-dictionary.md");
    private static final String SCHEMA = "public";

    @Autowired
    private DataSource dataSource;

    record Column(String name, String type, boolean nullable, String key, String comment) {}

    record Table(String name, String comment, List<Column> columns) {}

    @Test
    @DisplayName("Le entità del diagramma ER corrispondono alle tabelle del DDL")
    void erDiagramMatchesSchema() throws Exception {

        Map<String, Table> schema = readSchema();
        Map<String, Set<String>> er = parseErDiagram(Files.readString(ER_FILE, StandardCharsets.UTF_8));

        assertThat(er.keySet())
            .as("entità del diagramma ER vs tabelle del database")
            .containsExactlyInAnyOrderElementsOf(schema.keySet());

        schema.forEach((table, definition) -> assertThat(er.get(table))
            .as("attributi dell'entità " + table)
            .containsExactlyInAnyOrderElementsOf(
                definition.columns().stream().map(Column::name).toList()));
    }

    @Test
    @DisplayName("Il data dictionary in docs/ coincide con quello generato dal database")
    void dataDictionaryIsUpToDate() throws Exception {

        String generated = toMarkdown(readSchema());

        if (Boolean.getBoolean("dictionary.update") || !Files.exists(DICTIONARY_FILE)) {
            Files.writeString(DICTIONARY_FILE, generated, StandardCharsets.UTF_8);
        }

        assertThat(Files.readString(DICTIONARY_FILE, StandardCharsets.UTF_8))
            .as("docs/data-dictionary.md non è allineato al DDL: rigenerarlo con -Ddictionary.update=true")
            .isEqualTo(generated);
    }

    @Test
    @DisplayName("Ogni tabella e colonna ha una descrizione")
    void everyColumnIsDocumented() throws Exception {

        readSchema().values().forEach(table -> {
            assertThat(table.comment()).as("commento tabella " + table.name()).isNotBlank();
            table.columns().forEach(c -> assertThat(c.comment())
                .as("commento colonna " + table.name() + "." + c.name()).isNotBlank());
        });
    }

    // -----------------------------------------------------------------------

    private Map<String, Table> readSchema() throws Exception {

        Map<String, Table> tables = new TreeMap<>();

        try (Connection connection = dataSource.getConnection()) {

            DatabaseMetaData meta = connection.getMetaData();

            try (ResultSet rs = meta.getTables(null, SCHEMA, "%", new String[] {"TABLE", "BASE TABLE"})) {
                while (rs.next()) {
                    String name = rs.getString("TABLE_NAME");
                    if (!name.equals("flyway_schema_history")) {
                        tables.put(name, new Table(name, rs.getString("REMARKS"), new ArrayList<>()));
                    }
                }
            }

            for (Table table : tables.values()) {

                Set<String> primaryKeys = new HashSet<>();
                try (ResultSet rs = meta.getPrimaryKeys(null, SCHEMA, table.name())) {
                    while (rs.next()) primaryKeys.add(rs.getString("COLUMN_NAME"));
                }

                Map<String, String> foreignKeys = new LinkedHashMap<>();
                try (ResultSet rs = meta.getImportedKeys(null, SCHEMA, table.name())) {
                    while (rs.next()) {
                        foreignKeys.put(rs.getString("FKCOLUMN_NAME"), rs.getString("PKTABLE_NAME"));
                    }
                }

                try (ResultSet rs = meta.getColumns(null, SCHEMA, table.name(), "%")) {
                    while (rs.next()) {
                        String column = rs.getString("COLUMN_NAME");
                        String key = primaryKeys.contains(column) ? "PK"
                            : foreignKeys.containsKey(column) ? "FK → " + foreignKeys.get(column) : "";
                        table.columns().add(new Column(
                            column,
                            normalizeType(rs.getString("TYPE_NAME"), rs.getInt("COLUMN_SIZE")),
                            "YES".equals(rs.getString("IS_NULLABLE")),
                            key,
                            rs.getString("REMARKS")));
                    }
                }
            }
        }

        return tables;
    }

    /** Nomi di tipo uniformi (stile PostgreSQL) indipendenti dal DBMS dei test. */
    private static String normalizeType(String type, int size) {
        return switch (type.toUpperCase()) {
            case "CHARACTER VARYING", "VARCHAR" ->
                // TEXT in H2 (modalità PostgreSQL) è un VARCHAR di dimensione massima
                size >= 1_000_000_000 ? "text" : "varchar(" + size + ")";
            case "CHARACTER LARGE OBJECT", "CLOB", "TEXT" -> "text";
            case "TIMESTAMP WITH TIME ZONE", "TIMESTAMPTZ" -> "timestamptz";
            case "TIMESTAMP" -> "timestamp";
            case "INTEGER", "INT4" -> "integer";
            case "BOOLEAN", "BOOL" -> "boolean";
            default -> type.toLowerCase();
        };
    }

    private static Map<String, Set<String>> parseErDiagram(String markdown) {

        Map<String, Set<String>> entities = new TreeMap<>();
        Pattern entity = Pattern.compile("^\\s+(\\w+)\\s*\\{\\s*$");
        Pattern attribute = Pattern.compile("^\\s+\\w+\\s+(\\w+)(\\s+(PK|FK|UK))*\\s*(\"[^\"]*\")?\\s*$");

        String current = null;

        for (String line : markdown.split("\\R")) {

            Matcher m = entity.matcher(line);

            if (current == null && m.matches()) {
                current = m.group(1);
                entities.put(current, new HashSet<>());
            } else if (current != null && line.trim().equals("}")) {
                current = null;
            } else if (current != null) {
                Matcher a = attribute.matcher(line);
                if (a.matches()) {
                    entities.get(current).add(a.group(1));
                }
            }
        }

        return entities;
    }

    private static String toMarkdown(Map<String, Table> tables) {

        StringBuilder md = new StringBuilder();

        md.append("# Data dictionary\n\n");
        md.append("> Generato dai metadati del database dopo l'applicazione delle migrazioni Flyway\n");
        md.append("> (`SchemaDocumentationTest`): non modificare a mano. Le descrizioni provengono\n");
        md.append("> dai commenti SQL delle migrazioni `V4__comments.sql`, `V5__soglie_percentuali.sql`, `V6__laboratorio_analisi.sql`, `V7__incident_changes.sql` e `V9__incident_cyber_tags.sql`.\n\n");
        md.append("Tabelle: ").append(tables.size()).append("\n\n");

        for (Table table : tables.values()) {

            md.append("## `").append(table.name()).append("`\n\n");
            md.append(table.comment()).append("\n\n");
            md.append("| Colonna | Tipo | Null | Chiave | Descrizione |\n");
            md.append("|---|---|:-:|---|---|\n");

            for (Column c : table.columns()) {
                md.append("| `").append(c.name()).append("` | ")
                  .append(c.type()).append(" | ")
                  .append(c.nullable() ? "sì" : "no").append(" | ")
                  .append(c.key()).append(" | ")
                  .append(c.comment() == null ? "" : c.comment()).append(" |\n");
            }

            md.append("\n");
        }

        return md.toString();
    }
}
