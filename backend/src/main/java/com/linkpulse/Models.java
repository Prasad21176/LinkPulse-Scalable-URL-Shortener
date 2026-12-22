package com.linkpulse;
import java.time.*;
import java.util.*;
import jakarta.validation.constraints.*;
class Models {
    record CreateLink(@NotBlank @Size(max=2048) String destination,
                      @Pattern(regexp="[A-Za-z0-9_-]{3,32}") String alias,
                      @Future Instant expiresAt) {}
    record LinkView(String code, String destination, Instant createdAt, Instant expiresAt, long clicks) {}
    record CachedLink(String destination, Instant expiresAt) {}
    record DailyCount(LocalDate day, long clicks) {}
    record ReferrerCount(String host, long clicks) {}
    record Analytics(long totalClicks, List<DailyCount> daily, List<ReferrerCount> referrers) {}
    record Dashboard(long totalLinks, long totalClicks, long todayClicks, List<LinkView> links, Analytics analytics) {}
}
