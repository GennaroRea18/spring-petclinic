# Strategia e Analisi di Microbenchmarking (JMH, JU2JMH e AMBER)

## 1. Metodi Benchmarkati e Tassonomia delle Operazioni
Sono stati eseguiti **14 microbenchmark** su **OpenJDK 21** (`org.springframework.samples.petclinic.benchmarks`), isolati in `src/jmh/java` e attivabili tramite profilo Maven `-Pbenchmarks` per non interferire con JaCoCo, PITest, Gradle e la build ordinaria:

* **Operazioni di sola lettura (`PetClinicDomainBenchmark`):**
  * `benchmarkOwnerGetPetLegacyToLowerCase` vs `benchmarkOwnerGetPetEqualsIgnoreCase`: confronto A/B della ricerca case-insensitive su 100 `Pet` nel caso peggiore.
  * `benchmarkVetGetSpecialtiesPropertyComparator` vs `benchmarkVetGetSpecialtiesTypedComparator`: confronto A/B dell'ordinamento di 20 `Specialty` via reflection Spring (`PropertyComparator`) rispetto a `Comparator` tipizzato.
* **Operazioni che modificano lo stato (`PetClinicDomainBenchmark`):**
  * `benchmarkPetAddVisit`: inserimento di una `Visit` pre-inizializzata (data deterministica `2026-01-01`) su un `Pet` con collezione vuota ripristinata a ogni invocazione (`@Setup(Level.Invocation)`).
* **Scenari composti convertiti da JUnit 5 (`OwnerUnitTest_JU5Benchmark`, `PetUnitTest_JU5Benchmark`):**
  * 9 metodi convertiti con **JU2JMH** (fork con supporto JUnit 5) a partire dai test unitari del Lab 3, adattati sostituendo le asserzioni JUnit con `Blackhole.consume(...)` e verificando esplicitamente il lancio di `IllegalArgumentException` in `addVisit_WhenInvalidArguments` tramite `IllegalStateException` di guardia. Gli score misurano l'intero scenario di test (setup e invocazioni multiple) e non singole chiamate atomiche.

## 2. Configurazione Warm-up, Misurazione e Riproducibilità AMBER
I benchmark sono compilati con `jmh-core` `1.37-extended` (`Mode.Throughput`, `ops/ms`, 1 fork, 1 thread) e `@DynamicHalt(model = "oscnn")` collegato al microservizio Docker `jpt-service` (`-hhost host.docker.internal -hport 50001`).
* **Riproducibilità JPT:** Nel container `jpt-service` è stato configurato `/service/setup.py` per caricare esclusivamente il modello PyTorch `OSCNN` su CPU (evitando il crash TensorFlow `std::runtime_error: random_device could not be read`) ed è stato convertito il modello caricato con `.double()` in `/service/wrap_oscnn.py` (risolvendo `expected scalar type Double but found Float`).
* **Significato di `Cnt` e confronto warm-up:** Nel formato JMH esteso da AMBER, `Cnt = 100` indica il numero complessivo di campioni aggregati nella finestra di valutazione (`@Warmup(time = 1s)`, `@Measurement(iterations = 5, time = 2s)`). Nel confronto preliminare tra warm-up da `1s` e `500ms`, la durata totale è scesa da ~17 a ~10 minuti, ma alcuni intervalli di confidenza non si sono sovrapposti (es. `getPetByName`: `14661.30 ± 45.17` vs `16138.65 ± 138.12 ops/ms`), dimostrando che un warm-up troppo breve non garantisce lo stesso regime JIT su tutti i metodi.

## 3. Risultati su JDK 21 e Confronto Prima/Dopo

| Benchmark (JDK 21, `oscnn`) | Throughput (ops/ms) | Categoria / Confronto |
| :--- | :---: | :---: |
| `PetUnitTest.getVisits_WhenNoVisitsAdded` | `49867.84 ± 87.10` | Scenario composto (read) |
| `PetUnitTest.setAndGetProperties` | `46030.61 ± 154.48` | Scenario composto (mutating) |
| `OwnerUnitTest.addPet_WhenPetIsNew` | `38475.00 ± 141.05` | Scenario composto (mutating) |
| `OwnerUnitTest.addPet_WhenPetHasExistingId` | `38215.84 ± 106.19` | Scenario composto (mutating) |
| `OwnerUnitTest.getPetById` | `32185.85 ± 73.82` | Scenario composto (read) |
| `Domain.benchmarkPetAddVisit` | `20609.90 ± 75.09` | Mutating (stato controllato) |
| `OwnerUnitTest.getPetByName` | `18111.33 ± 92.22` | Scenario composto (read) |
| `PetUnitTest.addVisit_WhenVisitAdded` | `10785.09 ± 25.76` | Scenario composto (mutating) |
| `OwnerUnitTest.addVisit_WhenValidPetId` | `9892.30 ± 18.06` | Scenario composto (mutating) |
| `Domain.benchmarkOwnerGetPetEqualsIgnoreCase` | `2975.75 ± 5.92` | **Ottimizzato (+165%)** |
| `Domain.benchmarkVetGetSpecialtiesTypedComparator` | `1788.10 ± 19.13` | **Ottimizzato (+610%)** |
| `Domain.benchmarkOwnerGetPetLegacyToLowerCase` | `1123.36 ± 4.89` | Baseline legacy (`toLowerCase`) |
| `OwnerUnitTest.addVisit_WhenInvalidArguments` | `511.40 ± 0.89` | Scenario eccezioni (3× throw) |
| `Domain.benchmarkVetGetSpecialtiesPropertyComparator` | `251.84 ± 0.72` | Baseline legacy (reflection) |

**Analisi dei Miglioramenti:** Eliminare la reflection di `PropertyComparator` a favore di un `Comparator` tipizzato incrementa il throughput di **7,1×** (`251.84 → 1788.10 ops/ms`), mentre sostituire `toLowerCase().equals()` con `equalsIgnoreCase()` migliora la ricerca lineare di **2,65×** (`1123.36 → 2975.75 ops/ms`), mantenendo intatte le specifiche formali **OpenJML** di `Vet` e `Owner`.