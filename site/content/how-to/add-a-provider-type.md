---
title: Add a provider type
description: Implement ProviderFactory to share a provider between projects and configure it in YAML.
---

A `java:` method belongs to one test class. To use the same provider in many projects, or to give it options in the config file, implement `ProviderFactory`.

## Write the factory

This one supports identifiers such as `prefix:hello`, with a `separator` option:

<p class="file">src/test/java/com/example/PrefixProviderFactory.java</p>

```java
package com.example;

import io.github.promptfoo4j.core.Provider;
import io.github.promptfoo4j.core.ProviderFactory;
import io.github.promptfoo4j.core.ProviderResponse;
import io.github.promptfoo4j.core.ProviderSpec;

public class PrefixProviderFactory implements ProviderFactory {

    @Override
    public boolean supports(ProviderSpec spec) {
        return spec.id().startsWith("prefix:");
    }

    @Override
    public Provider create(ProviderSpec spec) {
        String prefix = spec.id().substring("prefix:".length());
        Object separator = spec.config().getOrDefault("separator", " ");
        return request -> ProviderResponse.of(prefix + separator + request.prompt());
    }
}
```

`create` is called while the tests are being listed, so do not call an external service there. Throw `ConfigException` if an option is missing or invalid. The provider itself may be called from several threads.

## Register it

Create a file with the name of the interface, and the name of your class inside:

<p class="file">src/test/resources/META-INF/services/io.github.promptfoo4j.core.ProviderFactory</p>

```text
com.example.PrefixProviderFactory
```

## Use it

<p class="file">src/test/resources/prefix.yaml</p>

```yaml
prompts:
  - "{{ name }}"
providers:
  - id: prefix:Hello
    config:
      separator: ", "
tests:
  - vars:
      name: Ana
    assert:
      - type: equals
        value: Hello, Ana
```

<p class="file">src/test/java/com/example/PrefixTest.java</p>

```java
package com.example;

import io.github.promptfoo4j.junit.PromptfooTest;

class PrefixTest {

    @PromptfooTest("prefix.yaml")
    void addsPrefix() {}
}
```

To share the factory, move the class and the service file to a library that depends on `promptfoo4j-core`.
