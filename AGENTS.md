# Agents

- **Build Environment**: This project uses GitHub Workflows to spin off CI testing for regression and mutation testing.
  - Regression testing is done with JUnit. Mutation testing is done with PIT.
- **Task Completion Pre-Requirements**: When completing a task, make sure to execute `./mvnw test` and `./mvnw clean compile spotbugs:spotbugs`.
  - Each test must have full line and decision coverage on JUnit results, and SpotBugs findings must be addressed.
  - When addressing PIT mutations, utilize assertions that explicitly fail the test when a class value, or return value for methods, is not expected.
  - When ALL basic task requirements are met, and there is full coverage and resolved findings, the task is considered complete.
- **Constraints**:
  1. Do NOT use warning suppressions because it's convenient. If a SpotBugs finding cannot be resolved because it requires the code to be refactored, then please refactor the code.
  2. Do NOT push changes to GitHub automatically. The branch is automatically protected!
  3. Do NOT run dangerous operations without consulting the user.
  4. Do NOT run PIT mutation tests locally as a test-iteration workflow for this project. PIT tests are only ran in CI.
     - These findings will be addressed separately when you're explicitly asked to do so.
- **Final Report Requirements**: Report back the results of what you did, and the new tests that pass.

## State-transition testing guidelines

Use state-transition testing when behavior depends on an object's current state and an action or event may change that state.

- List the meaningful states and the actions or events that move between them; a small transition table can help.
- Write focused tests for important valid transitions, boundary cases, and invalid, ignored, or repeated actions.
- Assert the expected next state and observable side effects, such as messages, rewards, scheduled actors, or persisted data.
- Keep each test sequence small and control dependencies such as time or randomness so the expected transition is reproducible.
- Do not force this technique onto stateless calculations or unrelated code; use the test style best suited to that behavior.

## Property-style testing guidelines

Features that utilize some kind of changeable property should utilize the following guidelines:

- Perform boundary-value analysis **BEFORE creating tests** with valid and invalid partitions, and document these in a Markdown file named after the class you want to test.
  - Explicitly state integers used for boundaries where applicable, like constants. If the boundary is dynamic, this is not required.
- Create property-style tests for these classes using jqwik.
  - Feel free to add parametrized tests too if you cannot apply jqwik.
