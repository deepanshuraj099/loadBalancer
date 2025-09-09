package com.base.loadBalancer.service;

import com.base.loadBalancer.config.LoadBalancerProperties;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Keeps a rotating pointer across currently "healthy" targets.
 * If none are healthy, falls back to all configured targets.
 */
@Service
public class TargetPool {
    private final LoadBalancerProperties props;
    private final AtomicInteger cursor = new AtomicInteger(0);

    // updated by HealthMonitor; thread-safe list for reads
    private final CopyOnWriteArrayList<URI> healthyTargets = new CopyOnWriteArrayList<>();

    public TargetPool(LoadBalancerProperties props) {
        this.props = props;
    }

    public List<URI> allTargets() {
        return props.getTargets();
    }

    public void setHealthyTargets(List<URI> healthy) {
        healthyTargets.clear();
        healthyTargets.addAll(healthy);
    }

    public List<URI> snapshotForRouting() {
        return healthyTargets.isEmpty() ? props.getTargets() : healthyTargets;
    }

    public URI next(List<URI> pool) {
        int i = Math.floorMod(cursor.getAndIncrement(), pool.size());
        return pool.get(i);
    }
}
