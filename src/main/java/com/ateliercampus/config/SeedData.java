package com.ateliercampus.config;

import com.ateliercampus.model.*;
import com.ateliercampus.repository.*;
import java.time.LocalDateTime;
import java.util.List;
import org.mindrot.jbcrypt.BCrypt;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class SeedData {
 @Bean CommandLineRunner seed(EtudiantRepository students,AtelierRepository workshops,InscriptionRepository bookings){return args->{
   if(students.count()==0){for(int n=1;n<=5;n++){Etudiant e=new Etudiant();e.setNom("Étudiant "+n);e.setEmail(n==1?"etudiant@ateliercampus.test":"etudiant"+n+"@ateliercampus.test");e.setMotDePasse(BCrypt.hashpw("Etudiant123!",BCrypt.gensalt()));e.setRole("ETUDIANT");students.save(e);}Etudiant m=new Etudiant();m.setNom("Gestionnaire");m.setEmail("gestionnaire@ateliercampus.test");m.setMotDePasse(BCrypt.hashpw("Gestionnaire123!",BCrypt.gensalt()));m.setRole("GESTIONNAIRE");students.save(m);}
   if(workshops.count()==0){LocalDateTime now=LocalDateTime.now();List<Atelier> list=List.of(new Atelier(null,"Sécurité Web et OWASP Top 10",null,"XSS, CSRF et sécurisation des applications.",now.plusDays(3),25,"Équipe sécurité","Salle A","Intermédiaire"),new Atelier(null,"Analyse Forensique",null,"Investigation et réponse à incident.",now.plusDays(5),20,"Équipe SOC","Salle B","Avancé"),new Atelier(null,"Cryptographie Appliquée",null,"Primitives et gestion de clés.",now.plusDays(7),3,"Équipe crypto","Salle C","Avancé"),new Atelier(null,"Atelier terminé",null,"Atelier de démonstration historique.",now.minusDays(1),15,"Équipe campus","Salle D","Débutant"));workshops.saveAll(list);}
   if(bookings.count()==0 && workshops.count()>=3){List<Etudiant> es=students.findAll().stream().filter(e->e.getRole().equals("ETUDIANT")).toList();List<Atelier> as=workshops.findAll();int n=0;for(int k=0;k<3;k++){Inscription i=new Inscription();i.setEtudiant(es.get(k));i.setAtelier(as.get(2));i.setDateInscription(LocalDateTime.now());i.setStatut(Inscription.Statut.CONFIRMEE);bookings.save(i);n++;}Inscription cancelled=new Inscription();cancelled.setEtudiant(es.get(3));cancelled.setAtelier(as.get(0));cancelled.setDateInscription(LocalDateTime.now());cancelled.setStatut(Inscription.Statut.ANNULEE);bookings.save(cancelled);}
 };}
}
