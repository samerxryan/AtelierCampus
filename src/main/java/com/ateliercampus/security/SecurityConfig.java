package com.ateliercampus.security;

import com.ateliercampus.repository.EtudiantRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.csrf.HttpSessionCsrfTokenRepository;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.http.HttpStatus;

@Configuration
public class SecurityConfig {
 @Bean PasswordEncoder passwordEncoder(){return new BCryptPasswordEncoder();}
 @Bean UserDetailsService users(EtudiantRepository repo){return email -> repo.findByEmailIgnoreCase(email).map(e -> User.withUsername(e.getEmail()).password(e.getMotDePasse()).roles(e.getRole()).build()).orElseThrow(()->new UsernameNotFoundException("Compte introuvable"));}
 @Bean AuthenticationManager authenticationManager(AuthenticationConfiguration c)throws Exception{return c.getAuthenticationManager();}
 @Bean SecurityFilterChain filterChain(HttpSecurity http)throws Exception{
   var csrfRepo=new HttpSessionCsrfTokenRepository(); csrfRepo.setHeaderName("X-CSRF-TOKEN");
   http.csrf(c->c.csrfTokenRepository(csrfRepo))
     .authorizeHttpRequests(a->a.requestMatchers("/","/index.html","/app.css","/app.js","/verification.html","/assets/**","/api/auth/login","/api/csrf").permitAll()
       .requestMatchers(HttpMethod.POST,"/api/ateliers").hasRole("GESTIONNAIRE")
       .requestMatchers(HttpMethod.PUT,"/api/ateliers/*").hasRole("GESTIONNAIRE")
       .requestMatchers(HttpMethod.DELETE,"/api/ateliers/*").hasRole("GESTIONNAIRE")
       .requestMatchers(HttpMethod.GET,"/api/ateliers/*/inscrits").hasRole("GESTIONNAIRE")
       .requestMatchers(HttpMethod.GET,"/api/ateliers","/api/ateliers/*").permitAll()
       .requestMatchers("/api/mes-inscriptions","/api/inscriptions/**").hasRole("ETUDIANT")
       .anyRequest().authenticated())
     .exceptionHandling(e->e.authenticationEntryPoint((req,res,ex)->{res.setStatus(401);res.setContentType("application/json;charset=UTF-8");res.getWriter().write("{\"status\":401,\"error\":\"Authentification requise\"}");}).accessDeniedHandler((req,res,ex)->{res.setStatus(403);res.setContentType("application/json;charset=UTF-8");res.getWriter().write("{\"status\":403,\"error\":\"Accès interdit\"}");}))
     .formLogin(f->f.disable()).httpBasic(b->b.disable()).logout(l->l.logoutUrl("/api/auth/logout").logoutSuccessHandler((req,res,auth)->res.setStatus(204)));
   return http.build();
 }
}
