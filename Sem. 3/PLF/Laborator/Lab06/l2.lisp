;; Extrage subarborele stang din lista de perechi (nod, numar de copii).
;; parcurgeSt(L: list, nv: integer, nm: integer) -> list
;; L: lista ramasa de parcurs, initial fara perechea radacinii
;; nv: numarul de noduri deja parcurse in subarborele stang
;; nm: numarul de muchii de la nodurile deja parcurse catre copiii lor
(defun parcurgeSt (L nv nm)
	(cond
		((null L) nil)
		((equal nv (+ nm 1)) nil)
		(t (cons (car L) 
				 (cons (cadr L) (parcurgeSt (cddr L) (+ nv 1) (+ nm (cadr L))))))
	)
)

;; Sare peste subarborele stang si returneaza lista subarborelui drept.
;; parcurgeDr(L: list, nv: integer, nm: integer) -> list
;; L: lista ramasa de parcurs, initial fara perechea radacinii
;; nv: numarul de noduri deja parcurse in subarborele stang
;; nm: numarul de muchii de la nodurile deja parcurse catre copiii lor
(defun parcurgeDr (L nv nm)
	(cond
		((null L) nil)
		((equal (+ nm 1) nv) L)
		(t (parcurgeDr (cddr L) (+ nv 1) (+ nm (cadr L))))
	)
)

;; Converteste un arbore binar din reprezentarea de tip 1 in tipul 2.
;; conversie(L: list) -> list
;; L: arborele dat ca lista de perechi (nod, numar de copii),
;;    in ordinea radacina, subarbore stang, subarbore drept
(defun conversie (L)
	(cond
		((null L) nil)
		((equal (cadr L) 0) (list (car L)))
		((equal (cadr L) 1) (list (car L) (conversie (cddr L))))
		(t (list (car L) 
				 (conversie (parcurgeSt (cddr L) 0 0))
				 (conversie (parcurgeDr (cddr L) 0 0))))
	)
)

;; Exemple testare
; (conversie '())
; (conversie '(A 0))
; (conversie '(A 1 B 1 C 1 D 0))
; (conversie '(A 1 B 2 C 0 D 0))
; (conversie '(A 2 B 0 C 2 D 0 E 0))
; (conversie '(A 2 B 2 D 0 E 0 C 0))