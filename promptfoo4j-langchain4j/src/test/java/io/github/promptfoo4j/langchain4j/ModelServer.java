package io.github.promptfoo4j.langchain4j;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import io.github.promptfoo4j.core.EvalResult;
import io.github.promptfoo4j.core.EvalRunner;
import io.github.promptfoo4j.core.EvalSuite;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Function;

/** Local stand-in for the services of the model vendors. */
final class ModelServer implements AutoCloseable {

    static final String OPENAI = """
            {"id": "1", "model": "m", "choices": [{"index": 0, "finish_reason": "stop",
              "message": {"role": "assistant", "content": "Hi, Ana"}}],
              "usage": {"prompt_tokens": 100, "completion_tokens": 20, "total_tokens": 120}}""";
    static final String RESPONSES = """
            {"id": "1", "model": "m", "status": "completed", "output": [{"type": "message", "role": "assistant",
              "content": [{"type": "output_text", "text": "Hi, Ana", "annotations": []}]}],
              "usage": {"input_tokens": 100, "output_tokens": 20, "total_tokens": 120}}""";
    static final String ANTHROPIC = """
            {"id": "1", "type": "message", "role": "assistant", "model": "m", "stop_reason": "end_turn",
              "content": [{"type": "thinking", "thinking": "hmm", "signature": "s"}, {"type": "text", "text": "Hi, Ana"}],
              "usage": {"input_tokens": 100, "output_tokens": 20}}""";
    static final String OLLAMA = """
            {"model": "m", "message": {"role": "assistant", "content": "Hi, Ana"}, "done": true, "done_reason": "stop",
              "prompt_eval_count": 100, "eval_count": 20}""";

    record Request(String path, HttpExchange exchange, JsonNode body) {

        String header(String name) {
            return exchange.getRequestHeaders().getFirst(name);
        }
    }

    final List<Request> requests = new CopyOnWriteArrayList<>();
    private final ExecutorService threads = Executors.newCachedThreadPool();
    private final HttpServer server;
    volatile int status = 200;
    volatile Function<Request, String> answer;

    ModelServer(String answer) {
        this.answer = request -> answer;
        try {
            server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        server.createContext("/", this::handle);
        server.setExecutor(threads);
        server.start();
    }

    private void handle(HttpExchange exchange) throws IOException {
        try (exchange) {
            JsonNode body = new ObjectMapper().readTree(exchange.getRequestBody());
            Request request = new Request(exchange.getRequestURI().getPath(), exchange, body);
            requests.add(request);
            byte[] response = answer.apply(request).getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(status, response.length);
            exchange.getResponseBody().write(response);
        }
    }

    String url() {
        return "http://127.0.0.1:" + server.getAddress().getPort();
    }

    /** Every variable points to this server, so that a test can never reach a real service. */
    String env(String more) {
        return """
                env:
                  OPENAI_API_KEY: sk-openai-secret
                  OPENAI_BASE_URL: %1$s/v1
                  OPENAI_API_BASE_URL: %1$s/v1
                  OPENAI_API_HOST: ''
                  ANTHROPIC_API_KEY: sk-ant-secret
                  ANTHROPIC_BASE_URL: %1$s
                  OLLAMA_BASE_URL: %1$s
                """.formatted(url()) + more.indent(2);
    }

    static EvalSuite load(Path dir, String yaml) {
        try {
            return EvalSuite.load(Files.writeString(dir.resolve("promptfooconfig.yaml"), yaml));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    static List<EvalResult> run(Path dir, String yaml) {
        EvalSuite suite = load(dir, yaml);
        EvalRunner runner = EvalRunner.create(suite, List.of());
        return suite.cases().stream().map(runner::run).toList();
    }

    EvalResult runProvider(Path dir, String provider) {
        return run(dir, env("") + "prompts: ['Say hi']\nproviders: [" + provider + "]").get(0);
    }

    JsonNode body() {
        return requests.get(requests.size() - 1).body();
    }

    @Override
    public void close() {
        server.stop(0);
        threads.shutdownNow();
    }
}
