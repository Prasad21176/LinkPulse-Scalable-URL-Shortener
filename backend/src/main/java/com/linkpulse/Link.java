package com.linkpulse;
import jakarta.persistence.*;
import java.time.Instant;
@Entity
@Table(name="short_links", indexes=@Index(name="idx_links_created", columnList="created_at"))
class Link {
    @Id @Column(length=32) String code;
    @Column(nullable=false, length=2048) String destination;
    @Column(name="created_at", nullable=false) Instant createdAt;
    @Column(name="expires_at") Instant expiresAt;
    protected Link() {}
    Link(String code, String destination, Instant createdAt, Instant expiresAt) {
        this.code=code; this.destination=destination; this.createdAt=createdAt; this.expiresAt=expiresAt;
    }
}
