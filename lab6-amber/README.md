
# AMBER and JPT Reproducibility

## 1. Experimental environment

- Operating system: Windows 11
- JDK: Eclipse Temurin 17.0.21.1
- JMH: 1.37-extended
- Prediction model: OSCNN
- Model execution device: CPU
- JPT host: 127.0.0.1
- JPT port: 5001
- Docker image: jpt-service:lab6

## 2. AMBER source and local corrections

Official repository:

https://github.com/AntonioTrovato/AMBER

Reference commit:

`dcc5c654be1e87bf78079830b27c6a67eb8b8d25`

The AMBER JAR included in Spring PetClinic is located at:

`libs/jmh-core-1.37-all.jar`

SHA-256:

`B13F082D9AA3956C158FE66F870123131A2206E4702E21BE867AF3685CB88D0D`

The `amber-oscnn.patch` file contains the local corrections required to execute the JPT service:

- `setup.py`: load the OSCNN model on CPU and associate it with the correct model dictionary entry.
- `wrap_oscnn.py`: load the PyTorch checkpoint on the selected device and convert the model to double precision.
- `service.py`: remove unnecessary TensorFlow imports that interfered with PyTorch initialization, and return HTTP 503 for disabled prediction models.

Only OSCNN is enabled in this experimental configuration. FCN and Rocket are not supported by the patched service configuration.

## 3. Build and configure JPT

Run the following PowerShell commands from the Spring PetClinic repository root.

```powershell
$project = (Get-Location).Path
$amber = Join-Path (Split-Path $project -Parent) "AMBER"

git clone https://github.com/AntonioTrovato/AMBER.git $amber

cd $amber

git checkout dcc5c654be1e87bf78079830b27c6a67eb8b8d25

$patch = Join-Path $project "lab6-amber\amber-oscnn.patch"

git apply --check $patch

git apply $patch

cd (Join-Path $amber "jpt_service")

docker build -t jpt-service:lab6 .
```

These commands assume a fresh AMBER clone and a running Docker engine.

Start the JPT container:

```powershell
docker run -d --name jpt-lab6 `
    -p 127.0.0.1:5001:5001 `
    jpt-service:lab6 `
    python -u service.py
```

Verify the service:

```powershell
docker logs --tail 100 jpt-lab6

Invoke-RestMethod `
    -Uri "http://127.0.0.1:5001/" `
    -Method Get
```

Verify OSCNN inference using 100 observations:

```powershell
$samples = @(1..100 | ForEach-Object {
    1000.0 + ($_ % 7)
})

$jsonBody = ConvertTo-Json `
    -InputObject $samples `
    -Compress

Invoke-RestMethod `
    -Uri "http://127.0.0.1:5001/predict/oscnn" `
    -Method Post `
    -ContentType "application/json" `
    -Body $jsonBody
```

The service should return a JSON object containing a Boolean `steady` field.

During the original experiments, the Docker image was built before the local corrections were finalized. The three corrected Python files were therefore mounted into the container as read-only bind mounts. Building a fresh image after applying the patch incorporates the same corrected sources directly.

## 4. Build the benchmark suite

Return to Spring PetClinic and install the extended JMH library into the local Maven repository.

```powershell
cd $project

.\mvnw.cmd install:install-file `
    "-Dfile=libs/jmh-core-1.37-all.jar" `
    "-DgroupId=org.openjdk.jmh" `
    "-DartifactId=jmh-core" `
    "-Dversion=1.37-extended" `
    "-Dpackaging=jar"
```

Build the benchmark JAR:

```powershell
.\mvnw.cmd -B clean package -Pbenchmarks -DskipTests

java -jar target/benchmarks.jar -l
```

The final benchmark suite contains 15 methods:

- Five manually implemented domain benchmarks.
- Nine refined JU2JMH-derived benchmarks.
- One historical comparison benchmark.

The historical comparison benchmark was added after the two main experimental runs.

## 5. Reproduce the main experiments

The main experiments include the original 14 benchmark methods, excluding `VetHistoricalBenchmark`.

