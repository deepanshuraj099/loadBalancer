package com.base.loadBalancer.controller;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Simple backend endpoint that the LB will call.
 * Enabled only when app.role=backend
 */
@RestController
@ConditionalOnProperty(name = "app.role", havingValue = "backend")
public class HelloController {

    @GetMapping("/api/hello")
    public String hello() {
        // We avoid injecting server.port directly; it can be empty if not set.
        // Keep message simple and robust.
        return "Hello from backend instance";
    }
}