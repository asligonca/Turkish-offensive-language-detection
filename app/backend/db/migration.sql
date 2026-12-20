-- Twitter Media Database Migration
-- Admin role kolonu ekle

USE TwitterDB;
GO

-- is_admin kolonu ekle (eğer yoksa)
IF NOT EXISTS (SELECT * FROM sys.columns WHERE object_id = OBJECT_ID('users') AND name = 'is_admin')
BEGIN
    ALTER TABLE users ADD is_admin BIT NOT NULL DEFAULT 0;
    PRINT 'is_admin kolonu eklendi';
END
ELSE
BEGIN
    PRINT 'is_admin kolonu zaten mevcut';
END
GO

-- İlk admin kullanıcısı oluştur (veya mevcut kullanıcıyı admin yap)
-- Kendi username'inizi buraya yazın
DECLARE @adminUsername NVARCHAR(50) = 'admin'; -- Buraya kendi kullanıcı adını yaz

IF EXISTS (SELECT 1 FROM users WHERE username = @adminUsername)
BEGIN
    UPDATE users SET is_admin = 1 WHERE username = @adminUsername;
    PRINT @adminUsername + ' admin yapıldı';
END
ELSE
BEGIN
    PRINT 'Kullanıcı bulunamadı: ' + @adminUsername;
    PRINT 'Mevcut kullanıcıları görmek için: SELECT id, username, email FROM users;';
END
GO

-- Kontrol et
SELECT id, username, email, is_admin
FROM users
WHERE is_admin = 1;
GO
