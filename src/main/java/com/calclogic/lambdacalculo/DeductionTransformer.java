package com.calclogic.lambdacalculo;

import com.calclogic.parse.CombUtilities;
import com.calclogic.service.SimboloManager;
import java.util.ArrayList;
import java.util.List;

/**
 * Implements the Deduction Metatheorem transformation D_H(nabla):
 * Given a derivation nabla of Gamma U {[H]} |- [P = R] (never instantiating [H]),
 * produces a derivation of:
 *   - Gamma |- [H => P = H => R]  when R is not T (tr)
 *   - Gamma |- [H => P = T]       when R is T (tr)
 *
 * Uses only theorems already present in CalcLogic's propositional logic library:
 *   - 3.76.g : [p => p]
 *   - 3.72   : [p => true = true]  (with M_3 and [true] for D_K^H)
 *   - 3.73   : [true => p = p]     (for D_R)
 *   - 3.85.a : [p => E.p = p => E.true] (for D_R)
 *   - 3.64   : [p => (q => r) = (p => q) => (p => r)] (for Modus Ponens)
 */
public class DeductionTransformer {

    public static final String AX_REFL_IMP   = "= (\\Phi_{K} T) (\\Phi_{(b,)} c_{2})";                                               // 3.76.g: [p => p]
    public static final String AX_RIGHT_ZERO = "= (\\Phi_{K} c_{8}) (\\Phi_{b} (c_{2} c_{8}))";                                       // 3.72:   [p => true = true]
    public static final String AX_TRUE       = "= T c_{8}";                                                                            // [true = T]
    public static final String AX_LEFT_ID    = "= \\Phi_{} (\\Phi_{cb} c_{8} c_{2})";                                                  // 3.73:   [true => p = p]
    public static final String AX_REPL_TRUE  = "= (\\Phi_{bbc} \\Phi_{b} c_{2} c_{8}) (\\Phi_{b} (\\Phi_{(bb,)} c_{2}))";            // 3.85.a: [p => E.p = p => E.true]
    public static final String AX_DIST_IMP   = "= (\\Phi_{bb} (\\Phi_{c(bbb,)} c_{2} \\Phi_{bcb} c_{2}) c_{2}) (\\Phi_{ccbb} \\Phi_{cbb} c_{2} \\Phi_{ccb} c_{2})"; // 3.64: [p => (q => r) = (p => q) => (p => r)]

    /**
     * Minimal provider interface for the 6 axioms used by D_H,
     * keeping the transformation easy to test in isolation and ready for kernel decoupling.
     */
    public interface AxiomProvider {
        Term getAxiom(String combExpr) throws TypeVerificationException;
        Term makeM3(Term proof) throws TypeVerificationException;
    }

    public static class DefaultAxiomProvider implements AxiomProvider {
        private final String user_;
        private final SimboloManager sm_;

        public DefaultAxiomProvider(String user, SimboloManager sm) {
            this.user_ = user;
            this.sm_ = sm;
        }

        @Override
        public Term getAxiom(String combExpr) throws TypeVerificationException {
            Term t = CombUtilities.getTerm("A^{" + combExpr + "}", user_, sm_);
            if (t == null) {
                throw new TypeVerificationException();
            }
            return t;
        }

        @Override
        public Term makeM3(Term proof) throws TypeVerificationException {
            return new TypedM(3, 0, proof, proof.type().traducBD().toString(), user_);
        }
    }

    /**
     * Transform nabla: Gamma U {[H]} |- [P = R] into Gamma |- [H => P = H => R] (or [H => P = T]).
     *
     * @param hypothesisEq closed equality [H = T]
     * @param nabla        derivation tree to transform
     * @param user         current username (may be null in standalone/in-memory mode)
     * @param sm           SimboloManager (may be null if TypedA.sm_ is set)
     */
    public static Term transform(Term hypothesisEq, Term nabla, String user, SimboloManager sm)
            throws TypeVerificationException {
        SimboloManager effectiveSm = (sm != null ? sm : TypedA.sm_);
        return transform(hypothesisEq, nabla, new DefaultAxiomProvider(user, effectiveSm));
    }

