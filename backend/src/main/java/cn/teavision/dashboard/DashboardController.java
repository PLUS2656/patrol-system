package cn.teavision.dashboard;

import cn.teavision.model.*;
import cn.teavision.repo.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.http.*;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;

@RestController
@RequestMapping("/api")
public class DashboardController {
 private final PatrolTaskRepository tasks; private final TeaPlotRepository plots; private final ImageAssetRepository images; private final AlertRecordRepository alerts;
 public DashboardController(PatrolTaskRepository tasks,TeaPlotRepository plots,ImageAssetRepository images,AlertRecordRepository alerts){this.tasks=tasks;this.plots=plots;this.images=images;this.alerts=alerts;}

 @GetMapping("/dashboard")
 public Map<String,Object> dashboard(@RequestParam Long projectId){
  List<TeaPlot> projectPlots=projectPlots(projectId); Set<Long> ids=plotIds(projectPlots);
  List<PatrolTask> projectTasks=ids.isEmpty()?List.of():tasks.findAllByPlotIdInOrderByIdDesc(ids);
  List<ImageAsset> projectImages=ids.isEmpty()?List.of():images.findAllByPlotIdInOrderByIdDesc(ids);
  List<AlertRecord> projectAlerts=ids.isEmpty()?List.of():alerts.findAllByPlotIdInOrderByIdDesc(ids);
  long pending=projectAlerts.stream().filter(a->"PENDING".equals(a.getReviewStatus())).count();
  return Map.of(
   "weather",Map.of("temp",27,"text","多云 · 东南风 2级","flyable",true),
   "stats",List.of(
    Map.of("label","建档茶园","value",String.valueOf(projectPlots.size()),"unit","块","delta","当前项目实时统计","icon","田"),
    Map.of("label","巡查任务","value",String.valueOf(projectTasks.size()),"unit","次","delta","当前项目任务","icon","巡"),
    Map.of("label","疑似异常","value",String.valueOf(projectAlerts.size()),"unit","处","delta",pending+" 处待复核","icon","!"),
    Map.of("label","采集影像","value",String.valueOf(projectImages.size()),"unit","份","delta","真实上传记录","icon","影")
   ),
   "tasks",projectTasks.stream().map(this::taskView).toList(),
   "alerts",projectAlerts.stream().map(this::alertView).toList()
  );
 }

 @GetMapping("/plots") public List<Map<String,Object>> plots(@RequestParam Long projectId){return projectPlots(projectId).stream().map(p->Map.<String,Object>of("id",p.getId(),"name",p.getPlotName(),"area",p.getAreaMu()==null?0:p.getAreaMu())).toList();}
 @GetMapping("/tasks") public List<Map<String,Object>> list(@RequestParam Long projectId){Set<Long> ids=plotIds(projectPlots(projectId));return ids.isEmpty()?List.of():tasks.findAllByPlotIdInOrderByIdDesc(ids).stream().map(this::taskView).toList();}
 @GetMapping("/tasks/{id}") public Map<String,Object> detail(@PathVariable Long id){return taskView(task(id));}
 @PostMapping("/tasks") @ResponseStatus(HttpStatus.CREATED)
 public Map<String,Object> create(@Valid @RequestBody CreateTask b){
  TeaPlot p=plots.findById(b.plotId()).orElseThrow(()->new IllegalArgumentException("所选茶园地块不存在"));
  if(!Objects.equals(p.getProjectId(),b.projectId()))throw new IllegalArgumentException("所选地块不属于当前项目");
  PatrolTask t=new PatrolTask();t.setTaskName(b.name());t.setPlotId(p.getId());t.setPlannedTime(b.plannedTime());t.setFlightHeight(b.flightHeight());
  return taskView(tasks.save(t));
 }
 @PatchMapping("/tasks/{id}/status") public Map<String,Object> updateStatus(@PathVariable Long id,@Valid @RequestBody TaskStatus b){
  PatrolTask t=task(id);String next=b.status().toUpperCase(Locale.ROOT);
  if(!Set.of("PENDING","COLLECTING","COMPLETED").contains(next))throw new IllegalArgumentException("不支持的任务状态");
  t.setStatus(next);t.setProgress(switch(next){case "COLLECTING"->Math.max(t.getProgress(),50);case "COMPLETED"->100;default->0;});
  return taskView(tasks.save(t));
 }
 @DeleteMapping("/tasks/{id}") @ResponseStatus(HttpStatus.NO_CONTENT) @Transactional
 public void deleteTask(@PathVariable Long id){
  PatrolTask t=task(id);
  if(images.existsByTaskId(id))throw new IllegalArgumentException("该任务仍有关联影像，请先删除影像");
  if(alerts.existsByTaskId(id))throw new IllegalArgumentException("该任务仍有关联异常记录，请先处理相关异常");
  tasks.delete(t);
 }

