import json
import os
import subprocess
import sys
import tempfile
import time
from collections import defaultdict
from concurrent.futures import ThreadPoolExecutor
from datetime import datetime
from pathlib import Path
from statistics import mean


PROJECT = Path(__file__).resolve().parent
REQUESTS_PER_ITERATION = 2
K6_THRESHOLD_FAILURE = 99


def k6_points(path):
    with path.open(encoding="utf-8") as source:
        for line in source:
            row = json.loads(line)
            if row["type"] == "Point":
                yield row["metric"], row["data"]


def run_smoke(output):
    metrics = output / "smoke.json"
    subprocess.run(
        ["k6", "run", "--quiet", "--no-color", "--vus", "5", "--duration", "15s",
         "--out", f"json={metrics}", "smoke.js"],
        cwd=PROJECT,
        check=True,
    )
    checks = [point["value"] for metric, point in k6_points(metrics) if metric == "checks"]
    if not checks or not all(checks):
        raise RuntimeError(f"Smoke checks passed: {sum(checks):g}/{len(checks)}")


def save_docker_stats(stream, path):
    with path.open("w", encoding="utf-8") as destination:
        for line in stream:
            # The streaming CLI wraps each JSON row in terminal controls.
            start = line.find("{")
            if start == -1:
                continue
            sample = json.loads(line[start:line.rfind("}") + 1])
            sample["time"] = time.time()
            destination.write(json.dumps(sample) + "\n")


def run_capacity(output):
    env = {
        **os.environ,
        "K6_WEB_DASHBOARD": "true",
        "K6_WEB_DASHBOARD_PORT": "-1",
        "K6_WEB_DASHBOARD_PERIOD": "5s",
        "K6_WEB_DASHBOARD_EXPORT": str(output / "capacity_report.html"),
    }
    stats_command = ["docker", "stats", "--format", "{{json .}}", "quickpizza"]
    with ThreadPoolExecutor(max_workers=1) as pool:
        with subprocess.Popen(stats_command, stdout=subprocess.PIPE, text=True) as monitor:
            stats = pool.submit(save_docker_stats, monitor.stdout, output / "docker-stats.jsonl")
            try:
                result = subprocess.run(
                    ["k6", "run", "--quiet", "--no-color",
                     "--out", f"json={output / 'metrics.json'}", "capacity_test.js"],
                    cwd=PROJECT,
                    env=env,
                )
            finally:
                monitor.terminate()
                try:
                    monitor.wait(timeout=5)
                except subprocess.TimeoutExpired:
                    monitor.kill()
                    monitor.wait()
                stats.result()

    if result.returncode not in (0, K6_THRESHOLD_FAILURE):
        result.check_returncode()
    if not (output / "capacity_report.html").stat().st_size:
        raise RuntimeError("The k6 HTML report is empty")
    return result.returncode


def plateaus(options):
    scenarios = options["scenarios"].values()
    stages = list(zip(*(scenario["stages"] for scenario in scenarios), strict=True))
    elapsed = 0
    for transition, plateau in zip(stages[::2], stages[1::2], strict=True):
        elapsed += float(transition[0]["duration"].removesuffix("s"))
        seconds = float(plateau[0]["duration"].removesuffix("s"))
        target = sum(stage["target"] for stage in plateau) * REQUESTS_PER_ITERATION
        yield str(target), elapsed, seconds
        elapsed += seconds


def percentile(samples, fraction):
    index = (len(samples) - 1) * fraction
    lower = int(index)
    upper = min(lower + 1, len(samples) - 1)
    return samples[lower] + (samples[upper] - samples[lower]) * (index - lower)


def memory_mib(usage):
    units = {"B": 1 / 2**20, "KiB": 1 / 1024, "MiB": 1, "GiB": 1024}
    used = usage.split(" / ")[0]
    for unit in ("KiB", "MiB", "GiB", "B"):
        if used.endswith(unit):
            return float(used.removesuffix(unit)) * units[unit]
    raise ValueError(f"Unknown memory unit: {usage}")


