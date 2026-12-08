package br.com.materialconstrucao;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;

@Entity @Table(name="sales")
public class Sale {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;
 @Column(nullable=false) public Instant createdAt=Instant.now();
 @Column(nullable=false,precision=12,scale=2) public BigDecimal total=BigDecimal.ZERO;
 @Column(nullable=false,precision=12,scale=2) public BigDecimal costTotal=BigDecimal.ZERO;
 @Enumerated(EnumType.STRING) @Column(length=30) public PaymentMethod paymentMethod;
 @OneToMany(mappedBy="sale",cascade=CascadeType.ALL,orphanRemoval=true,fetch=FetchType.EAGER) public List<SaleLine> items=new ArrayList<>();
}
