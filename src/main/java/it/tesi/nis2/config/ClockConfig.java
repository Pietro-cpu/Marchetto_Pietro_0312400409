package it.tesi.nis2.config;

import java.time.Clock;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Orologio dell'applicazione. Iniettarlo nei servizi che calcolano termini
 * (24h, 72h, 1 mese) li rende verificabili nei test con un orologio fisso.
 */
@Configuration
public class ClockConfig {

    /**
     * Orologio di sistema usato in produzione; i test possono sostituirlo con un orologio fisso.
     */
    @Bean
    public Clock clock() {
        return Clock.systemDefaultZone();
    }
}
