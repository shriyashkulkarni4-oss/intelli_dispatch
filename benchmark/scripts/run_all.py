"""
IntelliDispatch Phase G Benchmark Runner
Executes controlled synthetic benchmarks against POST /api/benchmark across
N in {10k, 50k, 100k, 500k, 1M}, queue strategies/workloads, batch sizes,
worker counts, and DAA paradigm modules (D&C, EDF, Backtracking, DP, Flow, Huffman),
writing benchmark/results/results.csv.
"""

import csv
import json
import os
import subprocess
import sys
import time
import urllib.error
import urllib.request
from pathlib import Path

ROOT_DIR = Path(__file__).resolve().parents[2]
SPRING_DIR = ROOT_DIR / "springboot-dispatcher"
RESULTS_CSV = ROOT_DIR / "benchmark" / "results" / "results.csv"
BASE_URL = os.environ.get("INTELLIDISPATCH_URL", "http://localhost:8080")


def is_server_up() -> bool:
    try:
        with urllib.request.urlopen(f"{BASE_URL}/api/health", timeout=2) as resp:
            return resp.status == 200
    except Exception:
        return False


def ensure_server_running():
    if is_server_up():
        print(f"Using running server at {BASE_URL}")
        return None

    jar_candidates = list((SPRING_DIR / "target").glob("springboot-dispatcher-*.jar"))
    if not jar_candidates:
        mvnw = SPRING_DIR / ("mvnw.cmd" if os.name == "nt" else "mvnw")
        print("Packaging springboot-dispatcher JAR for benchmark run...")
        subprocess.run(
            [str(mvnw), "-f", str(SPRING_DIR / "pom.xml"), "package", "-DskipTests"],
            check=True,
        )
        jar_candidates = list((SPRING_DIR / "target").glob("springboot-dispatcher-*.jar"))

    jar_path = jar_candidates[0]
    print(f"Starting {jar_path.name} on :8080...")
    proc = subprocess.Popen(
        ["java", "-Xms512m", "-Xmx2g", "-jar", str(jar_path), "--connector.auto-start=false"],
        stdout=subprocess.DEVNULL,
        stderr=subprocess.DEVNULL,
    )
    deadline = time.time() + 45
    while time.time() < deadline:
        if is_server_up():
            print("Spring Boot server is UP.")
            return proc
        time.sleep(0.5)

    proc.terminate()
    raise RuntimeError("Timed out waiting for Spring Boot server to start on :8080")


def call_benchmark(payload: dict) -> dict:
    data = json.dumps(payload).encode("utf-8")
    req = urllib.request.Request(
        f"{BASE_URL}/api/benchmark",
        data=data,
        headers={"Content-Type": "application/json"},
        method="POST",
    )
    with urllib.request.urlopen(req, timeout=120) as resp:
        return json.loads(resp.read().decode("utf-8"))


