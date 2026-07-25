package cn.teavision.config;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import org.springframework.beans.factory.annotation.Value;
import java.nio.file.Paths;
@Configuration public class WebConfig implements WebMvcConfigurer {
  @Value("${app.upload-dir}") private String uploadDir;
  private final cn.teavision.auth.AuthInterceptor authInterceptor;
  public WebConfig(cn.teavision.auth.AuthInterceptor authInterceptor){this.authInterceptor=authInterceptor;}
  @Override public void addInterceptors(org.springframework.web.servlet.config.annotation.InterceptorRegistry registry){
    registry.addInterceptor(authInterceptor).addPathPatterns("/api/**").excludePathPatterns("/api/auth/login","/api/auth/register");
  }
  @Override public void addCorsMappings(CorsRegistry registry) {
    registry.addMapping("/api/**")
      .allowedOriginPatterns(
        "http://localhost:*",
        "http://127.0.0.1:*",
        "http://192.168.*:*",
        "http://172.*:*",
        "https://*.ngrok-free.dev"
      )
      .allowedMethods("GET","POST","PUT","PATCH","DELETE","OPTIONS")
      .allowedHeaders("*")
      .maxAge(3600);
  }
  @Override public void addResourceHandlers(org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry r){r.addResourceHandler("/uploads/**").addResourceLocations(Paths.get(uploadDir).toAbsolutePath().normalize().toUri().toString());}
}
