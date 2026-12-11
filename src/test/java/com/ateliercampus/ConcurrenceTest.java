package com.ateliercampus;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import com.ateliercampus.entity.Atelier;
import com.ateliercampus.entity.Inscription.Statut;
import com.ateliercampus.repository.AtelierRepository;
import com.ateliercampus.repository.InscriptionRepository;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

/**
 * Preuve de la gestion concurrente de la dernière place.
 *
 * <p>Deux étudiants tentent simultanément de s'inscrire à un atelier dont la
 * capacité vaut 1. Le verrou pessimiste posé par le service doit sérialiser
 * les deux transactions : exactement une requête obtient 201, l'autre 409,
 * et une seule inscription CONFIRMEE existe en base.</p>
 *
 * <p>Cette classe n'est volontairement pas {@code @Transactional} : chaque
 * appel MockMvc ouvre sa propre transaction, ce qui est indispensable pour
 * observer réellement le comportement du verrou en base.</p>
 */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:ateliercampus-concurrence;DB_CLOSE_DELAY=-1;LOCK_TIMEOUT=20000",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.jpa.open-in-view=false"
})
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class ConcurrenceTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private AtelierRepository ateliers;

    @Autowired
    private InscriptionRepository inscriptions;

    @Test
    void deuxInscriptionsSimultaneesSurLaDernierePlaceDonnentUn201EtUn409() throws Exception {
        Atelier dernierePlace = ateliers.saveAndFlush(new Atelier(
                null,
                "Atelier dernière place (concurrence)",
                "Capacité volontairement limitée à une place pour le test concurrent.",
                LocalDateTime.now().plusDays(30),
                1,
                "Test",
                "Salle concurrence",
                "Avancé"));

        CyclicBarrier depart = new CyclicBarrier(2);
        ExecutorService pool = Executors.newFixedThreadPool(2);
        List<Future<MvcResult>> futures = new ArrayList<>();
        try {
            for (String email : List.of("karim@gmail.com", "youssef@gmail.com")) {
                futures.add(pool.submit(() -> {
                    depart.await(10, TimeUnit.SECONDS);
                    return mvc.perform(post("/api/inscriptions")
                                    .with(user(email).roles("ETUDIANT"))
                                    .with(csrf())
                                    .contentType(MediaType.APPLICATION_JSON)
                                    .content("{\"atelierId\":" + dernierePlace.getId() + "}"))
                            .andReturn();
                }));
            }

            List<Integer> statuts = new ArrayList<>();
            for (Future<MvcResult> future : futures) {
                statuts.add(future.get(30, TimeUnit.SECONDS).getResponse().getStatus());
            }

            assertThat(statuts).containsExactlyInAnyOrder(201, 409);
            assertThat(inscriptions.countByAtelier_IdAndStatut(dernierePlace.getId(), Statut.CONFIRMEE))
                    .isEqualTo(1);
            assertThat(inscriptions.findAll().stream()
                    .filter(i -> i.getAtelier().getId().equals(dernierePlace.getId())))
                    .hasSize(1);

            String corpsConflit = futures.stream()
                    .map(f -> {
                        try {
                            return f.get();
                        } catch (Exception e) {
                            throw new IllegalStateException(e);
                        }
                    })
                    .filter(r -> r.getResponse().getStatus() == 409)
                    .findFirst()
                    .orElseThrow()
                    .getResponse()
                    .getContentAsString();
            assertThat(corpsConflit).contains("complet");
        } finally {
            pool.shutdownNow();
        }
    }
}
