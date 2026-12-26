ALTER TABLE access_resources ADD CONSTRAINT fk_access_resources_parent
    FOREIGN KEY (parent_id) REFERENCES access_resources(id);

ALTER TABLE access_permissions ADD CONSTRAINT fk_access_permissions_resource
    FOREIGN KEY (resource_id) REFERENCES access_resources(id);

ALTER TABLE access_permissions ADD CONSTRAINT fk_access_permissions_user
    FOREIGN KEY (user_id) REFERENCES access_users(id);

CREATE INDEX idx_access_resources_parent ON access_resources(parent_id);
CREATE INDEX idx_access_permissions_user ON access_permissions(user_id);
