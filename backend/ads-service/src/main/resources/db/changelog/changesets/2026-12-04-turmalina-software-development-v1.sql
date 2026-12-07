CREATE TABLE turmalina_software_development_v1 (
 id BIGINT NOT NULL AUTO_INCREMENT,
 child_run_id BIGINT NOT NULL,
 parent_run_id BIGINT NOT NULL,
 specification_task_id BIGINT NOT NULL,
 specification_sha256 CHAR(64) NOT NULL,
 development_mode VARCHAR(16) NOT NULL,
 prototype_build_id BIGINT NULL,
 development_task_id BIGINT NULL,
 reused_receipt_sha256 CHAR(64) NULL,
 stage VARCHAR(32) NOT NULL,
 reason TEXT NOT NULL,
 decision_json LONGTEXT NULL,
 delivery_json LONGTEXT NULL,
 created_at DATETIME(6) NOT NULL,
 checked_at DATETIME(6) NULL,
 delivered_at DATETIME(6) NULL,
 revision BIGINT NOT NULL DEFAULT 0,
 PRIMARY KEY (id),
 UNIQUE KEY uk_turmalina_run_spec_mode (parent_run_id,specification_task_id,development_mode),
 UNIQUE KEY uk_turmalina_development_task (development_task_id),
 KEY ix_turmalina_spec (specification_task_id),
 KEY ix_turmalina_child (child_run_id),
 CONSTRAINT fk_turmalina_child_run FOREIGN KEY (child_run_id) REFERENCES product_process_run_v1(id),
 CONSTRAINT fk_turmalina_parent_run FOREIGN KEY (parent_run_id) REFERENCES product_process_run_v1(id),
 CONSTRAINT fk_turmalina_base_build FOREIGN KEY (prototype_build_id) REFERENCES turmalina_software_development_v1(id),
 CONSTRAINT fk_turmalina_accepted_spec FOREIGN KEY (specification_task_id) REFERENCES agent_task(id),
 CONSTRAINT fk_turmalina_code_task FOREIGN KEY (development_task_id) REFERENCES agent_task(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

INSERT INTO business_process_definition
(process_code,name,purpose,owner_name,trigger_description,outcome_description,version_number,status,technical_reference,process_type,parent_process_code,execution_scope,diagram_json,created_at,published_at)
VALUES ('turmalina-software-development-v1','Desenvolvimento de software Turmalina','Construir a experiência privada a partir da especificação aceita ou do protótipo aprovado.','Dédalo','Aceite da especificação no Processo 3 ou decisão explícita de preparar a versão final.','Candidata privada utilizável, com origem e provas vinculadas à execução do produto.',1,'PUBLISHED','docs/canonical/cadeia-produtos-pde-canon.v1.md','SUBPROCESS','pde-construction-approval','PRODUCT','{"nodes":[{"id":"start","type":"START","label":"Especificação aceita"},{"id":"implementSoftware","type":"TASK","label":"Desenvolver a candidata privada","owner":"Dédalo","responsibleAgentKeys":["landing-generator"],"description":"Construir fonte e testes a partir da especificação aceita, ou reutilizar a compilação comprovada da mesma candidata."},{"id":"privateDelivery","type":"TASK","label":"Entregar o software privado a Psique","owner":"Dédalo","description":"Vincular compilação, provas executadas e identidade publicada à execução de origem antes da revisão independente."},{"id":"end","type":"END","label":"Candidata disponível para avaliação independente"}],"flows":[{"from":"start","to":"implementSoftware"},{"from":"implementSoftware","to":"privateDelivery"},{"from":"privateDelivery","to":"end"}],"callSite":{"parentProcessCode":"pde-construction-approval","afterAcceptedActivityId":"journey","productTypeCode":"AI_PWA_CONSULTANT_PRODUCT"}}',UTC_TIMESTAMP(6),UTC_TIMESTAMP(6));
INSERT INTO business_process_activity_definition
(process_definition_id,activity_id,name,objective,owner_name,definition_json,created_at)
SELECT id,'implementSoftware','Desenvolver a candidata privada','Construir fonte e testes a partir da especificação aceita, ou reutilizar a compilação comprovada da mesma candidata.','Dédalo','{"id":"implementSoftware","type":"TASK","label":"Desenvolver a candidata privada","owner":"Dédalo","responsibleAgentKeys":["landing-generator"],"description":"Construir fonte e testes a partir da especificação aceita, ou reutilizar a compilação comprovada da mesma candidata."}',UTC_TIMESTAMP(6)
FROM business_process_definition WHERE process_code='turmalina-software-development-v1' AND version_number=1;
INSERT INTO business_process_activity_definition
(process_definition_id,activity_id,name,objective,owner_name,definition_json,created_at)
SELECT id,'privateDelivery','Entregar o software privado a Psique','Vincular compilação, provas executadas e identidade publicada à execução de origem antes da revisão independente.','Dédalo','{"id":"privateDelivery","type":"TASK","label":"Entregar o software privado a Psique","owner":"Dédalo","description":"Vincular compilação, provas executadas e identidade publicada à execução de origem antes da revisão independente."}',UTC_TIMESTAMP(6)
FROM business_process_definition WHERE process_code='turmalina-software-development-v1' AND version_number=1;
UPDATE business_process_definition p
SET p.diagram_json=JSON_SET(p.diagram_json,
 REPLACE(JSON_UNQUOTE(JSON_SEARCH(p.diagram_json,'one','journey',NULL,'$.nodes[*].id')),'.id','.subprocessRoutes'),CAST('[{"productTypeCode":"AI_PWA_CONSULTANT_PRODUCT","subprocessCode":"turmalina-software-development-v1","subprocessVersion":1,"trigger":"AFTER_SPECIFICATION_ACCEPTED"}]' AS JSON))
WHERE p.process_code='pde-construction-approval' AND p.version_number=12;
UPDATE business_process_activity_definition a JOIN business_process_definition p ON p.id=a.process_definition_id
SET a.definition_json=JSON_SET(a.definition_json,'$.subprocessRoutes',CAST('[{"productTypeCode":"AI_PWA_CONSULTANT_PRODUCT","subprocessCode":"turmalina-software-development-v1","subprocessVersion":1,"trigger":"AFTER_SPECIFICATION_ACCEPTED"}]' AS JSON))
WHERE p.process_code='pde-construction-approval' AND p.version_number=12 AND a.activity_id='journey';
