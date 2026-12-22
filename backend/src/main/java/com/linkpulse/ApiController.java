package com.linkpulse;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.net.URI;
import java.util.Map;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import static com.linkpulse.Models.*;
@RestController
class ApiController {
    private final LinkService links;
    private final RateLimiter limiter;
    private final byte[] adminKey;
    ApiController(LinkService links,RateLimiter limiter,@Value("${app.admin-key}") String adminKey){
        if(adminKey.isBlank())throw new IllegalArgumentException("ADMIN_KEY must not be blank");
        this.links=links;this.limiter=limiter;this.adminKey=adminKey.getBytes(StandardCharsets.UTF_8);
    }
    private void authorize(String supplied){
        if(supplied==null||!MessageDigest.isEqual(adminKey,supplied.getBytes(StandardCharsets.UTF_8)))
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,"Invalid dashboard key");
    }
    @GetMapping("/api/health")
    Map<String,String> health(){return Map.of("status","ok");}
    @PostMapping("/api/links")
    @ResponseStatus(HttpStatus.CREATED)
    LinkView create(@RequestHeader(value="X-Admin-Key",required=false) String key,@Valid @RequestBody CreateLink request){
        authorize(key);
        if(!limiter.allow())throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS,"Creation limit reached; wait until the next minute");
        return links.create(request);
    }
    @GetMapping("/api/dashboard")
    Dashboard dashboard(@RequestHeader(value="X-Admin-Key",required=false) String key,
                         @RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="20") int size,
                         @RequestParam(defaultValue="7") int days){
        authorize(key);
        if(page<0||page>100000||size<1||size>100||days<1||days>30)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Invalid page, size or days");
        return links.dashboard(page,size,days);
    }
    @GetMapping("/api/links/{code}/analytics")
    Analytics analytics(@RequestHeader(value="X-Admin-Key",required=false) String key,@PathVariable String code,
                        @RequestParam(defaultValue="7") int days){
        authorize(key);
        if(days<1||days>30)throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"days must be 1–30");
        return links.analytics(code,days);
    }
    @GetMapping("/r/{code}")
    ResponseEntity<Void> redirect(@PathVariable String code,@RequestHeader(value="Referer",required=false) String referrer){
        return ResponseEntity.status(HttpStatus.FOUND).location(URI.create(links.redirect(code,referrer)))
            .cacheControl(CacheControl.noStore()).build();
    }
}
