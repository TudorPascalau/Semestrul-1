CREATE DATABASE Model2;
GO

USE Model2;
GO

CREATE Table Abonamente (
    abonament_id INT PRIMARY KEY IDENTITY(1,1),
    tip VARCHAR(50) NOT NULL
);
GO

CREATE TABLE Utilizatori (
    user_id INT PRIMARY KEY IDENTITY(1,1),
    nume VARCHAR(100) NOT NULL,
    prenume VARCHAR(100) NOT NULL,
    email VARCHAR(100) NOT NULL,
    abonament_id INT FOREIGN KEY REFERENCES Abonamente(abonament_id)
);
GO

CREATE TABLE Cursuri (
    curs_id INT PRIMARY KEY IDENTITY(1,1),
    denumire VARCHAR(100) NOT NULL,
);

CREATE TABLE Lectii (
    lectie_id INT PRIMARY KEY IDENTITY(1,1),
    titlu VARCHAR(100) NOT NULL,
    puncte_xp INT NOT NULL CHECK (puncte_xp > 0),
    curs_id INT FOREIGN KEY REFERENCES Cursuri(curs_id),
);

CREATE TABLE Finalizari (
    finalizare_id INT PRIMARY KEY IDENTITY(1,1),
    user_id INT FOREIGN KEY REFERENCES Utilizatori(user_id),
    lectie_id INT FOREIGN KEY REFERENCES Lectii(lectie_id),
    data DATETIME NOT NULL DEFAULT GETDATE(),

    UNIQUE(user_id, lectie_id)
);
GO

INSERT INTO Abonamente(tip) VALUES ('Free'), ('Super');

INSERT INTO Utilizatori(nume, prenume, email, abonament_id) VALUES
('Popescu', 'Ion', 'ion@gmail.com', 1),
('Ionescu', 'Maria', 'maria@gmail.com', 2),
('Vasile', 'Ana', 'ana@email.com', 2),
('Radu', 'Mihai', 'mihai@email.com', 1);

INSERT INTO Cursuri(denumire) VALUES
('Spaniola'),
('Franceza'),
('Japoneza');

INSERT INTO Lectii(titlu, puncte_xp, curs_id) VALUES
('Introducere in Spaniola', 10, 1),
('Mancare in Spaniola', 15, 1),
('Bonjour', 10, 2),
('Alfabetul Hiragana', 20, 3);

INSERT INTO Finalizari(user_id, lectie_id) VALUES
(1, 1),
(1, 2),
(2, 3),
(3, 4),
(4, 1);
GO

CREATE OR ALTER PROCEDURE Finalizare_Lectie
    @user_id INT,
    @lectie_id INT
AS
BEGIN
    IF EXISTS (
        SELECT * FROM Finalizari
        WHERE user_id = @user_id AND lectie_id = @lectie_id
    )
    BEGIN
        DECLARE @nume VARCHAR(100), @prenume VARCHAR(100),
                @titlu VARCHAR(100);
        SELECT @nume = nume, @prenume = prenume
        FROM Utilizatori
        WHERE user_id = @user_id;

        SELECT @titlu = titlu
        FROM Lectii
        WHERE lectie_id = @lectie_id;

        PRINT ISNULL(@nume, '') + ' ' + ISNULL(@prenume, '') + ' a finalizat deja lectia ' + ISNULL(@titlu, '');
        RETURN 1;
    END

    INSERT INTO Finalizari(user_id, lectie_id, data)
    VALUES (@user_id, @lectie_id, GETDATE());

    RETURN 0;

END;
GO

CREATE OR ALTER VIEW VW_Lectii_Salvare_Streak AS
SELECT
    DATEPART(HOUR, data) AS Ora,
    COUNT(*) AS Nr_Lectii_Finalizate
FROM Finalizari
WHERE DATEPART(HOUR, data) BETWEEN 20 AND 23
GROUP BY DATEPART(HOUR, data)
GO


DECLARE @cod_retur INT;

EXEC @cod_retur = Finalizare_Lectie 1, 3;
SELECT @cod_retur AS [cod_retur_success];

EXEC @cod_retur = Finalizare_Lectie 1, 1;
SELECT @cod_retur AS [cod_retur_eroare];

SELECT * FROM VW_Lectii_Salvare_Streak
ORDER BY Ora;
GO
