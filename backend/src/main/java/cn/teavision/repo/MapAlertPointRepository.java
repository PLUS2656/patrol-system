package cn.teavision.repo;
import cn.teavision.model.MapAlertPoint;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
public interface MapAlertPointRepository extends JpaRepository<MapAlertPoint,Long>{List<MapAlertPoint> findAllByOrderByIdDesc();List<MapAlertPoint> findAllByPlotIdInOrderByIdDesc(java.util.Collection<Long> plotIds);boolean existsByPlotId(Long plotId);}
