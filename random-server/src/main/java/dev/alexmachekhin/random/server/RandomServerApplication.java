package dev.alexmachekhin.random.server;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

@SpringBootApplication
@EnableConfigurationProperties(RandomProperties.class)
public class RandomServerApplication {

    public static void main(String[] args) {
        SpringApplication.run(RandomServerApplication.class, args);
    }
}
