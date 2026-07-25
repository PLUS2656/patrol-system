package cn.teavision.project;
import cn.teavision.model.TeaProject; import cn.teavision.repo.TeaPlotRepository; import cn.teavision.repo.TeaProjectRepository;
import jakarta.validation.Valid; import jakarta.validation.constraints.NotBlank;
import org.springframework.http.HttpStatus; import org.springframework.web.bind.annotation.*;
import java.util.*;
@RestController @RequestMapping("/api/projects") public class ProjectController {
 private final TeaProjectRepository projects; private final TeaPlotRepository plots;
 public ProjectController(TeaProjectRepository projects,TeaPlotRepository plots){this.projects=projects;this.plots=plots;}
 @GetMapping public List<Map<String,Object>> list(){return projects.findAll().stream().map(this::view).toList();}
 @PostMapping @ResponseStatus(HttpStatus.CREATED) public Map<String,Object> create(@Valid @RequestBody ProjectBody b){if(projects.findByName(b.name()).isPresent())throw new IllegalArgumentException("项目名称已存在");TeaProject p=new TeaProject();p.setName(b.name());p.setLocation(b.location());return view(projects.save(p));}
 @DeleteMapping("/{id}") @ResponseStatus(HttpStatus.NO_CONTENT)
 public void delete(@PathVariable Long id){
  TeaProject p=projects.findById(id).orElseThrow(()->new IllegalArgumentException("项目不存在"));
  if(plots.existsByProjectId(id))throw new IllegalArgumentException("项目中仍有茶园地块，请先清理地块后再删除项目");
  projects.delete(p);
 }
 private Map<String,Object> view(TeaProject p){return Map.of("id",p.getId(),"name",p.getName(),"location",p.getLocation());}
 public record ProjectBody(@NotBlank String name,@NotBlank String location){}
}
