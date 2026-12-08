package br.com.materialconstrucao;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
public interface SyncEventRepository extends JpaRepository<SyncEvent,Long>{ List<SyncEvent> findTop500BySyncedFalseOrderByIdAsc(); }