    public static Term transform(Term hypothesisEq, Term nabla, AxiomProvider axioms)
            throws TypeVerificationException {
        if (hypothesisEq == null || nabla == null) {
            throw new TypeVerificationException();
        }
        // Normalize hypothesisEq to abstracted [H = T] form
        Term hEq = hypothesisEq.evaluar();
        if (!(hEq instanceof App) || !((App) hEq).containT()) {
            throw new TypeVerificationException();
        }
        Term hBody = ((App) hEq).q.body();

        return transformRec(hEq, hBody, nabla, axioms);
    }

    private static Term transformRec(Term hEq, Term hBody, Term nabla, AxiomProvider axioms)
            throws TypeVerificationException {
        Term root = nabla.type();
        boolean isRootT = isRightSideT(root);

        // Case 1 & 2: nabla does NOT use hypothesis [H]
        if (!nabla.usesHypothesis(hEq)) {
            if (!isRootT) {
                // D_R^H(nabla): Replacement with E^z := (H => z)
                return buildLeibnizImp(hBody, nabla);
            } else {
                // D_K^H(nabla): from [P = T], derive [H => P = T] using M_3, Leibniz, 3.72, S, [true]
                return buildWeakeningK(hBody, nabla, axioms);
            }
        }

        // Case 3: nabla is the hypothesis leaf [H] itself -> I^H: [H => H]
        if (nabla instanceof TypedH) {
            return buildIdentityImp(hBody, axioms);
        }

        // Unwrap metatheorems / nested TypedD that use H by transforming their expanded proof tree
        if (nabla instanceof TypedM) {
            return transformRec(hEq, hBody, ((TypedM) nabla).getProof(), axioms);
        }
        if (nabla instanceof TypedD) {
            return transformRec(hEq, hBody, ((TypedD) nabla).getProof(), axioms);
        }

        if (!(nabla instanceof TypedApp)) {
            throw new TypeVerificationException();
        }

        TypedApp app = (TypedApp) nabla;
        switch (app.inferType) {
            case 's': {
                // Symmetry: D(S nabla1) = S (D(nabla1))
                Term d1 = transformRec(hEq, hBody, app.q, axioms);
                return new TypedApp(new TypedS(), d1);
            }
            case 't': {
                // Special case: M_3 expansion [P = T] transitivity [T = true] -> [P = true]
                // Must derive [H => P = H => true] via M_3(D_H(nabla1)) transitivity S(3.72[p:=H])
                if (isRightSideT(app.p.type())) {
                    Term d1 = transformRec(hEq, hBody, app.p, axioms); // [H => P = T]
                    Term m3d1 = axioms.makeM3(d1);                     // [H => P = true]
                    Term axRightZero = axioms.getAxiom(AX_RIGHT_ZERO);
                    Term rz = instantiate1(axRightZero, cloneTerm(hBody)); // [H => true = true]
                    Term symRz = new TypedApp(new TypedS(), rz);       // [true = H => true]
                    return new TypedApp(m3d1, symRz);                  // [H => P = H => true]
                }
                // Standard Transitivity: D(nabla1 nabla2) = D(nabla1) D(nabla2)
                Term d1 = transformRec(hEq, hBody, app.p, axioms);
                Term d2 = transformRec(hEq, hBody, app.q, axioms);
                return new TypedApp(d1, d2);
            }
            case 'e': {
                // Equanimity: D(nabla1 nabla2) = D(nabla1) D(nabla2)
                Term d1 = transformRec(hEq, hBody, app.p, axioms);
                Term d2 = transformRec(hEq, hBody, app.q, axioms);
                return new TypedApp(d1, d2);
            }
            case 'l': {
                // Replacement: nabla = R^{\lambda z. E^z} nabla1
                return buildReplacementDR(hEq, hBody, app, axioms);
            }
            case 'm': {
                // Modus Ponens: nabla = nabla1 nabla2 with nabla1 : [P => R], nabla2 : [P]
                return buildModusPonens(hEq, hBody, app, axioms);
            }
            case 'i':
            default:
                // Hypothesis cannot be instantiated ('i')
                throw new TypeVerificationException();
        }
    }