```powershell
$filter = '^org\.springframework\.samples\.petclinic\.benchmarks\.(OwnerUnitTest_JU5Benchmark|PetUnitTest_JU5Benchmark|PetClinicDomainBenchmark)\.'

$output = Join-Path $env:USERPROFILE "Lab6-Reproduction"

New-Item -ItemType Directory -Path $output -Force

foreach ($duration in @("1000ms", "500ms")) {

    $startedAt = (Get-Date).ToUniversalTime().ToString(
        "yyyy-MM-ddTHH:mm:ss.fffZ"
    )

    $timer = [System.Diagnostics.Stopwatch]::StartNew()

    java -jar target/benchmarks.jar $filter `
        -bm thrpt `
        -tu ms `
        -f 1 `
        -t 1 `
        -wi 3 `
        -w $duration `
        -i 5 `
        -r 2s `
        -hmodel oscnn `
        -hhost 127.0.0.1 `
        -hport 5001 `
        -foe true `
        -rf json `
        -rff "$output\amber-$duration.json" `
        2>&1 | Tee-Object "$output\amber-$duration.log"

    $exitCode = $LASTEXITCODE

    $timer.Stop()

    if ($exitCode -ne 0) {
        throw "Benchmark execution failed"
    }

    cmd.exe /c "docker logs --since $startedAt jpt-lab6 2>&1" |
        Tee-Object "$output\amber-$duration-jpt.log"

    @(
        "ExitCode=$exitCode"
        "ElapsedSeconds=$($timer.Elapsed.TotalSeconds)"
        "Elapsed=$($timer.Elapsed)"
    ) | Set-Content "$output\amber-$duration-summary.txt"
}
```

These commands reproduce the experimental configurations. Exact throughput values may differ due to JVM, hardware and operating system variability.

## 6. Historical performance comparison

The historical comparison measures the actual production method `Vet.getSpecialties()` using `VetHistoricalBenchmark`.

The BEFORE implementation is retrieved from the parent of commit `ad449e9`, which predates the Lab 5 changes to this method.

```powershell
git show "ad449e9^:src/main/java/org/springframework/samples/petclinic/vet/Vet.java"
```

The historical method is:

```java
public List<Specialty> getSpecialties() {
    return getSpecialtiesInternal().stream()
        .sorted(Comparator.comparing(NamedEntity::getName))
        .collect(Collectors.toList());
}
```

To reproduce the historical comparison:

1. Back up the current `Vet.java` file.
2. Temporarily replace only the body of `getSpecialties()` with the historical implementation.
3. Add the `java.util.stream.Collectors` import and remove the unused `java.util.ArrayList` import.
4. Preserve LF line endings and the existing JML annotations.
5. Compile the benchmark JAR with the Maven benchmarks profile.
6. Copy the resulting JAR outside the Maven target directory.
7. Restore the original `Vet.java` file byte for byte.
8. Verify the restored file against the backup using SHA-256.
9. Rebuild and copy the AFTER benchmark JAR.
10. Execute the following benchmark separately using each JAR.

```powershell
java -jar <benchmark-jar> `
    'VetHistoricalBenchmark\.benchmarkGetSpecialties$' `
    -bm thrpt `
    -tu ms `
    -f 1 `
    -t 1 `
    -wi 3 `
    -w 500ms `
    -i 5 `
    -r 2s `
    -hmodel oscnn `
    -hhost 127.0.0.1 `
    -hport 5001 `
    -foe true `
    -rf json `
    -rff <output-file>
```

Replace the placeholder arguments with the appropriate JAR and output paths.

Only the historical method implementation was reconstructed. All other production classes and benchmark configurations were kept unchanged.

The benchmark initializes 20 specialties and validates their natural name ordering before the measured operation.

## 7. Experimental evidence

### Main experiments

The `results` directory contains the original JSON results, JMH logs, JPT logs and execution summaries for the two configurations.

| Configuration | Benchmarks | Actual iterations | OSCNN requests | Elapsed |
|---|---:|---:|---:|---:|
| 1000 ms | 14 | 1435 | 49 | 24:17 |
| 500 ms | 14 | 1400 | 14 | 11:55 |

All benchmarks completed successfully with Dynamic Halt.

### Historical comparison

The `historical` directory contains the BEFORE and AFTER experimental evidence and the SHA-256 hashes of the benchmark JARs.

| Implementation | Throughput (ops/ms) |
|---|---:|
| Java Streams | 1474.541 |
| ArrayList and sort | 2081.377 |

Observed throughput improvement: 41.15%.

Each execution used a single fork and retained 100 observations. The results are descriptive and should not be interpreted as independent JVM replications.

## 8. Stop the service

```powershell
docker stop jpt-lab6
```

To restart it:

```powershell
docker start jpt-lab6
```

The experimental JARs and Docker image are not committed to Spring PetClinic. The AMBER dependency, patch, source benchmark implementations and experimental evidence provide the information needed to reconstruct the experiments.
Personal user-directory paths in the published logs have been anonymized. Numerical results and experimental observations remain unchanged.
