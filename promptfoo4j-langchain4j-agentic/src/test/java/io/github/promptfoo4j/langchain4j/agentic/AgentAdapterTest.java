package io.github.promptfoo4j.langchain4j.agentic;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.within;

import dev.langchain4j.agentic.Agent;
import dev.langchain4j.agentic.AgenticServices;
import dev.langchain4j.agentic.UntypedAgent;
import dev.langchain4j.agentic.declarative.SequenceAgent;
import dev.langchain4j.agentic.scope.AgenticScope;
import dev.langchain4j.agentic.scope.AgenticScopeAccess;
import dev.langchain4j.agentic.scope.AgenticSystemSuspendedException;
import dev.langchain4j.agentic.scope.ResultWithAgenticScope;
import dev.langchain4j.agentic.supervisor.SupervisorAgent;
import dev.langchain4j.memory.chat.MessageWindowChatMemory;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.output.TokenUsage;
import dev.langchain4j.service.MemoryId;
import dev.langchain4j.service.TokenStream;
import dev.langchain4j.service.UserMessage;
import dev.langchain4j.service.V;
import io.github.promptfoo4j.core.ConfigException;
import io.github.promptfoo4j.core.Provider;
import io.github.promptfoo4j.core.ProviderAdapter;
import io.github.promptfoo4j.core.ProviderRequest;
import io.github.promptfoo4j.core.ProviderResponse;
import io.github.promptfoo4j.core.ProviderSpec;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.ServiceLoader;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.function.Function;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

// LangChain4j can only call public types.
public class AgentAdapterTest {

    private static final Map<String, Object> PRICES = Map.of("inputCost", 0.1, "outputCost", 1);

    private final ProviderAdapter adapter =
            ServiceLoader.load(ProviderAdapter.class).findFirst().orElseThrow();
    private final FakeModel model = FakeModel.echo();

    public interface Classifier {
        @Agent(value = "Finds the topic", outputKey = "topic")
        @UserMessage("topic of {{ticket}}")
        String classify(@V("ticket") String ticket);
    }

    public interface Writer {
        @Agent(value = "Writes a reply", outputKey = "reply")
        @UserMessage("reply about {{topic}}")
        String write(@V("topic") String topic);
    }

    public interface Support {
        @Agent
        String handle(@V("ticket") String ticket);
    }

    public interface SupportWithScope {
        @Agent
        ResultWithAgenticScope<String> handle(@V("ticket") String ticket);
    }

    public interface Conversation extends AgenticScopeAccess {
        @Agent
        String handle(@MemoryId String id, @V("ticket") String ticket);
    }

    public interface Remembering {
        @Agent(value = "Remembers", outputKey = "reply")
        @UserMessage("{{ticket}}")
        String handle(@MemoryId String id, @V("ticket") String ticket);
    }

    public record Item(String name, int quantity) {}

    public record Total(int quantity, List<String> names) {}

    public interface Orders {
        @Agent
        Total total(@V("items") List<Item> items, @V("extra") int extra);
    }

    @Test
    void supportsTypesWithAnAgentMethod() {
        assertThat(adapter.supports(Support.class)).isTrue();
        assertThat(adapter.supports(UntypedAgent.class)).isTrue();
        assertThat(adapter.supports(SupervisorAgent.class)).isTrue();
        assertThat(adapter.supports(Declared.class)).isTrue();
        assertThat(adapter.supports(ChatModel.class)).isFalse();
        assertThat(adapter.supports(String.class)).isFalse();
    }

    public interface Declared {
        @SequenceAgent(outputKey = "reply", subAgents = {Classifier.class, Writer.class})
        String handle(@V("ticket") String ticket);
    }

    @Test
    void passesTheVariablesByNameAndReportsTokensAndCost() throws Exception {
        Provider provider = create(Support.class, sequence(Support.class), PRICES);

        ProviderResponse response = call(provider, Map.of("ticket", "refund", "other", 1));

        assertThat(response.output()).isEqualTo("<reply about <topic of refund>>");
        assertThat(response.inputTokens()).hasValue(20);
        assertThat(response.outputTokens()).hasValue(10);
        assertThat(response.cost().orElseThrow()).isCloseTo(12, within(1e-9));
    }

