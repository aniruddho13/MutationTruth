# References and prior work

- [MutationKills](https://github.com/spideruci/MutationKills) describes the artifact for the ISSTA 2023 paper *To Kill A Mutant — An Empirical Study of Mutation Testing Kills*. Its README documents ten subject programs and reproducible experiments. MutationTruth uses a separate set of teaching fixtures and examines matched trials and failure fingerprints. The pilot does not replicate that study.
- [PIT](https://pitest.org/), [Maven integration](https://pitest.org/quickstart/maven/) and [operator reference](https://pitest.org/quickstart/mutators/) describe configuration, target globs and mutators. The project pins the [1.17.4 engine source](https://repo.maven.apache.org/maven2/org/pitest/pitest/1.17.4/pitest-1.17.4-sources.jar) for the Gregor adapter.
- [JUnit 5.11.4 User Guide](https://junit.org/junit5/docs/5.11.4/user-guide/) covers Launcher API, discovery selectors, listeners and extension registration.
- [JaCoCo Maven plugin](https://www.jacoco.org/jacoco/trunk/doc/maven.html) documents report generation.
- [SciPy binomtest](https://docs.scipy.org/doc/scipy/reference/generated/scipy.stats.binomtest.html) documents the exact test used on discordant pairs. [Scikit-learn DBSCAN](https://scikit-learn.org/stable/modules/generated/sklearn.cluster.DBSCAN.html) describes density-based clustering and noise.
- [Spring Security](https://docs.spring.io/spring-security/reference/), [FastAPI](https://fastapi.tiangolo.com/) and [Docker Compose](https://docs.docker.com/compose/) provide the framework and deployment references.

Results in this repository were measured on the bundled code. No third-party experimental dataset or result was imported.
