USE LaboratorGestiuneJocuri;
GO

INSERT INTO Genres (name)
VALUES (N'Indie'), (N'Shooter'), (N'Platformer'), (N'Roguelike');

INSERT INTO Games (title, description, release_date, price)
VALUES
    (N'Celeste', N'A precision platformer.', NULL, 19.99),
    (N'Hades', N'An action roguelike.', NULL, 24.99);

INSERT INTO GameGenres (game_id, genre_id)
SELECT G.game_id, GE.genre_id
FROM (VALUES
    (N'Celeste', N'Indie'),
    (N'Celeste', N'Platformer'),
    (N'Hades', N'Action'),
    (N'Hades', N'Roguelike'),
    (N'Half-Life 2', N'Shooter')
) AS V(title, genre_name)
INNER JOIN Games G ON G.title = V.title
INNER JOIN Genres GE ON GE.name = V.genre_name;

-- Adăugăm încă o sesiune pentru o pereche utilizator–joc existentă.
INSERT INTO GameSessions (user_id, game_id, started_at, ended_at)
SELECT TOP (1) user_id, game_id,
       DATEADD(DAY, 1, started_at),
       DATEADD(MINUTE, 45, DATEADD(DAY, 1, started_at))
FROM GameSessions
ORDER BY session_id DESC;
GO
