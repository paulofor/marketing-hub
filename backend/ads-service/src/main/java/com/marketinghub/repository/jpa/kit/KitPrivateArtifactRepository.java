package com.marketinghub.repository.jpa.kit;

import com.marketinghub.pde.kit.privateprototype.v1.KitPrivateArtifact;
import jakarta.persistence.LockModeType;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

/** Responsabilidade: reservar composições e ler sua fila sem carregar os arquivos ZIP. */
public interface KitPrivateArtifactRepository extends JpaRepository<KitPrivateArtifact, String> {
  /** Reutiliza somente entrada, fixture e ciclo rigorosamente iguais. */
  Optional<KitPrivateArtifact> findByCycleIdAndFixtureOwnerAndInputSha256(
      Long cycleId, String owner, String hash);

  /** Conta reservas duráveis antes de autorizar composição. */
  long countByCycleId(Long cycleId);

  /** Limita a recuperação a duas composições por fixture. */
  long countByCycleIdAndFixtureOwner(Long cycleId, String owner);

  /** Confere resultado aceito da identidade exata sem carregar o pacote no registro da prova. */
  boolean existsByCycleIdAndProductIdAndExperimentIdAndPrototypeVersionAndProfileCodeAndStatus(
      Long cycleId,
      Long productId,
      Long experimentId,
      String version,
      String profile,
      String status);

  /**
   * Lê somente os manifestos aceitos da identidade exata, sem carregar ZIPs ou dados de entrada.
   */
  @Query(
      "select a.manifestJson from KitPrivateArtifact a where a.cycleId = :cycleId and a.productId = :productId and a.experimentId = :experimentId and a.prototypeVersion = :version and a.profileCode = :profile and a.status = 'READY'")
  List<String> acceptedManifests(
      @Param("cycleId") Long cycleId,
      @Param("productId") Long productId,
      @Param("experimentId") Long experimentId,
      @Param("version") String version,
      @Param("profile") String profile);

  /** Localiza o manifesto do artefato aceito da sessão, sem ler o pacote binário. */
  @Query(
      "select a.manifestJson from KitPrivateArtifact a where a.id=:id and a.cycleId=:cycle and a.productId=:product and a.experimentId=:experiment and a.prototypeVersion=:version and a.profileCode=:profile and a.status='READY'")
  Optional<String> reviewManifest(
      @Param("id") String id,
      @Param("cycle") Long cycle,
      @Param("product") Long product,
      @Param("experiment") Long experiment,
      @Param("version") String version,
      @Param("profile") String profile);

  /** Busca somente briefing sintético, manifesto e identidade da composição aderente, sem ZIP. */
  @Query(
      "select a.inputJson as inputJson, a.manifestJson as manifestJson, a.zipSha256 as zipSha256 from KitPrivateArtifact a where a.cycleId=:cycle and a.productId=:product and a.experimentId=:experiment and a.prototypeVersion=:version and a.profileCode=:profile and (a.fixtureOwner='ADHERENT' or a.fixtureOwner=concat('ADHERENT:',:profile)) and a.status='READY' order by a.id")
  List<ReviewOriginal> reviewOriginals(
      @Param("cycle") Long cycle,
      @Param("product") Long product,
      @Param("experiment") Long experiment,
      @Param("version") String version,
      @Param("profile") String profile);

  /** Expõe a identidade e o necessário para reabrir a mesma fixture privada. */
  interface ReviewOriginal {
    /** Devolve o briefing da composição sintética. */
    String getInputJson();

    /** Devolve o manifesto preservado. */
    String getManifestJson();

    /** Devolve a identidade dos bytes originais. */
    String getZipSha256();
  }

  /** Seleciona no banco apenas perfis suportados de ciclos abertos, sem hidratar artefatos. */
  @Query(
      "select a.id from KitPrivateArtifact a, LearningSalesCycle c where a.cycleId = c.id and c.status = 'OPEN' and a.status = 'QUEUED' and a.profileCode in :profiles order by a.createdAt")
  List<String> pending(@Param("profiles") Set<String> profiles, Pageable page);

  /** Serializa claim e callback para impedir resultados duplicados. */
  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("select a from KitPrivateArtifact a where a.id = :id")
  Optional<KitPrivateArtifact> locked(@Param("id") String id);

  /** Lê a posição operacional sem retransmitir ZIP, entrada ou prompt ao resumo do ciclo. */
  @Query(
      "select a.status as status, a.createdAt as createdAt, a.startedAt as startedAt, a.finishedAt as finishedAt, a.zipSha256 as zipSha256 from KitPrivateArtifact a where a.cycleId = :cycleId order by a.createdAt")
  List<Summary> summaries(@Param("cycleId") Long cycleId);

  /** Responsabilidade: expor somente estado, horários e identidade do resultado utilizável. */
  interface Summary {
    /** Retorna o estado persistido da composição. */
    String getStatus();

    /** Retorna quando a composição foi solicitada. */
    Instant getCreatedAt();

    /** Retorna quando o executor assumiu a composição. */
    Instant getStartedAt();

    /** Retorna quando a tentativa encerrou. */
    Instant getFinishedAt();

    /** Retorna o hash do pacote íntegro, quando existente. */
    String getZipSha256();
  }
}
