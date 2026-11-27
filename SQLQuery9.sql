USE SecurePasswordDB;
GO

SELECT
    DB_NAME() AS CurrentDatabase,
    SCHEMA_NAME(t.schema_id) AS TableSchema,
    t.name AS TableName,
    fk.name AS ConstraintName
FROM sys.foreign_keys fk
JOIN sys.tables t
    ON fk.parent_object_id = t.object_id
WHERE fk.referenced_object_id = OBJECT_ID('dbo.Users');
GO
