USE LaboratorGestiuneJocuriCRUD;
GO

CREATE OR ALTER FUNCTION NormalizeRequiredText
(
    @text NVARCHAR(200)
)
RETURNS TABLE
AS
RETURN
(
    SELECT NULLIF(LTRIM(RTRIM(@text)), N'') AS normalized_text
);
GO

-- CRUD Game
CREATE OR ALTER PROCEDURE CreateGame
    @title NVARCHAR(200),
    @description NVARCHAR(MAX),
    @release_date DATE,
    @price DECIMAL(10, 2),
    @game_id INT OUTPUT
AS
BEGIN
    SET NOCOUNT ON;
    SET @game_id = NULL;

    SELECT @title = normalized_text
    FROM NormalizeRequiredText(@title);

    IF @title IS NULL
        THROW 50001, N'Titlul jocului este obligatoriu.', 1;

    INSERT INTO Games (title, description, release_date, price)
    VALUES (@title, @description, @release_date, @price);

    SET @game_id = CONVERT(INT, SCOPE_IDENTITY());
END;
GO

CREATE OR ALTER PROCEDURE ReadGame
    @game_id INT
AS
BEGIN
    SET NOCOUNT ON;

    SELECT game_id, title, description, release_date, price
    FROM Games
    WHERE game_id = @game_id;
END;
GO

CREATE OR ALTER PROCEDURE UpdateGame
    @game_id INT,
    @title NVARCHAR(200),
    @description NVARCHAR(MAX),
    @release_date DATE,
    @price DECIMAL(10, 2),
    @rows_affected INT OUTPUT
AS
BEGIN
    SET NOCOUNT ON;
    SET @rows_affected = 0;

    SELECT @title = normalized_text
    FROM NormalizeRequiredText(@title);

    IF @title IS NULL
        THROW 50001, N'Titlul jocului este obligatoriu.', 1;

    UPDATE Games
    SET title = @title,
        description = @description,
        release_date = @release_date,
        price = @price
    WHERE game_id = @game_id;

    SET @rows_affected = @@ROWCOUNT;
END;
GO

CREATE OR ALTER PROCEDURE DeleteGame
    @game_id INT,
    @rows_affected INT OUTPUT
AS
BEGIN
    SET NOCOUNT ON;
    SET @rows_affected = 0;

    DELETE FROM Games
    WHERE game_id = @game_id;

    SET @rows_affected = @@ROWCOUNT;
END;
GO


-- CRUD Genre
CREATE OR ALTER PROCEDURE CreateGenre
    @name NVARCHAR(50),
    @genre_id INT OUTPUT
AS
BEGIN
    SET NOCOUNT ON;
    SET @genre_id = NULL;

    SELECT @name = normalized_text
    FROM NormalizeRequiredText(@name);

    IF @name IS NULL
        THROW 50002, N'Numele genului este obligatoriu.', 1;

    INSERT INTO Genres (name)
    VALUES (@name);

    SET @genre_id = CONVERT(INT, SCOPE_IDENTITY());
END;
GO

CREATE OR ALTER PROCEDURE ReadGenre
    @genre_id INT
AS
BEGIN
    SET NOCOUNT ON;

    SELECT genre_id, name
    FROM Genres
    WHERE genre_id = @genre_id;
END;
GO

CREATE OR ALTER PROCEDURE UpdateGenre
    @genre_id INT,
    @name NVARCHAR(50),
    @rows_affected INT OUTPUT
AS
BEGIN
    SET NOCOUNT ON;
    SET @rows_affected = 0;

    SELECT @name = normalized_text
    FROM NormalizeRequiredText(@name);

    IF @name IS NULL
        THROW 50002, N'Numele genului este obligatoriu.', 1;

    UPDATE Genres
    SET name = @name
    WHERE genre_id = @genre_id;

    SET @rows_affected = @@ROWCOUNT;
END;
GO

CREATE OR ALTER PROCEDURE DeleteGenre
    @genre_id INT,
    @rows_affected INT OUTPUT
AS
BEGIN
    SET NOCOUNT ON;
    SET @rows_affected = 0;

    DELETE FROM Genres
    WHERE genre_id = @genre_id;

    SET @rows_affected = @@ROWCOUNT;
END;
GO

-- CRUD GameGenre
CREATE OR ALTER PROCEDURE CreateGameGenre
    @game_id INT,
    @genre_id INT,
    @rows_affected INT OUTPUT
AS
BEGIN
    SET NOCOUNT ON;
    SET @rows_affected = 0;

    INSERT INTO GameGenres (game_id, genre_id)
    VALUES (@game_id, @genre_id);

    SET @rows_affected = @@ROWCOUNT;
END;
GO

CREATE OR ALTER PROCEDURE ReadGameGenre
    @game_id INT,
    @genre_id INT
AS
BEGIN
    SET NOCOUNT ON;

    SELECT game_id, genre_id
    FROM GameGenres
    WHERE game_id = @game_id
      AND genre_id = @genre_id;
END;
GO

CREATE OR ALTER PROCEDURE UpdateGameGenre
    @old_game_id INT,
    @old_genre_id INT,
    @new_game_id INT,
    @new_genre_id INT,
    @rows_affected INT OUTPUT
AS
BEGIN
    SET NOCOUNT ON;
    SET @rows_affected = 0;

    UPDATE GameGenres
    SET game_id = @new_game_id,
        genre_id = @new_genre_id
    WHERE game_id = @old_game_id
      AND genre_id = @old_genre_id;

    SET @rows_affected = @@ROWCOUNT;
END;
GO

CREATE OR ALTER PROCEDURE DeleteGameGenre
    @game_id INT,
    @genre_id INT,
    @rows_affected INT OUTPUT
AS
BEGIN
    SET NOCOUNT ON;
    SET @rows_affected = 0;

    DELETE FROM GameGenres
    WHERE game_id = @game_id
      AND genre_id = @genre_id;

    SET @rows_affected = @@ROWCOUNT;
END;
GO
