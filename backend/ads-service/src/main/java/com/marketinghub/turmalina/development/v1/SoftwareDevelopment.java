package com.marketinghub.turmalina.development.v1;

import jakarta.persistence.*;
import java.time.Instant;
import lombok.Getter;
import lombok.Setter;

/**
 * Preserva cada construção privada de Dédalo, sua origem e a prova entregue à revisão independente.
 */
@Entity
@Table(name = "turmalina_software_development_v1")
@Getter
@Setter
public class SoftwareDevelopment {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(name = "child_run_id", nullable = false)
  private Long childRunId;

  @Column(name = "parent_run_id", nullable = false)
  private Long parentRunId;

  @Column(name = "specification_task_id", nullable = false)
  private Long specificationTaskId;

  @Column(name = "specification_sha256", nullable = false, length = 64)
  private String specificationSha256;

  @Column(name = "development_mode", nullable = false, length = 16)
  private String mode;

  @Column(name = "prototype_build_id")
  private Long prototypeBuildId;

  @Column(name = "development_task_id")
  private Long developmentTaskId;

  @Column(name = "reused_receipt_sha256", length = 64)
  private String reusedReceiptSha256;

  @Column(name = "stage", nullable = false, length = 32)
  private String stage;

  @Column(name = "reason", nullable = false, columnDefinition = "TEXT")
  private String reason;

  @Column(name = "decision_json", columnDefinition = "LONGTEXT")
  private String decisionJson;

  @Column(name = "delivery_json", columnDefinition = "LONGTEXT")
  private String deliveryJson;

  @Column(name = "created_at", nullable = false)
  private Instant createdAt;

  @Column(name = "checked_at")
  private Instant checkedAt;

  @Column(name = "delivered_at")
  private Instant deliveredAt;

  @Version
  @Column(name = "revision", nullable = false)
  private long revision;
}