    /**
     * Checks whether an equation [P = R] has R == T (i.e., represents [P]).
     */
    private static boolean isRightSideT(Term eqType) {
        if (!(eqType instanceof App) || !(((App) eqType).p instanceof App)) {
            return false;
        }
        Term rhs = ((App) ((App) eqType).p).q;
        return rhs.containT() && !(rhs.body() instanceof App);
    }

    /**
     * Builds L^{\lambda z. H => z} nabla  (curried: c_{2} z H).
     */
    private static Term buildLeibnizImp(Term hBody, Term nabla) throws TypeVerificationException {
        Var z = freshVar(hBody);
        Term body = new App(new App(new Const(2, "c_{2}", "p->p->p"), z), cloneTerm(hBody));
        TypedL leib = new TypedL(new Bracket(z, body));
        return new TypedApp(leib, nabla);
    }

    /**
     * D_K^H(nabla) for nabla : [P = T] not using H:
     *   m3     : [P = true]
     *   leib   : [H => P = H => true]
     *   rz     : [H => true = true]   (3.72 with p := H)
     *   eqTrue : [H => P = true]      (T)
     *   sym    : [true = H => P]      (S)
     *   result : [H => P = T]         (E with [true = T])
     */
    private static Term buildWeakeningK(Term hBody, Term nabla, AxiomProvider axioms)
            throws TypeVerificationException {
        Term m3 = axioms.makeM3(nabla);
        Term leib = buildLeibnizImp(hBody, m3);

        Term axRightZero = axioms.getAxiom(AX_RIGHT_ZERO);
        Term rz = instantiate1(axRightZero, cloneTerm(hBody));

        Term eqTrue = new TypedApp(leib, rz);
        Term sym = new TypedApp(new TypedS(), eqTrue);
        Term axTrue = axioms.getAxiom(AX_TRUE);
        return new TypedApp(sym, axTrue);
    }

    /**
     * I^H: [H => H = T] from 3.76.g ([p => p = T]) with p := H.
     */
    private static Term buildIdentityImp(Term hBody, AxiomProvider axioms)
            throws TypeVerificationException {
        Term axRefl = axioms.getAxiom(AX_REFL_IMP);
        return instantiate1(axRefl, cloneTerm(hBody));
    }

