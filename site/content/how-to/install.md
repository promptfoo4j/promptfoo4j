---
title: Install promptfoo4j
description: Build promptfoo4j from source and add it to a Maven or Gradle project.
---

promptfoo4j requires Java 17 or later and JUnit 5.10 or later, including JUnit 6. There is no release on Maven Central yet, so you build it once and use it from your local repository.

## Build it

The repository is still private, so your GitHub account needs access to it.

```shell
git clone https://github.com/promptfoo4j/promptfoo4j.git
cd promptfoo4j
mvn install -DskipTests
```

Repeat this after you pull changes. The version stays `0.1.0-SNAPSHOT`.

## Add it to Maven

```xml
<dependency>
  <groupId>io.github.promptfoo4j</groupId>
  <artifactId>promptfoo4j</artifactId>
  <version>0.1.0-SNAPSHOT</version>
  <scope>test</scope>
</dependency>
```

Your project also needs `junit-jupiter` and Surefire 3 or later.

## Add it to Gradle

```kotlin
repositories {
    mavenLocal()
    mavenCentral()
}

dependencies {
    testImplementation("io.github.promptfoo4j:promptfoo4j:0.1.0-SNAPSHOT")
}
```

To call models from the config file, [add their dependencies too]({=site.url('how-to/use-models')}).

## Get help from your editor

Add this comment to the first line of a config file. Editors that support YAML schemas will then complete keys and show their descriptions:

```yaml
# yaml-language-server: $schema=https://promptfoo.dev/config-schema.json
```

The schema describes everything in promptfoo, so your editor may suggest keys that promptfoo4j does not support. When you run the file, those keys are reported as errors.
