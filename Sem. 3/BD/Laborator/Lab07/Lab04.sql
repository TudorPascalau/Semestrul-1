USE LaboratorGestiuneJocuri;
GO

-- Tabela legaturi eliminate
CREATE TABLE Legaturi_Eliminate
(
    NumeTabelSt VARCHAR(30) NOT NULL,
    IdSt VARCHAR(50) NOT NULL,
    NumeTabelDr VARCHAR(30) NOT NULL,
    IdDr VARCHAR(50) NOT NULL
);
GO

-- UserGames / GameSessions; 1:N -> N:1
ALTER TABLE UserGames ADD last_session_id INT NULL;

ALTER TABLE GameSessions ADD CONSTRAINT UQ_GameSessions_Session_Game
    UNIQUE (session_id, game_id);
GO

UPDATE UG
SET last_session_id = (
    SELECT MAX(GS.session_id)
    FROM GameSessions GS
    WHERE GS.user_id = UG.user_id AND GS.game_id = UG.game_id
)
FROM UserGames UG;

INSERT INTO Legaturi_Eliminate
SELECT 'UserGames', CONCAT('(', GS.user_id, ', ', GS.game_id, ')'),
       'GameSessions', CAST(GS.session_id AS VARCHAR(50))
FROM GameSessions GS
INNER JOIN UserGames UG
    ON UG.user_id = GS.user_id AND UG.game_id = GS.game_id
WHERE GS.session_id <> UG.last_session_id;

ALTER TABLE UserGames ADD CONSTRAINT FK_UserGames_LastGameSession
    FOREIGN KEY (last_session_id, game_id)
    REFERENCES GameSessions (session_id, game_id);

ALTER TABLE GameSessions ADD CONSTRAINT FK_GameSessions_Games
    FOREIGN KEY (game_id) REFERENCES Games (game_id);

ALTER TABLE GameSessions DROP CONSTRAINT FK_GameSessions_UserGames;
ALTER TABLE GameSessions DROP COLUMN user_id;
GO

-- Users / Reviews; 1:N -> M:N
ALTER TABLE Reviews ADD CONSTRAINT UQ_Reviews_Review_Game
    UNIQUE (review_id, game_id);

CREATE TABLE ReviewAuthors
(
    review_id INT NOT NULL,
    user_id INT NOT NULL,
    game_id INT NOT NULL,

    CONSTRAINT PK_ReviewAuthors PRIMARY KEY (review_id, user_id),
    CONSTRAINT UQ_ReviewAuthors_User_Game UNIQUE (user_id, game_id),
    CONSTRAINT FK_ReviewAuthors_Users
        FOREIGN KEY (user_id) REFERENCES Users (user_id),
    CONSTRAINT FK_ReviewAuthors_Reviews
        FOREIGN KEY (review_id, game_id) REFERENCES Reviews (review_id, game_id)
);
GO

INSERT INTO ReviewAuthors (review_id, user_id, game_id)
SELECT review_id, user_id, game_id
FROM Reviews;

-- Genres / Games; M:N -> 1:N
ALTER TABLE Games ADD genre_id INT NULL;
GO

UPDATE G
SET genre_id = (
    SELECT MAX(GG.genre_id)
    FROM GameGenres GG
    WHERE GG.game_id = G.game_id
)
FROM Games G;

INSERT INTO Legaturi_Eliminate
SELECT 'Genres', CAST(GG.genre_id AS VARCHAR(50)),
       'Games', CAST(GG.game_id AS VARCHAR(50))
FROM GameGenres GG
INNER JOIN Games G ON G.game_id = GG.game_id
WHERE GG.genre_id <> G.genre_id;

ALTER TABLE Games ADD CONSTRAINT FK_Games_Genres
    FOREIGN KEY (genre_id) REFERENCES Genres (genre_id);

DROP TABLE GameGenres;


-- Orders / OrderItems; 1:N -> 1:1
INSERT INTO Legaturi_Eliminate
SELECT 'Orders', CAST(OI.order_id AS VARCHAR(50)),
       'OrderItems', CONCAT('(', OI.order_id, ', ', OI.game_id, ')')
FROM OrderItems OI
WHERE OI.game_id < (
    SELECT MAX(OI2.game_id)
    FROM OrderItems OI2
    WHERE OI2.order_id = OI.order_id
);

ALTER TABLE OrderItems ADD order_item_id INT IDENTITY(1,1);
GO

ALTER TABLE OrderItems DROP CONSTRAINT PK_OrderItems, FK_OrderItems_Orders;

ALTER TABLE OrderItems ADD CONSTRAINT PK_OrderItems
    PRIMARY KEY (order_item_id);

ALTER TABLE OrderItems ALTER COLUMN order_id INT NULL;
GO

UPDATE OI
SET order_id = NULL
FROM OrderItems OI
WHERE OI.game_id < (
    SELECT MAX(OI2.game_id)
    FROM OrderItems OI2
    WHERE OI2.order_id = OI.order_id
);

ALTER TABLE OrderItems ADD CONSTRAINT FK_OrderItems_Orders
    FOREIGN KEY (order_id) REFERENCES Orders (order_id);

CREATE UNIQUE INDEX UX_OrderItems_Order
    ON OrderItems (order_id)
    WHERE order_id IS NOT NULL;
GO

SELECT * FROM Legaturi_Eliminate;
