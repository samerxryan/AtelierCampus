package com.ateliercampus.controller;

import com.ateliercampus.api.dto.*;
import com.ateliercampus.service.P3Service;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.web.csrf.CsrfToken;

@RestController
@RequestMapping("/api")
public class ApiController {
 private final P3Service service; private final AuthenticationManager auth;
 public ApiController(P3Service s,AuthenticationManager a){service=s;auth=a;}
 @GetMapping("/csrf") public Map<String,String> csrf(CsrfToken token){return Map.of("token",token.getToken(),"headerName",token.getHeaderName());}
 @PostMapping("/auth/login") public Map<String,String> login(@Valid @RequestBody LoginRequest r,HttpServletRequest req,jakarta.servlet.http.HttpServletResponse res){Authentication a=auth.authenticate(new UsernamePasswordAuthenticationToken(r.email(),r.motDePasse()));req.changeSessionId();SecurityContext c=SecurityContextHolder.createEmptyContext();c.setAuthentication(a);SecurityContextHolder.setContext(c);new HttpSessionSecurityContextRepository().saveContext(c,req,res);return Map.of("email",a.getName(),"role",a.getAuthorities().iterator().next().getAuthority());}
 @GetMapping("/me") public Map<String,Object> me(Authentication a){return Map.of("email",a.getName(),"roles",a.getAuthorities());}
 @GetMapping("/ateliers") public Object list(@RequestParam(required=false) String q,Authentication a){return a!=null&&a.getAuthorities().stream().anyMatch(x->x.getAuthority().equals("ROLE_GESTIONNAIRE"))&& (q==null||q.isBlank())?service.all():service.list(q);}
 @GetMapping("/ateliers/{id}") public Object get(@PathVariable long id){return service.get(id);}
 @PostMapping("/ateliers") public ResponseEntity<?> create(@Valid @RequestBody AtelierRequest r){AtelierDto x=service.create(r);return ResponseEntity.created(URI.create("/api/ateliers/"+x.id())).body(x);}
 @PutMapping("/ateliers/{id}") public Object update(@PathVariable long id,@Valid @RequestBody AtelierRequest r){return service.update(id,r);}
 @DeleteMapping("/ateliers/{id}") public ResponseEntity<Void> delete(@PathVariable long id){service.delete(id);return ResponseEntity.noContent().build();}
 @GetMapping("/ateliers/{id}/inscrits") public Object attendees(@PathVariable long id){return service.attendees(id);}
 @PostMapping("/inscriptions") public ResponseEntity<?> book(Authentication a,@Valid @RequestBody InscriptionRequest r){return ResponseEntity.status(201).body(service.book(a.getName(),r.atelierId()));}
 @PutMapping("/inscriptions/{id}/annulation") public Object cancel(Authentication a,@PathVariable long id){return service.cancel(a.getName(),id);}
 @GetMapping("/mes-inscriptions") public Object mine(Authentication a){return service.mine(a.getName());}
}
