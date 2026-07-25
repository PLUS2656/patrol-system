package cn.teavision.repo;
import cn.teavision.model.AlertRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;
public interface AlertRecordRepository extends JpaRepository<AlertRecord,Long>{
 List<AlertRecord> findAllByPlotIdInOrderByIdDesc(Collection<Long> plotIds);
 boolean existsByEvidenceImageId(Long imageId);
 boolean existsByPlotId(Long plotId);
 boolean existsByTaskId(Long taskId);
}
