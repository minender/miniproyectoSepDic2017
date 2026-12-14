---
name: calclogic-db-query
description: Query CalcLogic's PostgreSQL database (calclogic-db) to inspect symbols, theorems, pure Broda-Damas combinator shapes, solutions, and theories. Use when looking up symbol IDs (c_{id}), theorem encodings, or verifying database state.
---

# Querying CalcLogic PostgreSQL (`calclogic-db`)

The local PostgreSQL 11 container is `calclogic-db` (database `namedb`, schema `userdb`, user `userdb`, password `password`).

## Key Tables in `userdb`
* `userdb.simbolo(id, notacion_latex, argumentos, esinfijo, asociatividad, precedencia, notacion, teoriaid, tipo)`
* `userdb.teorema(id, enunciado, esquema, aliases, purecombstheoid, constlist)`
* `userdb.resuelve(id, nombreteorema, numeroteorema, resuelto, loginusuario, teoremaid, categoriaid, variables, teoriaid)`
* `userdb.solucion(id, resuelveid, resuelto, demostracion, metodo)`
* `userdb.purecombstheorems(id, statement)`
* `userdb.teoria(id, nombre)` y `userdb.incluye(padreid, hijoid)`

## Common Queries

Run queries via `docker exec`:

```powershell
# List symbols in theory 1 (propositional / predicate logic)
docker exec calclogic-db psql -U userdb -d namedb -c "SELECT id, notacion_latex, argumentos, tipo, notacion FROM userdb.simbolo WHERE teoriaid = 1 ORDER BY id;"

# Find a theorem by LADM number for AdminTeoremas
docker exec calclogic-db psql -U userdb -d namedb -c "SELECT r.numeroteorema, r.nombreteorema, r.variables, t.id, t.enunciado FROM userdb.resuelve r JOIN userdb.teorema t ON r.teoremaid = t.id WHERE r.loginusuario = 'AdminTeoremas' AND r.numeroteorema LIKE '3.7%';"

# Inspect existing proofs (metodo + demostracion)
docker exec calclogic-db psql -U userdb -d namedb -c "SELECT r.numeroteorema, s.metodo, left(s.demostracion, 120) FROM userdb.solucion s JOIN userdb.resuelve r ON s.resuelveid = r.id WHERE s.resuelto = true LIMIT 10;"
```

## Notes
* Always verify the exact `enunciado` (combinator form) and `variables` column before hardcoding an `A^{...}` or `I^{[... := ...]}` template in Java.
* Remember that `T` (`tr`) and `c_{8}` (`true`) are distinct in `teorema.enunciado`.
