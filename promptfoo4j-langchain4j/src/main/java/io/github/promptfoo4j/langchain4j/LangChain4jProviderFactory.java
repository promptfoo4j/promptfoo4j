package io.github.promptfoo4j.langchain4j;

import io.github.promptfoo4j.core.ConfigException;
import io.github.promptfoo4j.core.Provider;
import io.github.promptfoo4j.core.ProviderFactory;
import io.github.promptfoo4j.core.ProviderSpec;

/**
 * Calls the models of OpenAI, Anthropic and Ollama through LangChain4j.
 *
 * <p>Supports identifiers that start with {@code openai:}, {@code anthropic:} and {@code ollama:}. Each one needs the
 * LangChain4j module of its vendor in the class path.
 */
public final class LangChain4jProviderFactory implements ProviderFactory {

    /** Creates the factory. Usually called by {@link java.util.ServiceLoader}. */
    public LangChain4jProviderFactory() {}

    @Override
    public boolean supports(ProviderSpec spec) {
        return Vendor.find(spec.id()).isPresent();
    }

    @Override
    public Provider create(ProviderSpec spec) {
        Vendor vendor = Vendor.find(spec.id())
                .orElseThrow(() -> ConfigException.unsupported(spec.path(), spec.id()));
        if (spec.id().contains("{{")) {
            throw ConfigException.at(
                    spec.path() + ".id", "only {{ env.NAME }}, with a variable that is set, is supported here");
        }
        vendor.requireDependency(spec);
        ProviderOptions options = new ProviderOptions(spec);
        Pricing pricing = Pricing.read(options);
        ModelSetup setup = vendor.configure(spec, options);
        options.rejectUnread();
        return new ChatModelProvider(new LazyModel(setup), pricing, setup.secrets());
    }
}
