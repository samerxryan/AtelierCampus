package com.ateliercampus;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ateliercampus.entity.Atelier;
import com.ateliercampus.entity.Etudiant;
import com.ateliercampus.entity.Inscription;
import com.ateliercampus.entity.Inscription.Statut;
import com.ateliercampus.entity.Role;
import com.ateliercampus.repository.AtelierRepository;
import com.ateliercampus.repository.EtudiantRepository;
import com.ateliercampus.repository.InscriptionRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

/**
 * Matrice de tests fonctionnels, sécurité et API de la Partie 3.
 *
 * <p>Les tests s'exécutent sur une base H2 mémoire initialisée par SeedData.
 * La transaction de test est annulée à la fin de chaque méthode, ce qui isole
 * les scénarios sans recréer le contexte Spring.</p>
 */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:ateliercampus-p3-test;DB_CLOSE_DELAY=-1;LOCK_TIMEOUT=15000",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.jpa.open-in-view=false"
})
@AutoConfigureMockMvc
@Transactional
class Partie3ApiTest {

    private static final String JSON = MediaType.APPLICATION_JSON_VALUE;

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private AtelierRepository ateliers;

    @Autowired
    private EtudiantRepository etudiants;

    @Autowired
    private InscriptionRepository inscriptions;

    @Autowired
    private PasswordEncoder encoder;

    /* ------------------------------------------------------------------ */
    /* Catalogue et lecture                                                */
    /* ------------------------------------------------------------------ */

