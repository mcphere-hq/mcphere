package ru.mcphere.catalog;

import java.util.Objects;
import java.util.Set;

/** Publisher declarations only. No input names, values, arguments or executable links. */
public record RegistryFacts(String githubRepository, String packageRegistry,
                            boolean headers, boolean environmentVariables, Secret secret) {
    public enum Secret { UNSPECIFIED, DECLARED, REQUIRED }
    public static final Set<String> REGISTRIES = Set.of("npm","pypi","nuget","mcpb","oci");

    public RegistryFacts {
        Objects.requireNonNull(secret);
        if (githubRepository != null && !githubRepository.matches("[A-Za-z0-9][A-Za-z0-9-]{0,38}/[A-Za-z0-9_.-]{1,100}"))
            throw new IllegalArgumentException("Invalid repository");
        if (packageRegistry != null && !REGISTRIES.contains(packageRegistry))
            throw new IllegalArgumentException("Invalid package registry");
    }

    public RegistryFacts merge(RegistryFacts other) {
        return new RegistryFacts(githubRepository, Objects.equals(packageRegistry,other.packageRegistry) ? packageRegistry : null,
                headers || other.headers, environmentVariables || other.environmentVariables,
                secret.compareTo(other.secret) >= 0 ? secret : other.secret);
    }
}
