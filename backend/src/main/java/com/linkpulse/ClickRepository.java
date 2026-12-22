package com.linkpulse;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import org.springframework.data.domain.Pageable;
interface ClickRepository extends JpaRepository<Click,Long> {
    long countByDay(LocalDate day);
    long countByCode(String code);
    @Query("select c.code, count(c) from Click c where c.code in :codes group by c.code")
    List<Object[]> totalsFor(@Param("codes") Collection<String> codes);
    @Query("select c.day, count(c) from Click c where c.day >= :start and (:code is null or c.code = :code) group by c.day order by c.day")
    List<Object[]> daily(@Param("start") LocalDate start, @Param("code") String code);
    @Query("select c.referrer, count(c) from Click c where c.day >= :start and (:code is null or c.code = :code) group by c.referrer order by count(c) desc, c.referrer")
    List<Object[]> topReferrers(@Param("start") LocalDate start, @Param("code") String code, Pageable page);
}
