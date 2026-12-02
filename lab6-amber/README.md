
# AMBER e JPT - Riproducibilità degli esperimenti

## 1. Ambiente sperimentale

- Sistema operativo: Windows 11
- JDK: Eclipse Temurin 17.0.21.1
- JMH: 1.37-extended
- Modello di predizione: OSCNN
- Dispositivo di esecuzione del modello: CPU
- Host JPT: 127.0.0.1
- Porta JPT: 5001
- Immagine Docker: jpt-service:lab6

## 2. Codice sorgente AMBER e correzioni locali

Repository ufficiale:

https://github.com/AntonioTrovato/AMBER

Commit di riferimento:

`dcc5c654be1e87bf78079830b27c6a67eb8b8d25`

Il file JAR di AMBER incluso in Spring PetClinic si trova in:

`libs/jmh-core-1.37-all.jar`

SHA-256:

`B13F082D9AA3956C158FE66F870123131A2206E4702E21BE867AF3685CB88D0D`

Il file `amber-oscnn.patch` contiene le correzioni locali necessarie per eseguire il servizio JPT:

- `setup.py`: caricamento del modello OSCNN su CPU e associazione alla corretta voce del dizionario dei modelli.
- `wrap_oscnn.py`: caricamento del checkpoint PyTorch sul dispositivo selezionato e conversione del modello in doppia precisione.
- `service.py`: rimozione delle importazioni TensorFlow non necessarie che interferivano con l'inizializzazione di PyTorch e restituzione del codice HTTP 503 per i modelli di predizione disabilitati.

In questa configurazione sperimentale è abilitato esclusivamente OSCNN. I modelli FCN e Rocket non sono supportati dalla configurazione modificata del servizio.

## 3. Compilazione e configurazione di JPT

Eseguire i seguenti comandi PowerShell dalla directory principale della repository Spring PetClinic.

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

Questi comandi presuppongono una nuova clonazione della repository AMBER e un motore Docker in esecuzione.

Avviare il container JPT:

```powershell
docker run -d --name jpt-lab6 `
    -p 127.0.0.1:5001:5001 `
    jpt-service:lab6 `
    python -u service.py
```

Verificare il funzionamento del servizio:

```powershell
docker logs --tail 100 jpt-lab6

Invoke-RestMethod `
    -Uri "http://127.0.0.1:5001/" `
    -Method Get
```

Verificare l'inferenza di OSCNN utilizzando 100 osservazioni:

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

Il servizio dovrebbe restituire un oggetto JSON contenente il campo booleano `steady`.

Durante gli esperimenti originali, l'immagine Docker è stata compilata prima che le correzioni locali fossero completate. I tre file Python corretti sono stati quindi montati nel container mediante bind mount in sola lettura.

La compilazione di una nuova immagine dopo l'applicazione della patch incorpora direttamente gli stessi sorgenti corretti.

## 4. Compilazione della suite di benchmark

Tornare nella repository Spring PetClinic e installare la libreria JMH estesa nella repository Maven locale.

```powershell
cd $project

.\mvnw.cmd install:install-file `
    "-Dfile=libs/jmh-core-1.37-all.jar" `
    "-DgroupId=org.openjdk.jmh" `
    "-DartifactId=jmh-core" `
    "-Dversion=1.37-extended" `
    "-Dpackaging=jar"
```

Compilare il JAR eseguibile contenente i benchmark:

```powershell
.\mvnw.cmd -B clean package -Pbenchmarks -DskipTests

java -jar target/benchmarks.jar -l
```

La suite definitiva contiene 15 metodi di benchmark:

- Cinque benchmark del dominio implementati manualmente.
- Nove benchmark derivati da JU2JMH e successivamente adattati.
- Un benchmark dedicato al confronto storico delle prestazioni.

Il benchmark per il confronto storico è stato aggiunto dopo le due esecuzioni sperimentali principali.

## 5. Riproduzione degli esperimenti principali

Gli esperimenti principali includono i 14 metodi di benchmark originali, escludendo `VetHistoricalBenchmark`.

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

Questi comandi consentono di riprodurre le configurazioni sperimentali utilizzate.

