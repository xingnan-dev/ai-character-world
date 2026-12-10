ALTER TABLE t_agent_run ADD COLUMN linked_resource_type VARCHAR(16) NULL;

ALTER TABLE t_agent_run ADD COLUMN linked_resource_id BIGINT NULL;

ALTER TABLE t_agent_run ADD COLUMN linked_resource_name VARCHAR(100) NULL;

CREATE INDEX idx_agent_run_linked_resource ON t_agent_run (user_id, linked_resource_type, linked_resource_id);
