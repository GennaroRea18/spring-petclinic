
# Lab 7 - Analisi della sicurezza del codice integrata in GitHub

## 1. Code Scanning

Il workflow `.github/workflows/codeql-analysis.yml` utilizza CodeQL v4 (Advanced Setup).

- Linguaggio: `java-kotlin`.
- Query suite: `security-and-quality`.
- Runner: Ubuntu, Temurin Java 17.
- Build manuale: `./mvnw -B -ntp clean compile -DskipTests`.
- Trigger: push e PR su `main` e `lab`, lunedì alle 06:30 UTC e avvio manuale.
- Permessi: lettura di contenuti e Actions, scrittura degli eventi di sicurezza.

L'analisi statica di sicurezza e qualità è stata validata su entrambi i branch.

## 2. Secret Scanning

Secret Protection e Push Protection sono attive, con pattern predefiniti e senza pattern personalizzati. Il file `.env` è escluso dal versionamento. Le credenziali PostgreSQL dei test sono generate dinamicamente e mascherate nei log; quelle di Codecov e Docker Hub sono gestite tramite GitHub Actions Secrets.

## 3. Dependabot

Dependency Graph, Alerts, Security Updates e Version Updates sono attivi. Il file `.github/dependabot.yml` configura:

| Ecosistema | Frequenza | Limite PR |
|---|---|---:|
| Maven | Giornaliera, feriali | 10 |
| GitHub Actions | Settimanale, lunedì | 5 |

Orario: 08:00 Europe/Rome. Assignees: GennaroRea18 e GB-25. Prefissi dei commit: `deps` e `ci`, con scope. `CODEOWNERS` sostituisce l'opzione `reviewers` e definisce la responsabilità condivisa di dipendenze e workflow.

Entrambi gli ecosistemi generano PR verso `main`, branch predefinito. La PR #29 (`upload-artifact` v7) è stata revisionata e integrata dopo controlli positivi. La PR #22 (Maven) non è stata integrata per il fallimento di CI e CodeQL.

## 4. Integrazione CI/CD e Quality Gates

La pipeline integra Maven, JUnit, Checkstyle, JaCoCo, Codecov, CodeQL e Dependency Review. Quest'ultimo blocca nuove vulnerabilità High/Critical nelle PR. Il report Dependabot usa le API con `vulnerability-alerts: read`, senza PAT aggiuntivi, e segnala gli alert High/Critical esistenti senza bloccare il merge.

Il ruleset prevede PR, controlli CI e risultati CodeQL obbligatori, protezione da cancellazioni e force push. CodeQL blocca alert di sicurezza High/Critical e segnalazioni standard Error. JaCoCo impone per package soglie minime: linee 80%, branch 75%, classi 100%.

Le modifiche del laboratorio sono state validate su `lab` e integrate in `main`. Il deployment Docker Hub è riservato a `main`.

## 5. Politica di sicurezza

- Correggere prioritariamente Critical e High; valutare Medium e Low per impatto e sfruttabilità.
- Revisionare le PR Dependabot per compatibilità, changelog e sicurezza; integrarle solo dopo controlli positivi, favorendo la revisione reciproca.
- Revocare e ruotare subito i segreti esposti, aggiornare i servizi e verificare accessi non autorizzati.
- Archiviare alert senza correzione solo con motivazione documentata.
- Preservare Java 17 e le soglie di qualità; verificare le correzioni con scansioni e test di regressione.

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

Risolti 3/3 alert: parametro inutilizzato, esposizione della lista interna e `@Override` mancante. Aggiunto un test di regressione per la copia difensiva. Nessun test fallito, con errori o saltato.

Risultati finali:

- CodeQL su `main`: 0 alert aperti.
- Secret Scanning: 0 aperti e 0 chiusi.
- Dependabot su `main`: 0 Critical, High, Medium e Low.
- CI/CD, CodeQL, Docker Build e PITest: SUCCESS.
- Remediation dei problemi di qualità nella stessa giornata; durata esatta non misurata.
- Tempo di remediation delle vulnerabilità: N/A (nessuna rilevata).

## 7. GitHub Skills e limitazioni

Completati Secure your repository supply chain, Introduction to CodeQL e Introduction to Secret Scanning. Ship with Quality non completato per indisponibilità di GitHub Code Quality; obiettivi affrontati con CodeQL, Checkstyle, JaCoCo, Codecov e ruleset.

Dependabot genera PR, ma alcuni job riportano `PR for branch already exists`; risoluzione definitiva non confermata. PITest ha esito positivo con warning di deprecazione di checkout e setup-java v4.
