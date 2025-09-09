package com.base.loadBalancer.service;

import com.base.loadBalancer.config.LoadBalancerProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

import java.net.URI;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Periodically checks /actuator/health on each instance.
 * Healthy if status == "UP".
 */
@Service
public class HealthMonitor {

    private static final Logger log = LoggerFactory.getLogger(HealthMonitor.class);

    private final RestTemplate restTemplate;
    private final LoadBalancerProperties props;
    private final TargetPool pool;

    public HealthMonitor(RestTemplate restTemplate, LoadBalancerProperties props, TargetPool pool) {
        this.restTemplate = restTemplate;
        this.props = props;
        this.pool = pool;
    }

    @Scheduled(initialDelay = 1000, fixedRate = 5000)
    public void probe() {
        List<URI> healthy = new ArrayList<>();
        for (URI base : props.getTargets()) {
            try {
                @SuppressWarnings("unchecked")
                Map<String, Object> body = restTemplate.getForObject(base.resolve("/actuator/health"), Map.class);
                // Body usually looks like: { "status": "UP", ... }
                String status = body != null ? String.valueOf(body.get("status")) : null;
                boolean up = "UP".equalsIgnoreCase(status);
                if (up) healthy.add(base);
                log.debug("Health {} -> {}", base, up ? "UP" : "DOWN");
            } catch (RestClientException ex) {
                log.debug("Health {} -> DOWN ({})", base, ex.getMessage());
            }
        }
        pool.setHealthyTargets(healthy);
    }
}
