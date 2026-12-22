package com.linkpulse;

import java.time.Instant;
import java.util.*;
import java.util.concurrent.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import com.fasterxml.jackson.databind.ObjectMapper;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties={"spring.datasource.url=jdbc:h2:mem:linkpulse-test;DB_CLOSE_DELAY=-1","spring.jpa.hibernate.ddl-auto=create-drop","app.redis-enabled=false","app.admin-key=test-key","app.create-per-minute=1000"})
@AutoConfigureMockMvc
class LinkPulseTest {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired LinkService service;
    @Autowired LinkInsert insert;
    private static String alias(){return "test-"+UUID.randomUUID().toString().substring(0,12);}
    private String createBody(String name,String destination) throws Exception {
        return json.writeValueAsString(Map.of("alias",name,"destination",destination));
    }
    @Test void base62Boundaries(){
        assertEquals("0",Base62.encode(0)); assertEquals("z",Base62.encode(61)); assertEquals("10",Base62.encode(62));
        assertEquals("zzzzzzz", Base62.encode(3_521_614_606_207L));
        for(int i=0;i<100;i++)assertTrue(Base62.nextCode().matches("[0-9A-Za-z]{7}"));
    }
    @Test void httpLinkLifecycle() throws Exception{
        String code=alias();
        mvc.perform(post("/api/links").header("X-Admin-Key","test-key").contentType(MediaType.APPLICATION_JSON)
            .content(createBody(code,"https://example.org/path?q=1")))
            .andExpect(status().isCreated()).andExpect(jsonPath("$.code").value(code));
        mvc.perform(get("/r/"+code).header("Referer","https://example.net/private/path?q=secret"))
            .andExpect(status().isFound()).andExpect(header().string("Location","https://example.org/path?q=1"));
        mvc.perform(get("/r/"+code)).andExpect(status().isFound());
        mvc.perform(get("/api/links/"+code+"/analytics").header("X-Admin-Key","test-key"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.totalClicks").value(2))
            .andExpect(jsonPath("$.daily.length()").value(7))
            .andExpect(jsonPath("$.referrers[?(@.host == 'example.net')].clicks").value(1));
        mvc.perform(get("/api/dashboard").header("X-Admin-Key","test-key"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.totalLinks").isNumber());
    }
    @Test void duplicateAliasDoesNotOverwrite() throws Exception {
        String code=alias();
        mvc.perform(post("/api/links").header("X-Admin-Key","test-key").contentType(MediaType.APPLICATION_JSON)
            .content(createBody(code,"https://example.org"))).andExpect(status().isCreated());
        mvc.perform(post("/api/links").header("X-Admin-Key","test-key").contentType(MediaType.APPLICATION_JSON)
            .content(createBody(code,"https://example.net"))).andExpect(status().isConflict());
        mvc.perform(get("/r/"+code)).andExpect(header().string("Location","https://example.org"));
    }
    @Test void unauthorizedAndBadUrls() throws Exception {
        mvc.perform(get("/api/dashboard")).andExpect(status().isUnauthorized());
        for(String bad:List.of("javascript:alert(1)","file:///tmp/test","https://foo:pass@example.org","https://exa mple.org")){
            mvc.perform(post("/api/links").header("X-Admin-Key","test-key").contentType(MediaType.APPLICATION_JSON)
                .content(createBody(alias(),bad))).andExpect(status().isBadRequest());
        }
        mvc.perform(get("/r/"+alias())).andExpect(status().isNotFound());
    }
    @Test void expiredLink() throws Exception {
        String code=alias();
        insert.insert(new Link(code,"https://example.org",Instant.now().minusSeconds(100),Instant.now().minusSeconds(10)));
        mvc.perform(get("/r/"+code)).andExpect(status().isGone());
    }
    @Test void concurrentAliasCollision() throws Exception {
        String code=alias();
        ExecutorService pool=Executors.newFixedThreadPool(4);
        try {
            List<Future<Integer>> result=new ArrayList<>();
            for(int i=0;i<4;i++)result.add(pool.submit(()->mvc.perform(post("/api/links").header("X-Admin-Key","test-key")
                .contentType(MediaType.APPLICATION_JSON).content(createBody(code,"https://example.org")))
                .andReturn().getResponse().getStatus()));
            List<Integer> statuses=new ArrayList<>();
            for(Future<Integer> item:result)statuses.add(item.get(10,TimeUnit.SECONDS));
            assertEquals(1,Collections.frequency(statuses,201));
            assertEquals(3,Collections.frequency(statuses,409));
        } finally { pool.shutdownNow(); }
    }
    @Test void localRateLimiter(){
        RateLimiter limiter=new RateLimiter(null,false,2);
        assertTrue(limiter.allow());assertTrue(limiter.allow());assertFalse(limiter.allow());
    }
}
