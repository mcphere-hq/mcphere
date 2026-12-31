package ru.mcphere.rest;

import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import ru.mcphere.discovery.CatalogQuery;

@RestControllerAdvice
public class Errors {
    @ExceptionHandler(CatalogQuery.Missing.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    Map<String,String> missing() { return Map.of("error","NOT_FOUND"); }

    @ExceptionHandler(IllegalArgumentException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    Map<String,String> invalid() { return Map.of("error","INVALID_INPUT"); }
}