    /**
     * D_R for nabla = L^{\lambda z. E^z} nabla1 where nabla1 : [P = R] uses H.
     * Builds the 5-step transitivity chain:
     *   [H => E_P = H => E_{true => P}]          (S(L^{\lambda z. H => E^z} (3.73[p:=P])))
     *   [H => E_{true => P} = H => E_{H => P}]   (S(3.85.a[E:=\lambda w. E_{w => P}, p:=H]))
     *   [H => E_{H => P} = H => E_{H => R}]      (L^{\lambda z. H => E^z} D_H(nabla1))
     *   [H => E_{H => R} = H => E_{true => R}]   (3.85.a[E:=\lambda w. E_{w => R}, p:=H])
     *   [H => E_{true => R} = H => E_R]          (L^{\lambda z. H => E^z} (3.73[p:=R]))
     */
    private static Term buildReplacementDR(Term hEq, Term hBody, TypedApp app, AxiomProvider axioms)
            throws TypeVerificationException {
        Bracket origLeib = (Bracket) app.p.type();
        Var z = origLeib.x;
        Term eBody = origLeib.t;

        Term subType = app.q.type();
        Term pBody = ((App) subType).q.body();
        Term rBody = ((App) ((App) subType).p).q.body();

        Term d1 = transformRec(hEq, hBody, app.q, axioms);

        // Context \lambda z. H => E^z
        Term impE = new App(new App(new Const(2, "c_{2}", "p->p->p"), cloneTerm(eBody)), cloneTerm(hBody));
        TypedL leibImpE = new TypedL(new Bracket(z, impE));

        // Step 1: [H => E_P = H => E_{true => P}]
        Term axLeftId = axioms.getAxiom(AX_LEFT_ID);
        Term t1 = instantiate1(axLeftId, cloneTerm(pBody)); // [true => P = P]
        Term step1 = new TypedApp(new TypedS(), new TypedApp(leibImpE, t1));

        // Step 2: [H => E_{true => P} = H => E_{H => P}]
        Var w = freshVar(eBody, hBody, pBody, rBody);
        Term eOfWImpP = cloneTerm(eBody).sust(z, new App(new App(new Const(2, "c_{2}", "p->p->p"), cloneTerm(pBody)), w));
        Bracket predP = new Bracket(w, eOfWImpP);
        Term axReplTrue = axioms.getAxiom(AX_REPL_TRUE);
        Term t2 = instantiate2(axReplTrue, predP, cloneTerm(hBody)); // [H => E_{H => P} = H => E_{true => P}]
        Term step2 = new TypedApp(new TypedS(), t2);

        // Step 3: [H => E_{H => P} = H => E_{H => R}]
        TypedL leibImpE3 = new TypedL(new Bracket(z, cloneTerm(impE)));
        Term step3 = new TypedApp(leibImpE3, d1);

        // Step 4: [H => E_{H => R} = H => E_{true => R}]
        Term eOfWImpR = cloneTerm(eBody).sust(z, new App(new App(new Const(2, "c_{2}", "p->p->p"), cloneTerm(rBody)), w));
        Bracket predR = new Bracket(w, eOfWImpR);
        Term step4 = instantiate2(axReplTrue, predR, cloneTerm(hBody));

        // Step 5: [H => E_{true => R} = H => E_R]
        Term t5 = instantiate1(axLeftId, cloneTerm(rBody)); // [true => R = R]
        TypedL leibImpE5 = new TypedL(new Bracket(z, cloneTerm(impE)));
        Term step5 = new TypedApp(leibImpE5, t5);

        Term chain = new TypedApp(step1, step2);
        chain = new TypedApp(chain, step3);
        chain = new TypedApp(chain, step4);
        chain = new TypedApp(chain, step5);
        return chain;
    }

    /**
     * Modus Ponens: app = (nabla1 nabla2) where nabla1 : [P => R = T], nabla2 : [P = T].
     * Works whether nabla1 uses H or not:
     *   d1   : [H => (P => R) = T]
     *   d2   : [H => P = T]
     *   dist : [H => (P => R) = (H => P) => (H => R)]   (3.64 with r:=R, p:=H, q:=P)
     *   imp  : [(H => P) => (H => R) = T]               (Equanimity: dist d1)
     *   res  : [H => R = T]                             (Modus Ponens: imp d2)
     */
    private static Term buildModusPonens(Term hEq, Term hBody, TypedApp app, AxiomProvider axioms)
            throws TypeVerificationException {
        Term p1Body = ((App) app.p.type()).q.body(); // c_{2} R P
        Term pBody = ((App) p1Body).q;
        Term rBody = ((App) ((App) p1Body).p).q;

        Term d1 = transformRec(hEq, hBody, app.p, axioms);
        Term d2 = transformRec(hEq, hBody, app.q, axioms);

        Term axDist = axioms.getAxiom(AX_DIST_IMP);
        // 3.64 outer vars order is (r, p, q) -> (R, H, P)
        Term dist = instantiate3(axDist, cloneTerm(rBody), cloneTerm(hBody), cloneTerm(pBody));

        Term imp = new TypedApp(dist, d1);
        return new TypedApp(imp, d2);
    }

    private static List<Var> outerVars(Term axiom) throws TypeVerificationException {
        List<Var> vars = new ArrayList<Var>();
        Term cur = ((App) axiom.type()).q;
        while (cur instanceof Bracket) {
            vars.add(((Bracket) cur).x);
            cur = ((Bracket) cur).t;
        }
        return vars;
    }

