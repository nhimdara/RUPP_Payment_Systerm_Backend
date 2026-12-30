package com.rupp.payment.config;

import com.zaxxer.hikari.HikariDataSource;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;

import java.net.URI;
import java.net.URLDecoder;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.charset.StandardCharsets;

@Configuration
public class NeonDataSourceConfiguration {

    @Bean
    @ConditionalOnProperty(name = "spring.datasource.url")
    HikariDataSource neonAwareDataSource(Environment environment) {
        String configuredUrl = environment.getProperty("DATABASE_URL");
        if (configuredUrl == null || configuredUrl.isBlank()) {
            configuredUrl = readLocalNeonDatabaseUrl();
        }
        if (configuredUrl == null || configuredUrl.isBlank()) {
            configuredUrl = environment.getRequiredProperty("spring.datasource.url");
        }
        HikariDataSource dataSource = new HikariDataSource();

        if (configuredUrl.startsWith("postgresql://") || configuredUrl.startsWith("jdbc:postgresql://")) {
            String postgresUri = configuredUrl.startsWith("jdbc:")
                    ? configuredUrl.substring("jdbc:".length())
                    : configuredUrl;
            URI uri = URI.create(postgresUri);
            String username = null;
            String password = null;
            if (uri.getUserInfo() != null) {
                String[] credentials = uri.getUserInfo().split(":", 2);
                username = decodeCredential(credentials[0]);
                password = credentials.length > 1
                        ? decodeCredential(credentials[1])
                        : "";
            }

            String jdbcUrl = "jdbc:postgresql://" + uri.getHost()
                    + (uri.getPort() >= 0 ? ":" + uri.getPort() : "")
                    + uri.getRawPath()
                    + (uri.getRawQuery() == null ? "" : "?" + uri.getRawQuery());
            dataSource.setJdbcUrl(jdbcUrl);
            if (username != null) dataSource.setUsername(username);
            if (password != null) dataSource.setPassword(password);
        } else {
            dataSource.setJdbcUrl(configuredUrl);
            dataSource.setUsername(environment.getProperty("spring.datasource.username", "sa"));
            dataSource.setPassword(environment.getProperty("spring.datasource.password", ""));
        }

        return dataSource;
    }

    private String decodeCredential(String value) {
        return URLDecoder.decode(value.replace("+", "%2B"), StandardCharsets.UTF_8);
    }

    private String readLocalNeonDatabaseUrl() {
        Path envFile = Path.of(".env.local");
        if (!Files.isRegularFile(envFile)) return null;
        try {
            return Files.readAllLines(envFile).stream()
                    .filter(line -> line.startsWith("DATABASE_URL="))
                    .map(line -> line.substring("DATABASE_URL=".length()).trim())
                    .map(value -> value.length() >= 2 && value.startsWith("\"") && value.endsWith("\"")
                            ? value.substring(1, value.length() - 1)
                            : value)
                    .findFirst()
                    .orElse(null);
        } catch (IOException exception) {
            throw new IllegalStateException("Could not read local Neon environment file", exception);
        }
    }
}
