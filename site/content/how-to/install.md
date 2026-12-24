---
title: Install promptfoo4j
description: Add the promptfoo4j snapshot to a Maven or Gradle project.
---

promptfoo4j requires Java 17 or later and JUnit 5.10 or later, including JUnit 6. There is no release yet, but each change in the `main` branch publishes the snapshot `1.0.0-SNAPSHOT`. Snapshots have their own repository, which your project must declare.

## Add it to Maven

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

Your project also needs `junit-jupiter` and Surefire 3 or later.

With JUnit 6, import `junit-bom` too. Without it, promptfoo4j can bring version 5.10.5 of `junit-jupiter-api`, and no test runs:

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

## Add it to Gradle

```kotlin
repositories {
    mavenCentral()
    maven("https://central.sonatype.com/repository/maven-snapshots/")
}

dependencies {
    testImplementation("io.github.promptfoo4j:promptfoo4j:1.0.0-SNAPSHOT")
}
```

To call models from the config file, [add their dependencies too]({=site.url('how-to/use-models')}).

## Get a newer snapshot

A snapshot can change at any time, and Maven and Gradle look for a new one once a day. To get it now, use `mvn -U` or `gradle --refresh-dependencies`.

## Get help from your editor

Add this comment to the first line of a config file. Editors that support YAML schemas will then complete keys and show their descriptions:

```yaml
# yaml-language-server: $schema=https://promptfoo.dev/config-schema.json
```

The schema describes everything in promptfoo, so your editor may suggest keys that promptfoo4j does not support. When you run the file, those keys are reported as errors.