    private static Term instantiate1(Term axiom, Term t0) throws TypeVerificationException {
        List<Var> vs = outerVars(axiom);
        if (vs.size() != 1) {
            throw new TypeVerificationException();
        }
        ArrayList<Var> vars = new ArrayList<Var>();
        ArrayList<Term> terms = new ArrayList<Term>();
        vars.add(vs.get(0));
        terms.add(t0);
        return new TypedApp(new TypedI(new Sust(vars, terms)), axiom);
    }

    private static Term instantiate2(Term axiom, Term t0, Term t1) throws TypeVerificationException {
        List<Var> vs = outerVars(axiom);
        if (vs.size() != 2) {
            throw new TypeVerificationException();
        }
        ArrayList<Var> vars = new ArrayList<Var>();
        ArrayList<Term> terms = new ArrayList<Term>();
        vars.add(vs.get(0));
        vars.add(vs.get(1));
        terms.add(t0);
        terms.add(t1);
        return new TypedApp(new TypedI(new Sust(vars, terms)), axiom);
    }

    private static Term instantiate3(Term axiom, Term t0, Term t1, Term t2) throws TypeVerificationException {
        List<Var> vs = outerVars(axiom);
        if (vs.size() != 3) {
            throw new TypeVerificationException();
        }
        ArrayList<Var> vars = new ArrayList<Var>();
        ArrayList<Term> terms = new ArrayList<Term>();
        vars.add(vs.get(0));
        vars.add(vs.get(1));
        vars.add(vs.get(2));
        terms.add(t0);
        terms.add(t1);
        terms.add(t2);
        return new TypedApp(new TypedI(new Sust(vars, terms)), axiom);
    }

    private static Var freshVar(Term... terms) {
        int candidate = 122; // 'z'
        while (true) {
            boolean used = false;
            Var v = new Var(candidate);
            for (Term t : terms) {
                if (t != null && t.occur(v)) {
                    used = true;
                    break;
                }
            }
            if (!used) {
                return v;
            }
            candidate++;
        }
    }

    /**
     * Prevents variable capture when applying Leibniz (L^{\lambda z. E^z}) to a derivation
     * that depends on local hypotheses (TypedH). Any variable occurring free in hypProof
     * behaves as a fixed constant under DE and must not be captured by a quantifier binder
     * (Bracket) in E^z whose scope contains z.
     *
     * Instead of failing later during D_R with an opaque error, this alpha-renames clashing
     * bound variables in E^z to fresh variables (e.g. a -> c), producing the sound inference step.
     */
    public static Bracket avoidCaptureForHypothesis(Bracket leibniz, Term hypProof)
            throws TypeVerificationException {
        if (leibniz == null || hypProof == null || !hypProof.containsAnyHypothesis()) {
            return leibniz;
        }
        Term hypType = hypProof.type();
        if (!(hypType instanceof App)) {
            return leibniz;
        }
        java.util.Set<Integer> hypFreeVars = new java.util.HashSet<Integer>();
        Term aux = ((App) hypType).q;
        while (aux instanceof Bracket) {
            hypFreeVars.add(((Bracket) aux).x.indice);
            aux = ((Bracket) aux).t;
        }
        if (hypFreeVars.isEmpty()) {
            return leibniz;
        }
        java.util.Set<Integer> usedVars = new java.util.HashSet<Integer>(hypFreeVars);
        collectAllVarIndices(leibniz, usedVars);
        Term renamedBody = alphaRenameClashingBinders(cloneTerm(leibniz.t), leibniz.x, hypFreeVars, usedVars);
        return new Bracket(leibniz.x, renamedBody, leibniz.tipo);
    }

    private static void collectAllVarIndices(Term t, java.util.Set<Integer> acc) {
        if (t instanceof Var) {
            acc.add(((Var) t).indice);
        } else if (t instanceof App) {
            collectAllVarIndices(((App) t).p, acc);
            collectAllVarIndices(((App) t).q, acc);
        } else if (t instanceof Bracket) {
            acc.add(((Bracket) t).x.indice);
            collectAllVarIndices(((Bracket) t).t, acc);
        }
    }

