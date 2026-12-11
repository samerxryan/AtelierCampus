package com.ateliercampus.controller;

import com.ateliercampus.service.P3Exception;
import jakarta.validation.ConstraintViolationException;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class ApiErrors {
 @ExceptionHandler(P3Exception.class) ResponseEntity<?> domain(P3Exception e){return ResponseEntity.status(e.getStatus()).body(Map.of("error",e.getMessage(),"status",e.getStatus()));}
 @ExceptionHandler({MethodArgumentNotValidException.class,ConstraintViolationException.class,HttpMessageNotReadableException.class,IllegalArgumentException.class}) ResponseEntity<?> invalid(Exception e){return ResponseEntity.badRequest().body(Map.of("error","Données invalides","detail",e.getMessage()==null?"Requête incorrecte":e.getMessage(),"status",400));}
 @ExceptionHandler(org.springframework.security.authentication.BadCredentialsException.class) ResponseEntity<?> badLogin(Exception e){return ResponseEntity.status(401).body(Map.of("error","Identifiants invalides","status",401));}
}
