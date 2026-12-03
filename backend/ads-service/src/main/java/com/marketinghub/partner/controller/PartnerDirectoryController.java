package com.marketinghub.partner.controller;

import com.marketinghub.partner.PartnerScope;
import com.marketinghub.partner.service.PartnerDirectoryService;
import com.marketinghub.partner.service.catalog.PartnerDetails;
import com.marketinghub.partner.service.catalog.SavePartnerRequest;
import com.marketinghub.partner.service.ecosystem.AssignPartnerRequest;
import com.marketinghub.partner.service.ecosystem.EcosystemMember;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Expõe o cadastro administrativo de parceiros e os ecossistemas dos tipos e produtos. */
@RestController
@RequestMapping("/api/partners")
public class PartnerDirectoryController {
  private final PartnerDirectoryService service;

  /** Recebe o serviço responsável pelas fichas e pelos vínculos. */
  public PartnerDirectoryController(PartnerDirectoryService service) {
    this.service = service;
  }

  /** Lista as fichas reutilizáveis do diretório. */
  @GetMapping
  public List<PartnerDetails> list() {
    return service.list();
  }

  /** Registra um parceiro potencial e devolve a ficha persistida. */
  @PostMapping
  @ResponseStatus(HttpStatus.CREATED)
  public PartnerDetails create(@Valid @RequestBody SavePartnerRequest data) {
    return service.save(null, data);
  }

  /** Atualiza a ficha compartilhada nos ecossistemas do parceiro. */
  @PutMapping("/{id}")
  public PartnerDetails update(@PathVariable long id, @Valid @RequestBody SavePartnerRequest data) {
    return service.save(id, data);
  }

  /** Lista os parceiros e as responsabilidades do tipo ou produto solicitado. */
  @GetMapping("/ecosystems/{scope}/{targetId}")
  public List<EcosystemMember> members(
      @PathVariable PartnerScope scope, @PathVariable long targetId) {
    return service.members(scope, targetId);
  }

  /** Atribui ou altera o papel de um parceiro no destino indicado. */
  @PutMapping("/ecosystems/{scope}/{targetId}/{partnerId}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void assign(
      @PathVariable PartnerScope scope,
      @PathVariable long targetId,
      @PathVariable long partnerId,
      @Valid @RequestBody AssignPartnerRequest data) {
    service.assign(scope, targetId, partnerId, data.role());
  }

  /** Remove somente a associação entre o parceiro e o destino indicado. */
  @DeleteMapping("/ecosystems/{scope}/{targetId}/{partnerId}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void detach(
      @PathVariable PartnerScope scope, @PathVariable long targetId, @PathVariable long partnerId) {
    service.detach(scope, targetId, partnerId);
  }
}
