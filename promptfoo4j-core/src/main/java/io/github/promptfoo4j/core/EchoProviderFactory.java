package io.github.promptfoo4j.core;

final class EchoProviderFactory implements ProviderFactory {

    @Override
    public boolean supports(ProviderSpec spec) {
        return spec.id().equals("echo");
    }

    @Override
    public Provider create(ProviderSpec spec) {
        if (!spec.config().isEmpty()) {
            throw new ConfigException("Provider \"echo\" does not accept \"config\"");
        }
        return request -> ProviderResponse.of(request.prompt());
    }
}
