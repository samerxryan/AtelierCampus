package com.ateliercampus.service;

import com.ateliercampus.api.dto.*;
import com.ateliercampus.model.*;
import com.ateliercampus.model.Inscription.Statut;
import com.ateliercampus.repository.*;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class P3Service {
 private final AtelierRepository ateliers; private final EtudiantRepository etudiants; private final InscriptionRepository inscriptions;
 public P3Service(AtelierRepository a,EtudiantRepository e,InscriptionRepository i){ateliers=a;etudiants=e;inscriptions=i;}
 @Transactional(readOnly=true) public List<AtelierDto> list(String q){return ateliers.findFutureAvailable(LocalDateTime.now(),q==null||q.isBlank()?null:q.trim(),Statut.CONFIRMEE).stream().map(a->AtelierDto.from(a,inscriptions.countByAtelier_IdAndStatut(a.getId(),Statut.CONFIRMEE))).toList();}
 @Transactional(readOnly=true) public AtelierDto get(long id){Atelier a=ateliers.findById(id).orElseThrow(()->P3Exception.notFound("Atelier introuvable"));return AtelierDto.from(a,inscriptions.countByAtelier_IdAndStatut(id,Statut.CONFIRMEE));}
 @Transactional(readOnly=true) public List<AtelierDto> all(){return ateliers.findAll().stream().map(a->AtelierDto.from(a,inscriptions.countByAtelier_IdAndStatut(a.getId(),Statut.CONFIRMEE))).toList();}
 @Transactional public AtelierDto create(AtelierRequest r){Atelier a=new Atelier(null,r.titre().trim(),null,r.description().trim(),r.dateHeure(),r.capacite(),null,null,null);return AtelierDto.from(ateliers.save(a),0);}
 @Transactional public AtelierDto update(long id,AtelierRequest r){Atelier a=ateliers.findByIdForUpdate(id).orElseThrow(()->P3Exception.notFound("Atelier introuvable"));long n=inscriptions.countByAtelier_IdAndStatut(id,Statut.CONFIRMEE);if(r.capacite()<n)throw P3Exception.conflict("La capacité ne peut pas être inférieure aux inscriptions confirmées");a.setTitre(r.titre().trim());a.setDescription(r.description().trim());a.setDateHeure(r.dateHeure());a.setCapacite(r.capacite());return AtelierDto.from(a,n);}
 @Transactional public void delete(long id){Atelier a=ateliers.findByIdForUpdate(id).orElseThrow(()->P3Exception.notFound("Atelier introuvable"));if(inscriptions.countByAtelier_IdAndStatut(id,Statut.CONFIRMEE)>0)throw P3Exception.conflict("Atelier avec inscriptions confirmées non supprimable");inscriptions.deleteByAtelier_IdAndStatut(id,Statut.ANNULEE);ateliers.delete(a);}
 @Transactional(readOnly=true) public List<InscriptionDto> mine(String email){Etudiant e=student(email);return inscriptions.findConfirmedForStudent(e.getId(),Statut.CONFIRMEE).stream().map(InscriptionDto::from).toList();}
 @Transactional(readOnly=true) public List<InscriptionDto> attendees(long id){if(!ateliers.existsById(id))throw P3Exception.notFound("Atelier introuvable");return inscriptions.findByAtelier_IdOrderByDateInscription(id).stream().map(InscriptionDto::from).toList();}
 @Transactional public InscriptionDto book(String email,long workshopId){Etudiant e=student(email);Atelier a=ateliers.findByIdForUpdate(workshopId).orElseThrow(()->P3Exception.notFound("Atelier introuvable"));if(!a.getDateHeure().isAfter(LocalDateTime.now()))throw P3Exception.conflict("Atelier déjà commencé");var old=inscriptions.findByEtudiant_IdAndAtelier_Id(e.getId(),a.getId());if(old.isPresent()&&old.get().getStatut()==Statut.CONFIRMEE)throw P3Exception.conflict("Déjà inscrit");long n=inscriptions.countByAtelier_IdAndStatut(a.getId(),Statut.CONFIRMEE);if(n>=a.getCapacite())throw P3Exception.conflict("Atelier complet");Inscription i=old.orElseGet(Inscription::new);i.setEtudiant(e);i.setAtelier(a);i.setStatut(Statut.CONFIRMEE);i.setDateInscription(LocalDateTime.now());return InscriptionDto.from(inscriptions.saveAndFlush(i));}
 @Transactional public InscriptionDto cancel(String email,long id){Inscription i=inscriptions.findDetailedById(id).orElseThrow(()->P3Exception.notFound("Inscription introuvable"));if(!i.getEtudiant().getEmail().equalsIgnoreCase(email))throw new P3Exception(403,"Cette inscription appartient à un autre étudiant");Atelier a=ateliers.findByIdForUpdate(i.getAtelier().getId()).orElseThrow(()->P3Exception.notFound("Atelier introuvable"));if(!a.getDateHeure().isAfter(LocalDateTime.now()))throw P3Exception.conflict("Annulation impossible après le début");if(i.getStatut()==Statut.ANNULEE)throw P3Exception.conflict("Inscription déjà annulée");i.setStatut(Statut.ANNULEE);return InscriptionDto.from(i);}
 private Etudiant student(String email){return etudiants.findByEmailIgnoreCase(email).orElseThrow(()->P3Exception.notFound("Compte étudiant introuvable"));}
}
