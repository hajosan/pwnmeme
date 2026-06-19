package de.hsa;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class MemeApp {

    public static void main(String[] args) {
        // FIX (SCA / Log4Shell, Folie 163/168): Die zuvor hier gesetzten System-Properties
        // (trustURLCodebase=true, formatMsgNoLookups=false) reaktivierten die Log4Shell-JNDI-Lookups
        // und wurden entfernt. Logging laeuft jetzt ueber Logback (kein verwundbares log4j mehr).
        SpringApplication.run(MemeApp.class, args);
    }
}
