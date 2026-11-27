USE SecurePasswordDB;
GO

ALTER TABLE dbo.Saved_Credentials
DROP CONSTRAINT [FKSaved_Creuser___628FA481];
GO

ALTER TABLE dbo.Saved_Credentials
DROP CONSTRAINT [FK_SavedCredentials_Users];
GO
