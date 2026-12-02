package org.springframework.samples.petclinic.owner;

import org.openjdk.jmh.annotations.Benchmark;
import org.openjdk.jmh.annotations.Scope;
import org.openjdk.jmh.annotations.State;
import org.junit.platform.launcher.Launcher;
import org.junit.platform.launcher.LauncherDiscoveryRequest;
import org.junit.platform.launcher.core.LauncherFactory;
import org.junit.platform.launcher.core.LauncherDiscoveryRequestBuilder;
import static org.junit.platform.engine.discovery.DiscoverySelectors.selectMethod;

@State(Scope.Thread)
public class PetUnitTest_JU5Benchmark {

    private final Launcher launcher = LauncherFactory.create();

    private void runBenchmark(String className, String methodName) {
        LauncherDiscoveryRequest request = LauncherDiscoveryRequestBuilder.request().selectors(selectMethod(className, methodName)).build();
        this.launcher.execute(request);
    }

    @Benchmark
    public void benchmark_getVisits_WhenNoVisitsAdded_ReturnsEmptyCollection() {
        this.runBenchmark("org.springframework.samples.petclinic.owner.PetUnitTest", "getVisits_WhenNoVisitsAdded_ReturnsEmptyCollection");
    }

    @Benchmark
    public void benchmark_addVisit_WhenVisitAdded_StoresVisitInCollection() {
        this.runBenchmark("org.springframework.samples.petclinic.owner.PetUnitTest", "addVisit_WhenVisitAdded_StoresVisitInCollection");
    }

    @Benchmark
    public void benchmark_setAndGetProperties_BirthDateAndType_ReturnsExpectedValues() {
        this.runBenchmark("org.springframework.samples.petclinic.owner.PetUnitTest", "setAndGetProperties_BirthDateAndType_ReturnsExpectedValues");
    }
}
