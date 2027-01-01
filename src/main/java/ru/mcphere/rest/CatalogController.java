package ru.mcphere.rest;

import java.util.*;
import org.springframework.util.MultiValueMap;
import org.springframework.web.bind.annotation.*;
import ru.mcphere.discovery.*;
import ru.mcphere.configuration.Setup;

@RestController
@RequestMapping("/api/v1")
public class CatalogController {
    private final CatalogQuery catalog;
    public CatalogController(CatalogQuery catalog) { this.catalog=catalog; }

    @GetMapping("/servers")
    public CatalogQuery.Results search(@RequestParam MultiValueMap<String,String> params) {
        return catalog.search(Query.from(Query.singleValues(params)));
    }

    @GetMapping("/servers/{id}")
    public CatalogQuery.Card get(@PathVariable String id, @RequestParam MultiValueMap<String,String> params) {
        Query.singleValues(params);
        return catalog.server(id);
    }

    @GetMapping("/compare")
    public CatalogQuery.Comparison compare(@RequestParam MultiValueMap<String,String> params) {
        var profiles = Query.singleValues(params).getOrDefault("profiles", "");
        return catalog.compare(List.of(profiles.split(",",-1)));
    }

    @GetMapping("/profiles/{id}/review-draft")
    public List<CatalogQuery.ReviewDraft> reviewDraft(@PathVariable String id,
            @RequestParam MultiValueMap<String,String> params) {
        return catalog.reviewDraft(id,Query.singleValues(params).get("updatedAt"));
    }

    @GetMapping("/profiles/{id}/setup")
    public Setup setup(@PathVariable String id, @RequestParam MultiValueMap<String,String> params) {
        var values = Query.singleValues(params);
        var client = values.get("client");
        if (client == null) throw new IllegalArgumentException("Missing client");
        return catalog.setup(id, client, values.get("updatedAt"));
    }
}
