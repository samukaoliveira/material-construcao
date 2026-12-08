package br.com.materialconstrucao;
import jakarta.persistence.*;
import com.fasterxml.jackson.annotation.JsonIgnore;
import java.math.BigDecimal;

@Entity @Table(name="sale_lines")
public class SaleLine {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;
 @JsonIgnore @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="sale_id",nullable=false) public Sale sale;
 @ManyToOne(fetch=FetchType.EAGER) @JoinColumn(name="product_id",nullable=false) public Product product;
 @Column(nullable=false) public Integer quantity;
 @Column(nullable=false,precision=12,scale=2) public BigDecimal unitPrice;
 @Column(nullable=false,precision=12,scale=2) public BigDecimal unitCost;
}
