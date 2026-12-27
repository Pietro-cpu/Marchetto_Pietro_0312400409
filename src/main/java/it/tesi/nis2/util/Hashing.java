package it.tesi.nis2.util;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

/**
 * Calcolo dell'impronta SHA-256, usata per rendere verificabile l'integrità dei documenti
 * trasmessi e dei file di tassonomia importati. Se anche un solo carattere cambia, l'impronta
 * cambia completamente.
 */
public final class Hashing {

    /**
     * Classe di sole funzioni statiche: non va istanziata.
     */
    private Hashing() {
    }

    /**
     * Impronta SHA-256 di un testo (codificato in UTF-8), in esadecimale minuscolo (64 caratteri).
     */
    public static String sha256(String content) {
        return sha256(content.getBytes(StandardCharsets.UTF_8));
    }

    /**
     * Impronta SHA-256 di una sequenza di byte, in esadecimale minuscolo (64 caratteri).
     */
    public static String sha256(byte[] content) {
        try {
            return HexFormat.of().formatHex(
                MessageDigest.getInstance("SHA-256").digest(content));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 non disponibile", e);
        }
    }
}
