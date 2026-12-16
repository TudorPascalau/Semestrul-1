-- Curs 9: ~90 de filme reale in tabela filme (din baza de date cinema)
-- Ruleaza intai cinema.sql (creeaza tabela), apoi acest script in Query Tool (F5).
-- Nu sterge nimic si poate fi rulat de mai multe ori: adauga doar titlurile care lipsesc.
-- Bune pentru demonstrarea filtrelor: mai multe filme de acelasi regizor, ani si durate variate.

INSERT INTO filme (titlu, regizor, an, durata)
SELECT v.titlu, v.regizor, v.an, v.durata
FROM (VALUES
    -- Christopher Nolan
    ('Memento', 'Christopher Nolan', 2000, 113),
    ('The Prestige', 'Christopher Nolan', 2006, 130),
    ('The Dark Knight', 'Christopher Nolan', 2008, 152),
    ('Dunkirk', 'Christopher Nolan', 2017, 106),
    ('Tenet', 'Christopher Nolan', 2020, 150),
    -- Quentin Tarantino
    ('Reservoir Dogs', 'Quentin Tarantino', 1992, 99),
    ('Kill Bill: Vol. 1', 'Quentin Tarantino', 2003, 111),
    ('Inglourious Basterds', 'Quentin Tarantino', 2009, 153),
    ('Once Upon a Time in Hollywood', 'Quentin Tarantino', 2019, 161),
    -- Steven Spielberg
    ('Jaws', 'Steven Spielberg', 1975, 124),
    ('E.T. the Extra-Terrestrial', 'Steven Spielberg', 1982, 115),
    ('Jurassic Park', 'Steven Spielberg', 1993, 127),
    ('Schindler''s List', 'Steven Spielberg', 1993, 195),
    ('Saving Private Ryan', 'Steven Spielberg', 1998, 169),
    -- Martin Scorsese
    ('Taxi Driver', 'Martin Scorsese', 1976, 114),
    ('Goodfellas', 'Martin Scorsese', 1990, 146),
    ('The Departed', 'Martin Scorsese', 2006, 151),
    ('The Wolf of Wall Street', 'Martin Scorsese', 2013, 180),
    ('The Irishman', 'Martin Scorsese', 2019, 209),
    -- Stanley Kubrick
    ('2001: A Space Odyssey', 'Stanley Kubrick', 1968, 149),
    ('A Clockwork Orange', 'Stanley Kubrick', 1971, 136),
    ('The Shining', 'Stanley Kubrick', 1980, 146),
    ('Full Metal Jacket', 'Stanley Kubrick', 1987, 116),
    -- Alfred Hitchcock
    ('Rear Window', 'Alfred Hitchcock', 1954, 112),
    ('Vertigo', 'Alfred Hitchcock', 1958, 128),
    ('North by Northwest', 'Alfred Hitchcock', 1959, 136),
    ('Psycho', 'Alfred Hitchcock', 1960, 109),
    -- Francis Ford Coppola
    ('The Godfather', 'Francis Ford Coppola', 1972, 175),
    ('The Godfather Part II', 'Francis Ford Coppola', 1974, 202),
    ('Apocalypse Now', 'Francis Ford Coppola', 1979, 147),
    -- David Fincher
    ('Se7en', 'David Fincher', 1995, 127),
    ('Fight Club', 'David Fincher', 1999, 139),
    ('The Social Network', 'David Fincher', 2010, 120),
    ('Gone Girl', 'David Fincher', 2014, 149),
    -- Ridley Scott
    ('Alien', 'Ridley Scott', 1979, 117),
    ('Blade Runner', 'Ridley Scott', 1982, 117),
    ('Gladiator', 'Ridley Scott', 2000, 155),
    ('The Martian', 'Ridley Scott', 2015, 144),
    -- James Cameron
    ('Aliens', 'James Cameron', 1986, 137),
    ('Terminator 2: Judgment Day', 'James Cameron', 1991, 137),
    ('Titanic', 'James Cameron', 1997, 194),
    ('Avatar', 'James Cameron', 2009, 162),
    -- Denis Villeneuve
    ('Prisoners', 'Denis Villeneuve', 2013, 153),
    ('Sicario', 'Denis Villeneuve', 2015, 121),
    ('Arrival', 'Denis Villeneuve', 2016, 116),
    ('Blade Runner 2049', 'Denis Villeneuve', 2017, 164),
    ('Dune', 'Denis Villeneuve', 2021, 155),
    ('Dune: Part Two', 'Denis Villeneuve', 2024, 166),
    -- Peter Jackson
    ('The Lord of the Rings: The Fellowship of the Ring', 'Peter Jackson', 2001, 178),
    ('The Lord of the Rings: The Two Towers', 'Peter Jackson', 2002, 179),
    ('The Lord of the Rings: The Return of the King', 'Peter Jackson', 2003, 201),
    -- Hayao Miyazaki / Akira Kurosawa / Bong Joon-ho
    ('My Neighbor Totoro', 'Hayao Miyazaki', 1988, 86),
    ('Princess Mononoke', 'Hayao Miyazaki', 1997, 134),
    ('Spirited Away', 'Hayao Miyazaki', 2001, 125),
    ('Rashomon', 'Akira Kurosawa', 1950, 88),
    ('Seven Samurai', 'Akira Kurosawa', 1954, 207),
    ('Memories of Murder', 'Bong Joon-ho', 2003, 131),
    ('Snowpiercer', 'Bong Joon-ho', 2013, 126),
    -- Joel & Ethan Coen / Wes Anderson / Guillermo del Toro / Damien Chazelle
    ('Fargo', 'Joel Coen, Ethan Coen', 1996, 98),
    ('The Big Lebowski', 'Joel Coen, Ethan Coen', 1998, 117),
    ('No Country for Old Men', 'Joel Coen, Ethan Coen', 2007, 122),
    ('Moonrise Kingdom', 'Wes Anderson', 2012, 94),
    ('The Grand Budapest Hotel', 'Wes Anderson', 2014, 99),
    ('Pan''s Labyrinth', 'Guillermo del Toro', 2006, 118),
    ('The Shape of Water', 'Guillermo del Toro', 2017, 123),
    ('Whiplash', 'Damien Chazelle', 2014, 106),
    ('La La Land', 'Damien Chazelle', 2016, 128),
    -- clasice si altele
    ('Citizen Kane', 'Orson Welles', 1941, 119),
    ('Casablanca', 'Michael Curtiz', 1942, 102),
    ('12 Angry Men', 'Sidney Lumet', 1957, 96),
    ('One Flew Over the Cuckoo''s Nest', 'Milos Forman', 1975, 133),
    ('Amadeus', 'Milos Forman', 1984, 160),
    ('Star Wars', 'George Lucas', 1977, 121),
    ('The Empire Strikes Back', 'Irvin Kershner', 1980, 124),
    ('Back to the Future', 'Robert Zemeckis', 1985, 116),
    ('Forrest Gump', 'Robert Zemeckis', 1994, 142),
    ('The Silence of the Lambs', 'Jonathan Demme', 1991, 118),
    ('The Shawshank Redemption', 'Frank Darabont', 1994, 142),
    ('The Matrix', 'Lana Wachowski, Lilly Wachowski', 1999, 136),
    ('Amelie', 'Jean-Pierre Jeunet', 2001, 122),
    ('Mad Max: Fury Road', 'George Miller', 2015, 120),
    ('Get Out', 'Jordan Peele', 2017, 104),
    -- film romanesc
    ('A fost sau n-a fost?', 'Corneliu Porumboiu', 2006, 89),
    ('Politist, adjectiv', 'Corneliu Porumboiu', 2009, 115),
    ('Marti, dupa Craciun', 'Radu Muntean', 2010, 99),
    ('Dupa dealuri', 'Cristian Mungiu', 2012, 152),
    ('Bacalaureat', 'Cristian Mungiu', 2016, 128),
    ('R.M.N.', 'Cristian Mungiu', 2022, 125),
    ('Pozitia copilului', 'Calin Peter Netzer', 2013, 112),
    ('Aferim!', 'Radu Jude', 2015, 108),
    ('Babardeala cu bucluc sau porno balamuc', 'Radu Jude', 2021, 106),
    ('Sieranevada', 'Cristi Puiu', 2016, 173)
) AS v(titlu, regizor, an, durata)
WHERE NOT EXISTS (SELECT 1 FROM filme f WHERE f.titlu = v.titlu);

SELECT COUNT(*) AS total_filme FROM filme;
