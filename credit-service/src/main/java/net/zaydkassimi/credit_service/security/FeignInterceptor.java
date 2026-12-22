package net.zaydkassimi.credit_service.security;
import feign.RequestInterceptor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;
@Component
public class FeignInterceptor implements RequestInterceptor {
 public void apply(feign.RequestTemplate t){
  var a=SecurityContextHolder.getContext().getAuthentication();
  if(a instanceof JwtAuthenticationToken j) t.header("Authorization","Bearer "+j.getToken().getTokenValue());
 }
}
