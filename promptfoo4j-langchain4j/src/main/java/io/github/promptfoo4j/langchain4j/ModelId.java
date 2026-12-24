package io.github.promptfoo4j.langchain4j;

import io.github.promptfoo4j.core.ConfigException;
import io.github.promptfoo4j.core.ProviderSpec;

record ModelId(String type, String rest) {

    static ModelId parse(ProviderSpec spec) {
        String name = spec.id().substring(spec.id().indexOf(':') + 1);
        int separator = name.indexOf(':');
        return separator < 0
                ? new ModelId(name, "")
                : new ModelId(name.substring(0, separator), name.substring(separator + 1));
    }

    String whole() {
        return rest.isEmpty() ? type : type + ":" + rest;
    }

    static String requireModel(ProviderSpec spec, String model) {
        if (model == null || model.isBlank()) {
            throw ConfigException.at(spec.path(), "\"" + spec.id() + "\" requires a model");
        }
        return model;
    }

    static ConfigException unsupported(ProviderSpec spec, String supported) {
        return ConfigException.at(
                spec.path(), "\"" + spec.id() + "\" is not supported by the Java engine; use " + supported);
    }
}
