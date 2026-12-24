package io.github.promptfoo4j.junit;

import io.github.promptfoo4j.core.Provider;
import io.github.promptfoo4j.core.ProviderAdapter;
import io.github.promptfoo4j.core.ProviderResponse;
import io.github.promptfoo4j.core.ProviderSpec;
import java.util.function.Supplier;

public final class GreeterAdapter implements ProviderAdapter {

    @Override
    public boolean supports(Class<?> type) {
        return Greeter.class.isAssignableFrom(type);
    }

    @Override
    public Provider create(Class<?> type, Supplier<?> target, ProviderSpec spec) {
        Object suffix = spec.config().get("suffix");
        return request -> ProviderResponse.of(((Greeter) target.get()).greet(request.prompt()) + suffix);
    }
}
