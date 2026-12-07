package com.betcore.performance;

import io.gatling.javaapi.core.ScenarioBuilder;
import io.gatling.javaapi.core.Simulation;
import io.gatling.javaapi.http.HttpProtocolBuilder;

import static io.gatling.javaapi.core.CoreDsl.*;
import static io.gatling.javaapi.http.HttpDsl.*;

public class SportsbookReadSimulation extends Simulation {
    HttpProtocolBuilder httpProtocol = http.baseUrl(System.getProperty("baseUrl", "http://localhost:8281"))
            .acceptHeader("application/json");

    ScenarioBuilder readEvents = scenario("Sportsbook fixture read")
            .exec(http("get-open-events").get("/api/v1/events").check(status().is(200)))
            .pause(1, 3)
            .exec(http("get-selection-quote")
                    .get("/api/v1/selections/20000000-0000-4000-8000-000000000001")
                    .check(status().is(200)));

    {
        setUp(readEvents.injectOpen(rampUsers(100).during(30)))
                .protocols(httpProtocol)
                .assertions(global().responseTime().percentile(95.0).lt(500),
                        global().failedRequests().percent().lt(1.0));
    }
}
