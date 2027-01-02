package ru.mcphere.web;

import org.springframework.stereotype.Controller;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import tools.jackson.databind.ObjectMapper;
import ru.mcphere.discovery.*;

import org.springframework.util.MultiValueMap;

@Controller
public class Home {
    @Value("${mcphere.public-only}") private boolean publicOnly;
    private final CatalogQuery catalog;
    private final ObjectMapper json;
    public Home(CatalogQuery catalog, ObjectMapper json) { this.catalog=catalog; this.json=json; }

    @GetMapping({"/","/servers/{id}"})
    public String home(@PathVariable(required=false) String id, @RequestParam MultiValueMap<String,String> args, Model model) {
        var fields = Query.singleValues(args);
        if (publicOnly) fields.putIfAbsent("group","server");
        var query = Query.from(fields);
        model.addAttribute("grouped",query.group().equals("server"));
        model.addAttribute("defaultGroup",publicOnly ? "server" : "profile");
        if (id!=null) model.addAttribute("card",catalog.server(id));
        var results = catalog.search(query,fields.containsKey("offset") ? null : "start");
        model.addAttribute("results",results);
        model.addAttribute("initial",json.writeValueAsString(results));
        return "index";
    }
}
