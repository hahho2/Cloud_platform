-- V1: Initial Schema for Cloud Meta Storage Service
-- Creates tables for users, folders, files, shares, link_shares, stars, activities, and refresh_tokens

-- Users table
CREATE TABLE users (
    id CHAR(36) PRIMARY KEY,
    email VARCHAR(255) UNIQUE NOT NULL,
    password_hash VARCHAR(255),
    full_name VARCHAR(255) NOT NULL,
    oauth_provider VARCHAR(50),
    oauth_id VARCHAR(255),
    storage_used_bytes BIGINT DEFAULT 0,
    storage_limit_bytes BIGINT DEFAULT 107374182400,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT chk_oauth CHECK (
        (oauth_provider IS NULL AND password_hash IS NOT NULL) OR
        (oauth_provider IS NOT NULL AND oauth_id IS NOT NULL)
    )
);

CREATE INDEX idx_users_email ON users(email);
CREATE INDEX idx_users_oauth ON users(oauth_provider, oauth_id);

-- Folders table
CREATE TABLE folders (
    id CHAR(36) PRIMARY KEY,
    name VARCHAR(255) NOT NULL,
    parent_id CHAR(36),
    owner_id CHAR(36) NOT NULL,
    path TEXT,
    is_deleted BOOLEAN DEFAULT FALSE,
    deleted_at TIMESTAMP NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT chk_folder_name CHECK (LENGTH(name) > 0),
    CONSTRAINT chk_folder_deleted CHECK (
        (is_deleted = FALSE AND deleted_at IS NULL) OR
        (is_deleted = TRUE AND deleted_at IS NOT NULL)
    ),
    FOREIGN KEY (parent_id) REFERENCES folders(id) ON DELETE CASCADE,
    FOREIGN KEY (owner_id) REFERENCES users(id) ON DELETE CASCADE
);

CREATE INDEX idx_folders_owner ON folders(owner_id);
CREATE INDEX idx_folders_parent ON folders(parent_id);
CREATE INDEX idx_folders_path ON folders(path(255));
CREATE INDEX idx_folders_deleted ON folders(is_deleted, owner_id);

-- Files table
CREATE TABLE files (
    id CHAR(36) PRIMARY KEY,
    name VARCHAR(255) NOT NULL,
    s3_key VARCHAR(500) NOT NULL,
    size_bytes BIGINT NOT NULL,
    mime_type VARCHAR(100),
    folder_id CHAR(36),
    owner_id CHAR(36) NOT NULL,
    upload_status VARCHAR(50) DEFAULT 'INITIATED',
    is_deleted BOOLEAN DEFAULT FALSE,
    deleted_at TIMESTAMP NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT chk_file_name CHECK (LENGTH(name) > 0),
    CONSTRAINT chk_file_size CHECK (size_bytes > 0),
    CONSTRAINT chk_file_deleted CHECK (
        (is_deleted = FALSE AND deleted_at IS NULL) OR
        (is_deleted = TRUE AND deleted_at IS NOT NULL)
    ),
    FOREIGN KEY (folder_id) REFERENCES folders(id) ON DELETE CASCADE,
    FOREIGN KEY (owner_id) REFERENCES users(id) ON DELETE CASCADE
);

CREATE INDEX idx_files_owner ON files(owner_id);
CREATE INDEX idx_files_folder ON files(folder_id);
CREATE INDEX idx_files_s3_key ON files(s3_key);
CREATE INDEX idx_files_deleted ON files(is_deleted, owner_id);
CREATE INDEX idx_files_name ON files(name);

-- Shares table (user-to-user sharing)
CREATE TABLE shares (
    id CHAR(36) PRIMARY KEY,
    file_id CHAR(36),
    folder_id CHAR(36),
    shared_by_id CHAR(36) NOT NULL,
    shared_with_id CHAR(36) NOT NULL,
    permission VARCHAR(20) NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT chk_share_target CHECK (
        (file_id IS NOT NULL AND folder_id IS NULL) OR
        (file_id IS NULL AND folder_id IS NOT NULL)
    ),
    CONSTRAINT chk_share_permission CHECK (permission IN ('OWNER', 'EDITOR', 'VIEWER')),
    CONSTRAINT chk_share_not_self CHECK (shared_by_id != shared_with_id),
    UNIQUE (file_id, shared_with_id),
    UNIQUE (folder_id, shared_with_id),
    FOREIGN KEY (file_id) REFERENCES files(id) ON DELETE CASCADE,
    FOREIGN KEY (folder_id) REFERENCES folders(id) ON DELETE CASCADE,
    FOREIGN KEY (shared_by_id) REFERENCES users(id) ON DELETE CASCADE,
    FOREIGN KEY (shared_with_id) REFERENCES users(id) ON DELETE CASCADE
);

