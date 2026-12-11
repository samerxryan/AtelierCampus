package com.ateliercampus.config;

import com.ateliercampus.entity.Atelier;
import com.ateliercampus.entity.Etudiant;
import com.ateliercampus.entity.Inscription;
import com.ateliercampus.entity.Inscription.Statut;
import com.ateliercampus.entity.Role;
import com.ateliercampus.repository.AtelierRepository;
import com.ateliercampus.repository.EtudiantRepository;
import com.ateliercampus.repository.InscriptionRepository;
import java.time.LocalDateTime;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

/**
 * Initialisation reproductible du jeu de démonstration.
 *
 * <p>Le seed n'écrit que si la base est vide. Les dates sont calculées par
 * rapport à l'instant de démarrage afin que les quatre scénarios (deux
 * ateliers disponibles, un complet, un déjà commencé) restent valides lors
 * de l'exécution. Les mots de passe sont hachés BCrypt (coût 12) avant
 * persistance.</p>
 */
@Configuration
public class SeedData {

    private static final Logger LOG = LoggerFactory.getLogger(SeedData.class);

    @Bean
    public CommandLineRunner initialiserDonnees(EtudiantRepository etudiants,
                                                AtelierRepository ateliers,
                                                InscriptionRepository inscriptions,
                                                PasswordEncoder encoder) {
        return args -> {
            if (etudiants.count() > 0 || ateliers.count() > 0 || inscriptions.count() > 0) {
                LOG.info("Base déjà initialisée : seed ignoré ({} étudiants, {} ateliers, {} inscriptions)",
                        etudiants.count(), ateliers.count(), inscriptions.count());
                return;
            }

            LocalDateTime maintenant = LocalDateTime.now().withSecond(0).withNano(0);

            Etudiant ahmed = creer("Ahmed Ben Ali", "ahmed@gmail.com", encoder, Role.ETUDIANT);
            Etudiant mohamed = creer("Mohamed Trabelsi", "mohamed@gmail.com", encoder, Role.ETUDIANT);
            Etudiant sami = creer("Sami Mansour", "sami@gmail.com", encoder, Role.ETUDIANT);
            Etudiant youssef = creer("Youssef Amri", "youssef@gmail.com", encoder, Role.ETUDIANT);
            Etudiant karim = creer("Karim Saidi", "karim@gmail.com", encoder, Role.ETUDIANT);
            Etudiant gestionnaire = creer("Gestionnaire AtelierCampus",
                    "gestionnaire@ateliercampus.tn", encoder, Role.GESTIONNAIRE);
            etudiants.saveAll(List.of(ahmed, mohamed, sami, youssef, karim, gestionnaire));

            Atelier web = new Atelier(null,
                    "Sécurité Web et OWASP Top 10",
                    "Vulnérabilités web, XSS, CSRF, injections et méthodes de protection. Atelier disponible.",
                    maintenant.plusDays(3).withHour(14).withMinute(0),
                    20, "Équipe sécurité", "Salle A", "Intermédiaire");
            Atelier forensique = new Atelier(null,
                    "Analyse Forensique et Réponse à Incident",
                    "Acquisition de preuves numériques, investigation et gestion de crise. Une place est déjà occupée.",
                    maintenant.plusDays(6).withHour(9).withMinute(30),
                    15, "Équipe SOC", "Salle B", "Avancé");
            Atelier crypto = new Atelier(null,
                    "Cryptographie Appliquée et Blockchain",
                    "Primitives cryptographiques, TLS et gestion des clés. Atelier volontairement complet.",
                    maintenant.plusDays(9).withHour(15).withMinute(0),
                    3, "Équipe crypto", "Salle C", "Avancé");
            Atelier audit = new Atelier(null,
                    "Audit de Sécurité Réseau et Pentesting",
                    "Reconnaissance réseau et tests d'intrusion contrôlés. Atelier déjà commencé (archive).",
                    maintenant.minusDays(2).withHour(10).withMinute(0),
                    12, "Équipe campus", "Salle D", "Débutant");
            ateliers.saveAll(List.of(web, forensique, crypto, audit));

            // Trois confirmations remplissent l'atelier de capacité 3.
            inscriptions.saveAll(List.of(
                    inscription(ahmed, crypto, maintenant.minusDays(1), Statut.CONFIRMEE),
                    inscription(mohamed, crypto, maintenant.minusDays(1), Statut.CONFIRMEE),
                    inscription(sami, crypto, maintenant.minusDays(1), Statut.CONFIRMEE),
                    inscription(karim, forensique, maintenant.minusHours(6), Statut.CONFIRMEE),
                    // Inscription annulée : elle libère sa place et peut être réactivée.
                    inscription(youssef, web, maintenant.minusHours(12), Statut.ANNULEE)
            ));

            LOG.info("Jeu de démonstration initialisé : 5 étudiants, 1 gestionnaire, 4 ateliers, 5 inscriptions");
        };
    }

    private static Etudiant creer(String nom, String email, PasswordEncoder encoder, Role role) {
        return new Etudiant(nom, email, encoder.encode(
                role == Role.GESTIONNAIRE ? "Gestionnaire2026!" : "Etudiant2026!"), role);
    }

    private static Inscription inscription(Etudiant etudiant, Atelier atelier,
                                           LocalDateTime date, Statut statut) {
        return new Inscription(etudiant, atelier, date, statut);
    }
}
