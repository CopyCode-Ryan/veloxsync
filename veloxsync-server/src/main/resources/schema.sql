-- VeloxSync Metadata Schema

-- vs_pipeline: Pipeline configurations
CREATE TABLE IF NOT EXISTS vs_pipeline (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(100) UNIQUE NOT NULL,
    source_type VARCHAR(50) NOT NULL,
    source_config TEXT,
    sink_type VARCHAR(50) NOT NULL,
    sink_config TEXT,
    parallelism INT DEFAULT 10,
    batch_size INT DEFAULT 500,
    cron_expression VARCHAR(50),
    status VARCHAR(20) DEFAULT 'CREATED',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- vs_execution: Split execution state for checkpointing
CREATE TABLE IF NOT EXISTS vs_execution (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    pipeline_id BIGINT NOT NULL,
    execution_id VARCHAR(50) NOT NULL,
    split_id VARCHAR(50) NOT NULL,
    start_offset BIGINT NOT NULL,
    end_offset BIGINT NOT NULL,
    current_cursor BIGINT NOT NULL,
    processed_count BIGINT DEFAULT 0,
    status VARCHAR(20) DEFAULT 'PENDING',
    error_message TEXT,
    started_at TIMESTAMP,
    finished_at TIMESTAMP,
    FOREIGN KEY (pipeline_id) REFERENCES vs_pipeline(id)
);

-- Indexes for performance
CREATE INDEX IF NOT EXISTS idx_execution_pipeline ON vs_execution(pipeline_id);
CREATE INDEX IF NOT EXISTS idx_execution_status ON vs_execution(status);
CREATE INDEX IF NOT EXISTS idx_execution_exec_id ON vs_execution(execution_id);
