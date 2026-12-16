USE LaboratorGestiuneJocuriCRUD;
GO

DECLARE @game_id INT, @genre_id INT, @new_genre_id INT, @rows INT;

-- Games
EXEC CreateGame N'Joc demo Lab 5', NULL, NULL, 39.99, @game_id OUTPUT;
EXEC ReadGame @game_id;

EXEC UpdateGame @game_id, N'Joc demo actualizat', NULL, NULL, 49.99,
    @rows OUTPUT;
EXEC ReadGame @game_id;

-- Genres
EXEC CreateGenre N'Gen demo Lab 5', @genre_id OUTPUT;
EXEC ReadGenre @genre_id;

EXEC UpdateGenre @genre_id, N'Gen demo actualizat', @rows OUTPUT;
EXEC ReadGenre @genre_id;

EXEC CreateGenre N'Al doilea gen demo', @new_genre_id OUTPUT;

-- GameGenres
EXEC CreateGameGenre @game_id, @genre_id, @rows OUTPUT;
EXEC ReadGameGenre @game_id, @genre_id;

EXEC UpdateGameGenre @game_id, @genre_id, @game_id, @new_genre_id,
    @rows OUTPUT;
EXEC ReadGameGenre @game_id, @new_genre_id;

-- View uri
SELECT game_title, price, genre_name
FROM ViewGameGenres
WHERE game_id = @game_id;

SELECT genre_name, game_count
FROM ViewGenreGameCounts
WHERE genre_id IN (@genre_id, @new_genre_id)
ORDER BY genre_id;

-- Indecsi
SELECT game_id, game_title, price, genre_name
FROM ViewGameGenres
WHERE game_title = N'Joc demo actualizat'
  AND price BETWEEN 40 AND 60;

SELECT genre_id, genre_name, game_count
FROM ViewGenreGameCounts
WHERE genre_id = @new_genre_id;

SELECT genre_id, genre_name, game_count
FROM ViewGenreGameCounts
WHERE genre_name = N'Al doilea gen demo';

-- Delete
EXEC DeleteGameGenre @game_id, @new_genre_id, @rows OUTPUT;
EXEC DeleteGame @game_id, @rows OUTPUT;
EXEC DeleteGenre @genre_id, @rows OUTPUT;
EXEC DeleteGenre @new_genre_id, @rows OUTPUT;

-- Dupa delete, 0 randuri
EXEC ReadGameGenre @game_id, @new_genre_id;
EXEC ReadGame @game_id;
EXEC ReadGenre @genre_id;

-- Triggere / logging
SELECT *
FROM GamesLog
WHERE game_id = @game_id
ORDER BY log_id;

SELECT *
FROM GenresLog
WHERE genre_id = @genre_id
ORDER BY log_id;

SELECT *
FROM GameGenresLog
WHERE game_id = @game_id
ORDER BY log_id;
