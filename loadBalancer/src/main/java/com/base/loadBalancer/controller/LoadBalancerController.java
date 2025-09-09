package com.base.loadBalancer.controller;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.RestTemplate;

import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

@RestController
public class LoadBalancerController {

    private static final Logger log = LoggerFactory.getLogger(LoadBalancerController.class);

    private final RestTemplate restTemplate = new RestTemplate();

    // List of backend servers (you can later move this to application.properties)
    private final List<String> backends = List.of(
            "http://localhost:8081/api/hello",
            "http://localhost:8082/api/hello"
    );

    private final AtomicInteger index = new AtomicInteger(0);

    @GetMapping("/")
    public String forwardRequest() {
        int currentIndex = Math.abs(index.getAndIncrement() % backends.size());
        String backendUrl = backends.get(currentIndex);

        // Log which backend was chosen
        log.info("➡️ Forwarding request to backend: {}", backendUrl);

        return restTemplate.getForObject(backendUrl, String.class);
    }
}
