# JU2JMH Conversion Evidence

## Environment

- JDK: Eclipse Temurin 17.0.21.1
- Gradle Wrapper: 7.4.2
- Operating system: Windows 11
- Converter: https://github.com/alniniclas/junit-to-jmh
- Converter commit: `7c232dadb7dde0cdd31087e75696c0d12da13643`
- Conversion mode: `--ju-runner-benchmark`

## Selected test classes

- `org.springframework.samples.petclinic.owner.OwnerUnitTest`: 6 test methods.
- `org.springframework.samples.petclinic.owner.PetUnitTest`: 3 test methods.

These classes exercise domain operations involving pet lookup, collection management, visit registration, exception handling and entity properties.

## Conversion procedure

The converter was cloned and executed separately from the Spring PetClinic repository.

The conversion command uses the following arguments:

```
./gradlew :converter:run --args="--ju-runner-benchmark <sourcePath> <classPath> <outputPath> org.springframework.samples.petclinic.owner.OwnerUnitTest org.springframework.samples.petclinic.owner.PetUnitTest"
```

The paths refer to:

- `sourcePath`: Spring PetClinic's `src/test/java` directory.
- `classPath`: Spring PetClinic's `target/test-classes` and `target/classes` directories, separated by a semicolon.
- `outputPath`: the directory containing the generated Java sources.

The conversion completed successfully and generated nine JMH benchmark methods across two Java classes.

## Generated sources

The `generated` directory contains the original, unmodified output of JU2JMH.

These files are retained as conversion evidence and are intentionally excluded from the application's compilation.

## Benchmark refinement

The generated benchmarks delegate execution to the JUnit Platform Launcher. This approach includes the overhead of JUnit test discovery and execution.

The experimental benchmarks located in `src/jmh/java` implement the corresponding test scenarios directly, avoiding JUnit infrastructure overhead.

The refinements include:

- Extraction of test initialization into JMH setup methods.
- Direct invocation of domain operations.
- Replacement of JUnit assertions with Blackhole consumption where appropriate.
- Explicit verification of expected exceptions.
- Controlled benchmark state.
- Configuration of throughput, warm-up, measurement and forks.
- Integration with AMBER through `@DynamicHalt`.

The original JUnit tests remain unchanged by this conversion procedure and continue to provide functional verification.

The final experimental suite consists of nine refined test-derived benchmarks and five manually implemented domain benchmarks.