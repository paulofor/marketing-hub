package com.marketinghub.partner.service;

import com.marketinghub.partner.PartnerRole;
import com.marketinghub.partner.PartnerScope;
import com.marketinghub.partner.service.catalog.PartnerDetails;
import com.marketinghub.partner.service.catalog.SavePartnerRequest;
import com.marketinghub.partner.service.ecosystem.EcosystemMember;
import com.marketinghub.repository.jdbc.partner.PartnerDirectoryRepository;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/** Gerencia parceiros potenciais e suas responsabilidades explícitas por tipo ou produto. */
@Service
@Transactional(readOnly = true)
public class PartnerDirectoryService {
  private static final Logger LOGGER = LoggerFactory.getLogger(PartnerDirectoryService.class);
  private final PartnerDirectoryRepository repository;

  /** Recebe a persistência canônica do diretório e de seus vínculos. */
  public PartnerDirectoryService(PartnerDirectoryRepository repository) {
    this.repository = repository;
  }

  /** Lista os parceiros disponíveis para organizar os ecossistemas. */
  public List<PartnerDetails> list() {
    return repository.list();
  }

  /** Cria ou edita uma ficha, preservando a identidade e a unicidade do nome no banco. */
  @Transactional
  public PartnerDetails save(Long id, SavePartnerRequest request) {
    String contact = request.contact() == null ? "" : request.contact().strip();
    var data =
        new SavePartnerRequest(
            request.name().strip(), request.services().strip(), contact.isEmpty() ? null : contact);
    try {
      if (id == null) return requirePartner(repository.insert(data));
      repository.update(id, data);
      return requirePartner(id);
    } catch (DuplicateKeyException ex) {
      LOGGER.warn("Conflito de nome na gravação do cadastro de parceiros. partnerId={}", id, ex);
      throw new ResponseStatusException(
          HttpStatus.CONFLICT, "Já existe um parceiro com esse nome.", ex);
    }
  }

  /** Consulta o ecossistema próprio do destino, inclusive quando o tipo ainda está em avaliação. */
  public List<EcosystemMember> members(PartnerScope scope, long targetId) {
    requireTarget(scope, targetId, false);
    return repository.members(scope, targetId);
  }

  /** Atribui a responsabilidade solicitada em uma única transação idempotente. */
  @Transactional
  public void assign(PartnerScope scope, long targetId, long partnerId, PartnerRole role) {
    requireTarget(scope, targetId, true);
    requirePartner(partnerId);
    repository.assign(scope, targetId, partnerId, role);
  }

  /** Retira o parceiro do destino escolhido mantendo os outros ecossistemas e a ficha. */
  @Transactional
  public void detach(PartnerScope scope, long targetId, long partnerId) {
    requireTarget(scope, targetId, true);
    repository.detach(scope, targetId, partnerId);
  }

  /** Exige que o tipo ou produto recebido exista no catálogo correspondente. */
  private void requireTarget(PartnerScope scope, long id, boolean forWrite) {
    if (!repository.targetExists(scope, id, forWrite))
      throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Tipo ou produto não encontrado.");
  }

  /** Carrega a ficha ou informa a ausência do parceiro à interface. */
  private PartnerDetails requirePartner(long id) {
    return repository
        .find(id)
        .orElseThrow(
            () -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Parceiro não encontrado."));
  }
}