I valori esatti di throughput possono differire a causa della variabilità della JVM, dell'hardware e del sistema operativo.

## 6. Confronto storico delle prestazioni

Il confronto storico misura direttamente il metodo di produzione `Vet.getSpecialties()` attraverso `VetHistoricalBenchmark`.

L'implementazione precedente alla modifica, denominata BEFORE, viene recuperata dal commit genitore di `ad449e9`, antecedente alle modifiche introdotte durante il Lab 5.

```powershell
git show "ad449e9^:src/main/java/org/springframework/samples/petclinic/vet/Vet.java"
```

L'implementazione storica del metodo è la seguente:

```java
public List<Specialty> getSpecialties() {
    return getSpecialtiesInternal().stream()
        .sorted(Comparator.comparing(NamedEntity::getName))
        .collect(Collectors.toList());
}
```

Per riprodurre il confronto storico:

1. Creare una copia di sicurezza del file `Vet.java` attuale.
2. Sostituire temporaneamente soltanto il corpo del metodo `getSpecialties()` con l'implementazione storica.
3. Aggiungere l'importazione `java.util.stream.Collectors` e rimuovere l'importazione inutilizzata `java.util.ArrayList`.
4. Preservare i terminatori di riga LF e le annotazioni JML esistenti.
5. Compilare il JAR dei benchmark utilizzando il profilo Maven `benchmarks`.
6. Copiare il JAR risultante in una directory esterna alla cartella Maven `target`.
7. Ripristinare il file `Vet.java` originale, mantenendolo identico byte per byte.
8. Verificare che il file ripristinato coincida con la copia di sicurezza mediante SHA-256.
9. Compilare nuovamente il progetto e copiare il JAR relativo alla versione attuale, denominata AFTER.
10. Eseguire separatamente il seguente benchmark utilizzando ciascuno dei due JAR.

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

Sostituire i parametri segnaposto con i percorsi appropriati del JAR e del file di output.

È stata ricostruita esclusivamente l'implementazione storica del metodo. Tutte le altre classi di produzione e le configurazioni dei benchmark sono rimaste invariate.

Il benchmark inizializza 20 specializzazioni e verifica il corretto ordinamento naturale dei loro nomi prima dell'esecuzione dell'operazione misurata.

## 7. Evidenze sperimentali

### Esperimenti principali

La directory `results` contiene i risultati originali in formato JSON, i log di JMH, i log di JPT e i riepiloghi delle esecuzioni relative alle due configurazioni.

| Configurazione | Benchmark | Iterazioni effettive | Richieste OSCNN | Durata |
|---|---:|---:|---:|---:|
| 1000 ms | 14 | 1435 | 49 | 24:17 |
| 500 ms | 14 | 1400 | 14 | 11:55 |

Tutti i benchmark sono stati completati correttamente mediante Dynamic Halt.

### Confronto storico

La directory `historical` contiene le evidenze sperimentali delle versioni BEFORE e AFTER, oltre agli hash SHA-256 dei rispettivi JAR.

| Implementazione | Throughput (ops/ms) |
|---|---:|
| Java Streams - PRIMA | 1474.541 |
| ArrayList e sort - DOPO | 2081.377 |

Incremento del throughput osservato: 41.15%.

Ogni esecuzione ha utilizzato un singolo fork e ha conservato 100 osservazioni.

I risultati hanno carattere descrittivo e non devono essere interpretati come misurazioni ottenute da repliche indipendenti della JVM.

## 8. Arresto del servizio

Per arrestare il container JPT:

```powershell
docker stop jpt-lab6
```

Per riavviarlo:

```powershell
docker start jpt-lab6
```

I JAR sperimentali generati e l'immagine Docker non sono inclusi nella repository Spring PetClinic.

La dipendenza AMBER, la patch, il codice sorgente dei benchmark e le evidenze sperimentali forniscono le informazioni necessarie per ricostruire gli esperimenti.

I percorsi personali delle directory utente presenti nei log pubblicati sono stati anonimizzati. I risultati numerici e le osservazioni sperimentali sono rimasti invariati.
