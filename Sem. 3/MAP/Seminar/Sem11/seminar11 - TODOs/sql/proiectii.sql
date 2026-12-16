-- Seminar 11: proiectiile filmelor (baza de date cinema)
-- Ruleaza intai cinema.sql (tabela filme), apoi acest script in Query Tool (F5).
-- Datele de test se adauga doar daca tabela proiectii este goala.

CREATE TABLE IF NOT EXISTS proiectii (
    id             BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    film_id        BIGINT        NOT NULL REFERENCES filme (id) ON DELETE CASCADE,
    data_ora       TIMESTAMP     NOT NULL,
    sala           VARCHAR(20)   NOT NULL,
    pret           NUMERIC(6, 2) NOT NULL CHECK (pret > 0),
    capacitate     INT           NOT NULL CHECK (capacitate > 0),
    locuri_libere  INT           NOT NULL,
    CHECK (locuri_libere BETWEEN 0 AND capacitate)   -- nu se vand mai multe bilete decat locuri
);

-- filmul se cauta dupa titlu (id-urile pot diferi de la o baza de date la alta)
INSERT INTO proiectii (film_id, data_ora, sala, pret, capacitate, locuri_libere)
SELECT f.id, v.data_ora, v.sala, v.pret, v.capacitate, v.locuri_libere
FROM (VALUES
    -- octombrie 2026 (trecute)
    ('Inception',                     TIMESTAMP '2026-10-03 18:00', 'Sala 1', 30.00, 120,  12),
    ('Pulp Fiction',                  TIMESTAMP '2026-10-04 21:00', 'Sala 2', 25.00,  80,  30),
    ('Spirited Away',                 TIMESTAMP '2026-10-10 16:00', 'Sala 3', 20.00,  50,   8),
    ('Interstellar',                  TIMESTAMP '2026-10-10 20:30', 'Sala 1', 35.00, 120,   0),
    ('4 luni, 3 saptamani si 2 zile', TIMESTAMP '2026-10-15 19:00', 'Sala 3', 20.00,  50,  27),
    ('Parasite',                      TIMESTAMP '2026-10-24 19:00', 'Sala 2', 25.00,  80,  21),
    ('The Dark Knight',               TIMESTAMP '2026-10-31 21:00', 'Sala 1', 30.00, 120,   4),
    -- noiembrie 2026 (trecute)
    ('Oppenheimer',                   TIMESTAMP '2026-11-01 18:30', 'Sala 1', 40.00, 120,   5),
    ('Oppenheimer',                   TIMESTAMP '2026-11-08 18:30', 'Sala 1', 40.00, 120,   0),
    ('Bacalaureat',                   TIMESTAMP '2026-11-12 19:00', 'Sala 3', 20.00,  50,  18),
    ('Moartea domnului Lazarescu',    TIMESTAMP '2026-11-14 17:00', 'Sala 3', 20.00,  50,  35),
    ('Arrival',                       TIMESTAMP '2026-11-15 20:00', 'Sala 2', 30.00,  80,  26),
    ('Django Unchained',              TIMESTAMP '2026-11-21 21:00', 'Sala 2', 30.00,  80,  10),
    ('La La Land',                    TIMESTAMP '2026-11-22 18:00', 'Sala 2', 30.00,  80,   0),
    ('Inception',                     TIMESTAMP '2026-11-28 20:00', 'Sala 1', 30.00, 120,  44),
    -- decembrie 2026 (unele trecute, altele viitoare)
    ('Dune: Part Two',                TIMESTAMP '2026-12-01 19:00', 'Sala 1', 40.00, 120,   7),
    ('Interstellar',                  TIMESTAMP '2026-12-02 19:30', 'Sala 1', 35.00, 120,  60),
    ('Parasite',                      TIMESTAMP '2026-12-05 18:00', 'Sala 3', 25.00,  50,   3),
    ('Pulp Fiction',                  TIMESTAMP '2026-12-06 21:00', 'Sala 2', 25.00,  80,  80),
    ('Jurassic Park',                 TIMESTAMP '2026-12-07 16:00', 'Sala 2', 25.00,  80,  52),
    ('Oppenheimer',                   TIMESTAMP '2026-12-12 18:30', 'Sala 1', 40.00, 120,  97),
    ('Django Unchained',              TIMESTAMP '2026-12-13 20:00', 'Sala 2', 30.00,  80,   1),
    ('R.M.N.',                        TIMESTAMP '2026-12-14 19:00', 'Sala 3', 20.00,  50,  44),
    ('Moartea domnului Lazarescu',    TIMESTAMP '2026-12-19 17:00', 'Sala 3', 20.00,  50,  50),
    ('Kill Bill: Vol. 1',             TIMESTAMP '2026-12-20 21:00', 'Sala 2', 30.00,  80,  75),
    ('Spirited Away',                 TIMESTAMP '2026-12-27 16:00', 'Sala 3', 20.00,  50,  12),
    -- ianuarie 2027 (viitoare)
    ('Inception',                     TIMESTAMP '2027-01-09 18:00', 'Sala 1', 35.00, 120, 120),
    ('Interstellar',                  TIMESTAMP '2027-01-10 20:00', 'Sala 1', 35.00, 120, 115),
    ('4 luni, 3 saptamani si 2 zile', TIMESTAMP '2027-01-16 19:00', 'Sala 3', 20.00,  50,  50),
    ('Dune: Part Two',                TIMESTAMP '2027-01-17 19:00', 'Sala 1', 40.00, 120,  90),
    ('Parasite',                      TIMESTAMP '2027-01-23 21:00', 'Sala 2', 25.00,  80,  78),
    ('La La Land',                    TIMESTAMP '2027-01-24 18:00', 'Sala 2', 30.00,  80,  66)
) AS v(titlu, data_ora, sala, pret, capacitate, locuri_libere)
JOIN filme f ON f.titlu = v.titlu
WHERE NOT EXISTS (SELECT 1 FROM proiectii)
ORDER BY v.data_ora;   -- id-urile generate urmeaza ordinea cronologica

-- verificare: biletele vandute si incasarile pe proiectie
SELECT p.id, f.titlu, f.regizor, p.data_ora, p.sala, p.pret, p.capacitate, p.locuri_libere,
       p.capacitate - p.locuri_libere                AS bilete_vandute,
       (p.capacitate - p.locuri_libere) * p.pret     AS incasari
FROM proiectii p JOIN filme f ON f.id = p.film_id
ORDER BY p.data_ora;