    @Test
    void callsAgentsDeclaredWithAnnotations() throws Exception {
        Declared agent = AgenticServices.createAgenticSystem(Declared.class, model);

        assertThat(call(create(Declared.class, agent, Map.of()), Map.of("ticket", "a")).output())
                .isEqualTo("<reply about <topic of a>>");
    }

    @Test
    void callsUntypedAgentsWithAllTheVariables() throws Exception {
        UntypedAgent agent = AgenticServices.sequenceBuilder()
                .subAgents(classifier(model), writer(model))
                .outputKey("reply")
                .build();

        ProviderResponse response = call(create(UntypedAgent.class, agent, Map.of()), Map.of("ticket", "a"));

        assertThat(response.output()).isEqualTo("<reply about <topic of a>>");
        assertThat(response.inputTokens()).hasValue(20);
        assertThat(response.cost()).isEmpty();
    }

    @Test
    void callsASingleAgent() throws Exception {
        ProviderResponse response = call(create(Classifier.class, classifier(model), PRICES), Map.of("ticket", "a"));

        assertThat(response.output()).isEqualTo("<topic of a>");
        assertThat(response.inputTokens()).hasValue(10);
    }

    @Test
    void aSupervisorReceivesThePromptAndItsOwnCallsAreCounted() throws Exception {
        Iterator<String> decisions = List.of(
                        "{\"agentName\": \"classify\", \"arguments\": {\"ticket\": \"a\"}}",
                        "{\"agentName\": \"done\", \"arguments\": {\"response\": \"finished\"}}")
                .iterator();
        FakeModel planner = new FakeModel("fake", new TokenUsage(100, 1), prompt -> decisions.next());
        SupervisorAgent agent = AgenticServices.supervisorBuilder()
                .chatModel(planner)
                .subAgents(classifier(model))
                .build();

        ProviderResponse response = call(create(SupervisorAgent.class, agent, Map.of()), Map.of());

        assertThat(planner.requests.toString()).contains("the prompt");
        assertThat(response.output()).isEqualTo("<topic of a>");
        assertThat(response.inputTokens()).hasValue(210);
    }

    public interface Prompted {
        @Agent(outputKey = "reply")
        @UserMessage("{{prompt}}")
        String handle(@V("prompt") String prompt);
    }

    @Test
    void theRenderedPromptIsAVariable() throws Exception {
        Prompted agent = AgenticServices.agentBuilder(Prompted.class).chatModel(model).build();

        assertThat(call(create(Prompted.class, agent, Map.of()), Map.of()).output()).isEqualTo("<the prompt>");
        assertThat(call(create(Prompted.class, agent, Map.of()), Map.of("prompt", "own")).output()).isEqualTo("<own>");
    }

    @Test
    void convertsObjectsAndWritesOtherResultsAsJson() throws Exception {
        Orders orders = (items, extra) -> new Total(
                items.stream().mapToInt(Item::quantity).sum() + extra,
                items.stream().map(Item::name).toList());
        Provider provider = create(Orders.class, orders, Map.of());

        ProviderResponse response =
                call(provider, Map.of("items", List.of(Map.of("name", "cup", "quantity", 2, "color", "red")), "extra", 1));

        assertThat(response.output()).isEqualTo("{\"quantity\":3,\"names\":[\"cup\"]}");
        assertThat(response.inputTokens()).isEmpty();
    }

    @Test
    void reportsVariablesThatAreMissingOrHaveAnotherType() {
        Provider orders = create(Orders.class, (Orders) (items, extra) -> null, Map.of());

        assertThatThrownBy(() -> call(orders, Map.of("items", List.of())))
                .hasMessage("Orders.total: the variable \"extra\" is not set");
        assertThatThrownBy(() -> call(orders, Map.of("items", List.of(), "extra", "1")))
                .hasMessage("Orders.total: the variable \"extra\" cannot be read as int");
        assertThatThrownBy(() -> call(create(Support.class, sequence(Support.class), Map.of()), Map.of("ticket", 1)))
                .hasMessage("Support.handle: the variable \"ticket\" cannot be read as java.lang.String");
        assertThat(model.requests).isEmpty();
    }

