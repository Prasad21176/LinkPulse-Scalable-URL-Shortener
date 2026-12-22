package com.linkpulse;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
@Repository
class LinkInsert {
    @PersistenceContext private EntityManager entityManager;
    @Transactional
    public void insert(Link link){
        entityManager.persist(link);
        entityManager.flush();
    }
}
