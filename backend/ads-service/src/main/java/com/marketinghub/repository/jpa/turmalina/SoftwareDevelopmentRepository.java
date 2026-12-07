package com.marketinghub.repository.jpa.turmalina;

import com.marketinghub.turmalina.development.v1.SoftwareDevelopment;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Localiza construções pela execução, pela especificação aceita ou pela tarefa de implementação.
 */
public interface SoftwareDevelopmentRepository extends JpaRepository<SoftwareDevelopment, Long> {
  /** Preserva a linhagem entre o protótipo e a versão final de cada execução. */
  List<SoftwareDevelopment> findByParentRunIdOrderByIdDesc(Long parentRunId);

  /** Localiza as construções da especificação exata para o contexto entregue a Psique. */
  List<SoftwareDevelopment> findBySpecificationTaskIdOrderByIdDesc(Long specificationTaskId);

  /** Seleciona o trabalho vigente da mesma chamada no subprocesso. */
  Optional<SoftwareDevelopment> findFirstByChildRunIdOrderByIdDesc(long childRunId);

  /** Reconstitui a ordem de trabalho ao reservar ou recuperar a tarefa de Dédalo. */
  Optional<SoftwareDevelopment> findByDevelopmentTaskId(Long taskId);
}
