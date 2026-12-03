package com.marketinghub.repository.jdbc.partner;

import com.marketinghub.partner.PartnerRole;
import com.marketinghub.partner.PartnerScope;
import com.marketinghub.partner.service.catalog.PartnerDetails;
import com.marketinghub.partner.service.catalog.SavePartnerRequest;
import com.marketinghub.partner.service.ecosystem.EcosystemMember;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;

/** Persiste o diretório e as responsabilidades ligadas a tipos e produtos do catálogo. */
@Repository
public class PartnerDirectoryRepository {
  private final JdbcClient jdbc;

  /** Recebe o cliente do banco principal usado nas transações do módulo. */
  public PartnerDirectoryRepository(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  /** Lista as fichas compartilhadas em ordem de nome. */
  public List<PartnerDetails> list() {
    return jdbc.sql("SELECT id, name, services, contact FROM ecosystem_partner ORDER BY name, id")
        .query((rs, row) -> readPartner(rs))
        .list();
  }

  /** Localiza a ficha por sua identidade estável. */
  public Optional<PartnerDetails> find(long id) {
    return jdbc.sql("SELECT id, name, services, contact FROM ecosystem_partner WHERE id = ?")
        .param(id)
        .query((rs, row) -> readPartner(rs))
        .optional();
  }

  /** Insere a ficha e recupera a chave gerada pela própria operação. */
  public long insert(SavePartnerRequest data) {
    var key = new GeneratedKeyHolder();
    jdbc.sql("INSERT INTO ecosystem_partner (name, services, contact) VALUES (?, ?, ?)")
        .params(data.name(), data.services(), data.contact())
        .update(key, "id");
    return Objects.requireNonNull(key.getKey()).longValue();
  }

  /** Altera apenas os dados da ficha, preservando os vínculos existentes. */
  public void update(long id, SavePartnerRequest data) {
    jdbc.sql("UPDATE ecosystem_partner SET name = ?, services = ?, contact = ? WHERE id = ?")
        .params(data.name(), data.services(), data.contact(), id)
        .update();
  }

  /** Confere a existência do destino e o protege de remoção durante uma alteração de vínculo. */
  public boolean targetExists(PartnerScope scope, long id, boolean forWrite) {
    String sql = "SELECT id FROM " + targetTable(scope) + " WHERE id = ?";
    return jdbc.sql(forWrite ? sql + " FOR UPDATE" : sql)
        .param(id)
        .query(Long.class)
        .optional()
        .isPresent();
  }

  /** Lê apenas as responsabilidades explicitamente atribuídas a este destino. */
  public List<EcosystemMember> members(PartnerScope scope, long id) {
    return jdbc.sql(
            """
        SELECT p.id, p.name, p.services, p.contact, link.partner_role
        FROM %s_partner link JOIN ecosystem_partner p ON p.id = link.partner_id
        WHERE link.target_id = ? ORDER BY p.name, p.id
        """
                .formatted(targetTable(scope)))
        .param(id)
        .query(
            (rs, row) ->
                new EcosystemMember(
                    readPartner(rs), PartnerRole.valueOf(rs.getString("partner_role"))))
        .list();
  }

  /** Grava ou substitui a função do mesmo parceiro sem duplicar o vínculo em retentativas. */
  public void assign(PartnerScope scope, long id, long partnerId, PartnerRole role) {
    jdbc.sql(
            """
        INSERT INTO %s_partner (target_id, partner_id, partner_role) VALUES (?, ?, ?)
        ON DUPLICATE KEY UPDATE partner_role = VALUES(partner_role)
        """
                .formatted(targetTable(scope)))
        .params(id, partnerId, role.name())
        .update();
  }

  /** Retira exclusivamente o vínculo indicado, inclusive em repetição da remoção. */
  public void detach(PartnerScope scope, long id, long partnerId) {
    jdbc.sql(
            "DELETE FROM " + targetTable(scope) + "_partner WHERE target_id = ? AND partner_id = ?")
        .params(id, partnerId)
        .update();
  }

  /** Resolve o identificador SQL por um conjunto fechado de escopos do contrato. */
  private static String targetTable(PartnerScope scope) {
    return switch (scope) {
      case PRODUCT_TYPE -> "product_type_definition";
      case PRODUCT -> "product";
    };
  }

  /** Projeta as mesmas colunas da ficha no diretório e na consulta do ecossistema. */
  private static PartnerDetails readPartner(ResultSet row) throws SQLException {
    return new PartnerDetails(
        row.getLong("id"),
        row.getString("name"),
        row.getString("services"),
        row.getString("contact"));
  }
}
