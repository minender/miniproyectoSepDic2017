# AGENTS.md — CalcLogic (`miniproyectoSepDic2017`)

Project rules for AI agents working on **CalcLogic**, an interactive proof assistant for Dijkstra–Scholten calculational logic developed at Universidad Simón Bolívar (USB).

## 1. Architecture Overview

CalcLogic is a legacy Java EE web application (Java 8, Spring MVC 4.3, Hibernate/EclipseLink, PostgreSQL, ANTLR 4, JSP + MathJax).

Main packages under `src/main/java/com/calclogic/`:
* `lambdacalculo/`: logical kernel. Applied lambda-calculus terms (`Term`, `App`, `Bracket`, `Const`, `Var`, `Phi`, `Sust`) and typed derivation trees (`TypedTerm`, `TypedA`, `TypedApp`, `TypedI`, `TypedL`, `TypedS`, `TypedM`).
* `parse/`: ANTLR 4 grammars (`Comb.g4`, `ProofMethod.g4`, `Type.g4`) and parsing utilities (`CombUtilities`, `ProofMethodUtilities`, `TermUtilities`).
* `proof/`: proof methods (`GenericProofMethodImpl` and subclasses), `CrudOperationsImpl`, `MetaTheorem`, `ProofBoolean`.
* `controller/`, `forms/`: Spring MVC controllers (`InferController`, etc.) and response builders (`InferResponse`).
* `entity/`, `dao/`, `service/`: Hibernate/PostgreSQL persistence (`Teorema`, `Resuelve`, `Solucion`, `Simbolo`, `Teoria`, `PureCombsTheorem`).

## 2. Critical CalcLogic Conventions (Non-Obvious)

1. **Reversed operand order in curried notation:** binary infix operators take the right operand first and the left operand second. Examples:
   * `c_{2} Q P` represents $P \Rightarrow Q$ (printing context: `%(a2) %(op) %(aa1)`).
   * `c_{5} Q P` represents $P \wedge Q$.
   * `= R P` represents $[P = R]$ (`((App)eq).q` is the left side $P$, and `((App)((App)eq).p).q` is the right side $R$).
2. **Formulas as equalities of anonymous functions:**
   * Every well-formed formula is `[P = Q]` (equality of closed $\lambda$-functions in $\beta$-normal form).
   * A proposition without a top-level equivalence $P$ is encoded as `[P = T]`, where `T` is `tr` (`Const(-1, "T")`), distinct from `true` (`c_{8}`).
   * Function equality `=` (`Const(0, "=")`) cannot be nested. Term equality is `c_{15}` (`=_t`).
3. **Common symbol IDs in `userdb.simbolo`:**
   * `0`: `=` (function equality), `-1`: `T` (`tr`)
   * `c_{1}`: $\equiv$, `c_{2}`: $\Rightarrow$, `c_{3}`: $\Leftarrow$, `c_{4}`: $\vee$, `c_{5}`: $\wedge$, `c_{6}`: $\not\equiv$, `c_{7}`: $\neg$, `c_{8}`: `true`, `c_{9}`: `false`, `c_{15}`: $=_t$, `c_{62}`: generic quantifier $\Psi$.
4. **Inference rule tags in `TypedApp.inferType`:**
   * `'i'` (instantiation `TypedI`), `'l'` (replacement/Leibniz `TypedL`), `'s'` (symmetry `TypedS`), `'t'` (transitivity), `'e'` (equanimity), `'m'` (modus ponens).
5. **Proof methods:** stored separately from the derivation tree as an applicative term (`ProofMethod.g4`), e.g., `MI (AI (CO DS) DT)`.

## 3. Soundness Invariants (MANDATORY)

* **Never** bypass type checking or $\beta\eta$-equivalence verification in `TypedApp`, `TypedM`, or `Comb.g4`. Every accepted proof must construct a valid `TypedTerm` whose root matches the goal statement.
* **Never trust** client/LLM strings or parameters without parsing and kernel verification.
* **Local hypotheses (`DE` / Assume the Antecedent):** a local hypothesis must never be instantiated via `TypedI`, must never escape the scope of its `DE` subproof, and `GE` (generalization) must never generalize over a variable that occurs free in any active hypothesis.
* **Stack compatibility:** keep code inside `miniproyectoSepDic2017/` strictly **Java 8** compatible (do not use Java 11/17/21 syntax such as `var`, `record`, or `switch` expressions).

## 4. Build, Database, and Project Skills

* Always build with **Temurin JDK 8** (`JAVA_HOME=C:\Users\Asus\scoop\apps\temurin8-jdk\current`) and `-s .mvn/custom-settings.xml`:
  ```powershell
  $env:JAVA_HOME='C:\Users\Asus\scoop\apps\temurin8-jdk\current'
  mvn -s .mvn/custom-settings.xml package -DskipTests
  ```
* Use the project skills under `.agents/skills/`:
  * `calclogic-build-deploy` — build WAR, restart `calclogic-web`, inspect Tomcat logs, verify `http://localhost:8080/CalcLogic/`.
  * `calclogic-db-query` — query `calclogic-db` (`userdb` schema) for symbols, theorems, pure combinator shapes, and solutions.
  * `calclogic-proof-method` — full checklist of files touched when adding or modifying a proof method.

## 5. Subagent Usage

* **Parallelize read-only research:** before non-trivial changes, delegate parallel `research` subagents to inspect separate layers (e.g., kernel `lambdacalculo`/`parse` vs. web layer `InferController`/`InferResponse`/`infer.jsp`) so the main context stays focused.
* **Independent soundness review:** after modifying kernel rules, `TypedApp`, `TypedM`, or proof methods, run an independent review subagent to audit soundness edge cases (invalid instantiations, variable capture, nested methods, `deleteFinishProof` round-trips).
* **End-to-end UI verification:** after redeploying to Tomcat, use the `browser` subagent to test the live flow at `http://localhost:8080/CalcLogic/`.
* **Do not parallelize edits on tightly coupled files:** avoid concurrent write subagents editing `InferController.java`, `CrudOperationsImpl.java`, `TypedApp.java`, or `Comb.g4` at the same time; keep coupled edits sequential in the coordinator or split strictly by disjoint modules.
