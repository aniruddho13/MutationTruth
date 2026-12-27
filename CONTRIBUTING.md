# Contributing

Use a branch and describe the affected measurement, user workflow or safety boundary in a pull request. Include a failing example for regressions. Run the commands in [the test plan](documentation/TEST_PLAN.md) relevant to the change.

When changing PIT versions, verify the complete identifier, loaded hashes, positive and negative boundary controls, and unsupported status handling. When changing a statistical rule, include the denominator, missing-data behavior, counterexample and effect on the held-out pilot. Use a new Flyway migration for persisted schema changes.

Keep credentials, reports, caches and generated Java targets out of Git. Do not add upload or arbitrary command execution endpoints. Use Prettier for the UI, Black for Python and Google Java Format for application Java. Review [the license notice](LICENSE) before contributing.
