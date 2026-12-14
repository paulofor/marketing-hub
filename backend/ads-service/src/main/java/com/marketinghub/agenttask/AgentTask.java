package com.marketinghub.agenttask;

import com.marketinghub.agent.Agent;
import com.marketinghub.businessprocess.BusinessProcessDefinition;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.BatchSize;

/** Responsabilidade: representar uma solicitação auditável na caixa de entrada de um agente. */
@Entity
@Table(name = "agent_task")
@Getter
@Setter
public class AgentTask {
  /** Identidade imutável da reserva confirmável, sem confundir transporte com inferência. */
  @Column(name = "execution_claim_id", length = 36, unique = true)
  private String executionClaimId;

  @Column(name = "execution_claim_phase", length = 24)
  private String executionClaimPhase;

  @Column(name = "execution_claim_heartbeat_at")
  private Instant executionClaimHeartbeatAt;

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "assigned_agent_id", nullable = false)
  private Agent assignedAgent;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "requested_by_agent_id")
  private Agent requestedByAgent;

  @Column(name = "requested_by_type", nullable = false, length = 20)
  private String requestedByType;

  @Column(name = "requested_by_name", nullable = false, length = 100)
  private String requestedByName;

  @Column(name = "title", nullable = false, length = 160)
  private String title;

  @Column(name = "description", nullable = false, columnDefinition = "LONGTEXT")
  private String description;

  @Column(name = "priority", nullable = false, length = 20)
  private String priority;

  @Column(name = "status", nullable = false, length = 30)
  private String status;

  /** Fotografia da Big Idea na criação da tarefa, preservada nas retentativas. */
  @Column(name = "product_big_idea_json", columnDefinition = "LONGTEXT")
  private String productBigIdeaJson;

  /** Identifica a revisão de origem sem tirar o custo da referência canônica do experimento. */
  @Column(name = "review_evidence_parent_id")
  private Long reviewEvidenceParentId;

  /** Entrada congelada do complemento, vinculada ao parecer e aos critérios da mesma execução. */
  @Column(name = "review_evidence_input_json", columnDefinition = "LONGTEXT")
  private String reviewEvidenceInputJson;

  @Column(name = "source_reference", length = 200)
  private String sourceReference;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "process_definition_id")
  private BusinessProcessDefinition processDefinition;

  @Column(name = "process_activity_id", length = 100)
  private String processActivityId;

  @Column(name = "process_activity_name", length = 160)
  private String processActivityName;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "activity_instance_id")
  private BusinessProcessActivityInstance activityInstance;

  @Column(name = "exceptional", nullable = false)
  private boolean exceptional;

  @Column(name = "exception_reason", length = 500)
  private String exceptionReason;

  @Column(name = "task_kind", nullable = false, length = 30)
  private String taskKind;

  @Column(name = "gate_code", length = 100)
  private String gateCode;

  @Column(name = "gate_status", length = 30)
  private String gateStatus;

  @Column(name = "gate_decision_reason", columnDefinition = "LONGTEXT")
  private String gateDecisionReason;

  @Column(name = "gate_decided_at")
  private Instant gateDecidedAt;

  @Column(name = "received_at")
  private Instant receivedAt;

  @Column(name = "delivered_at")
  private Instant deliveredAt;

  @Column(name = "result_json", columnDefinition = "LONGTEXT")
  private String resultJson;

  @Column(name = "evidence_json", columnDefinition = "LONGTEXT")
  private String evidenceJson;

  @Column(name = "execution_error", columnDefinition = "LONGTEXT")
  private String executionError;

  @Column(name = "input_tokens")
  private Long inputTokens;

  @Column(name = "cached_input_tokens")
  private Long cachedInputTokens;

  @Column(name = "output_tokens")
  private Long outputTokens;

  @Column(name = "estimated_cost_usd", precision = 18, scale = 8)
  private BigDecimal estimatedCostUsd;

  @Column(name = "cost_estimation_status", nullable = false, length = 32)
  private String costEstimationStatus = "NOT_REPORTED";

  @Column(name = "model_usage_updated_at")
  private Instant modelUsageUpdatedAt;

  @Column(name = "execution_model_code", length = 128)
  private String executionModelCode;

  @Column(name = "execution_mode", length = 24)
  private String executionMode;

  @Column(name = "execution_reasoning_effort", length = 32)
  private String executionReasoningEffort;

  @Column(name = "execution_prompt", columnDefinition = "LONGTEXT")
  private String executionPrompt;

  @Column(name = "execution_agent_prompt", columnDefinition = "LONGTEXT")
  private String executionAgentPrompt;

  @Column(name = "execution_activity_prompt", columnDefinition = "LONGTEXT")
  private String executionActivityPrompt;

  @Column(name = "blocker_category", length = 40)
  private String blockerCategory;

  @Column(name = "blocker_action", columnDefinition = "LONGTEXT")
  private String blockerAction;

  @OneToMany(mappedBy = "task", cascade = CascadeType.ALL, orphanRemoval = true)
  @OrderBy("displayOrder ASC, id ASC")
  @BatchSize(size = 100)
  private List<AgentTaskAuditLink> auditLinks = new ArrayList<>();

  @OneToMany(mappedBy = "task", cascade = CascadeType.ALL, orphanRemoval = true)
  @OrderBy("capturedAt ASC, id ASC")
  @BatchSize(size = 100)
  private List<AgentTaskVisualEvidence> visualEvidence = new ArrayList<>();

  @Column(name = "created_at", nullable = false)
  private Instant createdAt;

  @Column(name = "updated_at", nullable = false)
  private Instant updatedAt;
}
