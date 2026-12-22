package com.linkpulse;
import java.time.*;
import java.util.*;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import static com.linkpulse.Models.*;
@Service
class LinkService {
    private final LinkRepository links;
    private final ClickRepository clicks;
    private final LinkCache cache;
    LinkView create(CreateLink request) {
        String destination=UrlPolicy.validate(request.destination());
        if(destination.length()>2048) throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Encoded URL is too long");
        Instant now=Instant.now();
        if(request.expiresAt()!=null && !request.expiresAt().isAfter(now))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Expiry must be in the future");
        boolean custom=request.alias()!=null;
        for(int i=0;i<(custom?1:8);i++){
            String code=custom?request.alias():Base62.nextCode();
            // Persist via insert-only repository operation, never overwrite a duplicate alias.
            Link link=new Link(code,destination,now,request.expiresAt());
            try {
                insert(link);
            } catch(DataIntegrityViolationException ex) {
                if(!links.existsById(code)) throw ex;
                if(custom) throw new ResponseStatusException(HttpStatus.CONFLICT,"That alias is already in use");
                continue;
            }
            cache.put(code,new CachedLink(destination,request.expiresAt()));
            return view(link,0);
        }
        throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,"Could not allocate a unique code; retry");
    }
    private final LinkInsert insertOperation;
    LinkService(LinkRepository links,ClickRepository clicks,LinkCache cache,LinkInsert insertOperation){
        this.links=links;this.clicks=clicks;this.cache=cache;this.insertOperation=insertOperation;
    }
    private void insert(Link link){insertOperation.insert(link);}
    String redirect(String code,String referrer) {
        if(code==null||!code.matches("[A-Za-z0-9_-]{3,32}")) throw missing();
        CachedLink target=cache.get(code).orElseGet(()->{
            Link link=links.findById(code).orElseThrow(LinkService::missing);
            CachedLink result=new CachedLink(link.destination,link.expiresAt);
            cache.put(code,result);
            return result;
        });
        if(target.expiresAt()!=null && !Instant.now().isBefore(target.expiresAt()))
            throw new ResponseStatusException(HttpStatus.GONE,"This link has expired");
        clicks.save(new Click(code,LocalDate.now(ZoneOffset.UTC),UrlPolicy.referrerHost(referrer)));
        return target.destination();
    }
    Dashboard dashboard(int page,int size,int days) {
        List<Link> items=links.findAll(PageRequest.of(page,size,Sort.by(Sort.Order.desc("createdAt"),Sort.Order.asc("code")))).getContent();
        Map<String,Long> totals=new HashMap<>();
        if(!items.isEmpty()) for(Object[] row:clicks.totalsFor(items.stream().map(l->l.code).toList()))
            totals.put((String)row[0],((Number)row[1]).longValue());
        long total=clicks.count();
        return new Dashboard(links.count(),total,clicks.countByDay(LocalDate.now(ZoneOffset.UTC)),
            items.stream().map(l->view(l,totals.getOrDefault(l.code,0L))).toList(),analytics(null,days,total));
    }
    Analytics analytics(String code,int days){
        if(!links.existsById(code))throw missing();
        return analytics(code,days,clicks.countByCode(code));
    }
    private Analytics analytics(String code,int days,long total){
        LocalDate start=LocalDate.now(ZoneOffset.UTC).minusDays(days-1);
        Map<LocalDate,Long> values=new HashMap<>();
        for(Object[] row:clicks.daily(start,code)) values.put((LocalDate)row[0],((Number)row[1]).longValue());
        List<DailyCount> daily=new ArrayList<>();
        for(int i=0;i<days;i++){LocalDate day=start.plusDays(i);daily.add(new DailyCount(day,values.getOrDefault(day,0L)));}
        List<ReferrerCount> referrers=clicks.topReferrers(start,code,PageRequest.of(0,8)).stream()
            .map(row->new ReferrerCount((String)row[0],((Number)row[1]).longValue())).toList();
        return new Analytics(total,daily,referrers);
    }
    private static LinkView view(Link l,long count){return new LinkView(l.code,l.destination,l.createdAt,l.expiresAt,count);}
    private static ResponseStatusException missing(){return new ResponseStatusException(HttpStatus.NOT_FOUND,"Short link not found");}
}
