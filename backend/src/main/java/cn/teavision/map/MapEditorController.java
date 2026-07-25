package cn.teavision.map;

import cn.teavision.model.*;
import cn.teavision.repo.*;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import java.math.BigDecimal;
import java.util.*;

@RestController
@RequestMapping("/api/map")
public class MapEditorController {
 private final TeaPlotRepository plots; private final TeaProjectRepository projects; private final MapAlertPointRepository alerts; private final PatrolTaskRepository tasks; private final ImageAssetRepository images; private final AlertRecordRepository alertRecords; private final ObjectMapper json;
 public MapEditorController(TeaPlotRepository plots,TeaProjectRepository projects,MapAlertPointRepository alerts,PatrolTaskRepository tasks,ImageAssetRepository images,AlertRecordRepository alertRecords,ObjectMapper json){this.plots=plots;this.projects=projects;this.alerts=alerts;this.tasks=tasks;this.images=images;this.alertRecords=alertRecords;this.json=json;}
 @GetMapping public Map<String,Object> data(@RequestParam Long projectId){List<TeaPlot> projectPlots=plots.findAllByProjectIdOrderById(projectId);Set<Long> ids=projectPlots.stream().map(TeaPlot::getId).collect(java.util.stream.Collectors.toSet());return Map.of("plots",projectPlots.stream().map(this::plotView).toList(),"alerts",alerts.findAllByOrderByIdDesc().stream().filter(a->ids.contains(a.getPlotId())).map(this::alertView).toList());}
 @PostMapping("/plots") @ResponseStatus(HttpStatus.CREATED) public Map<String,Object> createPlot(@Valid @RequestBody PlotBody b)throws JsonProcessingException{TeaPlot p=new TeaPlot();p.setPlotCode("PLOT-"+System.currentTimeMillis());p.setProjectId(b.projectId());apply(p,b);return plotView(plots.save(p));}
 @PutMapping("/plots/{id}") public Map<String,Object> updatePlot(@PathVariable Long id,@Valid @RequestBody PlotBody b)throws JsonProcessingException{TeaPlot p=plots.findById(id).orElseThrow(()->new IllegalArgumentException("地块不存在"));if(!Objects.equals(p.getProjectId(),b.projectId()))throw new IllegalArgumentException("不能把地块移动到其他项目");apply(p,b);return plotView(plots.save(p));}
 @DeleteMapping("/plots/{id}") @ResponseStatus(HttpStatus.NO_CONTENT) public void deletePlot(@PathVariable Long id){TeaPlot p=plots.findById(id).orElseThrow(()->new IllegalArgumentException("地块不存在"));if(tasks.existsByPlotId(id)||images.existsByPlotId(id)||alerts.existsByPlotId(id)||alertRecords.existsByPlotId(id))throw new IllegalArgumentException("该地块仍有关联任务、影像或异常记录，不能删除");plots.delete(p);}
 @PostMapping("/alerts") @ResponseStatus(HttpStatus.CREATED) public Map<String,Object> createAlert(@Valid @RequestBody AlertBody b){TeaPlot p=plots.findById(b.plotId()).orElseThrow(()->new IllegalArgumentException("关联地块不存在"));if(!Objects.equals(p.getProjectId(),b.projectId()))throw new IllegalArgumentException("关联地块不属于当前项目");MapAlertPoint a=new MapAlertPoint();a.setPlotId(b.plotId());a.setName(b.name());a.setType(b.type());a.setX(b.x());a.setY(b.y());a=alerts.save(a);tasks.findFirstByPlotIdOrderByIdDesc(b.plotId()).ifPresent(task->{AlertRecord record=new AlertRecord();record.setTaskId(task.getId());record.setPlotId(b.plotId());record.setAlertType(b.type());record.setDescription(b.name()+"（地图坐标 "+b.x()+"%, "+b.y()+"%）");record.setSourceType("MANUAL");record.setRiskLevel("MEDIUM");record.setReviewStatus("PENDING");alertRecords.save(record);task.setAlertCount(task.getAlertCount()+1);tasks.save(task);});return alertView(a);}
 @DeleteMapping("/alerts/{id}") @ResponseStatus(HttpStatus.NO_CONTENT) public void deleteAlert(@PathVariable Long id){alerts.delete(alerts.findById(id).orElseThrow(()->new IllegalArgumentException("异常点不存在")));}
 private void apply(TeaPlot p,PlotBody b)throws JsonProcessingException{if(b.points().size()<3)throw new IllegalArgumentException("地块边界至少需要 3 个点");TeaProject project=projects.findById(b.projectId()).orElseThrow(()->new IllegalArgumentException("项目不存在"));p.setPlotName(b.name());p.setAreaMu(b.areaMu());p.setBoundaryJson(json.writeValueAsString(b.points()));p.setLocation(project.getLocation());}
 private Map<String,Object> plotView(TeaPlot p){List<Point> points=List.of();try{if(p.getBoundaryJson()!=null)points=json.readValue(p.getBoundaryJson(),new TypeReference<List<Point>>(){});}catch(Exception ignored){}Map<String,Object> m=new LinkedHashMap<>();m.put("id",p.getId());m.put("name",p.getPlotName());m.put("code",p.getPlotCode());m.put("areaMu",p.getAreaMu()==null?0:p.getAreaMu());m.put("points",points);return m;}
 private Map<String,Object> alertView(MapAlertPoint a){Map<String,Object> m=new LinkedHashMap<>();m.put("id",a.getId());m.put("plotId",a.getPlotId());m.put("name",a.getName());m.put("type",a.getType());m.put("x",a.getX());m.put("y",a.getY());return m;}
 public record Point(@DecimalMin("0") @DecimalMax("100") BigDecimal x,@DecimalMin("0") @DecimalMax("100") BigDecimal y){}
 public record PlotBody(@NotNull Long projectId,@NotBlank String name,@PositiveOrZero BigDecimal areaMu,@Size(min=3) List<@Valid Point> points){}
 public record AlertBody(@NotNull Long projectId,@NotNull Long plotId,@NotBlank String name,@NotBlank String type,@DecimalMin("0") @DecimalMax("100") BigDecimal x,@DecimalMin("0") @DecimalMax("100") BigDecimal y){}
}
