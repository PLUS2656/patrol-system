package cn.teavision.auth;

import cn.teavision.repo.AppUserRepository;
import jakarta.servlet.http.*;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

@Component
public class AuthInterceptor implements HandlerInterceptor {
 private final AppUserRepository users;
 public AuthInterceptor(AppUserRepository users){this.users=users;}
 @Override public boolean preHandle(HttpServletRequest request,HttpServletResponse response,Object handler){
  if("OPTIONS".equalsIgnoreCase(request.getMethod()))return true;
  String value=request.getHeader("Authorization");
  String token=value!=null&&value.startsWith("Bearer ")?value.substring(7):"";
  if(users.findBySessionToken(token).isEmpty())throw new SecurityException("登录已失效，请重新登录");
  return true;
 }
}
