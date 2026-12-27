package io.github.erzhn.agrotrack;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class AgroTrackApplication {

    public static void main(String[] args) {
        SpringApplication.run(AgroTrackApplication.class, args);
    }
}
