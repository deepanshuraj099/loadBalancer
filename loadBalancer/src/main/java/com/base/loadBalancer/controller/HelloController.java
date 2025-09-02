package com.base.loadBalancer.controller;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class HelloController {

    // This will be passed via command line or application.properties
    @Value("${INSTANCE_NAME:instance-unknown}")
    private String instanceName;

    // This dynamically tells you what port this instance is running on
    @LocalServerPort
    private int runningPort;

    @GetMapping("/api/hello")
    public String sayHello() {
        return "Hello from " + instanceName + " running on port " + runningPort;
    }
}