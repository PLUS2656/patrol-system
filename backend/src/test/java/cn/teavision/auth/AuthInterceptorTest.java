package cn.teavision.auth;

import cn.teavision.model.AppUser;
import cn.teavision.repo.AppUserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.*;
import java.lang.reflect.Proxy;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;

class AuthInterceptorTest {
 private AppUserRepository usersWithToken(String validToken){
  return (AppUserRepository)Proxy.newProxyInstance(
    AppUserRepository.class.getClassLoader(),
    new Class[]{AppUserRepository.class},
    (proxy,method,args)->{
     if(method.getName().equals("findBySessionToken")){
      String token=(String)args[0];
      return validToken!=null&&validToken.equals(token)?Optional.of(new AppUser()):Optional.empty();
     }
     if(method.getName().equals("toString"))return "TestAppUserRepository";
     if(method.getReturnType().equals(boolean.class))return false;
     if(method.getReturnType().equals(long.class))return 0L;
     if(method.getReturnType().equals(int.class))return 0;
     return null;
    });
 }
 @Test void rejectsMissingToken(){
  AuthInterceptor interceptor=new AuthInterceptor(usersWithToken(null));
  assertThrows(SecurityException.class,()->interceptor.preHandle(new MockHttpServletRequest("GET","/api/dashboard"),new MockHttpServletResponse(),new Object()));
 }
 @Test void acceptsValidBearerToken(){
  AuthInterceptor interceptor=new AuthInterceptor(usersWithToken("ok"));MockHttpServletRequest request=new MockHttpServletRequest("GET","/api/dashboard");request.addHeader("Authorization","Bearer ok");
  assertTrue(interceptor.preHandle(request,new MockHttpServletResponse(),new Object()));
 }
 @Test void allowsCorsPreflight(){
  AuthInterceptor interceptor=new AuthInterceptor(usersWithToken(null));
  assertTrue(interceptor.preHandle(new MockHttpServletRequest("OPTIONS","/api/tasks"),new MockHttpServletResponse(),new Object()));
 }
}
