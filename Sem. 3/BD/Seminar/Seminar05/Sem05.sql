USE Blog224;
SELECT * FROM Utilizatori;
SELECT nume_utilizator FROM Utilizatori
WHERE email='bob@gmail.com';

SELECT email FROM Utilizatori
WHERE parola='12wea32dfawfe';

--crearea unui index nonclustered pe parola
CREATE INDEX IX_Utilizatori_parola_asc ON Utilizatori
(parola ASC);

--stergerea indexului creat anterior
DROP INDEX IX_Utilizatori_parola_asc ON Utilizatori;

--crearea unui index nonclustered multi-column
CREATE INDEX IX_Utilizatori_parola_asc_email_asc ON Utilizatori
(parola ASC, email ASC);

SELECT email, parola FROM Utilizatori
ORDER BY parola ASC, email DESC;
