package com.linkpulse;
import java.time.Instant;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Component;
@Component
class RateLimiter {
    private static final DefaultRedisScript<Long> SCRIPT=new DefaultRedisScript<>(
        "local n=redis.call('INCR',KEYS[1]); if n==1 then redis.call('EXPIRE',KEYS[1],120) end; return n", Long.class);
    private final StringRedisTemplate redis;
    private final boolean enabled;
    private final int limit;
    private long localMinute=-1;
    private int localCount=0;
    RateLimiter(StringRedisTemplate redis,@Value("${app.redis-enabled}") boolean enabled,@Value("${app.create-per-minute}") int limit) {
        this.redis=redis;this.enabled=enabled;this.limit=Math.max(limit,1);
    }
    boolean allow() {
        long minute=Instant.now().getEpochSecond()/60;
        if(enabled) {
            try {
                Long n=redis.execute(SCRIPT,List.of("linkpulse:create:"+minute));
                if(n!=null) return n<=limit;
            } catch(RuntimeException ignored) { /* Single-instance fallback during Redis outages. */ }
        }
        return allowLocal(minute);
    }
    private synchronized boolean allowLocal(long minute) {
        if(minute!=localMinute){localMinute=minute;localCount=0;}
        if(localCount>=limit)return false;
        localCount++;return true;
    }
}