    private static Term alphaRenameClashingBinders(Term t, Var z,
            java.util.Set<Integer> hypFreeVars, java.util.Set<Integer> usedVars) {
        if (t instanceof App) {
            App a = (App) t;
            // Handle CalcLogic quantifiers: ((c_{62} op) (Bracket(v, range))) (Bracket(v, body))
            // Keep both range and body Brackets synchronized with the same fresh variable
            if (a.q instanceof Bracket && a.p instanceof App && ((App) a.p).q instanceof Bracket
                    && ((App) a.p).p instanceof App && ((App) ((App) a.p).p).p instanceof Const
                    && ((Const) ((App) ((App) a.p).p).p).getId() == 62) {
                Bracket bBody = (Bracket) a.q;
                Bracket bRange = (Bracket) ((App) a.p).q;
                if (bBody.x.equals(bRange.x) && !bBody.x.equals(z)
                        && hypFreeVars.contains(bBody.x.indice)
                        && (bBody.t.occur(z) || bRange.t.occur(z))) {
                    Var newBinder = pickFreshBoundVar(usedVars);
                    usedVars.add(newBinder.indice);
                    Term newRange = alphaRenameClashingBinders(
                        renameFreeVar(bRange.t, bRange.x, newBinder), z, hypFreeVars, usedVars);
                    Term newBody = alphaRenameClashingBinders(
                        renameFreeVar(bBody.t, bBody.x, newBinder), z, hypFreeVars, usedVars);
                    return new App(
                        new App(((App) a.p).p, new Bracket(newBinder, newRange, bRange.tipo)),
                        new Bracket(newBinder, newBody, bBody.tipo)
                    );
                }
            }
            return new App(
                alphaRenameClashingBinders(a.p, z, hypFreeVars, usedVars),
                alphaRenameClashingBinders(a.q, z, hypFreeVars, usedVars)
            );
        } else if (t instanceof Bracket) {
            Bracket b = (Bracket) t;
            if (b.x.equals(z)) {
                return b;
            }
            Var newBinder = b.x;
            Term newBody = b.t;
            if (b.t.occur(z) && hypFreeVars.contains(b.x.indice)) {
                newBinder = pickFreshBoundVar(usedVars);
                usedVars.add(newBinder.indice);
                newBody = renameFreeVar(b.t, b.x, newBinder);
            }
            newBody = alphaRenameClashingBinders(newBody, z, hypFreeVars, usedVars);
            return new Bracket(newBinder, newBody, b.tipo);
        }
        return t;
    }

    private static Var pickFreshBoundVar(java.util.Set<Integer> usedVars) {
        // Prefer readable lowercase letters 'a'..'z' (97..122)
        for (int c = 97; c <= 122; c++) {
            if (!usedVars.contains(c)) {
                return new Var(c);
            }
        }
        int candidate = 123;
        while (usedVars.contains(candidate)) {
            candidate++;
        }
        return new Var(candidate);
    }

    private static Term renameFreeVar(Term t, Var oldVar, Var newVar) {
        if (t instanceof Var) {
            return t.equals(oldVar) ? new Var(newVar.indice) : t;
        } else if (t instanceof App) {
            App a = (App) t;
            return new App(renameFreeVar(a.p, oldVar, newVar), renameFreeVar(a.q, oldVar, newVar));
        } else if (t instanceof Bracket) {
            Bracket b = (Bracket) t;
            if (b.x.equals(oldVar)) {
                return b; // shadowed by inner binder
            }
            return new Bracket(b.x, renameFreeVar(b.t, oldVar, newVar), b.tipo);
        }
        return t;
    }

    private static Term cloneTerm(Term t) throws TypeVerificationException {
        try {
            return (Term) t.clone();
        } catch (CloneNotSupportedException e) {
            throw new TypeVerificationException();
        }
    }
}