    @Test
    void cataloguePublicNeContientQueLesAteliersFutursDisponibles() throws Exception {
        mvc.perform(get("/api/ateliers"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].titre", containsString("Sécurité Web")))
                .andExpect(jsonPath("$[0].placesDisponibles").value(20))
                .andExpect(jsonPath("$[0].complet").value(false))
                .andExpect(jsonPath("$[1].titre", containsString("Analyse Forensique")))
                .andExpect(jsonPath("$[1].placesDisponibles").value(14));
    }

    @Test
    void rechercheParTitreFiltreLeCatalogue() throws Exception {
        mvc.perform(get("/api/ateliers").param("q", "OWASP"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].titre", containsString("OWASP")));

        mvc.perform(get("/api/ateliers").param("q", "introuvable-xyz"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void detailAtelierExposeLesPlacesDisponibles() throws Exception {
        Long id = atelierId("Sécurité Web et OWASP Top 10");
        mvc.perform(get("/api/ateliers/" + id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.capacite").value(20))
                .andExpect(jsonPath("$.inscriptionsConfirmees").value(0))
                .andExpect(jsonPath("$.placesDisponibles").value(20))
                .andExpect(jsonPath("$.commence").value(false));
    }

    @Test
    void detailAtelierCompletSignaleZeroPlace() throws Exception {
        Long id = atelierId("Cryptographie Appliquée");
        mvc.perform(get("/api/ateliers/" + id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.complet").value(true))
                .andExpect(jsonPath("$.inscriptionsConfirmees").value(3))
                .andExpect(jsonPath("$.placesDisponibles").value(0));
    }

    @Test
    void atelierInconnuRetourne404() throws Exception {
        mvc.perform(get("/api/ateliers/99999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void rechercheJpqlParametreeRetourneLeResultatAttendu() {
        assertThat(ateliers.searchByTitre("OWASP")).hasSize(1);
        assertThat(ateliers.searchByTitre("owasp")).hasSize(1);
        assertThat(ateliers.searchByTitre("' OR 1=1 --")).isEmpty();
        assertThat(ateliers.searchByTitre("Atelier inexistant")).isEmpty();
    }

    @Test
    void inscriptionJpqlConfirmeesNeRetourneQueLesConfirmees() {
        Long ahmed = etudiantId("ahmed@gmail.com");
        Long youssef = etudiantId("youssef@gmail.com");

        assertThat(inscriptions.findConfirmedForStudent(ahmed, Statut.CONFIRMEE))
                .hasSize(1)
                .allMatch(Inscription::isConfirmee);
        assertThat(inscriptions.findConfirmedForStudent(youssef, Statut.CONFIRMEE)).isEmpty();
    }

    /* ------------------------------------------------------------------ */
    /* Sécurité : authentification et autorisation                         */
    /* ------------------------------------------------------------------ */

    @Test
    void accesNonAuthentifieRetourne401() throws Exception {
        mvc.perform(get("/api/mes-inscriptions"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));
    }

    @Test
    void etudiantNePeutPasCreerAtelier403() throws Exception {
        mvc.perform(post("/api/ateliers")
                        .with(user("ahmed@gmail.com").roles("ETUDIANT"))
                        .with(csrf())
                        .contentType(JSON)
                        .content(atelierBody("Tentative", "2027-01-01T10:00:00", 4)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));
    }

    @Test
    void etudiantNePeutPasListerLesParticipants403() throws Exception {
        Long crypto = atelierId("Cryptographie Appliquée");
        mvc.perform(get("/api/ateliers/" + crypto + "/inscriptions")
                        .with(user("ahmed@gmail.com").roles("ETUDIANT")))
                .andExpect(status().isForbidden());
    }

    @Test
    void mutationSansJetonCsrfEstRefusee() throws Exception {
        Long atelier = atelierId("Sécurité Web et OWASP Top 10");
        mvc.perform(post("/api/inscriptions")
                        .with(user("karim@gmail.com").roles("ETUDIANT"))
                        .contentType(JSON)
                        .content("{\"atelierId\":" + atelier + "}"))
                .andExpect(status().isForbidden());

        mvc.perform(post("/api/ateliers")
                        .with(user("gestionnaire@ateliercampus.tn").roles("GESTIONNAIRE"))
                        .contentType(JSON)
                        .content(atelierBody("Sans CSRF", "2027-01-01T10:00:00", 4)))
                .andExpect(status().isForbidden());
    }

    @Test
    void loginPuisMePuisLogoutGerentLaSession() throws Exception {
        MockHttpSession session = new MockHttpSession();

        mvc.perform(post("/api/auth/login")
                        .session(session)
                        .with(csrf())
                        .contentType(JSON)
                        .content("{\"email\":\"ahmed@gmail.com\",\"motDePasse\":\"Etudiant2026!\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("ahmed@gmail.com"))
                .andExpect(jsonPath("$.nom").value("Ahmed Ben Ali"))
                .andExpect(jsonPath("$.role").value("ETUDIANT"));

        mvc.perform(get("/api/me").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("ahmed@gmail.com"))
                .andExpect(jsonPath("$.role").value("ETUDIANT"));

        mvc.perform(post("/api/auth/logout").session(session).with(csrf()))
                .andExpect(status().isNoContent());

        mvc.perform(get("/api/mes-inscriptions"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void mauvaisMotDePasseRetourne401() throws Exception {
        mvc.perform(post("/api/auth/login")
                        .with(csrf())
                        .contentType(JSON)
                        .content("{\"email\":\"ahmed@gmail.com\",\"motDePasse\":\"mauvais\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void motsDePasseStockesEnBCryptEtJamaisExposes() throws Exception {
        String hash = etudiants.findByEmailIgnoreCase("ahmed@gmail.com").orElseThrow().getMotDePasse();
        assertThat(hash).startsWith("$2");
        assertThat(hash).isNotEqualTo("Etudiant2026!");
        assertThat(encoder.matches("Etudiant2026!", hash)).isTrue();

        Long crypto = atelierId("Cryptographie Appliquée");
        String participants = mvc.perform(get("/api/ateliers/" + crypto + "/inscriptions")
                        .with(user("gestionnaire@ateliercampus.tn").roles("GESTIONNAIRE")))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        assertThat(participants).doesNotContain("motDePasse");
        assertThat(participants).doesNotContain("$2a$");
        assertThat(participants).doesNotContain("$2b$");
    }

    @Test
    void gestionnaireNePeutPasAccederAuxEndpointsEtudiants() throws Exception {
        mvc.perform(post("/api/inscriptions")
                        .with(user("gestionnaire@ateliercampus.tn").roles("GESTIONNAIRE"))
                        .with(csrf())
                        .contentType(JSON)
                        .content("{\"atelierId\":1}"))
                .andExpect(status().isForbidden());
    }

    /* ------------------------------------------------------------------ */
    /* CRUD gestionnaire                                                   */
    /* ------------------------------------------------------------------ */

    @Test
    void gestionnaireCreeModifieEtSupprimeUnAtelier() throws Exception {
        String body = atelierBody("Atelier CRUD", "2027-01-01T10:00:00", 6);

        MvcResult creation = mvc.perform(post("/api/ateliers")
                        .with(user("gestionnaire@ateliercampus.tn").roles("GESTIONNAIRE"))
                        .with(csrf())
                        .contentType(JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.titre").value("Atelier CRUD"))
                .andReturn();

        String location = creation.getResponse().getHeader("Location");
        assertThat(location).isNotBlank();

        mvc.perform(put(location)
                        .with(user("gestionnaire@ateliercampus.tn").roles("GESTIONNAIRE"))
                        .with(csrf())
                        .contentType(JSON)
                        .content(atelierBody("Atelier CRUD modifié", "2027-01-02T10:00:00", 8)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.titre").value("Atelier CRUD modifié"))
                .andExpect(jsonPath("$.capacite").value(8));

        mvc.perform(delete(location)
                        .with(user("gestionnaire@ateliercampus.tn").roles("GESTIONNAIRE"))
                        .with(csrf()))
                .andExpect(status().isNoContent());

        mvc.perform(get(location)).andExpect(status().isNotFound());
    }

    @Test
    void validationAtelierInvalideRetourne400() throws Exception {
        mvc.perform(post("/api/ateliers")
                        .with(user("gestionnaire@ateliercampus.tn").roles("GESTIONNAIRE"))
                        .with(csrf())
                        .contentType(JSON)
                        .content(atelierBody("", "", "2020-01-01T10:00:00", 0)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.details.titre").exists())
                .andExpect(jsonPath("$.details.description").exists())
                .andExpect(jsonPath("$.details.dateHeure").exists())
                .andExpect(jsonPath("$.details.capacite").exists());
    }

    @Test
    void reductionCapaciteSousConfirmesRetourne409() throws Exception {
        Long crypto = atelierId("Cryptographie Appliquée");
        mvc.perform(put("/api/ateliers/" + crypto)
                        .with(user("gestionnaire@ateliercampus.tn").roles("GESTIONNAIRE"))
                        .with(csrf())
                        .contentType(JSON)
                        .content(atelierBody("Cryptographie", "2027-01-01T10:00:00", 2)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message", containsString("capacité")));
    }

    @Test
    void suppressionAtelierAvecConfirmesRetourne409() throws Exception {
        Long crypto = atelierId("Cryptographie Appliquée");
        mvc.perform(delete("/api/ateliers/" + crypto)
                        .with(user("gestionnaire@ateliercampus.tn").roles("GESTIONNAIRE"))
                        .with(csrf()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message", containsString("confirmée")));
    }

    @Test
    void suppressionAtelierSansConfirmesReussit() throws Exception {
        Atelier ephemere = ateliers.saveAndFlush(new Atelier(
                null, "Atelier éphémère", "Suppression autorisée",
                LocalDateTime.now().plusDays(20), 5, null, null, null));

        mvc.perform(delete("/api/ateliers/" + ephemere.getId())
                        .with(user("gestionnaire@ateliercampus.tn").roles("GESTIONNAIRE"))
                        .with(csrf()))
                .andExpect(status().isNoContent());

        assertThat(ateliers.existsById(ephemere.getId())).isFalse();
    }

    @Test
    void suppressionPurgeLesInscriptionsAnnulees() throws Exception {
        Atelier ephemere = ateliers.saveAndFlush(new Atelier(
                null, "Atelier avec annulation", "Test de purge",
                LocalDateTime.now().plusDays(21), 5, null, null, null));
        Etudiant ahmed = etudiants.findByEmailIgnoreCase("ahmed@gmail.com").orElseThrow();
        inscriptions.saveAndFlush(new Inscription(
                ahmed, ephemere, LocalDateTime.now().minusHours(1), Statut.ANNULEE));

        mvc.perform(delete("/api/ateliers/" + ephemere.getId())
                        .with(user("gestionnaire@ateliercampus.tn").roles("GESTIONNAIRE"))
                        .with(csrf()))
                .andExpect(status().isNoContent());

        assertThat(inscriptions.countByAtelier_IdAndStatut(ephemere.getId(), Statut.ANNULEE)).isZero();
    }

    @Test
    void vueCompleteReserveeAuGestionnaire() throws Exception {
        mvc.perform(get("/api/ateliers/tous")
                        .with(user("ahmed@gmail.com").roles("ETUDIANT")))
                .andExpect(status().isForbidden());

        mvc.perform(get("/api/ateliers/tous")
                        .with(user("gestionnaire@ateliercampus.tn").roles("GESTIONNAIRE")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(4)));
    }

    /* ------------------------------------------------------------------ */
    /* Inscriptions étudiant                                               */
    /* ------------------------------------------------------------------ */

    @Test
    void inscriptionConfirmeeRetourne201() throws Exception {
        Long atelier = atelierId("Sécurité Web et OWASP Top 10");
        mvc.perform(post("/api/inscriptions")
                        .with(user("karim@gmail.com").roles("ETUDIANT"))
                        .with(csrf())
                        .contentType(JSON)
                        .content("{\"atelierId\":" + atelier + "}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.atelierId").value(atelier))
                .andExpect(jsonPath("$.etudiantNom").value("Karim Saidi"))
                .andExpect(jsonPath("$.statut").value("CONFIRMEE"));

        assertThat(inscriptions.countByAtelier_IdAndStatut(atelier, Statut.CONFIRMEE)).isEqualTo(1);
    }

    @Test
    void inscriptionAtelierCompletRetourne409() throws Exception {
        Long crypto = atelierId("Cryptographie Appliquée");
        mvc.perform(post("/api/inscriptions")
                        .with(user("youssef@gmail.com").roles("ETUDIANT"))
                        .with(csrf())
                        .contentType(JSON)
                        .content("{\"atelierId\":" + crypto + "}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message", containsString("complet")));

        assertThat(inscriptions.countByAtelier_IdAndStatut(crypto, Statut.CONFIRMEE)).isEqualTo(3);
    }

    @Test
    void inscriptionAtelierPasseRetourne409() throws Exception {
        Long audit = atelierId("Audit de Sécurité Réseau");
        mvc.perform(post("/api/inscriptions")
                        .with(user("youssef@gmail.com").roles("ETUDIANT"))
                        .with(csrf())
                        .contentType(JSON)
                        .content("{\"atelierId\":" + audit + "}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message", containsString("déjà commencé")));
    }

    @Test
    void doublonRetourne409SansAjouterDeLigne() throws Exception {
        Long crypto = atelierId("Cryptographie Appliquée");
        mvc.perform(post("/api/inscriptions")
                        .with(user("ahmed@gmail.com").roles("ETUDIANT"))
                        .with(csrf())
                        .contentType(JSON)
                        .content("{\"atelierId\":" + crypto + "}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message", containsString("déjà inscrit")));

        assertThat(inscriptions.countByAtelier_IdAndStatut(crypto, Statut.CONFIRMEE)).isEqualTo(3);
    }

    @Test
    void annulationPuisReactivationReutiliseLeMemeIdentifiant() throws Exception {
        Long atelier = atelierId("Sécurité Web et OWASP Top 10");
        Long inscriptionId = inscriptionId("youssef@gmail.com", atelier);
        var youssef = user("youssef@gmail.com").roles("ETUDIANT");

        mvc.perform(post("/api/inscriptions")
                        .with(youssef).with(csrf()).contentType(JSON)
                        .content("{\"atelierId\":" + atelier + "}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(inscriptionId))
                .andExpect(jsonPath("$.statut").value("CONFIRMEE"));

        mvc.perform(put("/api/inscriptions/" + inscriptionId + "/annulation")
                        .with(youssef).with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.statut").value("ANNULEE"));

        mvc.perform(post("/api/inscriptions")
                        .with(youssef).with(csrf()).contentType(JSON)
                        .content("{\"atelierId\":" + atelier + "}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(inscriptionId))
                .andExpect(jsonPath("$.statut").value("CONFIRMEE"));

        assertThat(inscriptions.countByAtelier_IdAndStatut(atelier, Statut.CONFIRMEE)).isEqualTo(1);
    }

    @Test
    void annulationDUneInscriptionDUnAutreEtudiantRetourne403() throws Exception {
        Long crypto = atelierId("Cryptographie Appliquée");
        Long ahmedInscription = inscriptionId("ahmed@gmail.com", crypto);

        mvc.perform(put("/api/inscriptions/" + ahmedInscription + "/annulation")
                        .with(user("youssef@gmail.com").roles("ETUDIANT"))
                        .with(csrf()))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message", containsString("autre étudiant")));

        assertThat(inscriptions.findById(ahmedInscription).orElseThrow().getStatut())
                .isEqualTo(Statut.CONFIRMEE);
    }

    @Test
    void mesInscriptionsRetourneLHistoriqueEtLeFiltreConfirmees() throws Exception {
        mvc.perform(get("/api/mes-inscriptions")
                        .with(user("youssef@gmail.com").roles("ETUDIANT")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].statut").value("ANNULEE"));

        mvc.perform(get("/api/mes-inscriptions").param("confirmees", "true")
                        .with(user("youssef@gmail.com").roles("ETUDIANT")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));

        mvc.perform(get("/api/mes-inscriptions")
                        .with(user("ahmed@gmail.com").roles("ETUDIANT")))
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].statut").value("CONFIRMEE"));

        mvc.perform(get("/api/mes-inscriptions").param("confirmees", "true")
                        .with(user("ahmed@gmail.com").roles("ETUDIANT")))
                .andExpect(jsonPath("$", hasSize(1)));
    }

    @Test
    void annulationLibereUnePlacePuisReactivationLaReprend() throws Exception {
        Long forensique = atelierId("Analyse Forensique");
        Long karimInscription = inscriptionId("karim@gmail.com", forensique);
        var karim = user("karim@gmail.com").roles("ETUDIANT");

        mvc.perform(put("/api/inscriptions/" + karimInscription + "/annulation")
                        .with(karim).with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.statut").value("ANNULEE"));

        mvc.perform(get("/api/ateliers/" + forensique))
                .andExpect(jsonPath("$.inscriptionsConfirmees").value(0))
                .andExpect(jsonPath("$.placesDisponibles").value(15));

        mvc.perform(post("/api/inscriptions")
                        .with(karim).with(csrf()).contentType(JSON)
                        .content("{\"atelierId\":" + forensique + "}"))
                .andExpect(status().isCreated());

        mvc.perform(get("/api/ateliers/" + forensique))
                .andExpect(jsonPath("$.inscriptionsConfirmees").value(1))
                .andExpect(jsonPath("$.placesDisponibles").value(14));
    }

    @Test
    void gestionnaireConsulteLesParticipants() throws Exception {
        Long crypto = atelierId("Cryptographie Appliquée");
        mvc.perform(get("/api/ateliers/" + crypto + "/inscriptions")
                        .with(user("gestionnaire@ateliercampus.tn").roles("GESTIONNAIRE")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(3)))
                .andExpect(jsonPath("$[0].statut").value("CONFIRMEE"));

        mvc.perform(get("/api/ateliers/" + crypto + "/inscrits")
                        .with(user("gestionnaire@ateliercampus.tn").roles("GESTIONNAIRE")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(3)));
    }

    /* ------------------------------------------------------------------ */
    /* Données et cohérence                                                */
    /* ------------------------------------------------------------------ */

    @Test
    void jeuDeDemonstrationConformeAuCahierDesCharges() {
        assertThat(etudiants.findAll().stream().filter(e -> e.getRole() == Role.ETUDIANT).count())
                .isEqualTo(5);
        assertThat(etudiants.findAll().stream().filter(e -> e.getRole() == Role.GESTIONNAIRE).count())
                .isEqualTo(1);

        var noms = etudiants.findAll().stream().filter(e -> e.getRole() == Role.ETUDIANT)
                .map(Etudiant::getNom).toList();
        assertThat(noms).containsExactlyInAnyOrder(
                "Ahmed Ben Ali", "Mohamed Trabelsi", "Sami Mansour", "Youssef Amri", "Karim Saidi");

        assertThat(ateliers.count()).isEqualTo(4);
        assertThat(inscriptions.findAll().stream().anyMatch(i -> i.getStatut() == Statut.ANNULEE)).isTrue();

        Atelier crypto = ateliers.searchByTitre("Cryptographie Appliquée").get(0);
        assertThat(crypto.getCapacite()).isEqualTo(3);
        assertThat(inscriptions.countByAtelier_IdAndStatut(crypto.getId(), Statut.CONFIRMEE)).isEqualTo(3);

        Atelier audit = ateliers.searchByTitre("Audit de Sécurité Réseau").get(0);
        assertThat(audit.isCommence()).isTrue();
    }

    @Test
    void champsObligatoiresEtDatePasseeSontRefuses() throws Exception {
        mvc.perform(post("/api/ateliers")
                        .with(user("gestionnaire@ateliercampus.tn").roles("GESTIONNAIRE"))
                        .with(csrf()).contentType(JSON)
                        .content(atelierBody("Capacité nulle", "2027-01-01T10:00:00", 0)))
                .andExpect(status().isBadRequest());

        mvc.perform(post("/api/ateliers")
                        .with(user("gestionnaire@ateliercampus.tn").roles("GESTIONNAIRE"))
                        .with(csrf()).contentType(JSON)
                        .content(atelierBody("Date passée", "2020-01-01T10:00:00", 5)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void endpointRechercheTitreEstPublic() throws Exception {
        mvc.perform(get("/api/ateliers/recherche").param("q", "OWASP"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));

        mvc.perform(get("/api/ateliers/recherche"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void reponseNeContientPasDeMotDePasse() throws Exception {
        Long crypto = atelierId("Cryptographie Appliquée");
        String contenu = mvc.perform(get("/api/ateliers/" + crypto + "/inscriptions")
                        .with(user("gestionnaire@ateliercampus.tn").roles("GESTIONNAIRE")))
                .andReturn().getResponse().getContentAsString();
        assertThat(contenu).doesNotContain("motDePasse").doesNotContain("$2a$");
        assertThat(content()).isNotNull();
    }

    /* ------------------------------------------------------------------ */
    /* Helpers                                                             */
    /* ------------------------------------------------------------------ */

    private Long atelierId(String titre) {
        return ateliers.searchByTitre(titre).stream()
                .findFirst()
                .map(Atelier::getId)
                .orElseThrow(() -> new AssertionError("Atelier introuvable : " + titre));
    }

    private Long etudiantId(String email) {
        return etudiants.findByEmailIgnoreCase(email).orElseThrow().getId();
    }

    private Long inscriptionId(String email, Long atelierId) {
        return inscriptions.findByEtudiant_IdAndAtelier_Id(etudiantId(email), atelierId)
                .orElseThrow(() -> new AssertionError("Inscription introuvable pour " + email))
                .getId();
    }

    private String atelierBody(String titre, String date, int capacite) throws Exception {
        return atelierBody(titre, "Description de test", date, capacite);
    }

    private String atelierBody(String titre, String description, String date, int capacite) throws Exception {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("titre", titre);
        body.put("description", description);
        body.put("dateHeure", date);
        body.put("capacite", capacite);
        body.put("animateur", "Test");
        body.put("salle", "Salle test");
        body.put("niveau", "Débutant");
        return objectMapper.writeValueAsString(body);
    }
}
