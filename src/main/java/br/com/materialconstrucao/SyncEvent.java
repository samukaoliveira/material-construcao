package br.com.materialconstrucao;
import jakarta.persistence.*;
import java.time.Instant;

@Entity @Table(name="sync_events")
public class SyncEvent {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;
 @Column(nullable=false) public String entityType;
 @Column(nullable=false) public Long entityId;
 @Column(nullable=false,columnDefinition="text") public String payload;
 @Column(nullable=false) public Instant createdAt=Instant.now();
 public boolean synced=false;
 protected SyncEvent(){}
 public SyncEvent(String type,Long id,String payload){this.entityType=type;this.entityId=id;this.payload=payload;}
}
