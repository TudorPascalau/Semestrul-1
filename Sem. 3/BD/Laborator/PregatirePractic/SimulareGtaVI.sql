CREATE DATABASE SimulareGTAVI;
GO

USE SimulareGTAVI;
GO

CREATE TABLE Zone(
    id_zona INT PRIMARY KEY IDENTITY(1,1),
    nume NVARCHAR(50)
);
GO

CREATE TABLE Personaje(
    id_personaj INT PRIMARY KEY IDENTITY(1,1),
    nume NVARCHAR(50),
    porecla NVARCHAR(50)
);
GO

CREATE TABLE Misiuni(
    id_misiune INT PRIMARY KEY IDENTITY(1,1),
    titlu NVARCHAR(50),
    recompensa INT CHECK (recompensa > 0),
    id_zona INT FOREIGN KEY REFERENCES Zone(id_zona)
);
GO

CREATE TABLE FinalizariMisiuni(
    id_personaj INT FOREIGN KEY REFERENCES Personaje(id_personaj),
    id_misiune INT FOREIGN KEY REFERENCES Misiuni(id_misiune),
    timp_secunde INT CHECK (timp_secunde > 0),

    PRIMARY KEY(id_personaj, id_misiune)
);
GO

INSERT INTO Zone(nume) VALUES
('Capri'),
('Key Lento'),
('Ocean Beach'),
('Port Gellhorn'),
('Hamnet');
GO

SELECT * FROM Zone;
GO

INSERT INTO Personaje(nume, porecla) VALUES
('Jason', 'Jay'),
('Lucia', 'Lu'),
('Tommy Vercetii', 'T');
GO

SELECT * FROM Personaje
GO

INSERT INTO Misiuni(titlu, recompensa, id_zona) VALUES
('Gone Fishing', 500, 2),
('Breakfast Run', 3000, 4),
('Credit Check', 15000, 3);
GO

SELECT * FROM Misiuni;
GO

INSERT INTO FinalizariMisiuni(id_personaj, id_misiune, timp_secunde) VALUES
(1, 1, 900),
(1, 2, 600),
(2, 3, 1200);
GO

SELECT * FROM FinalizariMisiuni;
GO

CREATE OR ALTER PROCEDURE FinalizareMisiune
    @id_personaj INT,
    @id_misiune INT,
    @timp_secunde INT
AS
BEGIN
    IF EXISTS(
        SELECT * FROM FinalizariMisiuni
        WHERE id_personaj = @id_personaj AND id_misiune = @id_misiune
    )
    BEGIN
        UPDATE FinalizariMisiuni SET timp_secunde = @timp_secunde
        WHERE id_personaj = @id_personaj AND id_misiune = @id_misiune
    END

    ELSE
    BEGIN
        INSERT INTO FinalizariMisiuni(id_personaj, id_misiune, timp_secunde)
        VALUES (@id_personaj, @id_misiune, @timp_secunde);
    END

END;
GO

SELECT * FROM FinalizariMisiuni;
EXEC FinalizareMisiune 1, 1, 850;
EXEC FinalizareMisiune 2, 2, 700;
EXEC FinalizareMisiune 3, 2, 600;
GO

CREATE OR ALTER VIEW VW_Misiuni_Finalizate_All AS
SELECT M.titlu
FROM Misiuni M
INNER JOIN FinalizariMisiuni F ON F.id_misiune = M.id_misiune
GROUP BY M.id_misiune, M.titlu
HAVING COUNT(F.id_personaj) = (SELECT COUNT(*) FROM Personaje)
GO

SELECT * FROM VW_Misiuni_Finalizate_All
