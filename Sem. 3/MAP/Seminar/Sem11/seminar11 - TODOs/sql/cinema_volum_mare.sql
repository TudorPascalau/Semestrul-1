-- Curs 9: de ce avem nevoie de paginare? -> un volum mare de filme generate
-- Ruleaza in Query Tool (F5) pe baza cinema, dupa cinema.sql.
-- Filmele generate au titlul de forma "<Adjectiv> <Substantiv> #123",
-- dupa "#" pot fi recunoscute si sterse la final (pasul 4).

-- 1. Genereaza 200 000 de filme (schimba numarul daca vrei mai multe/mai putine)
INSERT INTO filme (titlu, regizor, an, durata)
SELECT
    (ARRAY['The Last','The Silent','Dark','Lost','Red','Golden','Broken','Hidden','Wild','Eternal',
           'Midnight','Secret','Frozen','Burning','Lonely'])[1 + floor(random() * 15)::int]
        || ' ' ||
    (ARRAY['River','Night','City','Road','Garden','Island','Mirror','Dream','Storm','Kingdom',
           'Shadow','Journey','Winter','Station','Letter'])[1 + floor(random() * 15)::int]
        || ' #' || n                                                        AS titlu,
    (ARRAY['Ana Popescu','Mihai Ionescu','Elena Dumitru','Andrei Stan','Ioana Marin',
           'Radu Georgescu','Maria Constantin','Vlad Stoica','Clara Moreau','Lukas Weber',
           'Sofia Rossi','Hiro Tanaka','Emma Clarke','Diego Santos','Nora Lindqvist'])[1 + floor(random() * 15)::int]
                                                                            AS regizor,
    1950 + floor(random() * 76)::int                                        AS an,      -- 1950..2025
    75 + floor(random() * 126)::int                                         AS durata   -- 75..200 min
FROM generate_series(1, 200000) AS n;

SELECT COUNT(*) AS total_filme FROM filme;

-- 2. Demonstratii (ruleaza cate o interogare: selecteaz-o si apasa F5)
--    Uita-te la "Execution Time" de la final si la randurile intoarse.

-- 2a. FARA paginare: aducem TOATE filmele (asta ar face findAll() + TableView)
EXPLAIN ANALYZE SELECT * FROM filme ORDER BY id;

-- 2b. CU paginare: doar o pagina de 10 (asta face findAllOnPage)
EXPLAIN ANALYZE SELECT * FROM filme ORDER BY id LIMIT 10 OFFSET 0;

-- 2c. Filtru + paginare: conditiile se evalueaza in DB, vine doar pagina ceruta
EXPLAIN ANALYZE SELECT * FROM filme
WHERE regizor ILIKE '%popescu%' AND an > 2000
ORDER BY id LIMIT 10 OFFSET 0;

-- 2d. Ultimele pagini: OFFSET mare inseamna ca DB-ul parcurge si arunca toate randurile dinainte
EXPLAIN ANALYZE SELECT * FROM filme ORDER BY id LIMIT 10 OFFSET 199990;

-- 3. (optional) Index pe an: compara 2e inainte si dupa CREATE INDEX
--    2e. sortare dupa an, prima pagina
EXPLAIN ANALYZE SELECT * FROM filme ORDER BY an, id LIMIT 10;
-- CREATE INDEX IF NOT EXISTS idx_filme_an ON filme (an, id);
-- DROP INDEX IF EXISTS idx_filme_an;

-- 4. Curatenie: sterge filmele generate (raman doar cele reale)
-- DELETE FROM filme WHERE titlu LIKE '% #%';
