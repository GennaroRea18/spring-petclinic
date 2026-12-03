
# Lab 7 - Analisi della sicurezza del codice integrata in GitHub

## 1. Code Scanning

Il workflow `.github/workflows/codeql-analysis.yml` utilizza CodeQL v4 in modalità Advanced Setup per l'analisi statica di sicurezza e qualità.

- Linguaggio: `java-kotlin`.
- Query suite: `security-and-quality`.
- Runner: Ubuntu, Temurin Java 17.
- Build manuale: `./mvnw -B -ntp clean compile -DskipTests`.
- Trigger: push e PR su `main` e `lab`, lunedì alle 06:30 UTC e avvio manuale.
- Permessi: lettura di contenuti e Actions, scrittura degli eventi di sicurezza.

I risultati sono pubblicati in Code Scanning. La scansione programmata sarà operativa dopo il merge su `main`.

## 2. Secret Scanning

Secret Protection e Push Protection sono abilitate a livello di repository, con i pattern predefiniti di GitHub e senza pattern personalizzati.

Il file `.env` è escluso dal versionamento. Le credenziali PostgreSQL dei test sono generate dinamicamente e mascherate nei log. Le credenziali Codecov e Docker Hub sono gestite tramite GitHub Actions Secrets. È vietato pubblicare credenziali reali.

## 3. Dependabot

Dependency Graph, Dependabot Alerts e Security Updates sono abilitati. Il file `.github/dependabot.yml` configura:

| Ecosistema | Frequenza | Limite PR |
|---|---|---:|
| Maven | Giornaliera, feriali | 10 |
| GitHub Actions | Settimanale, lunedì | 5 |

Entrambi i controlli sono programmati alle 08:00 (Europe/Rome). Le PR sono assegnate a GennaroRea18 e GB-25, con prefissi `deps` e `ci` e indicazione dello scope.

Il file `.github/CODEOWNERS` sostituisce l'opzione `reviewers`, non più supportata, definendo la responsabilità condivisa di dipendenze e workflow. I Version Updates saranno verificati dopo il merge sul branch predefinito `main`.

## 4. Integrazione CI/CD e Quality Gates

La pipeline integra Maven, JUnit, Checkstyle, JaCoCo, Codecov, CodeQL e Dependency Review. I report dei test e della coverage sono conservati come artifact.

Dependency Review blocca le nuove vulnerabilità High e Critical. Il report Dependabot consulta le API con `vulnerability-alerts: read`, senza PAT aggiuntivi, e segnala gli alert High e Critical esistenti senza impedire l'integrazione delle correzioni.

Il ruleset su `lab` impone PR, risoluzione delle conversazioni, aggiornamento rispetto al branch di destinazione, controlli CI e risultati CodeQL obbligatori; protegge inoltre da cancellazioni e force push.

Il gate CodeQL blocca alert di sicurezza High/Critical e segnalazioni standard Error. JaCoCo impone per package almeno 80% di Line Coverage, 75% di Branch Coverage e 100% di Class Coverage.

La configurazione sarà estesa a `main` dopo la validazione finale. Il deployment Docker Hub resta limitato a `main`.

## 5. Politica di sicurezza

- Correggere prioritariamente le vulnerabilità Critical e High; valutare Medium e Low secondo impatto e sfruttabilità.
- Revisionare le PR Dependabot per compatibilità, changelog e sicurezza; integrarle solo dopo il superamento dei controlli, favorendo la revisione reciproca.
- Revocare e ruotare subito i segreti esposti, aggiornare i servizi e verificare eventuali accessi non autorizzati.
- Chiudere gli alert senza correzione solo con motivazione documentata.
- Preservare Java 17 e le soglie di qualità; verificare le correzioni con nuove scansioni e test di regressione.

## 6. Metriche di sicurezza

Risultati della validazione del 03/12/2026 su `lab`:

| Metrica | Prima | Dopo |
|---|---:|---:|
| CodeQL Critical | 0 | 0 |
| CodeQL High | 0 | 0 |
| CodeQL Medium | 0 | 0 |
| CodeQL Low | 0 | 0 |
| CodeQL Error | 0 | 0 |
| CodeQL Warning | 0 | 0 |
| CodeQL Note | 3 | 0 |
| Test superati | 120 | 121 |
| Line Coverage | 97,61% | 97,61% |
| Branch Coverage | 89,86% | 89,73% |
| Class Coverage | 100% | 100% |

Risolti automaticamente 3/3 alert: parametro inutilizzato, esposizione della lista interna e annotazione `@Override` mancante. Aggiunto un test di regressione per la copia difensiva. Nessun test fallito, con errori o saltato.

- Secret Scanning: 0 alert aperti e 0 chiusi.
- Dependabot sul `main` iniziale: 0 Critical, High, Medium e Low.
- Remediation: tutti i problemi di qualità risolti nella stessa giornata; durata esatta non misurata. Tempo di risoluzione delle vulnerabilità di sicurezza: N/A (nessuna rilevata).

## 7. GitHub Skills e limitazioni

Completati Supply Chain Security, Introduction to CodeQL e Introduction to Secret Protection.

Ship with Quality non completato per indisponibilità di GitHub Code Quality sulla repository personale. Gli obiettivi formativi sono stati affrontati con CodeQL, Checkstyle, JaCoCo, Codecov e ruleset, senza attestare il completamento ufficiale.
