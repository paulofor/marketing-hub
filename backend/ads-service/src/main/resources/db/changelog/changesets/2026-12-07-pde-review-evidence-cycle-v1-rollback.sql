-- A chave duplicada interrompe o rollback antes de modificar registros quando há trabalho auditável.
CREATE TEMPORARY TABLE rollback_exige_complemento_sem_tarefas (preservar_tarefas TINYINT PRIMARY KEY);
INSERT INTO rollback_exige_complemento_sem_tarefas VALUES (1);
INSERT INTO rollback_exige_complemento_sem_tarefas
SELECT 1 FROM agent_task t LEFT JOIN business_process_definition p ON p.id=t.process_definition_id
WHERE t.review_evidence_parent_id IS NOT NULL OR p.process_code='pde-review-evidence-v1' LIMIT 1;
DROP TEMPORARY TABLE rollback_exige_complemento_sem_tarefas;

UPDATE business_process_activity_definition a JOIN business_process_definition p ON p.id=a.process_definition_id
SET a.definition_json=JSON_REMOVE(a.definition_json,'$.reviewEvidenceRoute')
WHERE p.process_code='pde-construction-approval' AND a.activity_id='commercialIntegrityReview'
AND JSON_UNQUOTE(JSON_EXTRACT(a.definition_json,'$.reviewEvidenceRoute.subprocessCode'))='pde-review-evidence-v1';

UPDATE business_process_definition p
SET p.diagram_json=JSON_REMOVE(p.diagram_json,REPLACE(JSON_UNQUOTE(JSON_SEARCH(p.diagram_json,'one','commercialIntegrityReview',NULL,'$.nodes[*].id')),'.id','.reviewEvidenceRoute'))
WHERE p.process_code='pde-construction-approval'
AND JSON_UNQUOTE(JSON_EXTRACT(p.diagram_json,REPLACE(JSON_UNQUOTE(JSON_SEARCH(p.diagram_json,'one','commercialIntegrityReview',NULL,'$.nodes[*].id')),'.id','.reviewEvidenceRoute.subprocessCode')))='pde-review-evidence-v1';

DELETE a FROM business_process_activity_definition a JOIN business_process_definition p ON p.id=a.process_definition_id
WHERE p.process_code='pde-review-evidence-v1' AND p.version_number=1;
DELETE FROM business_process_definition WHERE process_code='pde-review-evidence-v1' AND version_number=1;
ALTER TABLE agent_task DROP FOREIGN KEY fk_agent_task_review_parent, DROP INDEX ix_agent_task_review_parent,
 DROP COLUMN review_evidence_input_json, DROP COLUMN review_evidence_parent_id;
