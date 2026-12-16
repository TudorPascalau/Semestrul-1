CREATE DATABASE Model3;
GO

USE Model3;
GO

CREATE TABLE Orase(
    id_oras INT PRIMARY KEY IDENTITY(1,1),
    nume NVARCHAR(50) NOT NULL
);
GO

CREATE TABLE Copii(
    id_copil INT PRIMARY KEY IDENTITY(1,1),
    nume NVARCHAR(50) NOT NULL,
    prenume NVARCHAR(50) NOT NULL,
    varsta INT NOT NULL,
    id_oras INT FOREIGN KEY REFERENCES Orase(id_oras)
);
GO

CREATE TABLE Cadouri(
    id_cadou INT PRIMARY KEY IDENTITY(1,1),
    denumire NVARCHAR(50) NOT NULL,
    pret DECIMAL(10,2) NOT NULL CHECK (pret > 0)
);
GO

CREATE TABLE Livrari(
    id_copil INT FOREIGN KEY REFERENCES Copii(id_copil),
    id_cadou INT FOREIGN KEY REFERENCES Cadouri(id_cadou),
    cantitate INT NOT NULL CHECK (cantitate > 0),

    PRIMARY KEY (id_copil, id_cadou)
);
GO

INSERT INTO Orase (nume) VALUES 
('Bucuresti'),
('Cluj-Napoca'),
('Timisoara'),
('Iasi'),
('Arad');

INSERT INTO Copii (nume, prenume, varsta, id_oras) VALUES 
('Popescu', 'Andrei', 7, 1),
('Ionescu', 'Maria', 5, 2),
('Georgescu', 'Ion', 6, 3),
('Dumitrescu', 'Elena', 8, 4),
('Stanescu', 'Alexandru', 7, 5);

INSERT INTO Cadouri (denumire, pret) VALUES 
('Masinuta', 50.00),
('Cartea de povesti', 30.00),
('Puzzle', 40.00),
('Carte de colorat', 60.00),
('Papusa', 45.00);

INSERT INTO Livrari (id_copil, id_cadou, cantitate) VALUES 
(1, 1, 1),
(2, 2, 2),
(3, 3, 1),
(4, 4, 3),
(5, 5, 1);
GO

CREATE OR ALTER PROCEDURE AdaugaLivrare
    @id_copil INT,
    @id_cadou INT,
    @cantitate INT
AS
BEGIN

    IF EXISTS(
        SELECT *
        FROM Livrari
        WHERE id_copil = @id_copil AND id_cadou = @id_cadou
    )
    BEGIN
        DECLARE @cantitate_existenta INT;

        SELECT @cantitate_existenta = cantitate
        FROM Livrari
        WHERE id_copil = @id_copil AND id_cadou = @id_cadou

        UPDATE Livrari
        SET cantitate = @cantitate_existenta + @cantitate
        WHERE id_copil = @id_copil AND id_cadou = @id_cadou

    END;
    ELSE
    BEGIN
        INSERT INTO Livrari (id_copil, id_cadou, cantitate)
        VALUES (@id_copil, @id_cadou, @cantitate)
    END
END;
GO

CREATE OR ALTER FUNCTION LivrariDinOras(@nume_oras NVARCHAR(50))
RETURNS TABLE
AS
RETURN
(
    SELECT
        o.nume AS oras,
        c.nume AS nume_copil,
        c.prenume AS prenume_copil,
        ca.denumire AS cadou,
        l.cantitate,
        l.cantitate * ca.pret AS valoare
    FROM Orase o
    INNER JOIN Copii c ON c.id_oras = o.id_oras
    INNER JOIN Livrari l ON l.id_copil = c.id_copil
    INNER JOIN Cadouri ca ON ca.id_cadou = l.id_cadou
    WHERE o.nume = @nume_oras
);
GO

SELECT *
FROM LivrariDinOras(N'Cluj-Napoca');
