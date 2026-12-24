package io.github.promptfoo4j.langchain4j.agentic;

import java.util.Map;

interface AgentCall {

    Object invoke(Object agent, Map<String, Object> vars) throws Exception;
}