 @GetMapping("/alerts") public List<Map<String,Object>> alerts(@RequestParam Long projectId){Set<Long> ids=plotIds(projectPlots(projectId));return ids.isEmpty()?List.of():alerts.findAllByPlotIdInOrderByIdDesc(ids).stream().map(this::alertView).toList();}
 @PatchMapping("/alerts/{id}/review") public Map<String,Object> review(@PathVariable Long id,@Valid @RequestBody Review b){
  AlertRecord a=alerts.findById(id).orElseThrow(()->new IllegalArgumentException("异常记录不存在"));a.setReviewResult(b.result());a.setReviewNote(b.note());a.setReviewerName(b.reviewerName());a.setReviewStatus("REVIEWED");a.setReviewedAt(LocalDateTime.now());return alertView(alerts.save(a));
 }
 @DeleteMapping("/alerts/{id}") @ResponseStatus(HttpStatus.NO_CONTENT) @Transactional
 public void deleteAlert(@PathVariable Long id){
  AlertRecord a=alerts.findById(id).orElseThrow(()->new IllegalArgumentException("异常记录不存在"));
  tasks.findById(a.getTaskId()).ifPresent(t->{t.setAlertCount(Math.max(0,t.getAlertCount()-1));tasks.save(t);});
  alerts.delete(a);
 }

 @GetMapping(value="/reports/tasks.csv",produces="text/csv;charset=UTF-8")
 public ResponseEntity<byte[]> export(@RequestParam Long projectId){
  Set<Long> ids=plotIds(projectPlots(projectId));List<PatrolTask> list=ids.isEmpty()?List.of():tasks.findAllByPlotIdInOrderByIdDesc(ids);
  StringBuilder s=new StringBuilder("任务编号,任务名称,地块,计划时间,飞行高度,状态,进度,影像数,创建时间\n");
  for(PatrolTask t:list){String plot=plots.findById(t.getPlotId()).map(TeaPlot::getPlotName).orElse("未知地块");s.append(t.getId()).append(',').append(csv(t.getTaskName())).append(',').append(csv(plot)).append(',').append(t.getPlannedTime()==null?"":t.getPlannedTime().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"))).append(',').append(t.getFlightHeight()==null?"":t.getFlightHeight()).append(',').append(status(t.getStatus())).append(',').append(t.getProgress()).append("%,").append(t.getImageCount()).append(',').append(t.getCreatedAt()==null?"":t.getCreatedAt().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"))).append('\n');}
  byte[] body=("\uFEFF"+s).getBytes(StandardCharsets.UTF_8);return ResponseEntity.ok().header(HttpHeaders.CONTENT_DISPOSITION,"attachment; filename=tea-eye-tasks.csv").body(body);
 }

 private List<TeaPlot> projectPlots(Long projectId){if(projectId==null)throw new IllegalArgumentException("请选择项目");return plots.findAllByProjectIdOrderById(projectId);}
 private Set<Long> plotIds(List<TeaPlot> list){Set<Long> ids=new LinkedHashSet<>();for(TeaPlot p:list)ids.add(p.getId());return ids;}
 private PatrolTask task(Long id){return tasks.findById(id).orElseThrow(()->new IllegalArgumentException("巡查任务不存在"));}
 private Map<String,Object> taskView(PatrolTask t){String plot=plots.findById(t.getPlotId()).map(TeaPlot::getPlotName).orElse("未知地块");Map<String,Object> m=new LinkedHashMap<>();m.put("id",t.getId());m.put("name",t.getTaskName());m.put("plotId",t.getPlotId());m.put("plot",plot);m.put("date",t.getPlannedTime()==null?"待排期":t.getPlannedTime().format(DateTimeFormatter.ofPattern("MM月dd日 HH:mm")));m.put("plannedTime",t.getPlannedTime());m.put("flightHeight",t.getFlightHeight());m.put("status",status(t.getStatus()));m.put("progress",t.getProgress());m.put("imageCount",t.getImageCount());m.put("alertCount",t.getAlertCount());return m;}
 private Map<String,Object> alertView(AlertRecord a){String plot=plots.findById(a.getPlotId()).map(TeaPlot::getPlotName).orElse("未知地块");Map<String,Object> m=new LinkedHashMap<>();m.put("id",a.getId());m.put("type",a.getAlertType());m.put("plot",plot);m.put("plotId",a.getPlotId());m.put("taskId",a.getTaskId());m.put("time",a.getCreatedAt()==null?"刚刚":a.getCreatedAt().format(DateTimeFormatter.ofPattern("MM-dd HH:mm")));m.put("level",switch(a.getRiskLevel()){case "HIGH"->"high";case "LOW"->"low";default->"medium";});m.put("image",Optional.ofNullable(a.getDescription()).orElse("等待人工复核"));m.put("result",a.getReviewResult());m.put("reviewStatus",a.getReviewStatus());return m;}
 private String status(String s){return switch(s){case "COLLECTING"->"采集中";case "COMPLETED"->"已完成";default->"待执行";};}
 private String csv(String s){return '"'+s.replace("\"","\"\"")+'"';}
 public record CreateTask(@NotBlank String name,@NotNull Long projectId,@NotNull Long plotId,@NotNull LocalDateTime plannedTime,@NotNull @DecimalMin("10") @DecimalMax("500") BigDecimal flightHeight){}
 public record TaskStatus(@NotBlank String status){}
 public record Review(@NotBlank String result,String note,String reviewerName){}
}
