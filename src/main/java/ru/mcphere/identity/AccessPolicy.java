package ru.mcphere.identity;

import ru.mcphere.catalog.Release.Source;
import java.util.Set;

/** Scope is set by the deployment. It never comes from an HTTP or MCP argument. */
public record AccessPolicy(boolean publicOnly, boolean includeDemo) {
    public AccessPolicy(boolean publicOnly) { this(publicOnly,true); }
    public Set<Source> sources() {
        if (publicOnly) return Set.of(Source.REGISTRY);
        return includeDemo ? Set.of(Source.REGISTRY, Source.DEMO, Source.LOCAL) : Set.of(Source.REGISTRY, Source.LOCAL);
    }
}
