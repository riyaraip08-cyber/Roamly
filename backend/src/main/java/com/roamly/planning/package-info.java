/** Orchestrator, agents, tools and jobs. */
@org.springframework.modulith.ApplicationModule(
        displayName = "Planning",
        allowedDependencies = {"identity", "trip", "budget", "knowledge", "ai", "places", "travel", "safety"})
package com.roamly.planning;
