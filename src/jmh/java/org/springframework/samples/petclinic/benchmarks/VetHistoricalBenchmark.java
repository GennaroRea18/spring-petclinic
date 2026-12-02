package org.springframework.samples.petclinic.benchmarks;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.TimeUnit;

import org.openjdk.jmh.annotations.Benchmark;
import org.openjdk.jmh.annotations.BenchmarkMode;
import org.openjdk.jmh.annotations.DynamicHalt;
import org.openjdk.jmh.annotations.Fork;
import org.openjdk.jmh.annotations.Level;
import org.openjdk.jmh.annotations.Measurement;
import org.openjdk.jmh.annotations.Mode;
import org.openjdk.jmh.annotations.OutputTimeUnit;
import org.openjdk.jmh.annotations.Scope;
import org.openjdk.jmh.annotations.Setup;
import org.openjdk.jmh.annotations.State;
import org.openjdk.jmh.annotations.Warmup;
import org.springframework.samples.petclinic.vet.Specialty;
import org.springframework.samples.petclinic.vet.Vet;

@State(Scope.Thread)
@Warmup(iterations = 3, time = 500, timeUnit = TimeUnit.MILLISECONDS)
@Measurement(iterations = 5, time = 2, timeUnit = TimeUnit.SECONDS)
@Fork(1)
@BenchmarkMode(Mode.Throughput)
@OutputTimeUnit(TimeUnit.MILLISECONDS)
@DynamicHalt(model = "oscnn")
public class VetHistoricalBenchmark {

    private Vet vet;

    @Setup(Level.Iteration)
    public void setup() {

        vet = new Vet();

        List<String> expectedNames = new ArrayList<>();

        for (int i = 0; i < 20; i++) {

            Specialty specialty = new Specialty();

            specialty.setId(i + 1);
            specialty.setName("Specialty-" + (20 - i));

            vet.addSpecialty(specialty);

            expectedNames.add(specialty.getName());
        }

        expectedNames.sort(Comparator.naturalOrder());

        List<Specialty> actual = vet.getSpecialties();

        if (actual.size() != expectedNames.size()) {
            throw new IllegalStateException(
                    "Unexpected number of specialties");
        }

        for (int i = 0; i < expectedNames.size(); i++) {

            if (!expectedNames.get(i).equals(
                    actual.get(i).getName())) {

                throw new IllegalStateException(
                        "Unexpected specialty sorting order");
            }
        }
    }

    @Benchmark
    public List<Specialty> benchmarkGetSpecialties() {

        return vet.getSpecialties();
    }
}