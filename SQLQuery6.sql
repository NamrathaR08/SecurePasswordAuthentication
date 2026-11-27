USE SecurePasswordDB;
GO

SELECT
    fk.name AS ConstraintName,
    OBJECT_NAME(fk.parent_object_id) AS ReferencingTable,
    OBJECT_NAME(fk.referenced_object_id) AS ReferencedTable
FROM sys.foreign_keys AS fk
WHERE fk.referenced_object_id = OBJECT_ID('dbo.Users');