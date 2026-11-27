USE SecurePasswordDB;
GO

DECLARE @ConstraintName NVARCHAR(256);

SELECT @ConstraintName = fk.name
FROM sys.foreign_keys AS fk
WHERE fk.parent_object_id = OBJECT_ID('dbo.Saved_Credentials')
AND fk.referenced_object_id = OBJECT_ID('dbo.Users');

IF @ConstraintName IS NOT NULL
BEGIN
    DECLARE @SQL NVARCHAR(MAX);

    SET @SQL = N'ALTER TABLE dbo.Saved_Credentials DROP CONSTRAINT '
             + QUOTENAME(@ConstraintName);

    EXEC sp_executesql @SQL;

    PRINT 'Foreign key removed successfully.';
END
ELSE
BEGIN
    PRINT 'No matching foreign key found.';
END;
GO
