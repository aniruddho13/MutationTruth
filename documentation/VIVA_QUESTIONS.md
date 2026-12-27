# Viva questions

1. **What does MutationTruth investigate?** It checks whether a test keeps failing specifically on a changed program.
2. **What is a mutant?** A version of a program with a small change.
3. **What makes a mutant killed?** A test that passes on the original detects a difference and fails on the mutant.
4. **What is a survivor?** A mutant the executed tests did not kill.
5. **Can we call every survivor equivalent?** No. A missing test can also explain survival.
6. **What is an equivalent mutant?** One whose observable behavior is unchanged for all relevant inputs.
7. **What is PIT?** A tool that changes Java bytecode and runs tests against the changes.
8. **What does JaCoCo measure?** Which parts of the original code ran during tests.
9. **Why use JUnit 5?** It supplies the tests, a launcher and an extension for controlled conditions.
10. **Why use the number 40?** It separates greater-than from greater-than-or-equal at the pass boundary.
11. **Why test 41?** It is a control where both predicates return true.
12. **What is a flaky test?** A test that varies across seemingly equivalent runs.
13. **What is a false kill?** An apparent detection caused by something unrelated to the mutation.
14. **Why run both programs again?** The original can reveal the same unrelated failure.
15. **Why alternate order?** It reduces bias if one position tends to run under different conditions.
16. **What is a seed?** An input that reproduces a sequence of random draws.
17. **What does A count?** Original passes and mutant fails.
18. **What does B count?** Both versions fail. Their reasons may differ.
19. **What does C count?** Both versions pass.
20. **What does D count?** The original fails and the mutant passes.
21. **What does X mean?** Something prevented a conclusive comparison.
22. **What is a fingerprint?** A normalized summary of a failure, including its type, message and location.
23. **Why use separate JVMs?** Static state and test fixtures start fresh for each side.
24. **How do we verify identity?** Match the PIT identifier and check the digest of the class bytes loaded by the JVM.
25. **Why use MySQL?** Relationships and transactions keep both sides of a pair together.
26. **What is Flyway?** A tool that applies database changes in version order.
27. **What is SSE?** A connection that lets a server send progress updates to a browser.
28. **Why use A and D for the exact test?** Those are the pairs where outcomes disagree.
29. **What does a Wilson interval show?** Uncertainty in an estimated proportion under sampling assumptions.
30. **What does a p-value measure?** How unusual the result would be under a specified null model.
31. **What does replay coverage measure?** The fraction of PIT kills with valid verified replay evidence.
32. **Why show N/A?** A fraction has no value when its denominator is zero.
33. **Why group failures with DBSCAN?** It can find similar records without a fixed number of groups.
34. **What did the pilot teach us?** A strict rule can withhold support even when a real difference exists.
35. **Why restrict the worker?** Maven builds and test code can execute arbitrary operations.
36. **What would improve the study?** More independent projects and reviewed examples of genuine and false kills.
