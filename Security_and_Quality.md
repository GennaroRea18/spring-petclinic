# Lab 8 - Security and Quality Report

## 1. Tool Integration

GitGuardian, Snyk and SonarQube Cloud run in GitHub Actions with Java 17. GitGuardian scans for secrets; Snyk scans Maven dependencies including tests (--dev), without ignore policies, and fails CI on High/Critical findings. Sonar uses Maven and JaCoCo; main pushes wait for the Quality Gate. Authentication uses GitHub Secrets. Selected actions are pinned to commit SHAs. Codecov, CodeQL, Dependabot and Dependency Review are retained. Dependency Review blocks newly introduced High/Critical findings; Dependabot reports default-branch alerts.

## 2. Security Findings and Remediation

The initial Snyk scan reported 46 High/Critical findings (14 Critical, 32 High). Spring Boot 4.1.3, PostgreSQL JDBC 42.7.15, Commons Codec 1.23.0, Logback 1.6.8 and Mockito 5.25.0 were aligned across Maven and Gradle. Replacing JAXB with EclipseLink MOXy 4.0.10 addressed CVE-2026-92877; XML regression/provider tests passed and the temporary exception (#35) was removed. Jakarta Validation API 4.0.0-M1 addressed SNYK-JAVA-JAKARTAVALIDATION-20936881.

Checkstyle/NoHTTP and Maven plugin dependencies were remediated, including Guava 33.7.2-jre, Plexus Utils and Commons BeanUtils. Gradle locks were updated. JGit and JGit SSH Apache 7.8.1.202611041320-r removed EdDSA 0.3.0 (CVE-2020-36843) from loaded Maven plugin realms.

On 2026-12-10, Snyk reported zero findings at Low or higher without ignore policies across Maven (172 dependencies), Gradle Full (208), Checkstyle (38), production runtime (107) and test runtime (163). OSV reported zero advisories for 199 unique package/version pairs from 13 Maven realms and censused Gradle NoHTTP configurations. Scan scopes overlap. GitHub dashboards showed zero open Dependabot, CodeQL and secret scanning alerts. GitGuardian classified a Docker Compose required-variable expression as a false positive after manual review. DTO-based binding, mass-assignment protection, safer logging and infrastructure credential management were improved.

## 3. Code Quality and Validation

CI #83 (136d2db0) and #91 (d5a1385, PR #40) passed, including Sonar. Sonar remediation reduced 61 open issues to zero without accepts.

| Sonar metric | Result |
| --- | --- |
| Quality Gate | Passed |
| Security / Reliability / Maintainability | A / A / A |
| Open / accepted issues | 0 / 0 |
| Security hotspots | 0 |
| Overall / new code coverage | 96.9% / 97.59% |
| Overall / new code duplication | 0.0% / 0.0% |

Maven and Gradle each passed 133 tests, with no failures, errors or skips. Maven Checkstyle and JaCoCo gates passed (80% line, 75% branch, 100% class coverage per package). SBOM and git.properties generation succeeded. Earlier PIT: 98% line coverage, 93% mutation coverage, 94% test strength; five domain JMH benchmarks ran successfully. Main and lab had identical Git trees after synchronization.

## 4. Infrastructure Hardening

Temurin 17 moved from Ubuntu Jammy to Noble with OS updates and UID/GID 10001, retaining curl. Local AMD64 image scans: Snyk OS advisories fell from 29 to 21 (18 Medium, 3 Low); Trivy OS CVE/package findings fell from 180 to 59 (44 Medium, 15 Low), including 3 High to zero. Both found zero Critical/High or Java vulnerabilities in the candidate; no fixes were indicated for remaining OS findings. glibc was updated to 2.39-0ubuntu8.13. UBI was rejected because Snyk detected zero packages despite an RPM inventory of 149.

Snyk IaC reported 12 to zero findings across two candidate manifests without ignores. Both use non-root UIDs, read-only roots, dropped capabilities, no privilege escalation and writable volumes. Docker H2 smoke test passed. Kubernetes 1.34.1 local test: PostgreSQL 18.4 and PetClinic both 1/1 Ready, zero restarts, HTTP 200, live/ready UP, and SQL count of 10 owners. Local testing used a locally built image and ClusterIP. Docker Build #20 published AMD64/ARM64; OCI revision matched d5a1385. Published AMD64 Snyk: 18 Medium, 3 Low OS findings; zero in 102 identified Java dependencies, with incomplete identification.

## 5. Lessons and Limitations

A green gate is not proof of absolute security. Sonar still reports one disputed Low dependency risk (HdrHistogram 2.2.2, CVE-2026-14686); it remains open. OS residual findings were not suppressed. Jakarta Validation 4.0.0-M1 is a prerelease; migrate to a supported stable version when available. Gradle generated AOT Checkstyle remains disabled. Oracle PL/SQL data dictionary and optional Arcmutate were not configured. Kubernetes is a demo with ephemeral database storage; PostgreSQL rules confirmed local/loopback trust and SCRAM-SHA-256 for other network connections. Production, ARM64 runtime and registry-image startup remain untested. PR #17: Java 21 incompatibility; #22: NoHTTP; #21: superseded Mockito update.

Baseline commit: https://github.com/GennaroRea18/spring-petclinic/commit/136d2db0f03119bc923f89dad926904f734098f3
