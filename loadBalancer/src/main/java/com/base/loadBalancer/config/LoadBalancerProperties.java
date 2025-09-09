package com.base.loadBalancer.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.util.ArrayList;
import java.util.List;

/**
 * Binds properties with prefix "lb.*"
 * Example:
 *   lb.targets=http://localhost:8081,http://localhost:8082
 *   lb.retryAttempts=1
 */
@Component
@ConfigurationProperties(prefix = "lb")
public class LoadBalancerProperties {

    /**
     * Comma-separated list of backend base URIs (no trailing slash).
     * e.g. http://localhost:8081, http://localhost:8082
     */
    private List<URI> targets = new ArrayList<>();

    /**
     * How many extra attempts to try other instances on failure.
     * 0 = no retry, 1 = try one more, etc.
     */
    private int retryAttempts = 1;

    public List<URI> getTargets() {
        return targets;
    }
    public void setTargets(List<URI> targets) {
        this.targets = targets;
    }

    public int getRetryAttempts() {
        return retryAttempts;
    }
    public void setRetryAttempts(int retryAttempts) {
        this.retryAttempts = retryAttempts;
    }
}
