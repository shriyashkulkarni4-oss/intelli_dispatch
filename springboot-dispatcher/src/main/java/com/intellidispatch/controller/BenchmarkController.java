package com.intellidispatch.controller;

import com.intellidispatch.service.BenchmarkService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST endpoint for running controlled synthetic algorithm benchmarks (Phase G).
 */
@RestController
@RequestMapping("/api")
public class BenchmarkController {

    private final BenchmarkService benchmarkService;

    public BenchmarkController(BenchmarkService benchmarkService) {
        this.benchmarkService = benchmarkService;
    }

    @PostMapping("/benchmark")
    public ResponseEntity<BenchmarkService.BenchmarkResponse> runBenchmark(
            @RequestBody BenchmarkService.BenchmarkRequest request) {
        return ResponseEntity.ok(benchmarkService.run(request));
    }
}