    @Test
    void unwrapsTheResultWithTheScope() throws Exception {
        Provider provider = create(SupportWithScope.class, sequence(SupportWithScope.class), Map.of());

        assertThat(call(provider, Map.of("ticket", "a")).output()).isEqualTo("<reply about <topic of a>>");
    }

    @Test
    void anAgentThatWaitsOrReturnsNothingIsAnError() {
        Support waiting = ticket -> {
            throw new AgenticSystemSuspendedException(AgenticScopes.waitingFor("approval"));
        };

        assertThatThrownBy(() -> call(create(Support.class, waiting, Map.of()), Map.of("ticket", "a")))
                .hasMessageContaining("waiting for a response")
                .hasMessageContaining("approval");
        assertThatThrownBy(() -> call(create(Support.class, (Support) ticket -> null, Map.of()), Map.of("ticket", "a")))
                .hasMessageContaining("Support.handle returned nothing");
    }

    @Test
    void keepsTheExceptionOfTheAgent() {
        Support broken = ticket -> {
            throw new IllegalStateException("service down");
        };

        assertThatThrownBy(() -> call(create(Support.class, broken, Map.of()), Map.of("ticket", "a")))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("service down");
    }

    @Test
    void eachCallHasItsOwnMemory() throws Exception {
        Remembering remembering = AgenticServices.agentBuilder(Remembering.class)
                .chatModel(model)
                .chatMemoryProvider(id -> MessageWindowChatMemory.withMaxMessages(10))
                .build();
        Conversation agent = AgenticServices.sequenceBuilder(Conversation.class)
                .subAgents(remembering)
                .outputKey("reply")
                .build();
        String[] ids = new String[2];
        int[] calls = {0};
        Conversation recording = new Conversation() {
            @Override
            public String handle(String id, String ticket) {
                ids[calls[0]++] = id;
                return agent.handle(id, ticket);
            }

            @Override
            public AgenticScope getAgenticScope(Object id) {
                return agent.getAgenticScope(id);
            }

            @Override
            public boolean evictAgenticScope(Object id) {
                return agent.evictAgenticScope(id);
            }

            @Override
            public boolean deleteAgenticScope(Object id) {
                return agent.deleteAgenticScope(id);
            }
        };
        Provider provider = create(Conversation.class, recording, Map.of());

        call(provider, Map.of("ticket", "first"));
        call(provider, Map.of("ticket", "second"));

        assertThat(model.requests).allSatisfy(messages -> assertThat(messages).hasSize(1));
        assertThat(ids[0]).isNotEqualTo(ids[1]);
        assertThat(agent.getAgenticScope(ids[0])).isNull();
    }

    @Test
    void theCostIsUnknownWithMoreThanOneModel() throws Exception {
        FakeModel other = new FakeModel("other", new TokenUsage(1, 1), prompt -> "x");
        Support agent = AgenticServices.sequenceBuilder(Support.class)
                .subAgents(classifier(model), writer(other))
                .outputKey("reply")
                .build();

        ProviderResponse response = call(create(Support.class, agent, PRICES), Map.of("ticket", "a"));

        assertThat(response.inputTokens()).hasValue(11);
        assertThat(response.cost()).isEmpty();
    }

    @Test
    void tokensAreUnknownIfAModelDoesNotReportThem() throws Exception {
        FakeModel silent = new FakeModel("fake", null, prompt -> "x");
        Support agent = AgenticServices.sequenceBuilder(Support.class)
                .subAgents(classifier(model), writer(silent))
                .outputKey("reply")
                .build();

        ProviderResponse response = call(create(Support.class, agent, PRICES), Map.of("ticket", "a"));

        assertThat(response.inputTokens()).isEmpty();
        assertThat(response.cost()).isEmpty();
    }

    @Test
    void countsTokensOfSubagentsInOtherThreads() throws Exception {
        UntypedAgent agent = AgenticServices.parallelBuilder()
                .subAgents(classifier(model), writer(model))
                .output(scope -> scope.readState("topic", ""))
                .build();

        ProviderResponse response =
                call(create(UntypedAgent.class, agent, Map.of()), Map.of("ticket", "a", "topic", "b"));

        assertThat(response.inputTokens()).hasValue(20);
    }

