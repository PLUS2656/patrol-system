package cn.teavision.repo;
import cn.teavision.model.TeaProject;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;
public interface TeaProjectRepository extends JpaRepository<TeaProject,Long>{Optional<TeaProject> findByName(String name);}
