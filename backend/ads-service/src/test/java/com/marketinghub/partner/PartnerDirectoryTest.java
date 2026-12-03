package com.marketinghub.partner;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.marketinghub.partner.controller.PartnerDirectoryController;
import com.marketinghub.partner.service.PartnerDirectoryService;
import com.marketinghub.partner.service.catalog.PartnerDetails;
import com.marketinghub.partner.service.catalog.SavePartnerRequest;
import com.marketinghub.repository.jdbc.partner.PartnerDirectoryRepository;
import com.marketinghub.web.ApiExceptionHandler;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

/** Verifica o contrato administrativo e os erros recuperáveis sem depender de banco externo. */
class PartnerDirectoryTest {
  private final PartnerDirectoryRepository repo = mock(PartnerDirectoryRepository.class);
  private MockMvc mvc;

  /** Monta controller, serviço, validação e tratamento de erros usados pela interface. */
  @BeforeEach
  void setup() {
    mvc =
        MockMvcBuilders.standaloneSetup(
                new PartnerDirectoryController(new PartnerDirectoryService(repo)))
            .setControllerAdvice(new ApiExceptionHandler())
            .build();
  }

  /** Cadastro inválido é recusado antes da persistência. */
  @ParameterizedTest
  @ValueSource(
      strings = {
        "{\"name\":\"  \",\"services\":\"Impressão\"}",
        "{\"name\":\"Oficina\",\"services\":\"\"}"
      })
  void rejectsIncompleteDirectoryEntry(String json) throws Exception {
    mvc.perform(post("/api/partners").contentType(MediaType.APPLICATION_JSON).content(json))
        .andExpect(status().isBadRequest());
    verifyNoInteractions(repo);
  }

  /** Cria a ficha com nome normalizado e preserva contato desconhecido. */
  @Test
  void createsPartnerBeforeAnyProduct() throws Exception {
    var normalized = new SavePartnerRequest("Oficina", "Impressão", null);
    when(repo.insert(normalized)).thenReturn(43L);
    when(repo.find(43L))
        .thenReturn(Optional.of(new PartnerDetails(43, "Oficina", "Impressão", null)));
    mvc.perform(
            post("/api/partners")
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
      {"name":" Oficina ","services":" Impressão ","contact":" "}
      """))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.id").value(43));
  }

  /** A colisão do índice único recebe mensagem tratável pela tela. */
  @Test
  void reportsNameConflict() throws Exception {
    when(repo.insert(any())).thenThrow(new DuplicateKeyException("Colisão sintética"));
    mvc.perform(
            post("/api/partners")
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
      {"name":"Oficina","services":"Impressão"}
      """))
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.message").value("Já existe um parceiro com esse nome."));
  }

  /** Impede inserir um vínculo em destino inexistente mesmo que exista parceiro. */
  @Test
  void rejectsMissingTarget() throws Exception {
    mvc.perform(
            put("/api/partners/ecosystems/PRODUCT_TYPE/91/43")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"role\":\"DELIVERY\"}"))
        .andExpect(status().isNotFound());
    verify(repo).targetExists(PartnerScope.PRODUCT_TYPE, 91, true);
    verifyNoMoreInteractions(repo);
  }

  /** Impede confundir autorização de produção com uma função de parceiro. */
  @ParameterizedTest
  @ValueSource(strings = {"{}", "{\"role\":\"PRODUCTION_AUTHORIZED\"}"})
  void rejectsInvalidRole(String json) throws Exception {
    mvc.perform(
            put("/api/partners/ecosystems/PRODUCT/91/43")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json))
        .andExpect(status().isBadRequest());
    verifyNoInteractions(repo);
  }
}
