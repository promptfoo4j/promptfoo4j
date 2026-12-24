package io.github.promptfoo4j.core;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class MatrixTest {

    @TempDir
    Path dir;

    @Test
    void combinesTestsProvidersAndPromptsInOrder() {
        EvalSuite suite = Suites.load(dir, """
                prompts: [{label: p1, raw: a}, {label: p2, raw: b}]
                providers: [echo, {id: echo, label: other}]
                tests: [{description: t1}, {description: t2}]
                """);

        assertThat(suite.cases()).extracting(EvalCase::displayName).containsExactly(
                "t1 · p1 · echo", "t1 · p2 · echo", "t1 · p1 · other", "t1 · p2 · other",
                "t2 · p1 · echo", "t2 · p2 · echo", "t2 · p1 · other", "t2 · p2 · other");
    }

    @Test
    void expandsListsOfStringsOnly() {
        EvalSuite suite = Suites.load(dir, """
                prompts: [p]
                providers: [echo]
                tests:
                  - vars: {a: [x, y], b: [1, 2], c: [u, v]}
                """);

        assertThat(suite.cases()).extracting(EvalCase::displayName).containsExactly(
                "a=x, b=[1,2], c=u · p · echo", "a=x, b=[1,2], c=v · p · echo",
                "a=y, b=[1,2], c=u · p · echo", "a=y, b=[1,2], c=v · p · echo");
    }

    @Test
    void canDisableExpansion() {
        assertThat(Suites.load(dir, """
                prompts: [p]
                providers: [echo]
                tests: [{vars: {a: [x, y]}, options: {disableVarExpansion: true}}]
                """).cases()).hasSize(1);
    }

    @Test
    void repeatsCases() {
        assertThat(Suites.load(dir, """
                prompts: [p]
                providers: [echo]
                tests: [{description: t, options: {repeat: 2}}]
                """).cases()).extracting(EvalCase::displayName)
                .containsExactly("t · p · echo · #1", "t · p · echo · #2");
    }

    @Test
    void filtersPromptsAndProviders() {
        assertThat(Suites.load(dir, """
                prompts: [{label: 'v:1', raw: a}, {label: w1, raw: b}]
                providers: [{id: echo, label: one}, {id: echo, label: two}]
                tests: [{description: t, prompts: [v], providers: ['tw*']}]
                """).cases()).extracting(EvalCase::displayName).containsExactly("t · v:1 · two");
    }

    @Test
    void loadsPromptsVarsAndTestsFromFiles() {
        Suites.write(dir, "prompts/v1.txt", "first {{a}}\n---\nsecond {{a}}\n");
        Suites.write(dir, "vars/1.txt", "one\n");
        Suites.write(dir, "vars/2.txt", "two\n");
        Suites.write(dir, "tests/a.yaml", "- vars: {a: 'file://vars/*.txt'}\n");

        assertThat(Suites.run(dir, """
                prompts: file://prompts/v1.txt
                providers: echo
                tests: file://tests/*.yaml
                """)).extracting(EvalResult::output)
                .containsExactly("first one", "second one", "first two", "second two");
    }

    @Test
    void mergesDefaultTest() {
        assertThat(Suites.run(dir, """
                prompts: ['{{a}} {{b}}']
                providers: [echo]
                defaultTest: {vars: {a: x, b: y}, assert: [{type: contains, value: x}]}
                tests:
                  - {vars: {b: z}, assert: [{type: contains, value: z}]}
                  - {vars: {a: w}, options: {disableDefaultAsserts: true}}
                """)).satisfiesExactly(
                first -> {
                    assertThat(first.output()).isEqualTo("x z");
                    assertThat(first.assertions()).hasSize(2);
                },
                second -> {
                    assertThat(second.output()).isEqualTo("w y");
                    assertThat(second.assertions()).isEmpty();
                });
    }
}
