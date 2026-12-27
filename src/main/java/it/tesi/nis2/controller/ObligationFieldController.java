package it.tesi.nis2.controller;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import it.tesi.nis2.validation.RequiredFieldMatrix;

/** Espone la matrice campo/adempimento generata dal catalogo dei campi. */
@RestController
@RequestMapping("/api/obligation-fields")
public class ObligationFieldController {

    /**
     * GET /api/obligation-fields/matrix - matrice in formato JSON, mostrata dall'interfaccia.
     */
    @GetMapping("/matrix")
    public List<RequiredFieldMatrix.Row> matrix() {
        return RequiredFieldMatrix.rows();
    }

    /**
     * GET /api/obligation-fields/matrix.md - stessa matrice in Markdown, identica a quella in docs/.
     */
    @GetMapping(value = "/matrix.md", produces = "text/markdown;charset=UTF-8")
    public String matrixMarkdown() {
        return RequiredFieldMatrix.toMarkdown();
    }
}
