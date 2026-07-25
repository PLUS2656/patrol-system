package cn.teavision.config;
import org.springframework.http.*; import org.springframework.web.bind.annotation.*; import org.springframework.web.bind.MethodArgumentNotValidException; import org.springframework.dao.DataIntegrityViolationException; import java.util.Map;
@RestControllerAdvice public class ApiExceptionHandler {
 @ExceptionHandler({IllegalArgumentException.class,SecurityException.class}) public ResponseEntity<Map<String,String>> handle(RuntimeException e){return ResponseEntity.status(e instanceof SecurityException?401:400).body(Map.of("message",e.getMessage()));}
 @ExceptionHandler(MethodArgumentNotValidException.class) public ResponseEntity<Map<String,String>> validation(MethodArgumentNotValidException e){String m=e.getBindingResult().getFieldErrors().stream().findFirst().map(x->x.getField()+" 参数不正确").orElse("提交内容不完整");return ResponseEntity.badRequest().body(Map.of("message",m));}
 @ExceptionHandler(DataIntegrityViolationException.class) public ResponseEntity<Map<String,String>> integrity(){return ResponseEntity.status(409).body(Map.of("message","数据仍被其他记录使用，暂时不能删除"));}
 @ExceptionHandler(Exception.class) public ResponseEntity<Map<String,String>> unknown(Exception e){e.printStackTrace();return ResponseEntity.status(500).body(Map.of("message","服务器处理失败，请查看后端日志"));}
}
