package it.tesi.nis2.validation;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * La matrice dei campi obbligatori riportata in relazione deve coincidere
 * con quella generata dal codice.
 *
 * <p>Per rigenerare il file dopo una modifica al catalogo:
 * {@code mvn test -Dtest=RequiredFieldMatrixTest -Dmatrix.update=true}
 */
@DisplayName("Matrice dei campi obbligatori")
class RequiredFieldMatrixTest {

    private static final Path MATRIX_FILE = Path.of("docs", "matrice-campi-obbligatori.md");

    @Test
    @DisplayName("Il file in docs/ coincide con la matrice generata dal catalogo")
    void documentedMatrixMatchesGeneratedMatrix() throws Exception {

        String generated = RequiredFieldMatrix.toMarkdown();

        if (Boolean.getBoolean("matrix.update") || !Files.exists(MATRIX_FILE)) {
            Files.createDirectories(MATRIX_FILE.getParent());
            Files.writeString(MATRIX_FILE, generated, StandardCharsets.UTF_8);
        }

        assertThat(Files.readString(MATRIX_FILE, StandardCharsets.UTF_8))
            .as("docs/matrice-campi-obbligatori.md non è allineata al codice: "
                + "rigenerarla con -Dmatrix.update=true")
            .isEqualTo(generated);
    }

    @Test
    @DisplayName("Ogni adempimento ha almeno un campo obbligatorio e i campi riusati sono coerenti")
    void catalogIsConsistent() {

        for (var type : it.tesi.nis2.entity.ObligationType.values()) {
            assertThat(ObligationField.applicableTo(type))
                .anyMatch(f -> f.requirementFor(type) == Requirement.REQUIRED);
        }

        // Un campo obbligatorio in un adempimento resta almeno previsto in quelli successivi
        for (ObligationField f : ObligationField.values()) {
            if (f.requirementFor(it.tesi.nis2.entity.ObligationType.PRE_NOTIFICATION) == Requirement.REQUIRED) {
                assertThat(f.isApplicableTo(it.tesi.nis2.entity.ObligationType.NOTIFICATION_72H)).isTrue();
                assertThat(f.isApplicableTo(it.tesi.nis2.entity.ObligationType.FINAL_REPORT)).isTrue();
            }
        }
    }
}
