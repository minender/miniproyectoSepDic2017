package com.calclogic.lambdacalculo;

/**
 * Local hypothesis leaf for the Deduction Metatheorem (DE / Assume the Antecedent).
 * Represents a temporary premise [H = T] in scope inside a DE subproof.
 * Unlike regular axioms/theorems (TypedA), a TypedH cannot be instantiated via TypedI
 * and is eliminated when the enclosing DE subproof finishes (see DeductionTransformer / TypedD).
 */
public class TypedH extends TypedA implements TypedTerm {

    private final Term formula_;

    /**
     * Construct a local hypothesis from an abstracted equality [H = T] (or combinator form).
     * Preserves exact free variable names (e.g. p vs q) across type checking and serialization.
     *
     * @param formula  either an abstracted [H = T] term or its Broda-Damas combinator form
     * @param label    local display label, e.g. "H1"
     */
    public TypedH(Term formula, String label) {
        super(
            normalizeToComb(formula),
            "",
            label != null ? label : "H",
            normalizeToComb(formula).toString()
        );
        this.formula_ = normalizeFormula(formula);
    }

    /**
     * Construct a local hypothesis when re-parsing H^{<term>} from Comb.g4.
     *
     * @param termForm abstracted equality (or combinator form) parsed from H^{...}
     */
    public TypedH(Term termForm) {
        super(
            normalizeToComb(termForm),
            "",
            "H",
            normalizeToComb(termForm).toString()
        );
        this.formula_ = normalizeFormula(termForm);
    }

    private static Term normalizeFormula(Term formula) {
        if (formula == null) {
            return null;
        }
        Term eval = formula.evaluar();
        if (eval instanceof App && ((App) eval).p instanceof App) {
            Term rhsBody = ((App) ((App) eval).p).q.body();
            Term lhsBody = ((App) eval).q.body();
            return new App(new App(new Const(0, "=", "x0->x0->p"), rhsBody), lhsBody).abstractEq(null);
        }
        return eval;
    }

    private static Term normalizeToComb(Term formula) {
        if (formula == null) {
            return null;
        }
        return formula.traducBD();
    }

    @Override
    public Term type() {
        return formula_;
    }

    @Override
    public boolean usesHypothesis(Term h) {
        if (h == null || formula_ == null) {
            return false;
        }
        return this.formula_.equals(h.evaluar());
    }

    @Override
    public boolean containsAnyHypothesis() {
        return true;
    }

    /**
     * Returns the propositional body H of [H = T].
     */
    public Term getHypothesisBody() {
        return ((App) this.formula_).q.body();
    }

    @Override
    public String toStringAll() {
        return "H^{" + formula_.toString() + "}";
    }
}
