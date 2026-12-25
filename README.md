<p align="center">
  <img src="docs/images/promptfoo4j-logo.svg" alt="promptfoo4j logo: a red panda in a teal hat with a cup of coffee" width="200">
</p>

# promptfoo4j

Run [promptfoo](https://github.com/promptfoo/promptfoo) evaluations as JUnit tests, in pure Java.

> **Status:** early development. There is no release yet, and the API may change.

## Goal

Use the same `promptfooconfig.yaml` across Java, Node and Python teams, and compare prompts, models and test cases from your regular test suite, without installing Node.

```java
@PromptfooTest("promptfooconfig.yaml")
void evaluates(EvalResult result) {
    result.assertPassed();
}
```

Each combination of prompt, model and test case runs as its own JUnit test. An [HTML report](https://promptfoo4j.github.io/promptfoo4j/how-to/compare-in-a-report) compares them side by side.

![Report with two summarizers in columns, two test cases in rows, and the details of a failure](site/public/images/report.webp)

Read the [documentation](https://promptfoo4j.github.io/promptfoo4j/), or see the [examples](promptfoo4j-examples), which run without an API key.

## Using the snapshot

There is no release yet, but each change in `main` publishes `1.0.0-SNAPSHOT`. Snapshots are not in Maven Central itself, so add their repository. promptfoo4j requires Java 17 or later and JUnit 5.10 or later, including JUnit 6.

With Maven:

```xml
<repositories>
  <repository>
    <id>central-snapshots</id>
    <url>https://central.sonatype.com/repository/maven-snapshots/</url>
    <releases>
      <enabled>false</enabled>
    </releases>
    <snapshots>
      <enabled>true</enabled>
    </snapshots>
  </repository>
</repositories>

<dependencies>
  <dependency>
    <groupId>io.github.promptfoo4j</groupId>
    <artifactId>promptfoo4j</artifactId>
    <version>1.0.0-SNAPSHOT</version>
    <scope>test</scope>
  </dependency>
</dependencies>
```

With Gradle:

```kotlin
repositories {
    mavenCentral()
    maven("https://central.sonatype.com/repository/maven-snapshots/")
}

dependencies {
    testImplementation("io.github.promptfoo4j:promptfoo4j:1.0.0-SNAPSHOT")
}
```

Your project also needs `junit-jupiter`. With Maven, import `junit-bom` so that all of JUnit has the same version. Without it, promptfoo4j can bring `junit-jupiter-api` 5.10.5 to a project with JUnit 6, and no test runs:

```xml
<dependencyManagement>
  <dependencies>
    <dependency>
      <groupId>org.junit</groupId>
      <artifactId>junit-bom</artifactId>
      <version>6.1.3</version>
      <type>pom</type>
      <scope>import</scope>
    </dependency>
  </dependencies>
</dependencyManagement>
```

To call models or agents, add [`promptfoo4j-langchain4j`](https://promptfoo4j.github.io/promptfoo4j/how-to/use-models) or [`promptfoo4j-langchain4j-agentic`](https://promptfoo4j.github.io/promptfoo4j/how-to/test-agents), with the same version.

A snapshot can change at any time. Maven and Gradle look for a new one once a day; use `mvn -U` or `gradle --refresh-dependencies` to get it now.

## Building

Requires Java 17 or later and Maven.

```shell
mvn verify
```

The build also formats the code and sorts the imports. CI only checks them, and fails if something is not formatted.

The documentation site is a [separate project](site).

## Disclaimer

promptfoo4j is an independent project and is not affiliated with promptfoo.

## License

Licensed under the [Apache License 2.0](LICENSE).
