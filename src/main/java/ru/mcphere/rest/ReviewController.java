package ru.mcphere.rest;

import java.util.Map;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import ru.mcphere.compatibility.Verification;
import ru.mcphere.reviews.Reviews;

@RestController
@RequestMapping("/api/v1")
public class ReviewController {
    public record Submission(Verification candidate, String reason) {}
    public record Decision(String reason) {}
    private final Reviews reviews;

    public ReviewController(Reviews reviews) {
        this.reviews = reviews;
    }

    @PostMapping("/profiles/{profile}/reviews")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, UUID> submit(@RequestHeader(value="Authorization", required=false) String token,
                                    @PathVariable String profile, @RequestBody Submission body) {
        return Map.of("id", reviews.submit(token, profile, body.candidate(), body.reason()));
    }

    @GetMapping("/reviews/{id}")
    public ResponseEntity<Reviews.Details> inspect(@RequestHeader(value="Authorization", required=false) String token,
                                                   @PathVariable UUID id) {
        return ResponseEntity.ok().header("Cache-Control", "no-store").body(reviews.inspect(token, id));
    }

    @PostMapping("/reviews/{id}/approve")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void approve(@RequestHeader(value="Authorization", required=false) String token,
                        @PathVariable UUID id, @RequestBody Decision body) {
        reviews.decide(token, id, true, body.reason());
    }

    @PostMapping("/reviews/{id}/revoke")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void revoke(@RequestHeader(value="Authorization", required=false) String token,
                       @PathVariable UUID id, @RequestBody Decision body) {
        reviews.decide(token, id, false, body.reason());
    }

    @ExceptionHandler(Reviews.Unauthorized.class)
    ResponseEntity<Void> unauthorized() {
        return ResponseEntity.status(401).header("WWW-Authenticate", "Bearer").build();
    }

    @ExceptionHandler(Reviews.Forbidden.class)
    @ResponseStatus(HttpStatus.FORBIDDEN)
    void forbidden() {}

    @ExceptionHandler(Reviews.Conflict.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    void conflict() {}
}
