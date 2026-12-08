package com.intellidispatch.controller;

import static org.hamcrest.Matchers.greaterThan;
import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class BenchmarkControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void runsQueueKnapsackFlowAndHuffmanBenchmarksWithThreeRuns() throws Exception {
        mockMvc.perform(post("/api/benchmark")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "module": "QUEUE",
                                  "strategy": "CUSTOM_BINARY_HEAP",
                                  "workload": "RANDOM",
                                  "n": 2000,
                                  "batchSize": 100,
                                  "warmupRuns": 1,
                                  "measuredRuns": 3,
                                  "timeoutMs": 5000
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status", is("ok")))
                .andExpect(jsonPath("$.measuredRuns", is(3)))
                .andExpect(jsonPath("$.runTimesMs", hasSize(3)))
                .andExpect(jsonPath("$.meanThroughputPerSec", greaterThan(0.0)))
                .andExpect(jsonPath("$.maxQueueSize", is(2000)));

        mockMvc.perform(post("/api/benchmark")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"module\":\"KNAPSACK\",\"n\":50,\"budgetMs\":500,\"warmupRuns\":1,\"measuredRuns\":3}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status", is("ok")))
                .andExpect(jsonPath("$.extraMetrics.optimalityGap", greaterThanOrEqualTo(0.0)));

        mockMvc.perform(post("/api/benchmark")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"module\":\"WORKER_FLOW\",\"n\":50,\"workers\":4,\"warmupRuns\":0,\"measuredRuns\":3}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status", is("ok")))
                .andExpect(jsonPath("$.extraMetrics.maxFlow", greaterThan(0)));

        mockMvc.perform(post("/api/benchmark")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"module\":\"HUFFMAN\",\"n\":200,\"warmupRuns\":0,\"measuredRuns\":3}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status", is("ok")))
                .andExpect(jsonPath("$.extraMetrics.totalCompressionRatio", greaterThan(1.0)));
    }

    @Test
    void recordsTimeoutWithoutFailingWhenSlowAlgorithmsExceedTimeout() throws Exception {
        // Large descending SortedList with 1ms timeout -> status "timeout"
        mockMvc.perform(post("/api/benchmark")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "module": "QUEUE",
                                  "strategy": "SORTED_LIST",
                                  "workload": "DESCENDING",
                                  "n": 80000,
                                  "warmupRuns": 0,
                                  "measuredRuns": 1,
                                  "timeoutMs": 1
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status", is("timeout")));

        // 35-node sparse-clique Backtracking slot coloring with 1ms timeout -> status "timeout"
        mockMvc.perform(post("/api/benchmark")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "module": "SLOT_COLORING",
                                  "n": 35,
                                  "warmupRuns": 0,
                                  "measuredRuns": 1,
                                  "timeoutMs": 1
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status", is("timeout")))
                .andExpect(jsonPath("$.extraMetrics.timedOut", is(true)));
    }
}
