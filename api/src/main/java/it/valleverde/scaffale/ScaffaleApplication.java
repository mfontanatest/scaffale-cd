package it.valleverde.scaffale;

import it.valleverde.closingdays.ClosingDays;
import java.time.Clock;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.context.annotation.Bean;

@SpringBootApplication
@ConfigurationPropertiesScan
public class ScaffaleApplication {

    public static void main(String[] args) {
        SpringApplication.run(ScaffaleApplication.class, args);
    }

    // I giorni di chiusura della biblioteca, dalla libreria del Comune.
    @Bean
    ClosingDays closingDays() {
        return ClosingDays.library();
    }

    // L'orologio da cui il servizio legge «oggi» e «adesso»: quello del sistema, e nei test uno
    // fermo, così i test non dipendono dal giorno in cui girano.
    @Bean
    Clock clock() {
        return Clock.systemDefaultZone();
    }
}
