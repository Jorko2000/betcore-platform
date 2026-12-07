# Gatling load test

Run after the Sportsbook service is available:

```bash
cd performance/gatling
gradle gatlingRun -DbaseUrl=http://localhost:8281
```

The starter scenario ramps 100 virtual users over 30 seconds, requests the open event list and fetches one selection quote. The initial 500 ms p95 / 1% error assertions are **example starting thresholds**, not measured SLOs. Record the hardware, dataset, JVM configuration and baseline before comparing changes. Extend the suite with authenticated user journeys, cache-warm/cache-cold runs, odds updates, bet placement and settlement throughput when the security layer is implemented.
