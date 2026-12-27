# Mutation engine

The [six Maven fixtures](../sample-projects) use Java 21, Jupiter 5.11.4, Surefire 3.5.2, JaCoCo 0.8.12, PIT 1.17.4 and pitest-junit5-plugin 1.2.2. Maven runs test before mutationCoverage. A failed suite stops the lifecycle. The worker retains the original test outcomes and stops without producing substitute mutation results.

Each fixture writes Surefire XML under target/surefire-reports, line coverage under target/site/jacoco, and mutations.xml plus HTML under target/pit-reports. Run the fixture directly to retain these files. Worker directories are temporary.

The [adapter](../mutation-engine/src/main/java/lab/Generate.java) disables XML document types, reads the class, descriptor, method, operator and complete list of instruction indexes, then requests the same mutation from PIT Gregor. It verifies the returned identifier, description and line. Identical original and mutant bytes are rejected. JavaParser recovers the original source for inspection. The disassembly shown by Monaco is actual javap output. A changed source condition in the learning page is a separate explanatory example.

| Operator | Example change |
| --- | --- |
| CONDITIONALS_BOUNDARY | >= becomes > |
| NEGATE_CONDITIONALS | reverse a branch |
| MATH | int addition becomes subtraction |
| INCREMENTS | reverse a local increment |
| PRIMITIVE_RETURNS | return zero |
| TRUE_RETURNS, FALSE_RETURNS | replace boolean result |
| VOID_METHOD_CALLS | remove a void invocation |
| EMPTY_RETURNS, NULL_RETURNS | replace supported return values |
| INVERT_NEGS | remove numeric negation |

PIT may filter redundant candidates. Selecting an operator can produce an empty population. The UI preserves the reported status, test count, killing test and description even if replay is unsupported.
