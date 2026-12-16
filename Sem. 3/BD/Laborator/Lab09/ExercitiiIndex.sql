USE LaboratorGestiuneJocuri;
GO

-- creare index nonclustered simplu
CREATE INDEX IX_Games_Price ON Games(price);

--creare index nonclustered multicoloana
CREATE INDEX IX_Games_title_ReleaseDate ON Games(title, release_date);

--creare index nonclustered unic
CREATE UNIQUE INDEX IX_Games_Title ON Games(title);

-- incercare creare index clustered
-- CREATE CLUSTERED INDEX IX_Games_ReleaseDate ON Games(release_date);
-- nu merge pt ca avem deja 1 clustered index pe primary key (game_id)


SELECT game_id, price FROM Games
WHERE price = 59.99;

DROP INDEX IX_Games_Price ON Games;
DROP INDEX IX_Games_title_ReleaseDate ON Games;
DROP INDEX IX_Games_Title ON Games;


