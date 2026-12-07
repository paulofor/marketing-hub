ALTER TABLE agent_task ADD COLUMN review_evidence_input_json LONGTEXT NULL,
 ADD COLUMN review_evidence_parent_id BIGINT NULL,
 ADD INDEX ix_agent_task_review_parent (review_evidence_parent_id),
 ADD CONSTRAINT fk_agent_task_review_parent FOREIGN KEY (review_evidence_parent_id) REFERENCES agent_task(id);

INSERT INTO business_process_definition
(process_code,name,purpose,owner_name,trigger_description,outcome_description,version_number,status,technical_reference,process_type,parent_process_code,execution_scope,diagram_json,created_at,published_at)
VALUES ('pde-review-evidence-v1','Complemento de evidências da revisão PDE','Produzir apenas as provas faltantes da implementação em revisão.','Backend de Construção PDE','Parecer independente com lacuna de evidência.','Provas devolvidas ao parecerista no mesmo contexto, com os critérios e responsáveis.',1,'PUBLISHED','docs/canonical/pde-validacao-multiagente-canon.v1.md','SUBPROCESS','pde-construction-approval','PRODUCT','{"nodes":[{"id":"start","type":"START","label":"Têmis solicita prova da mesma candidata"},{"id":"collectControls","type":"TASK","label":"Comprovar controles e recuperação","owner":"Dédalo","responsibleAgentKeys":["landing-generator"],"description":"Confrontar os controles executados e os estados observados com a homologação e os pacotes da candidata."},{"id":"psiqueAdherent","type":"TASK","label":"Inspecionar a especialidade no celular","owner":"Psique","responsibleAgentKeys":["customer-agent"],"description":"Avaliar os originais e a leitura móvel da especialidade com capturas, hashes, notas e justificativa."},{"id":"end","type":"END","label":"Devolver provas para revisão independente"}],"flows":[{"from":"start","to":"collectControls"},{"from":"collectControls","to":"end"},{"from":"start","to":"psiqueAdherent"},{"from":"psiqueAdherent","to":"end"}],"callSite":{"parentProcessCode":"pde-construction-approval","activityId":"commercialIntegrityReview","trigger":"EVIDENCE_SUPPLEMENT","returnTo":"commercialIntegrityReview"}}',UTC_TIMESTAMP(6),UTC_TIMESTAMP(6));

INSERT INTO business_process_activity_definition
(process_definition_id,activity_id,name,objective,owner_name,definition_json,created_at)
SELECT id,'collectControls','Comprovar controles e recuperação','Confrontar os controles executados e os estados observados com a homologação e os pacotes da candidata.','Dédalo','{"id":"collectControls","type":"TASK","label":"Comprovar controles e recuperação","owner":"Dédalo","responsibleAgentKeys":["landing-generator"],"description":"Confrontar os controles executados e os estados observados com a homologação e os pacotes da candidata."}',UTC_TIMESTAMP(6)
FROM business_process_definition WHERE process_code='pde-review-evidence-v1' AND version_number=1;

INSERT INTO business_process_activity_definition
(process_definition_id,activity_id,name,objective,owner_name,definition_json,created_at)
SELECT id,'psiqueAdherent','Inspecionar a especialidade no celular','Avaliar os originais e a leitura móvel da especialidade com capturas, hashes, notas e justificativa.','Psique','{"id":"psiqueAdherent","type":"TASK","label":"Inspecionar a especialidade no celular","owner":"Psique","responsibleAgentKeys":["customer-agent"],"description":"Avaliar os originais e a leitura móvel da especialidade com capturas, hashes, notas e justificativa."}',UTC_TIMESTAMP(6)
FROM business_process_definition WHERE process_code='pde-review-evidence-v1' AND version_number=1;

UPDATE business_process_activity_definition a JOIN business_process_definition p ON p.id=a.process_definition_id
SET a.definition_json=JSON_SET(a.definition_json,'$.reviewEvidenceRoute',CAST('{"trigger":"EVIDENCE_SUPPLEMENT","subprocessCode":"pde-review-evidence-v1","subprocessVersion":1,"returnTo":"commercialIntegrityReview"}' AS JSON))
WHERE p.process_code='pde-construction-approval' AND a.activity_id='commercialIntegrityReview' AND p.status='PUBLISHED' AND p.version_number>=7;

UPDATE business_process_definition p
SET p.diagram_json=JSON_SET(p.diagram_json,REPLACE(JSON_UNQUOTE(JSON_SEARCH(p.diagram_json,'one','commercialIntegrityReview',NULL,'$.nodes[*].id')),'.id','.reviewEvidenceRoute'),CAST('{"trigger":"EVIDENCE_SUPPLEMENT","subprocessCode":"pde-review-evidence-v1","subprocessVersion":1,"returnTo":"commercialIntegrityReview"}' AS JSON))
WHERE p.process_code='pde-construction-approval' AND p.status='PUBLISHED' AND p.version_number>=7 AND JSON_SEARCH(p.diagram_json,'one','commercialIntegrityReview',NULL,'$.nodes[*].id') IS NOT NULL;
