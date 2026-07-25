package cn.teavision.media;

import cn.teavision.model.*; import cn.teavision.repo.*;
import jakarta.transaction.Transactional;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import java.io.IOException; import java.nio.file.*; import java.util.*;

@RestController @RequestMapping("/api/images")
public class MediaController {
 private final ImageAssetRepository images; private final PatrolTaskRepository tasks; private final TeaPlotRepository plots; private final AlertRecordRepository alerts; private final Path root;
 public MediaController(ImageAssetRepository images,PatrolTaskRepository tasks,TeaPlotRepository plots,AlertRecordRepository alerts,@Value("${app.upload-dir}") String dir)throws IOException{this.images=images;this.tasks=tasks;this.plots=plots;this.alerts=alerts;root=Paths.get(dir).toAbsolutePath().normalize();Files.createDirectories(root);}
 @GetMapping public List<Map<String,Object>> list(@RequestParam Long projectId){Set<Long> ids=new LinkedHashSet<>();for(TeaPlot p:plots.findAllByProjectIdOrderById(projectId))ids.add(p.getId());return ids.isEmpty()?List.of():images.findAllByPlotIdInOrderByIdDesc(ids).stream().map(this::view).toList();}
 @PostMapping(consumes="multipart/form-data") @ResponseStatus(HttpStatus.CREATED) @Transactional
 public Map<String,Object> upload(@RequestParam MultipartFile file,@RequestParam Long taskId)throws IOException{
  if(file.isEmpty())throw new IllegalArgumentException("文件不能为空");if(file.getSize()>30L*1024*1024)throw new IllegalArgumentException("文件不能超过30MB");
  String content=Optional.ofNullable(file.getContentType()).orElse("");if(!(content.startsWith("image/")||content.equals("video/mp4")))throw new IllegalArgumentException("仅支持图片和 MP4 视频");
  PatrolTask task=tasks.findById(taskId).orElseThrow(()->new IllegalArgumentException("巡查任务不存在"));
  String original=Optional.ofNullable(file.getOriginalFilename()).orElse("upload");String ext=original.contains(".")?original.substring(original.lastIndexOf('.')).toLowerCase(Locale.ROOT):"";String saved=UUID.randomUUID()+ext;Path target=root.resolve(saved).normalize();if(!target.startsWith(root))throw new IllegalArgumentException("文件名无效");
  Files.copy(file.getInputStream(),target,StandardCopyOption.REPLACE_EXISTING);
  try{ImageAsset a=new ImageAsset();a.setTaskId(taskId);a.setPlotId(task.getPlotId());a.setOriginalName(original);a.setStoragePath("/uploads/"+saved);a.setContentType(content);a.setFileSize(file.getSize());a.setFileType(content.startsWith("video")?"VIDEO":"IMAGE");a=images.save(a);task.setImageCount(task.getImageCount()+1);tasks.save(task);return view(a);}catch(RuntimeException e){Files.deleteIfExists(target);throw e;}
 }
 @DeleteMapping("/{id}") @ResponseStatus(HttpStatus.NO_CONTENT) @Transactional
 public void delete(@PathVariable Long id)throws IOException{
  ImageAsset image=images.findById(id).orElseThrow(()->new IllegalArgumentException("影像记录不存在"));
  if(alerts.existsByEvidenceImageId(id))throw new IllegalArgumentException("该影像已作为异常证据，不能直接删除");
  String savedName=Paths.get(image.getStoragePath()).getFileName().toString();Path target=root.resolve(savedName).normalize();if(!target.startsWith(root))throw new IllegalArgumentException("影像路径无效");
  PatrolTask task=tasks.findById(image.getTaskId()).orElse(null);images.delete(image);images.flush();if(task!=null){task.setImageCount(Math.max(0,task.getImageCount()-1));tasks.save(task);}Files.deleteIfExists(target);
 }
 private Map<String,Object> view(ImageAsset a){Map<String,Object> m=new LinkedHashMap<>();m.put("id",a.getId());m.put("taskId",a.getTaskId());m.put("plotId",a.getPlotId());m.put("name",a.getOriginalName());m.put("url",a.getStoragePath());m.put("type",a.getFileType());m.put("size",a.getFileSize());m.put("createdAt",a.getCreatedAt());return m;}
}
