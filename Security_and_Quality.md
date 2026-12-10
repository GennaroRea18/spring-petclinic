# Lab 8 - Security and Quality Report

## 1. Tool Integration

GitGuardian, Snyk and SonarQube Cloud are integrated into the Spring PetClinic GitHub Actions CI/CD pipeline using Java 17. GitGuardian scans commits for secrets. Snyk scans Maven dependencies, including tests (--dev), without applying ignore policies (--ignore-policy); High and Critical findings fail CI. SonarQube Cloud uses the Maven scanner and JaCoCo reports; on main pushes CI waits for the Quality Gate before publishing the JAR.

Authentication uses GitHub Secrets (GITGUARDIAN_API_KEY, SNYK_TOKEN, SONAR_TOKEN). Selected third-party actions are pinned to full commit SHAs. Codecov uploads coverage and JUnit reports. CodeQL, Dependabot and Dependency Review are retained; Dependency Review blocks newly introduced High/Critical vulnerabilities, while Dependabot reports existing default-branch alerts.

## 2. Security Findings

The initial Snyk scan reported 46 High/Critical findings (14 Critical, 32 High). Spring Boot was upgraded to 4.1.3, PostgreSQL to 42.7.15, Commons Codec to 1.23.0, Logback to 1.6.8 and Mockito to 5.25.0. Maven and Gradle versions were aligned.

The JAXB vulnerability (CVE-2026-92877) was addressed by replacing the affected runtime with EclipseLink MOXy 4.0.10, validated by XML regression and provider tests. The temporary Snyk exception in issue #35 was removed. Jakarta Validation API was upgraded to 4.0.0-M1 to address SNYK-JAVA-JAKARTAVALIDATION-20936881.

Checkstyle and NoHTTP dependencies were remediated, including Guava 33.7.2-jre, Plexus Utils and Commons BeanUtils. Gradle dependency locks were updated. Maven plugin dependencies were also secured. Upgrading JGit and JGit SSH Apache to 7.8.1.202611041320-r removed EdDSA 0.3.0 (CVE-2020-36843) from the loaded build-tool class realms.

Final local validation (2026-12-10): Snyk reported zero issues at Low or higher, with ignore policies disabled, across Maven (172 dependencies), Gradle Full (208), Checkstyle (38), production runtime (107) and test runtime (163). OSV returned zero advisories for 199 unique package/version pairs from 13 Maven plugin/extension realms and the censused Gradle NoHTTP configurations. These counts describe overlapping scan scopes, not a guarantee of absolute security.

GitGuardian flagged a Docker Compose required-variable expression; manual inspection found no secret and classified it as a false positive. Further improvements included DTO-based MVC binding, mass-assignment protection, safer configuration logging, removal of hardcoded Kubernetes credentials, resource limits and service account hardening.

## 3. Code Quality Metrics

Earlier SonarQube remediation reduced 61 open issues to zero without accepting issues. The following measurements are from the previously validated baseline, not a new scan of the final build-tool changes.

| Metric | Baseline |
| --- | --- |
| Quality Gate | Passed |
| Security / Reliability / Maintainability | A / A / A |
| Open / accepted issues | 0 / 0 |
| Security hotspots | 0 |
| Overall coverage | 96.9% |
| New code coverage | 97.5% |
| Overall / new code duplication | 0.0% |

Integration tests, DTO reuse, Thymeleaf accessibility and translations were improved. Final local Maven and Gradle builds each passed 133 tests, with zero failures, errors or skips. Maven Checkstyle reported zero violations; JaCoCo gates passed (80% line, 75% branch, 100% class coverage per package). SBOM and git.properties generation succeeded. Earlier PIT results were 98% line coverage, 93% mutation coverage and 94% test strength; five domain JMH benchmarks ran successfully.

## 4. Lessons Learned and Limitations

Complementary controls and regression tests are essential: a green Quality Gate is not proof that all dependencies are safe. Vulnerabilities should be fixed rather than hidden by ignore rules or weaker gates.

SonarQube previously reported a Low risk in HdrHistogram 2.2.2 (CVE-2026-14686), still present in the dependency tree; its status must be rechecked. Jakarta Validation 4.0.0-M1 is a prerelease not officially supported by Hibernate Validator 9.1; migrate to a compatible stable release when available. Generated AOT formatting/Checkstyle tasks remain disabled in Gradle. Oracle-specific analysis, the optional Arcmutate extension and real Kubernetes deployment were not fully validated.

The prior CI validation is documented below. Final CI and dashboard checks for the build-tool remediation remain pending until integration into main.

https://github.com/GennaroRea18/spring-petclinic/actions/runs/48282888678