def make_report(output, options):
    schedule = list(plateaus(options))
    first_target, first_offset, _ = schedule[0]
    durations = defaultdict(list)
    errors = defaultdict(list)
    checks = defaultdict(list)
    endpoints = defaultdict(list)
    first_response = float("inf")
    dropped = 0
    for metric, point in k6_points(output / "metrics.json"):
        tags = point.get("tags") or {}
        target = tags.get("target_rps")
        value = point["value"]
        if metric == "dropped_iterations":
            dropped += int(value)
        if not target or target == "ramp":
            continue
        if metric == "http_req_duration":
            durations[target].append(value)
            endpoints[target, tags["name"]].append(value)
            if target == first_target:
                first_response = min(first_response, datetime.fromisoformat(point["time"]).timestamp())
        elif metric == "http_req_failed":
            errors[target].append(value)
        elif metric == "checks":
            checks[target].append(value)

    if first_response == float("inf"):
        raise RuntimeError("No requests were recorded on the first plateau")
    with (output / "docker-stats.jsonl").open(encoding="utf-8") as log:
        stats = [json.loads(line) for line in log]
    lines = [
        "| Target RPS | Actual RPS | med, ms | p95, ms | p99, ms | Errors, % | Checks, % | CPU avg, % | RAM max, MiB | SLO |",
        "| ---: | ---: | ---: | ---: | ---: | ---: | ---: | ---: | ---: | :---: |",
    ]
    passed_rates = []
    for target, offset, seconds in schedule:
        start = first_response + offset - first_offset
        # Leave one second at each edge for Docker sampling and arrival timing.
        samples = [sample for sample in stats if start + 1 <= sample["time"] <= start + seconds - 1]
        if not samples or not durations[target] or not errors[target] or not checks[target]:
            raise RuntimeError(f"Incomplete k6 or Docker metrics for target {target} RPS")
        values = sorted(durations[target])
        med, p95, p99 = (percentile(values, fraction) for fraction in (0.50, 0.95, 0.99))
        actual = len(values) / seconds
        error_rate = mean(errors[target])
        check_rate = mean(checks[target])
        cpu = mean(float(sample["CPUPerc"].rstrip("%")) for sample in samples)
        ram = max(memory_mib(sample["MemUsage"]) for sample in samples)
        passed = meets_slo(options["thresholds"], p95, p99, error_rate, check_rate)
        if passed:
            passed_rates.append(actual)
        outcome = "PASS" if passed else "FAIL"
        lines.append(
            f"| {target} | {actual:.2f} | {med:.2f} | {p95:.2f} | {p99:.2f} | "
            f"{error_rate:.2%} | {check_rate:.2%} | {cpu:.2f} | {ram:.2f} | {outcome} |"
        )

    best = f"{max(passed_rates):.2f}" if passed_rates else "none"
    lines.extend(["", f"Max actual RPS within SLO: {best}", f"Dropped iterations: {dropped}", ""])
    lines.extend(["| Target RPS | Endpoint | Requests | p95, ms |", "| ---: | --- | ---: | ---: |"])
    for (target, endpoint), values in sorted(endpoints.items(), key=lambda entry: (int(entry[0][0]), entry[0][1])):
        lines.append(f"| {target} | `{endpoint}` | {len(values)} | {percentile(sorted(values), 0.95):.2f} |")
    return "\n".join(lines) + "\n"


def meets_slo(thresholds, p95, p99, error_rate, check_rate):
    latency_limits = dict(condition.split("<") for condition in thresholds["http_req_duration"])
    error_limit = float(thresholds["http_req_failed"][0].removeprefix("rate<"))
    check_limit = float(thresholds["checks"][0].removeprefix("rate>"))
    return (
        p95 < float(latency_limits["p(95)"])
        and p99 < float(latency_limits["p(99)"])
        and error_rate < error_limit
        and check_rate > check_limit
    )


def main():
    output = Path(tempfile.mkdtemp(prefix="quickpizza-tests-"))
    print(f"Results directory: {output}", flush=True)
    options = json.loads(subprocess.check_output(["k6", "inspect", "capacity_test.js"], cwd=PROJECT))
    print("Running smoke test", flush=True)
    run_smoke(output)
    print("Running capacity test and collecting Docker stats", flush=True)
    exit_code = run_capacity(output)
    report = make_report(output, options)
    (output / "stage_metrics.md").write_text(report, encoding="utf-8")
    print(report)
    print(f"k6 capacity exit code: {exit_code}")
    print(f"HTML and stage metrics: {output}")


if __name__ == "__main__":
    try:
        main()
    except (OSError, ValueError, RuntimeError, subprocess.CalledProcessError) as error:
        sys.exit(str(error))
