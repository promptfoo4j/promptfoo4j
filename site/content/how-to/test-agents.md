---
title: Test agents
description: Use the agents of your application, built with LangChain4j Agentic, as providers in a config file.
---

If your application builds agents with [LangChain4j Agentic](https://docs.langchain4j.dev/tutorials/agents), a field with the agent can be a provider.

## Add the dependency

```xml
<dependency>
  <groupId>io.github.promptfoo4j</groupId>
  <artifactId>promptfoo4j-langchain4j-agentic</artifactId>
  <version>0.1.0-SNAPSHOT</version>
  <scope>test</scope>
</dependency>
```

LangChain4j Agentic is in beta, so a new version of it can require a new version of this module. This one was tested with `1.25.0-beta35`.

## Annotate the field

Suppose that this agent is in your application:

<p class="file">src/main/java/com/example/SupportAgent.java</p>

```java
package com.example;

import dev.langchain4j.agentic.Agent;
import dev.langchain4j.service.UserMessage;
import dev.langchain4j.service.V;

public interface SupportAgent {

    @Agent(outputKey = "reply")
    @UserMessage("You work for an online store. Answer this ticket: {{ticket}}")
    String answer(@V("ticket") String ticket);
}
```

The interface must be public, because LangChain4j calls it by reflection. Each parameter receives the variable of the test case with the name given in `@V`:

<p class="file">src/test/resources/agent.yaml</p>

```yaml
prompts:
  - "{{ ticket }}"
providers:
  - java:support
tests:
  - vars:
      ticket: I was charged twice this month.
    assert:
      - type: icontains
        value: refund
```

<p class="file">src/test/java/com/example/SupportAgentTest.java</p>

```java
package com.example;

import dev.langchain4j.agentic.AgenticServices;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.ollama.OllamaChatModel;
import io.github.promptfoo4j.junit.PromptfooProvider;
import io.github.promptfoo4j.junit.PromptfooTest;

class SupportAgentTest {

    private final ChatModel model = OllamaChatModel.builder()
            .baseUrl("http://localhost:11434")
            .modelName("llama3.2")
            .build();

    @PromptfooProvider("support")
    private final SupportAgent agent =
            AgenticServices.agentBuilder(SupportAgent.class).chatModel(model).build();

    @PromptfooTest("agent.yaml")
    void answersTickets() {}
}
```

The field can also be injected by Spring or Quarkus. A sequence, a loop, a supervisor or any other system of agents works in the same way, because it is also called through an interface.

## Know what the agent receives

| Agent | Input |
|---|---|
| Interface with one agent method | The variables with the names of the parameters. If one is missing, the test fails. |
| `UntypedAgent` | All the variables |
| `SupervisorAgent` | The rendered prompt, unless there is a variable called `request` |

The rendered prompt is also a variable, with the name `prompt`, if the test case does not have one.

A result that is not text becomes JSON. If the agent stops to wait for a person, or returns nothing, the test fails.

## Keep the tests independent

An agent with memory can mix the conversations of different test cases. Give the method a parameter with `@MemoryId`, of type `String`: each call receives a new identifier, and the state of a system of agents is deleted at the end. Without that parameter, all the tests that share the agent also share its memory.

## Limit the cost

`config` accepts `inputCost` and `outputCost`, as in [other providers]({=site.url('how-to/limit-cost-and-latency')}). The tokens of all the agents are added, including the ones that a supervisor uses to plan.

The cost is unknown, and a `cost` assertion is an error, if the agents use more than one model, or if a model does not report its tokens.