CREATE INDEX idx_shares_file ON shares(file_id);
CREATE INDEX idx_shares_folder ON shares(folder_id);
CREATE INDEX idx_shares_shared_with ON shares(shared_with_id);

-- Link shares table (public links)
CREATE TABLE link_shares (
    id CHAR(36) PRIMARY KEY,
    token VARCHAR(255) UNIQUE NOT NULL,
    file_id CHAR(36),
    folder_id CHAR(36),
    created_by_id CHAR(36) NOT NULL,
    password_hash VARCHAR(255),
    expires_at TIMESTAMP NULL,
    access_count BIGINT DEFAULT 0,
    max_access_count BIGINT,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT chk_link_target CHECK (
        (file_id IS NOT NULL AND folder_id IS NULL) OR
        (file_id IS NULL AND folder_id IS NOT NULL)
    ),
    FOREIGN KEY (file_id) REFERENCES files(id) ON DELETE CASCADE,
    FOREIGN KEY (folder_id) REFERENCES folders(id) ON DELETE CASCADE,
    FOREIGN KEY (created_by_id) REFERENCES users(id) ON DELETE CASCADE
);

CREATE INDEX idx_link_shares_token ON link_shares(token);
CREATE INDEX idx_link_shares_file ON link_shares(file_id);
CREATE INDEX idx_link_shares_folder ON link_shares(folder_id);
CREATE INDEX idx_link_shares_expires ON link_shares(expires_at);

-- Stars table (favorites)
CREATE TABLE stars (
    id CHAR(36) PRIMARY KEY,
    user_id CHAR(36) NOT NULL,
    file_id CHAR(36),
    folder_id CHAR(36),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT chk_star_target CHECK (
        (file_id IS NOT NULL AND folder_id IS NULL) OR
        (file_id IS NULL AND folder_id IS NOT NULL)
    ),
    UNIQUE (user_id, file_id),
    UNIQUE (user_id, folder_id),
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    FOREIGN KEY (file_id) REFERENCES files(id) ON DELETE CASCADE,
    FOREIGN KEY (folder_id) REFERENCES folders(id) ON DELETE CASCADE
);

CREATE INDEX idx_stars_user ON stars(user_id);
CREATE INDEX idx_stars_file ON stars(file_id);
CREATE INDEX idx_stars_folder ON stars(folder_id);

-- Activities table (audit log)
CREATE TABLE activities (
    id CHAR(36) PRIMARY KEY,
    user_id CHAR(36),
    action VARCHAR(100) NOT NULL,
    entity_type VARCHAR(50) NOT NULL,
    entity_id CHAR(36),
    details TEXT,
    ip_address VARCHAR(45),
    user_agent TEXT,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE SET NULL
);

CREATE INDEX idx_activities_user ON activities(user_id);
CREATE INDEX idx_activities_entity ON activities(entity_type, entity_id);
CREATE INDEX idx_activities_created ON activities(created_at DESC);

-- Refresh tokens table
CREATE TABLE refresh_tokens (
    id CHAR(36) PRIMARY KEY,
    token VARCHAR(255) UNIQUE NOT NULL,
    user_id CHAR(36) NOT NULL,
    expires_at TIMESTAMP NOT NULL,
    revoked BOOLEAN DEFAULT FALSE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    revoked_at TIMESTAMP NULL,
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
);

CREATE INDEX idx_refresh_tokens_token ON refresh_tokens(token);
CREATE INDEX idx_refresh_tokens_user ON refresh_tokens(user_id);
CREATE INDEX idx_refresh_tokens_expires ON refresh_tokens(expires_at);

-- MySQL uses automatic timestamp updates via column definition
-- Triggers and functions are not needed for MySQL

-- Comments for documentation
-- Table: users - User accounts with local or OAuth authentication
-- Table: folders - Folder hierarchy with soft delete support
-- Table: files - File metadata with S3 references
-- Table: shares - User-to-user sharing with role-based permissions
-- Table: link_shares - Public links with optional password and expiration
-- Table: stars - User favorites for files and folders
-- Table: activities - Audit log for user actions
-- Table: refresh_tokens - JWT refresh tokens with revocation support
