package net.zaydkassimi.analytics_service.security;
import org.springframework.context.annotation.*;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.*;
import java.util.List;
@Configuration @EnableWebSecurity @EnableMethodSecurity(prePostEnabled=true)
public class SecurityConfig {
 private final JwtAuthConverter jwtAuthConverter;
 public SecurityConfig(JwtAuthConverter j){this.jwtAuthConverter=j;}
 @Bean public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
  return http.cors(c->{}).csrf(c->c.disable()).sessionManagement(s->s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
   .headers(h->h.frameOptions(f->f.disable()))
   .authorizeHttpRequests(a->a.requestMatchers("/swagger-ui/**","/swagger-ui.html","/v3/api-docs/**","/h2-console/**","/actuator/health","/actuator/prometheus","/actuator/prometheus","/actuator/metrics/**","/actuator/prometheus","/actuator/metrics/**").permitAll().anyRequest().authenticated())
   .oauth2ResourceServer(o->o.jwt(j->j.jwtAuthenticationConverter(jwtAuthConverter))).build();
 }
 @Bean public CorsConfigurationSource corsConfigurationSource(){
  CorsConfiguration c=new CorsConfiguration(); c.setAllowedOrigins(List.of("*")); c.setAllowedMethods(List.of("*")); c.setAllowedHeaders(List.of("*")); c.setExposedHeaders(List.of("*"));
  UrlBasedCorsConfigurationSource s=new UrlBasedCorsConfigurationSource(); s.registerCorsConfiguration("/**",c); return s;
 }
}
