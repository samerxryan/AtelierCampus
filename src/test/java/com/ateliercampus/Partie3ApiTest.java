package com.ateliercampus;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors;
import org.springframework.test.web.servlet.MockMvc;
import static org.assertj.core.api.Assertions.assertThat;
import com.ateliercampus.model.Atelier;
import com.ateliercampus.model.Inscription;
import com.ateliercampus.model.Etudiant;
import com.ateliercampus.repository.AtelierRepository;
import com.ateliercampus.repository.EtudiantRepository;
import com.ateliercampus.repository.InscriptionRepository;
import com.ateliercampus.service.P3Service;
import java.time.LocalDateTime;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import org.springframework.security.crypto.password.PasswordEncoder;

@SpringBootTest(properties={"spring.datasource.url=jdbc:h2:mem:p3test;DB_CLOSE_DELAY=-1","spring.jpa.hibernate.ddl-auto=create-drop"})
@AutoConfigureMockMvc
class Partie3ApiTest {
 @Autowired MockMvc mvc;
 @Autowired P3Service service; @Autowired AtelierRepository ateliers; @Autowired EtudiantRepository students; @Autowired InscriptionRepository bookings; @Autowired PasswordEncoder encoder;
 @Test void interfaceStatiqueEstAccessibleSansSession() throws Exception {mvc.perform(get("/app.js")).andExpect(status().isOk());mvc.perform(get("/app.css")).andExpect(status().isOk());}
 @Test void catalogueEstPublicEtChargeDepuisJpa() throws Exception {mvc.perform(get("/api/ateliers")).andExpect(status().isOk());}
 @Test void endpointPriveRequiertUneSession() throws Exception {mvc.perform(get("/api/mes-inscriptions")).andExpect(status().isUnauthorized());}
 @Test void atelierInconnuRenvoie404() throws Exception {mvc.perform(get("/api/ateliers/99999")).andExpect(status().isNotFound());}
 @Test void roleEtudiantNePeutPasCreerAtelier() throws Exception {mvc.perform(post("/api/ateliers").with(SecurityMockMvcRequestPostProcessors.user("etudiant@ateliercampus.test").roles("ETUDIANT")).with(SecurityMockMvcRequestPostProcessors.csrf()).contentType("application/json").content("{\"titre\":\"Test\",\"description\":\"Test\",\"dateHeure\":\"2027-01-01T10:00:00\",\"capacite\":2}")).andExpect(status().isForbidden());}
 @Test void gestionnairePeutCreerModifierEtSupprimer() throws Exception {var manager=SecurityMockMvcRequestPostProcessors.user("gestionnaire@ateliercampus.test").roles("GESTIONNAIRE");String body="{\"titre\":\"CRUD réel\",\"description\":\"Test REST\",\"dateHeure\":\"2027-01-01T10:00:00\",\"capacite\":6}";var created=mvc.perform(post("/api/ateliers").with(manager).with(SecurityMockMvcRequestPostProcessors.csrf()).contentType("application/json").content(body)).andExpect(status().isCreated()).andReturn();String location=created.getResponse().getHeader("Location");mvc.perform(put(location).with(manager).with(SecurityMockMvcRequestPostProcessors.csrf()).contentType("application/json").content(body.replace("CRUD réel","CRUD modifié"))).andExpect(status().isOk());mvc.perform(delete(location).with(manager).with(SecurityMockMvcRequestPostProcessors.csrf())).andExpect(status().isNoContent());}
 @Test void etudiantPeutAnnulerEtReactiverLaMemeInscription() throws Exception {var student=SecurityMockMvcRequestPostProcessors.user("etudiant@ateliercampus.test").roles("ETUDIANT");Atelier a=ateliers.saveAndFlush(new Atelier(null,"Réactivation test",null,"Test métier",LocalDateTime.now().plusDays(25),10,null,null,null));String body="{\"atelierId\":"+a.getId()+"}";var response=mvc.perform(post("/api/inscriptions").with(student).with(SecurityMockMvcRequestPostProcessors.csrf()).contentType("application/json").content(body)).andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();long id=new com.fasterxml.jackson.databind.ObjectMapper().readTree(response).get("id").asLong();mvc.perform(put("/api/inscriptions/"+id+"/annulation").with(student).with(SecurityMockMvcRequestPostProcessors.csrf())).andExpect(status().isOk());var reactivated=mvc.perform(post("/api/inscriptions").with(student).with(SecurityMockMvcRequestPostProcessors.csrf()).contentType("application/json").content(body)).andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();assertThat(new com.fasterxml.jackson.databind.ObjectMapper().readTree(reactivated).get("id").asLong()).isEqualTo(id);}
 @Test void mutationSansJetonCsrfEstRefusee() throws Exception {mvc.perform(post("/api/inscriptions").contentType("application/json").content("{\"atelierId\":1}")).andExpect(status().isForbidden());}
 @Test void atelierCompletEtCommenceRefusentInscription() throws Exception {var student=SecurityMockMvcRequestPostProcessors.user("etudiant4@ateliercampus.test").roles("ETUDIANT");mvc.perform(post("/api/inscriptions").with(student).with(SecurityMockMvcRequestPostProcessors.csrf()).contentType("application/json").content("{\"atelierId\":3}")).andExpect(status().isConflict());mvc.perform(post("/api/inscriptions").with(student).with(SecurityMockMvcRequestPostProcessors.csrf()).contentType("application/json").content("{\"atelierId\":4}")).andExpect(status().isConflict());}
 @Test void doublonRenvoie409SansAjouterUneSecondeLigne() throws Exception {Atelier a=ateliers.saveAndFlush(new Atelier(null,"Doublon Partie 3",null,"Test",LocalDateTime.now().plusDays(25),2,null,null,null));var student=SecurityMockMvcRequestPostProcessors.user("etudiant@ateliercampus.test").roles("ETUDIANT");String body="{\"atelierId\":"+a.getId()+"}";mvc.perform(post("/api/inscriptions").with(student).with(SecurityMockMvcRequestPostProcessors.csrf()).contentType("application/json").content(body)).andExpect(status().isCreated());mvc.perform(post("/api/inscriptions").with(student).with(SecurityMockMvcRequestPostProcessors.csrf()).contentType("application/json").content(body)).andExpect(status().isConflict());assertThat(bookings.countByAtelier_IdAndStatut(a.getId(),Inscription.Statut.CONFIRMEE)).isEqualTo(1);}
 @Test void gestionnaireNePeutSupprimerUnAtelierAvecInscriptionsConfirmees() throws Exception {mvc.perform(delete("/api/ateliers/3").with(SecurityMockMvcRequestPostProcessors.user("gestionnaire@ateliercampus.test").roles("GESTIONNAIRE")).with(SecurityMockMvcRequestPostProcessors.csrf())).andExpect(status().isConflict());}
 @Test void gestionnaireNePeutReduireCapaciteSousInscriptionsConfirmees() throws Exception {String body="{\"titre\":\"Capacité modifiée\",\"description\":\"Test\",\"dateHeure\":\"2027-01-01T10:00:00\",\"capacite\":2}";mvc.perform(put("/api/ateliers/3").with(SecurityMockMvcRequestPostProcessors.user("gestionnaire@ateliercampus.test").roles("GESTIONNAIRE")).with(SecurityMockMvcRequestPostProcessors.csrf()).contentType("application/json").content(body)).andExpect(status().isConflict());}
 @Test void unEtudiantNePeutPasAnnulerLaLigneDUnAutre() throws Exception {Atelier a=ateliers.saveAndFlush(new Atelier(null,"Propriété Partie 3",null,"Test",LocalDateTime.now().plusDays(25),4,null,null,null));var own=service.book("etudiant@ateliercampus.test",a.getId());mvc.perform(put("/api/inscriptions/"+own.id()+"/annulation").with(SecurityMockMvcRequestPostProcessors.user("etudiant2@ateliercampus.test").roles("ETUDIANT")).with(SecurityMockMvcRequestPostProcessors.csrf())).andExpect(status().isForbidden());}
 @Test void saisieAtelierInvalideRenvoie400() throws Exception {mvc.perform(post("/api/ateliers").with(SecurityMockMvcRequestPostProcessors.user("gestionnaire@ateliercampus.test").roles("GESTIONNAIRE")).with(SecurityMockMvcRequestPostProcessors.csrf()).contentType("application/json").content("{\"titre\":\"\",\"description\":\"\",\"dateHeure\":\"2020-01-01T10:00:00\",\"capacite\":0}")).andExpect(status().isBadRequest());}
 @Test void uneSeuleDemandeObtientLaDernierePlace() throws Exception {Atelier a=new Atelier(null,"Concurrent","", "Atelier de course",LocalDateTime.now().plusDays(30),1,null,null,null);a=ateliers.saveAndFlush(a);String email1="concurrent1@ateliercampus.test",email2="concurrent2@ateliercampus.test";for(String email:new String[]{email1,email2}){Etudiant e=new Etudiant();e.setNom("Test concurrent");e.setEmail(email);e.setRole("ETUDIANT");e.setMotDePasse(encoder.encode("secret"));students.saveAndFlush(e);}final long id=a.getId();var x=CompletableFuture.supplyAsync(()->attempt(email1,id));var y=CompletableFuture.supplyAsync(()->attempt(email2,id));var statuses=java.util.List.of(x.get(10,TimeUnit.SECONDS),y.get(10,TimeUnit.SECONDS));assertThat(statuses).containsExactlyInAnyOrder(201,409);assertThat(bookings.countByAtelier_IdAndStatut(id,Inscription.Statut.CONFIRMEE)).isEqualTo(1);}
 private int attempt(String email,long id){try{service.book(email,id);return 201;}catch(com.ateliercampus.service.P3Exception ex){return ex.getStatus();}}
}
