package ru.mcphere;

import java.time.Clock;
import java.io.IOException;
import java.util.ArrayList;
import tools.jackson.databind.ObjectMapper;
import ru.mcphere.sources.Samples;
import ru.mcphere.sources.GitHubClaimsFile;
import ru.mcphere.sources.VerificationFile;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.scheduling.annotation.EnableScheduling;
import ru.mcphere.catalog.CatalogStore;
import ru.mcphere.compatibility.ProfileResolver;
import ru.mcphere.discovery.CatalogQuery;
import ru.mcphere.identity.AccessPolicy;

@SpringBootApplication
@EnableScheduling
public class MCPHere {
    public static void main(String[] args) {
        SpringApplication.run(MCPHere.class, args);
    }

    @Bean Clock clock() { return Clock.systemUTC(); }
    @Bean ProfileResolver profileResolver(Clock clock, ObjectMapper json,
            @Value("${mcphere.samples}") boolean samples,
            @Value("${mcphere.verification-file}") String file,
            @Value("${mcphere.environment}") String environment) throws IOException {
        var records = new ArrayList<>(VerificationFile.load(file, environment, json));
        String scope = environment.isBlank() ? "demo" : environment;
        if (samples) records.addAll(Samples.verifications(scope));
        return new ProfileResolver(clock,scope,records);
    }
    @Bean AccessPolicy accessPolicy(@Value("${mcphere.public-only}") boolean publicOnly,
                                   @Value("${mcphere.samples}") boolean samples) {
        return new AccessPolicy(publicOnly,samples);
    }
    @Bean CatalogQuery catalogQuery(CatalogStore store, AccessPolicy access, ProfileResolver resolver,
            ObjectMapper json, @Value("${mcphere.github-claims-file:}") String file) throws IOException {
        return new CatalogQuery(store, access, resolver, GitHubClaimsFile.load(file, json));
    }
}
