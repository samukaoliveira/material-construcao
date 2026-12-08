package br.com.materialconstrucao;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import java.sql.*;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Component
class CloudSync {
 private static final Logger log=LoggerFactory.getLogger(CloudSync.class);
 private final SyncEventRepository events; private final ObjectMapper mapper;
 @Value("${app.sync.enabled:false}") boolean enabled;
 @Value("${app.sync.database-url:}") String url;
 @Value("${app.sync.database-user:}") String user;
 @Value("${app.sync.database-password:}") String password;
 CloudSync(SyncEventRepository e,ObjectMapper m){events=e;mapper=m;}
 @Scheduled(cron="${app.sync.cron:0 0 * * * *}")
 void sync(){if(!enabled||url.isBlank())return;List<SyncEvent> batch=events.findTop500BySyncedFalseOrderByIdAsc();if(batch.isEmpty())return;
  try(Connection c=DriverManager.getConnection(url,user,password)){c.setAutoCommit(false);try(Statement s=c.createStatement()){s.execute("create table if not exists categories (id bigint primary key, name text not null unique, description text, updated_at timestamptz)");s.execute("create table if not exists products (id bigint primary key, name text not null, barcode text unique, category_id bigint, cost numeric(12,2) not null, price numeric(12,2) not null, stock integer not null, min_stock integer not null, unit text, updated_at timestamptz)");s.execute("create table if not exists sales (id bigint primary key, created_at timestamptz not null, total numeric(12,2) not null, cost_total numeric(12,2) not null, payment_method text)");s.execute("alter table sales add column if not exists payment_method text");s.execute("create table if not exists sale_lines (id bigint primary key, sale_id bigint not null, product_id bigint not null, quantity integer not null, unit_price numeric(12,2) not null, unit_cost numeric(12,2) not null)");}
   for(SyncEvent e:batch)upsert(c,e);c.commit();
  }catch(Exception ex){log.warn("Sincronização com a nuvem não concluída; os eventos continuam na fila local: {}",ex.getMessage());return;}
  for(SyncEvent e:batch){e.synced=true;events.save(e);}log.info("Sincronizados {} eventos",batch.size());
 }
 private void upsert(Connection c,SyncEvent e)throws Exception{JsonNode n=mapper.readTree(e.payload);
  switch(e.entityType){case "category"->{try(PreparedStatement p=c.prepareStatement("insert into categories(id,name,description,updated_at) values(?,?,?,?) on conflict(id) do update set name=excluded.name,description=excluded.description,updated_at=excluded.updated_at")){p.setLong(1,e.entityId);p.setString(2,n.path("name").asText());p.setString(3,n.path("description").isNull()?null:n.path("description").asText());p.setTimestamp(4,Timestamp.from(n.path("updatedAt").isMissingNode()?e.createdAt:java.time.Instant.parse(n.path("updatedAt").asText())));p.executeUpdate();}}
   case "product"->{JsonNode cat=n.path("category");try(PreparedStatement p=c.prepareStatement("insert into products(id,name,barcode,category_id,cost,price,stock,min_stock,unit,updated_at) values(?,?,?,?,?,?,?,?,?,?) on conflict(id) do update set name=excluded.name,barcode=excluded.barcode,category_id=excluded.category_id,cost=excluded.cost,price=excluded.price,stock=excluded.stock,min_stock=excluded.min_stock,unit=excluded.unit,updated_at=excluded.updated_at")){p.setLong(1,e.entityId);p.setString(2,n.path("name").asText());p.setString(3,n.path("barcode").isNull()?null:n.path("barcode").asText());if(cat.isMissingNode()||cat.isNull())p.setNull(4,Types.BIGINT);else p.setLong(4,cat.path("id").asLong());p.setBigDecimal(5,n.path("cost").decimalValue());p.setBigDecimal(6,n.path("price").decimalValue());p.setInt(7,n.path("stock").asInt());p.setInt(8,n.path("minStock").asInt());p.setString(9,n.path("unit").asText("un"));p.setTimestamp(10,Timestamp.from(java.time.Instant.parse(n.path("updatedAt").asText())));p.executeUpdate();}}
   case "sale"->{try(PreparedStatement p=c.prepareStatement("insert into sales(id,created_at,total,cost_total,payment_method) values(?,?,?,?,?) on conflict(id) do update set created_at=excluded.created_at,total=excluded.total,cost_total=excluded.cost_total,payment_method=excluded.payment_method")){p.setLong(1,e.entityId);p.setTimestamp(2,Timestamp.from(java.time.Instant.parse(n.path("createdAt").asText())));p.setBigDecimal(3,n.path("total").decimalValue());p.setBigDecimal(4,n.path("costTotal").decimalValue());if(n.path("paymentMethod").isNull())p.setNull(5,Types.VARCHAR);else p.setString(5,n.path("paymentMethod").asText());p.executeUpdate();}JsonNode lines=n.path("items");for(JsonNode line:lines){try(PreparedStatement p=c.prepareStatement("insert into sale_lines(id,sale_id,product_id,quantity,unit_price,unit_cost) values(?,?,?,?,?,?) on conflict(id) do update set quantity=excluded.quantity,unit_price=excluded.unit_price,unit_cost=excluded.unit_cost")){p.setLong(1,line.path("id").asLong());p.setLong(2,e.entityId);p.setLong(3,line.path("product").path("id").asLong());p.setInt(4,line.path("quantity").asInt());p.setBigDecimal(5,line.path("unitPrice").decimalValue());p.setBigDecimal(6,line.path("unitCost").decimalValue());p.executeUpdate();}}}
  }
 }
}
