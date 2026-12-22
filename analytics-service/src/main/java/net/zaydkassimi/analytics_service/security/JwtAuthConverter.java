package net.zaydkassimi.analytics_service.security;
import org.springframework.core.convert.converter.Converter;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;
import java.util.*;
@Component
public class JwtAuthConverter implements Converter<Jwt,AbstractAuthenticationToken> {
 public AbstractAuthenticationToken convert(Jwt jwt){
  Map<String,Object> realm=jwt.getClaimAsMap("realm_access");
  List<GrantedAuthority> auth=new ArrayList<>();
  if(realm!=null && realm.get("roles") instanceof List<?> roles) roles.forEach(r->auth.add(new SimpleGrantedAuthority("ROLE_"+r)));
  return new JwtAuthenticationToken(jwt,auth,jwt.getClaimAsString("preferred_username"));
 }
}
