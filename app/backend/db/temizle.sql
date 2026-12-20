-- TwitterDB temizliği: admin kullanıcılar (is_admin = 1) dışındaki tüm veriyi siler. Geri alınamaz.
-- Çalıştırma: sqlcmd -S localhost,1433 -U sa -P '<şifre>' -C -i backend/db/temizle.sql
SET NOCOUNT ON;
SET XACT_ABORT ON;
USE TwitterDB;

IF NOT EXISTS (SELECT 1 FROM users WHERE is_admin = 1)
BEGIN
    RAISERROR('Admin kullanıcı yok, işlem durduruldu.', 16, 1);
    RETURN;
END

BEGIN TRAN;

-- FK kontrollerini kapat: silme sırası önemli olmasın
EXEC sp_MSforeachtable 'ALTER TABLE ? NOCHECK CONSTRAINT ALL';

-- users dışındaki tablolar: FK ile referans alınmıyorsa TRUNCATE, alınıyorsa DELETE + identity sıfırlama
DECLARE @t SYSNAME, @sql NVARCHAR(MAX);
DECLARE c CURSOR LOCAL FAST_FORWARD FOR
    SELECT QUOTENAME(SCHEMA_NAME(schema_id)) + '.' + QUOTENAME(name)
    FROM sys.tables
    WHERE name <> 'users' AND is_ms_shipped = 0;
OPEN c;
FETCH NEXT FROM c INTO @t;
WHILE @@FETCH_STATUS = 0
BEGIN
    IF EXISTS (SELECT 1 FROM sys.foreign_keys WHERE referenced_object_id = OBJECT_ID(@t))
    BEGIN
        SET @sql = N'DELETE FROM ' + @t + N';';
        EXEC (@sql);
        IF OBJECTPROPERTY(OBJECT_ID(@t), 'TableHasIdentity') = 1
            DBCC CHECKIDENT (@t, RESEED, 0) WITH NO_INFOMSGS;
    END
    ELSE
    BEGIN
        SET @sql = N'TRUNCATE TABLE ' + @t + N';';
        EXEC (@sql);
    END
    PRINT @t + ' temizlendi';
    FETCH NEXT FROM c INTO @t;
END
CLOSE c; DEALLOCATE c;

-- users: yalnızca admin kalsın, sayaçlar ve kısıtlamalar sıfırlansın
DELETE FROM users WHERE is_admin = 0;
UPDATE users
SET followers_count = 0,
    following_count = 0,
    tweets_count = 0,
    strike_count = 0,
    restricted_until = NULL;

-- FK kontrollerini geri aç
EXEC sp_MSforeachtable 'ALTER TABLE ? WITH CHECK CHECK CONSTRAINT ALL';

COMMIT;

-- Sonuç
SELECT t.name AS tablo, SUM(p.rows) AS satir
FROM sys.tables t
JOIN sys.partitions p ON p.object_id = t.object_id AND p.index_id IN (0, 1)
GROUP BY t.name ORDER BY t.name;

SELECT id, username, email, is_admin FROM users;
