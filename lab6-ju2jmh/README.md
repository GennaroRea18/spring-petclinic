
# Evidenze della conversione con JU2JMH

## 1. Ambiente di esecuzione

- JDK: Eclipse Temurin 17.0.21.1
- Gradle Wrapper: 7.4.2
- Sistema operativo: Windows 11
- Convertitore: https://github.com/alniniclas/junit-to-jmh
- Commit del convertitore: `7c232dadb7dde0cdd31087e75696c0d12da13643`
- Modalità di conversione: `--ju-runner-benchmark`

## 2. Classi di test selezionate

- `org.springframework.samples.petclinic.owner.OwnerUnitTest`: 6 metodi di test.
- `org.springframework.samples.petclinic.owner.PetUnitTest`: 3 metodi di test.

Queste classi verificano operazioni del dominio relative alla ricerca degli animali, alla gestione delle collezioni, alla registrazione delle visite, alla gestione delle eccezioni e alle proprietà delle entità.

## 3. Procedura di conversione

Il convertitore è stato clonato ed eseguito separatamente dalla repository Spring PetClinic.

Il comando di conversione utilizza i seguenti argomenti:

```bash
./gradlew :converter:run --args="--ju-runner-benchmark <sourcePath> <classPath> <outputPath> org.springframework.samples.petclinic.owner.OwnerUnitTest org.springframework.samples.petclinic.owner.PetUnitTest"
```

I percorsi indicati fanno riferimento a:

- `sourcePath`: directory `src/test/java` di Spring PetClinic.
- `classPath`: directory `target/test-classes` e `target/classes` di Spring PetClinic, separate da un punto e virgola.
- `outputPath`: directory destinata a contenere i sorgenti Java generati.

La conversione è stata completata correttamente e ha generato nove metodi di benchmark JMH, distribuiti in due classi Java.

## 4. Sorgenti generati

La directory `generated` contiene l'output originale e non modificato prodotto da JU2JMH.

I file generati sono conservati come evidenza dell'avvenuta conversione automatica e sono intenzionalmente esclusi dalla compilazione dell'applicazione.

## 5. Revisione e adattamento dei benchmark

I benchmark generati delegano l'esecuzione dei test al JUnit Platform Launcher. Questo approccio include il costo computazionale aggiuntivo associato all'individuazione e all'esecuzione dei test mediante l'infrastruttura JUnit.

I benchmark sperimentali presenti nella directory `src/jmh/java` implementano direttamente gli scenari di test corrispondenti, evitando l'overhead dell'infrastruttura JUnit.

Gli adattamenti effettuati comprendono:

- Estrazione delle operazioni di inizializzazione dei test e inserimento nei metodi di setup di JMH.
- Invocazione diretta delle operazioni del dominio.
- Sostituzione delle asserzioni JUnit con il consumo dei risultati mediante Blackhole, dove appropriato.
- Verifica esplicita delle eccezioni attese.
- Gestione controllata dello stato dei benchmark.
- Configurazione della modalità throughput, delle iterazioni di warm-up, delle misurazioni e dei fork.
- Integrazione con AMBER mediante l'annotazione `@DynamicHalt`.

I test JUnit originali non sono stati modificati durante la procedura di conversione e continuano a garantire la verifica funzionale delle operazioni analizzate.

La suite sperimentale utilizzata per i due esperimenti principali è composta da nove benchmark derivati dai test e successivamente adattati, oltre a cinque benchmark del dominio implementati manualmente.
