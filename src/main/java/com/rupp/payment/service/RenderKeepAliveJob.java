package com.rupp.payment.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

/**
 * Periodically pings the public Render URL so the free-tier instance stays awake
 * even when external cron services experience delays or the developer's PC is off.
 * Only active when RENDER_EXTERNAL_URL (auto-injected by Render) or app.keepalive.url is set.
 */
@Component
public class RenderKeepAliveJob {

    private static final Logger log = LoggerFactory.getLogger(RenderKeepAliveJob.class);

    private final String externalUrl;
    private final HttpClient httpClient;

    public RenderKeepAliveJob(
            @Value("${app.keepalive.url:${RENDER_EXTERNAL_URL:}}") String externalUrl
    ) {
        this.externalUrl = externalUrl == null ? "" : externalUrl.trim();
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(15))
                .build();
    }

    @Scheduled(fixedRateString = "${app.keepalive.interval-ms:600000}", initialDelay = 60000)
    public void pingSelf() {
        if (externalUrl.isEmpty()) {
            return;
        }
        String target = (externalUrl.endsWith("/") ? externalUrl.substring(0, externalUrl.length() - 1) : externalUrl) + "/health";
        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(target))
                    .timeout(Duration.ofSeconds(20))
                    .GET()
                    .build();
            HttpResponse<Void> response = httpClient.send(request, HttpResponse.BodyHandlers.discarding());
            log.debug("Keep-alive ping {} -> HTTP {}", target, response.statusCode());
        } catch (Exception ex) {
            log.warn("Keep-alive ping {} failed: {}", target, ex.getMessage());
        }
    }
}
