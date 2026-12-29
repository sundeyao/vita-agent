package com.vita.agent.controller;

import com.vita.agent.common.Result;
import com.vita.agent.domain.HealthStateService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class HealthController {
    private final HealthStateService health;

    public HealthController(HealthStateService health) {
        this.health = health;
    }

    @GetMapping("/api/health/state")
    public Result<HealthStateService.Snapshot> state() {
        return Result.ok(health.currentSnapshot());
    }
}
