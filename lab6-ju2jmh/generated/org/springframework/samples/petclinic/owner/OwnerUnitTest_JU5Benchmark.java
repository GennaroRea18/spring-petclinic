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
public class OwnerUnitTest_JU5Benchmark {

    private final Launcher launcher = LauncherFactory.create();

    private void runBenchmark(String className, String methodName) {
        LauncherDiscoveryRequest request = LauncherDiscoveryRequestBuilder.request().selectors(selectMethod(className, methodName)).build();
        this.launcher.execute(request);
    }

    @Benchmark
    public void benchmark_addPet_WhenPetIsNew_AddsPetToOwner() {
        this.runBenchmark("org.springframework.samples.petclinic.owner.OwnerUnitTest", "addPet_WhenPetIsNew_AddsPetToOwner");
    }

    @Benchmark
    public void benchmark_addPet_WhenPetHasExistingId_AddsPetToOwner() {
        this.runBenchmark("org.springframework.samples.petclinic.owner.OwnerUnitTest", "addPet_WhenPetHasExistingId_AddsPetToOwner");
    }

    @Benchmark
    public void benchmark_getPetByName_CaseInsensitiveAndIgnoreNewFlag_ReturnsExpectedPet() {
        this.runBenchmark("org.springframework.samples.petclinic.owner.OwnerUnitTest", "getPetByName_CaseInsensitiveAndIgnoreNewFlag_ReturnsExpectedPet");
    }

    @Benchmark
    public void benchmark_getPetById_WhenPetExistsAndIsNotNew_ReturnsPet() {
        this.runBenchmark("org.springframework.samples.petclinic.owner.OwnerUnitTest", "getPetById_WhenPetExistsAndIsNotNew_ReturnsPet");
    }

    @Benchmark
    public void benchmark_addVisit_WhenValidPetId_AddsVisitToPet() {
        this.runBenchmark("org.springframework.samples.petclinic.owner.OwnerUnitTest", "addVisit_WhenValidPetId_AddsVisitToPet");
    }

    @Benchmark
    public void benchmark_addVisit_WhenInvalidArguments_ThrowsIllegalArgumentException() {
        this.runBenchmark("org.springframework.samples.petclinic.owner.OwnerUnitTest", "addVisit_WhenInvalidArguments_ThrowsIllegalArgumentException");
    }
}
