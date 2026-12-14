---
name: calclogic-proof-method
description: Checklist and architectural guide for adding or modifying a proof method in CalcLogic (e.g., DE / Assume the Antecedent, CR, GE, CO, MI). Use whenever implementing, debugging, or refactoring proof methods across the kernel, Spring beans, controllers, and JSP views.
---

# Adding or Modifying a Proof Method in CalcLogic

Proof methods in CalcLogic are either **base** (`DS`, `DT`, `SL`, `SR`, `TL`, `TR`, `WL`, `WR`), **linear recursive** (`CR`, `CO`, `MP`, `GE`, `WI`, `MI`, `EO`, `OE`, `EE`, `DE`), or **branched recursive** (`AI`, `CA`).

## Full Touchpoint Checklist

1. **Method grammar (`src/main/java/com/calclogic/parse/ProofMethod.g4`):**
   * Ensure the 2-letter method token is in `method_base` and lexer rules (e.g., `DE` is already defined).
   * If the grammar changes, run `mvn clean package` to regenerate ANTLR classes.

2. **Proof method interface and implementation (`src/main/java/com/calclogic/proof/`):**
   * Create `<Method>Method.java` (extending `GenericProofMethod`) and `<Method>MethodImpl.java` (extending `GenericProofMethodImpl`).
   * Call `setInitVariables("<CODE>")` in the constructor.
   * Implement:
     * `initFormula(Term beginFormula, Term proof, String usr)` — computes the sub-goal formula.
     * `header(String phrase, Term beginFormula, String usr)` — LaTeX/HTML header shown in vertical proof.
     * `finishedLinearRecursiveMethodProof(...)` (or `auxFinLinearRecursiveMethodProof(...)`) — builds and type-checks the closing derivation tree once the subproof finishes.
     * `closingComment(Term proof, Term beginFormula, String usr)` — closing $\therefore$ line.
     * `deleteFinishProof(Term proof)` — unwraps the closing derivation tree to recover the subproof (used when undoing steps or rendering).

3. **Register in `GenericProofMethodImpl.java` and `CrudOperationsImpl.java`:**
   * Add the code to `GenericProofMethodImpl.setIsRecursiveMethod(...)` (and `setGroupMethod(...)` if base/branched).
   * Inject the bean (`@Autowired`) in `CrudOperationsImpl.java` and add the `case "<CODE>":` branch in `returnProofMethodObject(String method)`.

4. **Spring bean registration (`src/main/webapp/WEB-INF/dispatcher-servlet.xml`):**
   * Declare `<bean id="..." class="com.calclogic.proof.<Method>MethodImpl"></bean>` alongside `counterReciprocal`, `generalization`, etc. Missing this causes `NoSuchBeanDefinitionException` on Tomcat startup.

5. **Kernel / proof-term serialization (`lambdacalculo/` & `parse/Comb.g4`):**
   * If the method introduces a new derivation constructor or metatheorem (e.g., `TypedM` id or a dedicated `TypedTerm` subclass), register it in `Comb.g4` so persisted solutions in `userdb.solucion` round-trip cleanly through `CombUtilities.getTerm(...)`.

6. **Controller & UI (`InferController.java`, `InferResponse.java`, `WEB-INF/view/infer.jsp`):**
   * Enable/validate when the method is selectable in `InferController.java` (e.g., checking the main operator of the current goal, such as `c_{2}` for $\Rightarrow$).
   * Verify rendering in `InferResponse.setLinearRecursiveMethodProof(...)` and `privateGenerarHistorial(...)`.
   * Expose the button/option in `src/main/webapp/WEB-INF/view/infer.jsp`.

## Reference Implementations
* Simple linear recursive method: `CounterReciprocalMethodImpl.java` (`CR`)
* Linear recursive method with custom closing tree & `TypedM`: `GeneralizationImpl.java` (`GE`)
