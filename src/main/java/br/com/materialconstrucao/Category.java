package br.com.materialconstrucao;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import java.time.Instant;

@Entity @Table(name="categories")
public class Category {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;
 @NotBlank @Column(nullable=false, unique=true) public String name;
 public String description;
 public Instant updatedAt=Instant.now();
 protected Category(){}
 public Category(String name,String description){this.name=name;this.description=description;}
}
