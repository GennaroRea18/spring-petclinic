
# Lab 6 - Microbenchmarking con JMH, JU2JMH e AMBER

## 1. Strategia e metodi analizzati

Sono stati implementati 15 microbenchmark in `src/jmh/java`, nel package `org.springframework.samples.petclinic.benchmarks`, mediante il profilo Maven `benchmarks`, separato dalla build ordinaria.

Cinque benchmark manuali (`PetClinicDomainBenchmark`) analizzano:
- Ricerca case-insensitive su 100 Pet, confrontando `toLowerCase().equals()` ed `equalsIgnoreCase()`, con l'elemento cercato in ultima posizione.
- Ordinamento di 20 Specialty mediante `PropertyComparator` e comparatore tipizzato case-insensitive.
- Inserimento di una Visit su un Pet reinizializzato a ogni invocazione.

La scelta mira ad analizzare ricerca lineare, ordinamento, accesso alle proprietà e modifica delle collezioni.

Nove benchmark derivano da `OwnerUnitTest` e `PetUnitTest`, convertiti mediante JU2JMH (`--ju-runner-benchmark`, commit `7c232da`). Gli scenari riguardano ricerca e inserimento di Pet, visite, eccezioni e proprietà delle entità. Il codice generato è conservato; gli scenari sono stati adattati separando il setup, evitando l'overhead di JUnit Platform Launcher e utilizzando Blackhole.

`VetHistoricalBenchmark` misura direttamente `Vet.getSpecialties()` prima e dopo la modifica del Lab 5.

## 2. Configurazione sperimentale

Windows 11, Eclipse Temurin JDK 17.0.21.1, JMH 1.37-extended, throughput in ops/ms, un thread e un fork.

Configurazione nominale: 3 iterazioni di warm-up, 5 di misurazione da 2 s. AMBER, tramite `@DynamicHalt(model = "oscnn")`, interroga JPT su `127.0.0.1:5001`.

Sono confrontate iterazioni di warm-up dinamico da 1000 ms (A) e 500 ms (B). AMBER ha conservato le ultime 100 osservazioni della finestra classificata come stabile da OSCNN (`Cnt=100`), anziché eseguire la fase di misurazione nominale.

JPT è eseguito in Docker con OSCNN su CPU. Le correzioni necessarie sono conservate in una patch.

## 3. Risultati

Throughput medio ± errore JMH (IC 99.9%), in ops/ms.

| Benchmark | A: 1000 ms | B: 500 ms |
|---|---:|---:|
| Owner.addPet existing ID | 36310.52 ± 173.83 | 34440.80 ± 832.15 |
| Owner.addPet new | 36019.53 ± 229.07 | 33839.63 ± 724.15 |
| Owner.addVisit invalid | 629.68 ± 6.98 | 539.36 ± 16.55 |
| Owner.addVisit valid | 10677.84 ± 67.41 | 10102.90 ± 215.81 |
| Owner.getPet by ID | 32986.65 ± 177.45 | 31191.80 ± 593.15 |
| Owner.getPet by name | 14053.43 ± 337.11 | 13932.70 ± 399.44 |
| Domain.equalsIgnoreCase | 1279.53 ± 25.52 | 1263.77 ± 35.13 |
| Domain.toLowerCase | 845.87 ± 17.95 | 833.86 ± 27.46 |
| Domain.addVisit | 18793.59 ± 379.29 | 19074.85 ± 320.10 |
| Domain.PropertyComparator | 100.34 ± 11.54 | 255.75 ± 7.11 |
| Domain.TypedComparator | 1039.59 ± 60.31 | 2005.17 ± 55.83 |
| Pet.addVisit | 7593.57 ± 798.51 | 11395.56 ± 328.70 |
| Pet.getVisits empty | 39159.64 ± 1641.79 | 40877.61 ± 636.45 |
| Pet.set/get properties | 35645.96 ± 486.00 | 35343.82 ± 780.88 |

Entrambe le suite hanno completato 14/14 benchmark con Dynamic Halt. A ha richiesto 1435 iterazioni e 49 predizioni OSCNN; B, 1400 iterazioni e 14 predizioni. La durata è scesa da 24:17 a 11:55 (-50.95%).

Il CV mediano è passato dal 5.92% al 7.66%. Le differenze di throughput sono entro il 5% in 6 benchmark su 14. La minore durata non garantisce risultati equivalenti.

## 4. Colli di bottiglia e implementazioni

`equalsIgnoreCase()` raggiunge un throughput 1.51-1.52 volte quello della variante con normalizzazione delle stringhe. Il comparatore tipizzato raggiunge 7.84-10.36 volte quello di `PropertyComparator`.

Emergono possibili costi associati alle conversioni delle stringhe e all'accesso dinamico alle proprietà, non confermati mediante profiling.

Le implementazioni sono equivalenti sui dati sperimentali, non necessariamente su tutti gli input. Il comparatore del benchmark è case-insensitive, quello attuale di Vet è case-sensitive.

## 5. Confronto storico prima/dopo

Il metodo `Vet.getSpecialties()` precedente al commit `ad449e9` è stato ricostruito temporaneamente, mantenendo invariato il resto del progetto.

| Implementazione | Throughput (ops/ms) |
|---|---:|
| Java Streams - BEFORE | 1474.54 ± 50.75 |
| ArrayList + sort - AFTER | 2081.38 ± 46.13 |

Con AMBER e iterazioni da 500 ms, entrambe le versioni hanno raggiunto Dynamic Halt dopo 100 osservazioni. La modifica del Lab 5 mostra un incremento del throughput del 41.15% (1.412x).

Il sorgente originale è stato ripristinato dopo la compilazione storica.

## 6. Limiti e riproducibilità

Un solo fork, campioni temporalmente correlati e possibili variazioni del carico limitano la generalizzabilità. Dynamic Halt non garantisce stabilità assoluta. Gli scenari JU2JMH possono comprendere più operazioni.
Surefire: solo 2 test su 9 superano 1 ms; selezione basata sulla rilevanza delle operazioni.

- [Conversione JU2JMH](lab6-ju2jmh/README.md)
- [AMBER e risultati](lab6-amber/README.md)
