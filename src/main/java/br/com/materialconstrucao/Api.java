package br.com.materialconstrucao;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.zxing.*;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.oned.Code128Writer;
import jakarta.transaction.Transactional;
import jakarta.validation.Valid;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import java.util.stream.Collectors;

@RestController @RequestMapping("/api") @CrossOrigin
class Api {
 private final CategoryRepository categories; private final ProductRepository products; private final SaleRepository sales; private final SyncEventRepository events; private final ObjectMapper mapper;
 Api(CategoryRepository c,ProductRepository p,SaleRepository s,SyncEventRepository e,ObjectMapper m){categories=c;products=p;sales=s;events=e;mapper=m;}

 @GetMapping("/categories") List<Category> categories(){return categories.findAll();}
 @PostMapping("/categories") Category category(@Valid @RequestBody Category c){c.id=null;c.updatedAt=Instant.now();Category saved=categories.save(c);event("category",saved.id,saved);return saved;}
 @GetMapping("/products") List<Product> products(@RequestParam(required=false) String q){return q==null?products.findAll():products.findByNameContainingIgnoreCaseOrBarcodeContainingIgnoreCase(q,q);}
 @GetMapping("/products/{id}") Product product(@PathVariable Long id){return products.findById(id).orElseThrow();}
 @PostMapping("/products") Product createProduct(@Valid @RequestBody Product p){p.id=null;if(p.category!=null)p.category=categories.findById(p.category.id).orElseThrow();p.updatedAt=Instant.now();Product saved=products.save(p);event("product",saved.id,saved);return saved;}
 @PutMapping("/products/{id}") Product updateProduct(@PathVariable Long id,@Valid @RequestBody Product p){Product old=products.findById(id).orElseThrow();old.name=p.name;old.barcode=p.barcode;old.category=p.category==null?null:categories.findById(p.category.id).orElseThrow();old.cost=p.cost;old.price=p.price;old.stock=p.stock;old.minStock=p.minStock;old.unit=p.unit;old.updatedAt=Instant.now();Product saved=products.save(old);event("product",saved.id,saved);return saved;}
 @GetMapping("/products/low-stock") List<Product> lowStock(){return products.findAll().stream().filter(p->p.stock<=p.minStock).toList();}
 @GetMapping(value="/products/{id}/barcode.svg",produces="image/svg+xml") ResponseEntity<String> barcode(@PathVariable Long id,@RequestParam(defaultValue="300") int width,@RequestParam(defaultValue="70") int height){
  Product p=products.findById(id).orElseThrow();String value=p.barcode==null||p.barcode.isBlank()?String.valueOf(p.id):p.barcode;
  BitMatrix m=new Code128Writer().encode(value,BarcodeFormat.CODE_128,Math.max(60,Math.min(width,1000)),Math.max(20,Math.min(height,250)));StringBuilder b=new StringBuilder("<svg xmlns=\"http://www.w3.org/2000/svg\" viewBox=\"0 0 ").append(m.getWidth()).append(' ').append(m.getHeight()).append("\" shape-rendering=\"crispEdges\"><rect width=\"100%\" height=\"100%\" fill=\"white\"/>");for(int x=0;x<m.getWidth();){if(!m.get(x,0)){x++;continue;}int start=x;while(x<m.getWidth()&&m.get(x,0))x++;b.append("<rect x=\"").append(start).append("\" y=\"0\" width=\"").append(x-start).append("\" height=\"").append(m.getHeight()).append("\" fill=\"black\"/>");}return ResponseEntity.ok().cacheControl(CacheControl.noCache()).body(b.append("</svg>").toString());
 }
 record LineRequest(Long productId,int quantity){} record SaleRequest(List<LineRequest> items,String paymentMethod){}
 @PostMapping("/sales") @Transactional Sale sale(@RequestBody SaleRequest request){if(request.items()==null||request.items().isEmpty())throw new IllegalArgumentException("Venda sem itens");if(request.paymentMethod()==null||request.paymentMethod().isBlank())throw new IllegalArgumentException("Selecione a forma de pagamento");Sale s=new Sale();try{s.paymentMethod=PaymentMethod.valueOf(request.paymentMethod());}catch(IllegalArgumentException e){throw new IllegalArgumentException("Forma de pagamento inválida");}for(LineRequest line:request.items()){if(line.quantity()<1)throw new IllegalArgumentException("Quantidade inválida");Product p=products.findById(line.productId()).orElseThrow();if(p.stock<line.quantity())throw new IllegalArgumentException("Estoque insuficiente: "+p.name);p.stock-=line.quantity();p.updatedAt=Instant.now();SaleLine item=new SaleLine();item.sale=s;item.product=p;item.quantity=line.quantity();item.unitPrice=p.price;item.unitCost=p.cost;s.items.add(item);s.total=s.total.add(p.price.multiply(BigDecimal.valueOf(line.quantity())));s.costTotal=s.costTotal.add(p.cost.multiply(BigDecimal.valueOf(line.quantity())));}Sale saved=sales.save(s);s.items.forEach(i->event("product",i.product.id,i.product));event("sale",saved.id,saved);return saved;}
 @GetMapping("/sales") List<Sale> sales(@RequestParam(required=false) String from,@RequestParam(required=false) String to){Instant a=from==null?LocalDate.now().atStartOfDay(ZoneId.systemDefault()).toInstant():LocalDate.parse(from).atStartOfDay(ZoneId.systemDefault()).toInstant();Instant b=to==null?Instant.now():LocalDate.parse(to).plusDays(1).atStartOfDay(ZoneId.systemDefault()).toInstant();return sales.findByCreatedAtBetweenOrderByCreatedAtDesc(a,b);}
 @GetMapping("/reports") Map<String,Object> report(@RequestParam String period,@RequestParam(required=false) Integer year,@RequestParam(required=false) Integer month){LocalDate today=LocalDate.now();int y=year==null?today.getYear():year;LocalDate from;LocalDate to;
  switch(period.toLowerCase()){case "daily","diario"->{from=today;to=today.plusDays(1);}case "weekly","semanal"->{from=today.with(DayOfWeek.MONDAY);to=from.plusWeeks(1);}case "monthly","mensal"->{from=LocalDate.of(y,month==null?today.getMonthValue():month,1);to=from.plusMonths(1);}case "quarterly","trimestral"->{int q=(month==null?today.getMonthValue():month);from=LocalDate.of(y,((q-1)/3)*3+1,1);to=from.plusMonths(3);}case "semiannual","semestral"->{int m=month==null?today.getMonthValue():month;from=LocalDate.of(y,m<=6?1:7,1);to=from.plusMonths(6);}case "annual","anual"->{from=LocalDate.of(y,1,1);to=from.plusYears(1);}default->throw new IllegalArgumentException("Período inválido");}
  List<Sale> list=sales.findByCreatedAtBetweenOrderByCreatedAtDesc(from.atStartOfDay(ZoneId.systemDefault()).toInstant(),to.atStartOfDay(ZoneId.systemDefault()).toInstant());BigDecimal total=list.stream().map(s->s.total).reduce(BigDecimal.ZERO,BigDecimal::add);BigDecimal cost=list.stream().map(s->s.costTotal).reduce(BigDecimal.ZERO,BigDecimal::add);Map<String,List<Sale>> grouped=list.stream().collect(Collectors.groupingBy(s->s.paymentMethod==null?"NAO_INFORMADO":s.paymentMethod.name(),TreeMap::new,Collectors.toList()));List<Map<String,Object>> paymentSummary=grouped.entrySet().stream().map(entry->Map.<String,Object>of("method",entry.getKey(),"salesCount",entry.getValue().size(),"total",entry.getValue().stream().map(s->s.total).reduce(BigDecimal.ZERO,BigDecimal::add))).toList();return Map.of("period",period,"from",from,"to",to.minusDays(1),"salesCount",list.size(),"total",total,"cost",cost,"profit",total.subtract(cost),"paymentSummary",paymentSummary,"sales",list);}
 private void event(String type,Long id,Object value){try{events.save(new SyncEvent(type,id,mapper.writeValueAsString(value)));}catch(Exception ex){throw new RuntimeException(ex);}}
 @ExceptionHandler(IllegalArgumentException.class) ResponseEntity<Map<String,String>> badRequest(IllegalArgumentException e){return ResponseEntity.badRequest().body(Map.of("message",e.getMessage()==null?"Requisição inválida":e.getMessage()));}
}