def build_experiments() -> list[dict]:
    exps = []

    # 1. Queue scaling across N in {10k, 50k, 100k, 500k, 1M}
    for n in [10_000, 50_000, 100_000, 500_000, 1_000_000]:
        for strategy in ["FIFO", "SORTED_LIST", "HEAP_PRIORITY_QUEUE", "CUSTOM_BINARY_HEAP"]:
            exps.append({
                "experiment": "queue_scaling",
                "module": "QUEUE",
                "strategy": strategy,
                "workload": "RANDOM",
                "n": n,
                "batchSize": 100,
                "workers": 1,
                "warmupRuns": 1,
                "measuredRuns": 3,
                "timeoutMs": 4000,
            })

    # 2. Case analysis across workloads at N = 50,000
    for workload in ["ASCENDING", "DESCENDING", "RANDOM", "CLUSTERED"]:
        for strategy in ["FIFO", "SORTED_LIST", "HEAP_PRIORITY_QUEUE", "CUSTOM_BINARY_HEAP"]:
            exps.append({
                "experiment": "queue_workload",
                "module": "QUEUE_WORKLOAD",
                "strategy": strategy,
                "workload": workload,
                "n": 50_000,
                "batchSize": 100,
                "workers": 1,
                "warmupRuns": 1,
                "measuredRuns": 3,
                "timeoutMs": 4000,
            })

    # 3. Batch size vs throughput (1, 100, 500, 1000) at N = 50,000, workers = 4
    for batch_size in [1, 100, 500, 1000]:
        exps.append({
            "experiment": "batch_size_scaling",
            "module": "PIPELINE_BATCH",
            "strategy": "CUSTOM_BINARY_HEAP",
            "workload": "RANDOM",
            "n": 50_000,
            "batchSize": batch_size,
            "workers": 4,
            "warmupRuns": 1,
            "measuredRuns": 3,
            "timeoutMs": 15000,
        })

    # 4. Workers vs throughput (1, 2, 4, 8) at N = 50,000, batchSize = 100
    for workers in [1, 2, 4, 8]:
        exps.append({
            "experiment": "worker_scaling",
            "module": "PIPELINE_BATCH",
            "strategy": "CUSTOM_BINARY_HEAP",
            "workload": "RANDOM",
            "n": 50_000,
            "batchSize": 100,
            "workers": workers,
            "warmupRuns": 1,
            "measuredRuns": 3,
            "timeoutMs": 15000,
        })

    # 5. Divide & Conquer (MergeSort vs Heap N-inserts vs O(N) Floyd buildHeap, Inversions, Top-K)
    for n in [10_000, 50_000, 100_000, 500_000]:
        for strat in ["MERGE_SORT", "HEAP_N_INSERTS", "FLOYD_BUILD_HEAP"]:
            exps.append({
                "experiment": "bulk_sort",
                "module": "BULK_SORT",
                "strategy": strat,
                "workload": "RANDOM",
                "n": n,
                "warmupRuns": 1,
                "measuredRuns": 3,
            })
        exps.append({
            "experiment": "inversions",
            "module": "INVERSION_COUNT",
            "strategy": "MERGE_SORT_INVERSIONS",
            "workload": "RANDOM",
            "n": n,
            "warmupRuns": 1,
            "measuredRuns": 3,
        })
        for strat in ["QUICKSELECT_TOPK", "HEAP_TOPK"]:
            exps.append({
                "experiment": "top_k",
                "module": "TOP_K",
                "strategy": strat,
                "workload": "RANDOM",
                "n": n,
                "k": 100,
                "warmupRuns": 1,
                "measuredRuns": 3,
            })
        exps.append({
            "experiment": "edf",
            "module": "EDF",
            "strategy": "EARLIEST_DEADLINE_FIRST",
            "workload": "RANDOM",
            "n": n,
            "warmupRuns": 1,
            "measuredRuns": 3,
        })

    # 6. DP vs Greedy Knapsack (optimality gap + time)
    for n in [50, 100, 250, 500, 1000]:
        exps.append({
            "experiment": "knapsack_dp_vs_greedy",
            "module": "KNAPSACK",
            "strategy": "KNAPSACK_01_DP",
            "workload": "RANDOM",
            "n": n,
            "budgetMs": 2000,
            "warmupRuns": 1,
            "measuredRuns": 3,
        })

    # 7. Backtracking vs Greedy Coloring (time & timeout boundary)
    for n in [6, 10, 14, 18, 22, 26, 30, 40, 55, 75]:
        exps.append({
            "experiment": "slot_coloring",
            "module": "SLOT_COLORING",
            "strategy": "BACKTRACKING_VS_GREEDY",
            "workload": "RANDOM",
            "n": n,
            "warmupRuns": 1,
            "measuredRuns": 3,
            "timeoutMs": 1000,
        })

    # 8. Network Flow (Ford-Fulkerson vs Greedy)
    for n in [100, 500, 1000, 2500]:
        for workers in [4, 8]:
            exps.append({
                "experiment": "worker_flow",
                "module": "WORKER_FLOW",
                "strategy": "FORD_FULKERSON_BFS",
                "workload": "RANDOM",
                "n": n,
                "workers": workers,
                "warmupRuns": 1,
                "measuredRuns": 3,
            })

    # 9. Huffman Compression
    for n in [1000, 10_000, 50_000]:
        exps.append({
            "experiment": "huffman_logs",
            "module": "HUFFMAN",
            "strategy": "HUFFMAN_GREEDY",
            "workload": "LOGS",
            "n": n,
            "warmupRuns": 1,
            "measuredRuns": 3,
        })

    return exps


def main() -> int:
    RESULTS_CSV.parent.mkdir(parents=True, exist_ok=True)
    proc = ensure_server_running()
    fieldnames = [
        "experiment", "module", "strategy", "workload", "n", "batch_size", "workers",
        "status", "warmup_runs", "measured_runs", "mean_time_ms", "stdev_time_ms",
        "mean_throughput_per_sec", "stdev_throughput_per_sec", "avg_queue_wait_ms",
        "avg_processing_time_ms", "max_queue_size", "extra_json",
    ]
    experiments = build_experiments()
    rows = []

    try:
        for idx, exp in enumerate(experiments, start=1):
            exp_name = exp["experiment"]
            payload = {k: v for k, v in exp.items() if k != "experiment"}
            res = call_benchmark(payload)
            row = {
                "experiment": exp_name,
                "module": res["module"],
                "strategy": res["strategy"],
                "workload": res["workload"],
                "n": res["n"],
                "batch_size": res["batchSize"],
                "workers": res["workers"],
                "status": res["status"],
                "warmup_runs": res["warmupRuns"],
                "measured_runs": res["measuredRuns"],
                "mean_time_ms": "timeout" if res["status"] == "timeout" else res["meanTimeMs"],
                "stdev_time_ms": "timeout" if res["status"] == "timeout" else res["stdevTimeMs"],
                "mean_throughput_per_sec": "timeout" if res["status"] == "timeout" else res["meanThroughputPerSec"],
                "stdev_throughput_per_sec": "timeout" if res["status"] == "timeout" else res["stdevThroughputPerSec"],
                "avg_queue_wait_ms": res["avgQueueWaitMs"],
                "avg_processing_time_ms": res["avgProcessingTimeMs"],
                "max_queue_size": res["maxQueueSize"],
                "extra_json": json.dumps(res.get("extraMetrics", {}), separators=(",", ":")),
            }
            rows.append(row)
            print(
                f"[{idx}/{len(experiments)}] {exp_name} | {res['module']}/{res['strategy']} "
                f"wl={res['workload']} N={res['n']} b={res['batchSize']} w={res['workers']} "
                f"-> status={res['status']} time={row['mean_time_ms']} ms"
            )

        with RESULTS_CSV.open("w", newline="", encoding="utf-8") as f:
            writer = csv.DictWriter(f, fieldnames=fieldnames)
            writer.writeheader()
            writer.writerows(rows)

        print(f"Wrote {len(rows)} rows to {RESULTS_CSV}")
        return 0
    finally:
        if proc is not None:
            proc.terminate()
            try:
                proc.wait(timeout=5)
            except subprocess.TimeoutExpired:
                proc.kill()


if __name__ == "__main__":
    sys.exit(main())
