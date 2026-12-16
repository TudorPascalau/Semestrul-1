USE LaboratorGestiuneJocuriCRUD;
GO

-- Tabele logging
CREATE TABLE GamesLog
(
    log_id INT IDENTITY(1,1) PRIMARY KEY,
    game_id INT NOT NULL,
    title NVARCHAR(200) NOT NULL,
    description NVARCHAR(MAX) NULL,
    release_date DATE NULL,
    price DECIMAL(10,2) NOT NULL,
    operation_type VARCHAR(6) NOT NULL,
    operation_time DATETIME2 NOT NULL,
    login_name SYSNAME NOT NULL
);
GO

CREATE TABLE GenresLog
(
    log_id INT IDENTITY(1,1) PRIMARY KEY,
    genre_id INT NOT NULL,
    name NVARCHAR(50) NOT NULL,
    operation_type VARCHAR(6) NOT NULL,
    operation_time DATETIME2 NOT NULL,
    login_name SYSNAME NOT NULL
);
GO

CREATE TABLE GameGenresLog
(
    log_id INT IDENTITY(1,1) PRIMARY KEY,
    game_id INT NOT NULL,
    genre_id INT NOT NULL,
    operation_type VARCHAR(6) NOT NULL,
    operation_time DATETIME2 NOT NULL,
    login_name SYSNAME NOT NULL
);
GO

-- Triggere Games
CREATE OR ALTER TRIGGER trg_Games_Update
ON Games
AFTER UPDATE
AS
BEGIN
    SET NOCOUNT ON;

    INSERT INTO GamesLog
        (game_id, title, description, release_date, price,
         operation_type, operation_time, login_name)
    SELECT game_id, title, description, release_date, price,
           'UPDATE', SYSDATETIME(), ORIGINAL_LOGIN()
    FROM deleted;
END;
GO

CREATE OR ALTER TRIGGER trg_Games_Delete
ON Games
AFTER DELETE
AS
BEGIN
    SET NOCOUNT ON;

    INSERT INTO GamesLog
        (game_id, title, description, release_date, price,
         operation_type, operation_time, login_name)
    SELECT game_id, title, description, release_date, price,
           'DELETE', SYSDATETIME(), ORIGINAL_LOGIN()
    FROM deleted;
END;
GO

-- Triggere Genres
CREATE OR ALTER TRIGGER trg_Genres_Update
ON Genres
AFTER UPDATE
AS
BEGIN
    SET NOCOUNT ON;

    INSERT INTO GenresLog
        (genre_id, name, operation_type, operation_time, login_name)
    SELECT genre_id, name, 'UPDATE', SYSDATETIME(), ORIGINAL_LOGIN()
    FROM deleted;
END;
GO

CREATE OR ALTER TRIGGER trg_Genres_Delete
ON Genres
AFTER DELETE
AS
BEGIN
    SET NOCOUNT ON;

    INSERT INTO GenresLog
        (genre_id, name, operation_type, operation_time, login_name)
    SELECT genre_id, name, 'DELETE', SYSDATETIME(), ORIGINAL_LOGIN()
    FROM deleted;
END;
GO

-- Triggere GameGenres
CREATE OR ALTER TRIGGER trg_GameGenres_Update
ON GameGenres
AFTER UPDATE
AS
BEGIN
    SET NOCOUNT ON;

    INSERT INTO GameGenresLog
        (game_id, genre_id, operation_type, operation_time, login_name)
    SELECT game_id, genre_id, 'UPDATE', SYSDATETIME(), ORIGINAL_LOGIN()
    FROM deleted;
END;
GO

CREATE OR ALTER TRIGGER trg_GameGenres_Delete
ON GameGenres
AFTER DELETE
AS
BEGIN
    SET NOCOUNT ON;

    INSERT INTO GameGenresLog
        (game_id, genre_id, operation_type, operation_time, login_name)
    SELECT game_id, genre_id, 'DELETE', SYSDATETIME(), ORIGINAL_LOGIN()
    FROM deleted;
END;
GO

-- View-uri
USE LaboratorGestiuneJocuriCRUD;
GO

CREATE OR ALTER VIEW ViewGameGenres
AS
SELECT
    g.game_id,
    g.title AS game_title,
    g.price,
    ge.genre_id,
    ge.name AS genre_name
FROM Games AS g
INNER JOIN GameGenres AS gg ON gg.game_id = g.game_id
INNER JOIN Genres AS ge ON ge.genre_id = gg.genre_id;
GO

CREATE OR ALTER VIEW ViewGenreGameCounts
AS
SELECT
    ge.genre_id,
    ge.name AS genre_name,
    COUNT(gg.game_id) AS game_count
FROM Genres AS ge
LEFT JOIN GameGenres AS gg ON gg.genre_id = ge.genre_id
GROUP BY ge.genre_id, ge.name;
GO

-- Indecsi
CREATE NONCLUSTERED INDEX IX_Games_Title_Price
    ON Games (title, price);

CREATE NONCLUSTERED INDEX IX_GameGenres_GenreId_GameId
    ON GameGenres (genre_id, game_id);
