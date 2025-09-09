package com.base.loadBalancer.controller;

import com.base.loadBalancer.config.LoadBalancerProperties;
import com.base.loadBalancer.service.TargetPool;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.RequestEntity;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.RestTemplate;

import java.net.URI;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * Reverse proxy that forwards /api/** to one of the backend targets (round-robin).
 * Enabled only when app.role=lb
 */
@RestController
@ConditionalOnProperty(name = "app.role", havingValue = "lb")
public class ProxyController {

    private final RestTemplate restTemplate;
    private final TargetPool pool;
    private final LoadBalancerProperties props;

    public ProxyController(RestTemplate restTemplate, TargetPool pool, LoadBalancerProperties props) {
        this.restTemplate = restTemplate;
        this.pool = pool;
        this.props = props;
    }

    @RequestMapping("/api/**")
    public ResponseEntity<byte[]> proxy(RequestEntity<byte[]> incoming, @RequestBody(required = false) byte[] body) {
        List<URI> candidates = pool.snapshotForRouting();
        int maxAttempts = Math.max(1, Math.min(candidates.size(), 1 + props.getRetryAttempts()));

        RuntimeException last = null;
        for (int attempt = 0; attempt < maxAttempts; attempt++) {
            URI targetBase = pool.next(candidates);
            URI forwardUri = buildTargetUri(targetBase, incoming.getUrl());

            try {
                RequestEntity<byte[]> forward = RequestEntity
                        .method(incoming.getMethod(), forwardUri)
                        .headers(sanitizeHeaders(incoming.getHeaders()))
                        .body(body);

                ResponseEntity<byte[]> resp = restTemplate.exchange(forward, byte[].class);
                return new ResponseEntity<>(resp.getBody(), sanitizeHeaders(resp.getHeaders()), resp.getStatusCode());
            } catch (RuntimeException ex) {
                last = ex;
            }
        }
        String msg = "All instances failed after " + maxAttempts + " attempt(s). Last error: " + (last != null ? last.getMessage() : "unknown");
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(msg.getBytes());
    }

    private static URI buildTargetUri(URI targetBase, URI incomingUrl) {
        // Preserve path & query exactly
        String path = incomingUrl.getRawPath();            // e.g. /api/hello
        String query = incomingUrl.getRawQuery();          // e.g. name=foo
        String full = targetBase.toString() + path + (query != null ? "?" + query : "");
        return URI.create(full);
    }

    private static HttpHeaders sanitizeHeaders(HttpHeaders original) {
        HttpHeaders headers = new HttpHeaders();
        headers.putAll(original);

        // Hop-by-hop headers must not be forwarded
        List<String> hopByHop = Arrays.asList(
                HttpHeaders.CONNECTION,
                HttpHeaders.EXPIRES,
                HttpHeaders.PROXY_AUTHENTICATE,
                HttpHeaders.PROXY_AUTHORIZATION,
                HttpHeaders.TE,
                HttpHeaders.TRAILER,
                HttpHeaders.TRANSFER_ENCODING,
                HttpHeaders.UPGRADE,
                HttpHeaders.HOST // host will be recomputed by client
        );
        hopByHop.forEach(headers::remove);

        // Strip 'connection' listed headers too
        List<String> connectionTokens = Optional.of(original.get(HttpHeaders.CONNECTION))
                .orElseGet(List::of)
                .stream()
                .flatMap(v -> Arrays.stream(v.split(",")))
                .map(String::trim)
                .map(String::toLowerCase)
                .toList();
        connectionTokens.forEach(headers::remove);

        return headers;
    }
}
