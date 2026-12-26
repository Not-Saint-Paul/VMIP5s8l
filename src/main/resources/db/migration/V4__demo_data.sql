-- Учебные данные для новых баз. Для баз из ЛР №7 используются перенесённые записи.
INSERT INTO access_users (username, salt_hex, password_hash_hex)
SELECT seed.username, seed.salt_hex, seed.password_hash_hex
FROM (VALUES
    ('alice', '0e740332beb40ed594df3f8ebf83504b', 'e6712a38e30b47ee8bedb6bf41776e5b5bd96466ddc19bf06a7af1535d2c0897'),
    ('bob', '4ade528fdc86873753aa442576396c2a', 'fab1a323232ef328b49c05bd9a8173cf8602c0ff366b1c6289d92688cd2884bc'),
    ('carol', 'fa2fda06d88abbd80c6bf9f2d7482068', '102d7f40262fa6221cfa22d961ca96a09244053f029831e47167bb3799d4eb8a')
) AS seed(username, salt_hex, password_hash_hex)
WHERE NOT EXISTS (SELECT 1 FROM information_schema.tables WHERE table_schema = 'PUBLIC' AND table_name = 'APP_USER');

INSERT INTO access_resources (resource_path, max_volume)
SELECT seed.resource_path, seed.max_volume
FROM (VALUES ('A', 100), ('A.B', 50), ('A.B.C', 10), ('D', 200), ('D.E', 20))
    AS seed(resource_path, max_volume)
WHERE NOT EXISTS (SELECT 1 FROM information_schema.tables WHERE table_schema = 'PUBLIC' AND table_name = 'APP_USER');

UPDATE access_resources child
SET parent_id = (
    SELECT parent.id FROM access_resources parent
    WHERE parent.resource_path = CASE child.resource_path WHEN 'A.B' THEN 'A' WHEN 'A.B.C' THEN 'A.B' WHEN 'D.E' THEN 'D' END
)
WHERE child.resource_path IN ('A.B', 'A.B.C', 'D.E')
    AND NOT EXISTS (SELECT 1 FROM information_schema.tables WHERE table_schema = 'PUBLIC' AND table_name = 'APP_USER');

INSERT INTO access_permissions (resource_id, user_id, action_name)
SELECT resource.id, account.id, seed.action_name
FROM (VALUES
    ('A', 'alice', 'READ'), ('A', 'alice', 'WRITE'), ('A', 'bob', 'READ'),
    ('A.B', 'alice', 'EXECUTE'), ('D', 'carol', 'READ'), ('D', 'carol', 'WRITE'), ('D', 'carol', 'EXECUTE')
) AS seed(resource_path, username, action_name)
JOIN access_resources resource ON resource.resource_path = seed.resource_path
JOIN access_users account ON account.username = seed.username
WHERE NOT EXISTS (SELECT 1 FROM information_schema.tables WHERE table_schema = 'PUBLIC' AND table_name = 'APP_USER');
