CREATE TABLE messages (
                          id UUID PRIMARY KEY,
                          parent_type VARCHAR(20) NOT NULL,
                          parent_id UUID NOT NULL,
                          supplier_id UUID NOT NULL,
                          sender_id UUID NOT NULL,
                          content TEXT,
                          attachment_url VARCHAR(500),
                          attachment_name VARCHAR(255),
                          read_at TIMESTAMP,
                          created_at TIMESTAMP NOT NULL,
                          updated_at TIMESTAMP,
                          CONSTRAINT fk_messages_sender FOREIGN KEY (sender_id) REFERENCES users(id),
                          CONSTRAINT fk_messages_supplier FOREIGN KEY (supplier_id) REFERENCES users(id)
);

CREATE INDEX idx_messages_thread ON messages(parent_type, parent_id, supplier_id);
CREATE INDEX idx_messages_sender ON messages(sender_id);
CREATE INDEX idx_messages_created_at ON messages(created_at);