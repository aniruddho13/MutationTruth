CREATE TABLE users (
 id BIGINT PRIMARY KEY AUTO_INCREMENT, username VARCHAR(60) NOT NULL UNIQUE,
 password_hash VARCHAR(100) NOT NULL, created TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);
CREATE TABLE user_preferences (
 user_id BIGINT PRIMARY KEY, preferences JSON NOT NULL,
 FOREIGN KEY(user_id) REFERENCES users(id) ON DELETE CASCADE
);
CREATE TABLE projects (
 id BIGINT PRIMARY KEY AUTO_INCREMENT, owner BIGINT NOT NULL, name VARCHAR(90) NOT NULL,
 sample VARCHAR(40) NOT NULL, archived BOOLEAN NOT NULL DEFAULT FALSE, settings JSON,
 created TIMESTAMP DEFAULT CURRENT_TIMESTAMP, FOREIGN KEY(owner) REFERENCES users(id),
 UNIQUE(owner,name)
);
CREATE TABLE experiments (
 id BIGINT PRIMARY KEY AUTO_INCREMENT, project_id BIGINT NOT NULL, config JSON NOT NULL,
 state VARCHAR(30) NOT NULL, stage VARCHAR(300), planned INT NOT NULL DEFAULT 0,
 created TIMESTAMP(3) DEFAULT CURRENT_TIMESTAMP(3), ended TIMESTAMP(3) NULL,
 summary JSON, coverage JSON, build_ms INT, pit_score INT, clusters JSON,
 FOREIGN KEY(project_id) REFERENCES projects(id) ON DELETE CASCADE,
 INDEX by_project(project_id,created), INDEX by_state(state)
);
CREATE TABLE events (
 id BIGINT PRIMARY KEY AUTO_INCREMENT, experiment_id BIGINT NOT NULL,
 created TIMESTAMP(3) DEFAULT CURRENT_TIMESTAMP(3), message VARCHAR(500) NOT NULL,
 FOREIGN KEY(experiment_id) REFERENCES experiments(id) ON DELETE CASCADE
);
CREATE TABLE test_cases (
 id BIGINT PRIMARY KEY AUTO_INCREMENT, experiment_id BIGINT NOT NULL,
 test_name VARCHAR(300) NOT NULL, outcome VARCHAR(30) NOT NULL, details JSON NOT NULL,
 FOREIGN KEY(experiment_id) REFERENCES experiments(id) ON DELETE CASCADE
);
CREATE TABLE mutants (
 id BIGINT PRIMARY KEY AUTO_INCREMENT, experiment_id BIGINT NOT NULL,
 identifier CHAR(64) NOT NULL, pit_status VARCHAR(40) NOT NULL, details JSON NOT NULL,
 UNIQUE(experiment_id,identifier), INDEX by_status(pit_status),
 FOREIGN KEY(experiment_id) REFERENCES experiments(id) ON DELETE CASCADE
);
CREATE TABLE execution_pairs (
 id BIGINT PRIMARY KEY AUTO_INCREMENT, mutant_id BIGINT NOT NULL, test_name VARCHAR(300) NOT NULL,
 iteration INT NOT NULL, original_first BOOLEAN NOT NULL, injected VARCHAR(40) NOT NULL,
 cell ENUM('A','B','C','D','X') NOT NULL, UNIQUE(mutant_id,test_name,iteration),
 FOREIGN KEY(mutant_id) REFERENCES mutants(id) ON DELETE CASCADE
);
CREATE TABLE execution_results (
 id BIGINT PRIMARY KEY AUTO_INCREMENT, pair_id BIGINT NOT NULL, variant ENUM('original','mutant') NOT NULL,
 outcome VARCHAR(20) NOT NULL, wall_ms INT NOT NULL, details JSON NOT NULL, UNIQUE(pair_id,variant),
 FOREIGN KEY(pair_id) REFERENCES execution_pairs(id) ON DELETE CASCADE
);
CREATE TABLE failure_fingerprints (
 result_id BIGINT PRIMARY KEY, signature CHAR(64) NOT NULL, evidence JSON NOT NULL,
 INDEX by_signature(signature), FOREIGN KEY(result_id) REFERENCES execution_results(id) ON DELETE CASCADE
);
CREATE TABLE assessments (
 mutant_id BIGINT PRIMARY KEY, classification VARCHAR(64) NOT NULL,
 flaky BOOLEAN NOT NULL, statistics JSON NOT NULL, INDEX by_verdict(classification),
 FOREIGN KEY(mutant_id) REFERENCES mutants(id) ON DELETE CASCADE
);
CREATE TABLE reports (
 id BIGINT PRIMARY KEY AUTO_INCREMENT, experiment_id BIGINT NOT NULL, format VARCHAR(20) NOT NULL,
 created TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
 FOREIGN KEY(experiment_id) REFERENCES experiments(id) ON DELETE CASCADE
);
