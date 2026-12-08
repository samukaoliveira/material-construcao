package br.com.materialconstrucao;
import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.Instant;

@Entity @Table(name="products", indexes={@Index(columnList="barcode"),@Index(columnList="name")})
public class Product {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;
 @NotBlank @Column(nullable=false) public String name;
 @Column(unique=true) public String barcode;
 @ManyToOne(fetch=FetchType.EAGER) @JoinColumn(name="category_id") public Category category;
 @NotNull @DecimalMin("0.00") @Column(nullable=false,precision=12,scale=2) public BigDecimal cost=BigDecimal.ZERO;
 @NotNull @DecimalMin("0.00") @Column(nullable=false,precision=12,scale=2) public BigDecimal price=BigDecimal.ZERO;
 @NotNull @Min(0) @Column(nullable=false) public Integer stock=0;
 @NotNull @Min(0) @Column(nullable=false) public Integer minStock=5;
 public String unit="un";
 public Instant updatedAt=Instant.now();
}
