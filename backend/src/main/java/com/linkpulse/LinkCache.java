package com.linkpulse;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.*;
import java.util.*;
import org.slf4j.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;
@Component
class LinkCache {
    private static final Logger LOG=LoggerFactory.getLogger(LinkCache.class);
    private static final Duration MAX_TTL=Duration.ofMinutes(10);
    private final StringRedisTemplate redis;
    private final ObjectMapper json;
    private final boolean enabled;
    private record Entry(Models.CachedLink value, Instant until) {}
    private final Map<String,Entry> local=Collections.synchronizedMap(new LinkedHashMap<>(128,0.75f,true) {
        @Override protected boolean removeEldestEntry(Map.Entry<String,Entry> entry) { return size()>2000; }
    });
    LinkCache(StringRedisTemplate redis,ObjectMapper json,@Value("${app.redis-enabled}") boolean enabled) {
        this.redis=redis;this.json=json;this.enabled=enabled;
    }
    Optional<Models.CachedLink> get(String code) {
        if(enabled) {
            try {
                String raw=redis.opsForValue().get("linkpulse:link:"+code);
                if(raw!=null) return Optional.of(json.readValue(raw,Models.CachedLink.class));
            } catch(Exception e) { LOG.debug("Redis cache read unavailable; using local cache"); }
        }
        Entry entry=local.get(code);
        if(entry!=null && Instant.now().isBefore(entry.until())) return Optional.of(entry.value());
        return Optional.empty();
    }
    void put(String code, Models.CachedLink value) {
        Instant now=Instant.now();
        Duration ttl=value.expiresAt()==null?MAX_TTL:Duration.between(now,value.expiresAt());
        if(ttl.isNegative()||ttl.isZero()) return;
        if(ttl.compareTo(MAX_TTL)>0) ttl=MAX_TTL;
        local.put(code,new Entry(value,now.plus(ttl)));
        if(enabled) {
            try { redis.opsForValue().set("linkpulse:link:"+code,json.writeValueAsString(value),ttl); }
            catch(Exception e) { LOG.debug("Redis cache write unavailable"); }
        }
    }
}
