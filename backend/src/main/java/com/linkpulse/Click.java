package com.linkpulse;
import jakarta.persistence.*;
import java.time.*;
@Entity
@Table(name="click_events", indexes={
    @Index(name="idx_click_code_day", columnList="link_code,event_day"),
    @Index(name="idx_click_day", columnList="event_day")
})
class Click {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) Long id;
    @Column(name="link_code",nullable=false,length=32) String code;
    @Column(name="event_day",nullable=false) LocalDate day;
    @Column(nullable=false,length=253) String referrer;
    protected Click() {}
    Click(String code, LocalDate day, String referrer) { this.code=code;this.day=day;this.referrer=referrer; }
}
