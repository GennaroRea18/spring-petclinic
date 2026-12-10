# Lab 8 - Security and Quality Report

## 1. Tool Integration

GitGuardian, Snyk and SonarQube Cloud were integrated into
the Spring PetClinic CI/CD pipeline using GitHub Actions
and Java 17.

GitGuardian scans commits for exposed secrets. Snyk performs
Software Composition Analysis of Maven dependencies,
including test dependencies (--dev), without policy
exceptions (--ignore-policy). High and Critical findings
block the pipeline.

SonarQube Cloud uses the Maven scanner with extended source
analysis and JaCoCo coverage reports. The pipeline waits
for the Quality Gate result before publishing the JAR.

Authentication uses GitHub Secrets: GITGUARDIAN_API_KEY,
SNYK_TOKEN and SONAR_TOKEN. Third-party actions flagged
by SonarQube were pinned to full commit hashes.
Codecov was upgraded to v7.1.1 for coverage and JUnit reports.
Existing CodeQL, Dependabot and Dependency Review controls
were preserved.

## 2. Security Findings

The initial Snyk scan identified 46 High/Critical findings
(14 Critical and 32 High). Spring Boot was upgraded to
4.1.3, PostgreSQL to 42.7.15, Commons Codec to 1.23.0,
Logback to 1.6.8 and Mockito to 5.25.0. Maven and Gradle
dependency versions were aligned.

The remaining JAXB vulnerability (CVE-2026-92877) was
addressed by replacing the affected JAXB runtime with
EclipseLink MOXy 4.0.10. Regression tests verified XML
serialization and the actual JAXB provider. The temporary
Snyk exception tracked in GitHub Issue #35 was removed.

Jakarta Validation API was upgraded from 3.1.1 to 4.0.0-M1 to remediate the remaining Low vulnerability (SNYK-JAVA-JAKARTAVALIDATION-20936881). Maven and Gradle versions were aligned and the Gradle lockfile was selectively updated.

Full Snyk scans without severity thresholds or policy exceptions detected zero vulnerabilities across 172 Maven, 108 Gradle runtime and 163 Gradle test dependencies. Both build systems passed all 133 tests, including database integration tests.

The previous SonarQube dependency analysis identified one Low risk in HdrHistogram 2.2.2 (CVE-2026-14686).

GitGuardian historical scanning flagged a Docker Compose
required-variable expression as a potential password.
Manual inspection confirmed that the expression contained
no secret. It was classified as a false positive.

Additional improvements included secure DTO-based MVC
binding, protection against mass assignment, prevention
of sensitive configuration logging, removal of hardcoded
Kubernetes credentials, container resource constraints,
service account hardening and Gradle dependency locking.

## 3. Code Quality Metrics

Extended SonarQube analysis identified 61 open issues on
the remediation branch. Subsequent corrections reduced
the number to zero, with no accepted issues.

The following SonarQube metrics refer to the validated baseline
before the final Jakarta Validation upgrade.

| Metric | Final result |
| --- | --- |
| Quality Gate | Passed |
| Security | A |
| Reliability | A |
| Maintainability | A |
| Open issues | 0 |
| Accepted issues | 0 |
| Security hotspots | 0 |
| Overall coverage | 96.9% |
| New code coverage | 97.5% |
| Overall and new code duplication | 0.0% |

Integration tests were strengthened with meaningful
assertions. DTO duplication was removed, Thymeleaf
accessibility and internationalization were improved,
and corrupted UTF-8 translations were corrected.

Regression validation: Maven and Gradle each passed all
133 tests, with zero failures, errors or skipped tests.
PIT achieved 98% line coverage, 93% mutation coverage and
94% test strength, preserving the original 80% thresholds.
JMH identified 15 benchmarks; five domain benchmarks
were successfully executed.

CI run #73 passed all executed steps, including Snyk,
GitGuardian, SonarQube and Codecov uploads.

## 4. Lessons Learned

Security and quality require complementary controls:
secret scanning, dependency analysis, static analysis,
secure coding and regression testing.

A successful Quality Gate alone does not guarantee that
the entire codebase is free of issues. Both new and overall
code must be reviewed. Vulnerabilities should be remediated
rather than hidden through exclusions or weaker thresholds.

Residual limitations are documented transparently.
One previously detected Low dependency risk remains under observation. Jakarta Validation 4.0.0-M1 is a prerelease and is not officially supported by Hibernate Validator 9.1. Its adoption was validated through regression testing and security scans. Migration to a compatible stable release is recommended when available.
The PL/SQL analyzer lacks an Oracle Data Dictionary, which
limits four rules; PetClinic does not use Oracle.
The optional Arcmutate Spring extension was not installed.
Kubernetes deployment on a real cluster was not validated.

These results were validated on lab8-final-security-remediation.
Final integration checks on main remain required.

Validation evidence:
https://github.com/GennaroRea18/spring-petclinic/actions/runs/48282888678