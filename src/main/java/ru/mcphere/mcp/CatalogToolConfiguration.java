package ru.mcphere.mcp;

import io.modelcontextprotocol.server.McpStatelessServerFeatures.SyncToolSpecification;
import java.util.List;
import org.springframework.ai.mcp.annotation.spring.SyncMcpAnnotationProviders;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
class CatalogToolConfiguration {
    // Keep global callback conversion disabled. Expose only the catalog's annotated methods.
    @Bean
    List<SyncToolSpecification> catalogToolSpecifications(CatalogTools catalog) {
        return SyncMcpAnnotationProviders.statelessToolSpecifications(List.of(catalog));
    }
}
