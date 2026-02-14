package dev.alexmachekhin.random.server;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.random")
public record RandomProperties(int defaultMin, int defaultMax) {
}
