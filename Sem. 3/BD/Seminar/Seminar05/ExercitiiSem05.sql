Use ParcDistractii;
GO

--Exemplu de index nonclustered unique definit pe o singură coloana:
CREATE UNIQUE INDEX IX_Categorii_nume_desc_uq ON Categorii 
(nume DESC);

--Exemplu de definire a unui index nonclustered unique pe o singură coloană cu opțiunea IGNORE_DUP_KEY=ON:
CREATE UNIQUE INDEX IX_Vizitatori_email_asc_uq
ON Vizitatori (email ASC) WITH (IGNORE_DUP_KEY=ON);

--Exemplu de definire a unui index nonclustered non unique single column:
CREATE INDEX IX_Sectiuni_nume_desc ON Sectiuni (nume DESC);
--Indexul definit mai sus va putea fi folosit pentru ambele interogări de mai jos:
SELECT nume FROM Sectiuni ORDER BY nume DESC;
SELECT nume FROM Sectiuni ORDER BY nume ASC;

--Exemplu de definire a unui index nonclustered non unique multi-column:
CREATE INDEX IX_Atractii_varsta_min_asc_nume_asc ON Atractii 
(varsta_minima ASC, nume ASC); 
--Indexul definit mai sus va putea fi folosit pentru sortare în cazul interogărilor de mai jos:
SELECT varsta_minima, nume FROM Atractii ORDER BY varsta_minima ASC, nume ASC;
SELECT varsta_minima, nume FROM Atractii ORDER BY varsta_minima DESC, nume DESC;
SELECT varsta_minima, nume FROM Atractii ORDER BY varsta_minima ASC;
SELECT varsta_minima, nume FROM Atractii ORDER BY varsta_minima DESC;

--Indexul IX_Atractii_varsta_min_asc_nume_asc definit anterior nu va putea fi folosit pentru sortare în cazul interogărilor de mai jos:
SELECT varsta_minima, nume FROM Atractii ORDER BY varsta_minima ASC, nume DESC;
SELECT varsta_minima, nume FROM Atractii ORDER BY varsta_minima DESC, nume ASC;
SELECT varsta_minima, nume FROM Atractii ORDER BY nume ASC, varsta_minima DESC;
SELECT varsta_minima, nume FROM Atractii ORDER BY nume DESC, varsta_minima ASC;

--Exemplu de definire a unui index nonclustered non unique single column filtered:
CREATE INDEX IX_Atractii_nume_asc_filtered ON Atractii 
(nume ASC) WHERE nume > 'C';

--Indexul IX_Atractii_nume_asc_filtered va putea fi folosit pentru următoarele interogări:
SELECT nume, descriere FROM Atractii WHERE nume >'C';
SELECT nume, descriere FROM Atractii WHERE nume >'E';
--Indexul IX_Atractii_nume_asc_filtered  nu va putea fi folosit pentru următoarele interogări:
SELECT nume, descriere FROM Atractii WHERE nume <'C';
SELECT nume, descriere FROM Atractii;


