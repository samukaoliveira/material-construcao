package br.com.materialconstrucao;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
public interface ProductRepository extends JpaRepository<Product,Long>{
 List<Product> findByNameContainingIgnoreCaseOrBarcodeContainingIgnoreCase(String name,String barcode);
}
