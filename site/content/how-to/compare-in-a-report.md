---
title: Compare results in a report
description: Open the HTML report of a test to compare prompts and models side by side, and keep it in CI.
---

The list of tests in the IDE shows what failed. To choose between prompts or models, open the report instead. Each `@PromptfooTest` method writes one, and there is nothing to configure.

<a href="{=site.image('report.webp')}"><img src="{=site.image('report.webp')}" width="1200" height="660" alt="Report of a test with two providers in columns and two test cases in rows. A failed cell is selected, and a panel shows its assertions, output and prompt."></a>

This is the report of the tutorial [Compare two implementations]({=site.url('tutorials/compare-two-implementations')}).

## Open it

Run the tests, and open the HTML file in a browser. Its address is also in the log of the tests:

```text
target/promptfoo4j/com.example.SummarizerTest-summarizes.html
```

With Gradle, the directory is `build/promptfoo4j`. The page is a single file that does not use the network, so you can send it to someone who does not have the project.

## Read the table

Each column is a provider with a prompt, and each row is a test case. The first rows summarize the column, and mark the best value:

| Row | Meaning |
|---|---|
| Passed | Evaluations that passed. Errors count as not passed. |
| Average score | Average of the [scores]({=site.url('explanation/how-scoring-works')}), without the errors. |
| Average cost | Average of the calls that reported a cost. See how to [set the prices]({=site.url('how-to/limit-cost-and-latency')}#limit-the-cost). |
| Average latency | Average time of the provider call. |

A failure and an error are different. In a failure, the provider answered and an assertion was not met. In an error, there is no result, for example because the model was not available. Use the buttons at the top to see only the test cases with one of them.

Select a cell to see its assertions, output, prompt and variables. With the arrow keys, you go to the next cell while the details stay open, which helps to compare answers to the same question. If the test uses `repeat`, the cell shows how many runs passed, and the details have a button for each run.

## Get better names

The columns use the `label` of providers and prompts, and the rows use the `description` of the test case. [Name them]({=site.url('how-to/name-tests-in-maven-reports')}#make-the-names-shorter) to make the table easier to read.

## Keep it in CI

Upload the directory, also when the tests fail. In GitHub Actions:

```yaml
- uses: actions/upload-artifact@v7
  if: always()
  with:
    name: promptfoo4j
    path: '**/target/promptfoo4j/'
```

> [!IMPORTANT]
> Anyone who can open the report can read the prompts, variables and outputs. The values of environment variables and provider options with names such as `OPENAI_API_KEY` or `apiKey` are replaced with `[redacted]`. A secret with an ordinary name is not recognized.

## Use the data

A JSON file with the same name has the same data. To create a report without JUnit, use [`EvalReport`]({=site.url('reference/java-api')}#evalreport).

## If a result is missing

- **Not run:** the combination was skipped, or you ran only some of the tests. Each run replaces the report, so running one combination in the IDE leaves the others as not run.
- **No file:** all the tests were skipped, or the config file is invalid.
- **An assertion of your own:** the report has only the assertions of the config file. A test that fails in its [Java checks]({=site.url('how-to/add-checks-in-java')}) can appear as passed.