    @Test
    void concurrentCallsDoNotShareTokens() throws Exception {
        FakeModel sized = new FakeModel("fake", new TokenUsage(10, 5), Function.identity());
        Support agent = AgenticServices.sequenceBuilder(Support.class)
                .subAgents(classifier(sized), writer(sized))
                .outputKey("reply")
                .build();
        ExecutorService threads = Executors.newFixedThreadPool(8);
        try {
            List<Future<ProviderResponse>> responses = IntStream.range(0, 200)
                    .mapToObj(i -> threads.submit(
                            () -> call(create(Support.class, agent, PRICES), Map.of("ticket", "t" + i))))
                    .toList();
            for (int i = 0; i < responses.size(); i++) {
                ProviderResponse response = responses.get(i).get();
                assertThat(response.output()).isEqualTo("reply about topic of t" + i);
                assertThat(response.inputTokens()).hasValue(20);
            }
        } finally {
            threads.shutdownNow();
        }
    }

    public record QuarkusProxy(Support delegate) implements Support {

        public Object arc_contextualInstance() {
            return delegate;
        }

        @Override
        public String handle(String ticket) {
            return delegate.handle(ticket);
        }
    }

    @Test
    void countsTokensOfAnAgentInjectedByQuarkus() throws Exception {
        Support proxy = new QuarkusProxy(sequence(Support.class));

        assertThat(call(create(Support.class, proxy, Map.of()), Map.of("ticket", "a")).inputTokens())
                .hasValue(20);
    }

    public interface TwoAgents {
        @Agent
        String first();

        @Agent
        String second();
    }

    public interface Unnamed {
        @Agent
        String handle(String ticket);
    }

    public interface Streaming {
        @Agent
        TokenStream handle(@V("ticket") String ticket);
    }

    public interface NumericMemory {
        @Agent
        String handle(@MemoryId int id);
    }

    public interface Scoped {
        @Agent
        String handle(AgenticScope scope);
    }

    @Test
    void validatesTheTypeAndTheOptionsWithoutReadingTheAgent() {
        assertInvalid(TwoAgents.class, Map.of(), "more than one agent method in TwoAgents");
        assertInvalid(Streaming.class, Map.of(), "TokenStream");
        assertInvalid(NumericMemory.class, Map.of(), "@MemoryId");
        assertInvalid(Scoped.class, Map.of(), "AgenticScope");
        assertInvalid(Support.class, Map.of("temperature", 0), "config.temperature: \"temperature\" is not supported");
        assertInvalid(Support.class, Map.of("inputCost", 1), "must be declared together");
        assertInvalid(Support.class, Map.of("inputCost", -1, "outputCost", 1), "config.inputCost: expected");
    }

    @Test
    void acceptsNamesKeptByTheCompiler() {
        if (Unnamed.class.getMethods()[0].getParameters()[0].isNamePresent()) {
            assertThat(create(Unnamed.class, null, Map.of())).isNotNull();
        } else {
            assertInvalid(Unnamed.class, Map.of(), "add @V");
        }
    }

    private void assertInvalid(Class<?> type, Map<String, Object> config, String message) {
        assertThatThrownBy(() -> adapter.create(
                        type,
                        () -> {
                            throw new AssertionError("the agent was read");
                        },
                        ProviderSpec.of("java:agent", config)))
                .isInstanceOf(ConfigException.class)
                .hasMessageContaining(message);
    }

    private <T> T sequence(Class<T> type) {
        return AgenticServices.sequenceBuilder(type)
                .subAgents(classifier(model), writer(model))
                .outputKey("reply")
                .build();
    }

    private static Classifier classifier(ChatModel model) {
        return AgenticServices.agentBuilder(Classifier.class).chatModel(model).build();
    }

    private static Writer writer(ChatModel model) {
        return AgenticServices.agentBuilder(Writer.class).chatModel(model).build();
    }

    private Provider create(Class<?> type, Object agent, Map<String, Object> config) {
        return adapter.create(type, () -> agent, ProviderSpec.of("java:agent", config));
    }

    private static ProviderResponse call(Provider provider, Map<String, Object> vars) throws Exception {
        return provider.call(ProviderRequest.of("the prompt", vars));
    }
}
