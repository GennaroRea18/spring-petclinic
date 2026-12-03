
# Lab 7 - Analisi della sicurezza del codice integrata in GitHub

## 1. Code Scanning

Il workflow `.github/workflows/codeql-analysis.yml` utilizza CodeQL v4 in modalità Advanced Setup.

- Linguaggio: `java-kotlin`; query suite: `security-and-quality`.
- Runner: Ubuntu con Temurin Java 17.
- Build manuale: `./mvnw -B -ntp clean compile -DskipTests`.
- Trigger: push e PR su `main` e `lab`, scansione settimanale il lunedì alle 06:30 UTC e avvio manuale.
- Permessi: `contents: read`, `actions: read`, `security-events: write`.

I risultati sono pubblicati in GitHub Code Scanning. Il workflow è validato su entrambi i branch; le scansioni periodiche sono configurate su `main`.

## 2. Secret Scanning

Secret Protection e Push Protection sono attive: rilevano segreti supportati nel codice e nella cronologia e ne ostacolano l'introduzione tramite push. Pattern predefiniti, nessun pattern personalizzato.

Il file `.env` è escluso dal versionamento. Le credenziali PostgreSQL dei test sono generate dinamicamente e mascherate nei log; quelle di Codecov e Docker Hub sono gestite tramite GitHub Actions Secrets.

## 3. Dependabot

Dependency Graph, Alerts, Security Updates e Version Updates sono attivi. Il file `.github/dependabot.yml` configura:

| Ecosistema | Frequenza | Limite PR |
|---|---|---:|
| Maven | Giornaliera, feriali | 10 |
| GitHub Actions | Settimanale, lunedì | 5 |

Orario: 08:00 Europe/Rome. Assignees: GennaroRea18 e GB-25. Prefissi dei commit: `deps` e `ci`, con scope. `CODEOWNERS` sostituisce l'opzione `reviewers` per la revisione di dipendenze e workflow.

Entrambi gli ecosistemi generano PR verso `main`, branch predefinito. La PR #29 (`upload-artifact` v7) è stata revisionata e integrata dopo cinque controlli positivi; CI/CD, CodeQL, Docker Build e PITest post-merge riusciti. La PR #22 (Maven) è rimasta non integrata per errori in CI e CodeQL.

Alcuni job hanno riportato `PR for branch already exists`: la creazione di PR funziona, ma la risoluzione dell'errore non è confermata.

## 4. Integrazione CI/CD e Quality Gates

La pipeline integra Maven, JUnit, Checkstyle, JaCoCo, Codecov, CodeQL e Dependency Review. I report dei test e della coverage sono conservati come artifact.

Dependency Review blocca le nuove vulnerabilità High/Critical nelle PR. Il report Dependabot interroga le API con `vulnerability-alerts: read`, senza PAT aggiuntivi, conteggia gli alert aperti per severità e segnala quelli High/Critical. Non blocca il merge per alert preesistenti, favorendone la correzione.

Il ruleset impone PR, controlli CI (build, Dependency Review, report Dependabot) e risultati CodeQL obbligatori, protezione da cancellazioni e force push sui branch configurati. CodeQL blocca alert di sicurezza High/Critical e segnalazioni standard Error. JaCoCo impone per package soglie minime: linee 80%, branch 75%, classi 100%.

Modifiche validate su `lab` e integrate in `main`. Dependency Review opera prima del merge; CI e CodeQL verificano anche i push. Il deployment Docker Hub è riservato a `main`. PITest validato dopo la PR #29; restano warning di deprecazione di checkout e setup-java v4.

## 5. Politica di sicurezza

- Correggere prioritariamente Critical e High; valutare Medium e Low per impatto e sfruttabilità.
- Analizzare dipendenze coinvolte, versioni corrette e compatibilità con Java 17; esaminare changelog e diff delle PR Dependabot.
- Integrare gli aggiornamenti solo dopo controlli positivi e revisione, evitando merge automatici indiscriminati.
- Revocare e ruotare subito i segreti esposti, aggiornare i servizi, rimuovere i segreti dal codice e verificare accessi non autorizzati.
- Archiviare alert senza correzione solo con motivazione documentata.
- Verificare le correzioni con nuove scansioni e test di regressione, preservando le soglie di qualità.

## 6. Metriche di sicurezza

Validazione del 03/12/2026:

| Metrica | Prima (lab) | Dopo (lab) |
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

Risolti 3/3 alert (100%): parametro inutilizzato, esposizione della lista interna e `@Override` mancante. Aggiunto un test di regressione per la copia difensiva. Nessun test fallito, con errori o saltato.

- CodeQL su `main`: 0 alert aperti.
- Secret Scanning: 0 aperti e 0 chiusi.
- Dependabot su `main`: 0 Critical, High, Medium e Low.
- CI/CD, CodeQL, Docker Build e PITest: SUCCESS.
- Remediation dei problemi di qualità nella stessa giornata; durata esatta non misurata.
- Tempo di remediation delle vulnerabilità: N/A (nessuna rilevata).

Zero alert non garantisce l'assenza assoluta di vulnerabilità.
