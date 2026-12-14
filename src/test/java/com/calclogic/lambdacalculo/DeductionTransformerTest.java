package com.calclogic.lambdacalculo;

import com.calclogic.entity.Resuelve;
import com.calclogic.entity.Simbolo;
import com.calclogic.parse.CombUtilities;
import com.calclogic.service.ResuelveManager;
import com.calclogic.service.SimboloManager;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import junit.framework.TestCase;

/**
 * Unit tests for the Deduction Metatheorem (DE / Assume the Antecedent) kernel:
 * TypedH, TypedD, DeductionTransformer, TypedApp soundness guard, and Comb.g4 round-trip.
 */
public class DeductionTransformerTest extends TestCase {

    private SimboloManager stubSm;

    @Override
    protected void setUp() throws Exception {
        super.setUp();
        stubSm = (SimboloManager) Proxy.newProxyInstance(
            SimboloManager.class.getClassLoader(),
            new Class<?>[]{SimboloManager.class},
            new InvocationHandler() {
                @Override
                public Object invoke(Object proxy, Method method, Object[] args) throws Throwable {
                    if ("getSimbolo".equals(method.getName()) && args != null && args.length == 1) {
                        int id = ((Integer) args[0]).intValue();
                        Simbolo s = new Simbolo();
                        s.setId(id);
                        if (id == 8) {
                            s.setTipo("p");
                        } else if (id == 20 || id == 21) {
                            s.setTipo("p->p");
                        } else if (id == 61) {
                            s.setTipo("(p->p)->p");
                        } else {
                            s.setTipo("p->p->p");
                        }
                        return s;
                    }
                    return null;
                }
            }
        );
        TypedA.sm_ = stubSm;
        ResuelveManager stubRm = (ResuelveManager) Proxy.newProxyInstance(
            ResuelveManager.class.getClassLoader(),
            new Class<?>[]{ResuelveManager.class},
            new InvocationHandler() {
                @Override
                public Object invoke(Object proxy, Method method, Object[] args) throws Throwable {
                    if ("getResuelveByUserAndTeorema".equals(method.getName()) && args != null && args.length >= 2 && args[1] instanceof String) {
                        String comb = (String) args[1];
                        Resuelve r = new Resuelve();
                        if ("= \\Phi_{} (\\Phi_{cb} c_{8} c_{1})".equals(comb) || "= (\\Phi_{(b,)} c_{1}) (\\Phi_{K} c_{8})".equals(comb)) {
                            r.setVariables(";q");
                            r.setNumeroteorema("3.3");
                            return r;
                        } else if ("= (\\Phi_{bb} \\Phi_{b} c_{1}) (\\Phi_{cb} c_{1} \\Phi_{cb})".equals(comb)) {
                            r.setVariables(";p,q");
                            r.setNumeroteorema("3.2");
                            return r;
                        } else if ("= (\\Phi_{bb} (\\Phi_{bbb} \\Phi_{b} c_{1}) c_{1}) (\\Phi_{cbbb} c_{1} \\Phi_{bb} \\Phi_{bb} c_{1})".equals(comb)) {
                            r.setVariables(";r,q,p");
                            r.setNumeroteorema("3.1");
                            return r;
                        }
                    }
                    return null;
                }
            }
        );
        java.lang.reflect.Field rmField = TypedA.class.getDeclaredField("rm_");
        rmField.setAccessible(true);
        rmField.set(null, stubRm);
    }

    /**
     * In-memory AxiomProvider that parses combinators with stubSm without touching Hibernate/DB.
     */
    private class InMemoryAxiomProvider implements DeductionTransformer.AxiomProvider {
        @Override
        public Term getAxiom(String combExpr) throws TypeVerificationException {
            Term comb = CombUtilities.getTerm(combExpr, null, stubSm);
            if (comb == null) {
                throw new TypeVerificationException();
            }
            return new TypedA(comb, "", "", combExpr);
        }

        @Override
        public Term makeM3(Term proof) throws TypeVerificationException {
            Term axTrue = getAxiom(DeductionTransformer.AX_TRUE);
            Term symTrue = new TypedApp(new TypedS(axTrue.type()), axTrue);
            return new TypedApp(proof, symTrue);
        }
    }

    private final DeductionTransformer.AxiomProvider axioms = new InMemoryAxiomProvider();

    private Term parseComb(String comb) {
        Term t = CombUtilities.getTerm(comb, null, stubSm);
        assertNotNull("Failed to parse combinator: " + comb, t);
        return t;
    }

    /** Create an in-memory TypedA axiom preserving the exact variable names of eq. */
    private Term makeAxiom(Term eq, String name) {
        String combStr = eq.traducBD().toString();
        Term parsedComb = parseComb(combStr);
        String freeVars = eq.freeVarsFromAbstractedEq();
        String boundVars = eq.getBoundVarsComma();
        String vars = (boundVars != null ? boundVars : "") + ";" + (freeVars != null ? freeVars : "");
        if (";".equals(vars)) {
            vars = "";
        }
        return new TypedA(parsedComb, vars, name, combStr);
    }

    /** Build abstracted equality [body = T] for a propositional formula body. */
    private static Term makeTruthEq(Term body) {
        return new App(new App(new Const(0, "=", "x0->x0->p"), new Const(-1, "T", "p")), body).abstractEq(null);
    }

    /** Build abstracted equality [lhs = rhs]. */
    private static Term makeEq(Term lhs, Term rhs) {
        return new App(new App(new Const(0, "=", "x0->x0->p"), rhs), lhs).abstractEq(null);
    }

    /** Build implication P => Q in curried CalcLogic representation: c_{2} Q P. */
    private static Term imp(Term p, Term q) {
        return new App(new App(new Const(2, "c_{2}", "p->p->p"), q), p);
    }

    /** Build equivalence P == Q in curried CalcLogic representation: c_{1} Q P. */
    private static Term eqv(Term p, Term q) {
        return new App(new App(new Const(1, "c_{1}", "p->p->p"), q), p);
    }

    /** Build conjunction P /\ Q in curried CalcLogic representation: c_{5} Q P. */
    private static Term and(Term p, Term q) {
        return new App(new App(new Const(5, "c_{5}", "p->p->p"), q), p);
    }

    private static Term cTrue() {
        return new Const(8, "c_{8}", "p");
    }

    public void testIdentityHypothesis() throws Exception {
        Var p = new Var(112); // p
        Term hEq = makeTruthEq(p);
        TypedH hLeaf = new TypedH(hEq, "H1");

        Term result = DeductionTransformer.transform(hEq, hLeaf, axioms);
        Term expected = makeTruthEq(imp(p, p));

        assertFalse("Eliminated proof must not use H", result.usesHypothesis(hEq));
        assertFalse("Eliminated proof must not contain any hypothesis", result.containsAnyHypothesis());
        assertEquals(expected.traducBD(), result.type().traducBD());
    }

    public void testWeakeningK() throws Exception {
        Var p = new Var(112); // p
        Var q = new Var(113); // q
        Term hEq = makeTruthEq(p);
        Term axQ = makeAxiom(makeTruthEq(q), "axQ");

        Term result = DeductionTransformer.transform(hEq, axQ, axioms);
        Term expected = makeTruthEq(imp(p, q));

        assertFalse(result.containsAnyHypothesis());
        assertEquals(expected.traducBD(), result.type().traducBD());
    }

    public void testWeakeningEquality() throws Exception {
        Var p = new Var(112);
        Var q = new Var(113);
        Var r = new Var(114);
        Term hEq = makeTruthEq(p);
        Term axQR = makeAxiom(makeEq(q, r), "axQR");

        Term result = DeductionTransformer.transform(hEq, axQR, axioms);
        Term expected = makeEq(imp(p, q), imp(p, r));

        assertFalse(result.containsAnyHypothesis());
        assertEquals(expected.traducBD(), result.type().traducBD());
    }

    public void testSymmetryAndTransitivityUsingH() throws Exception {
        Var p = new Var(112);
        Var q = new Var(113);
        Term hEq = makeTruthEq(p);
        TypedH hLeaf = new TypedH(hEq, "H1");

        // Derive [p = true] via M3(H1)
        Term pEqTrue = axioms.makeM3(hLeaf);
        // Apply Symmetry: [true = p]
        Term trueEqP = new TypedApp(new TypedS(pEqTrue.type()), pEqTrue);

        Term resSym = DeductionTransformer.transform(hEq, trueEqP, axioms);
        Term expectedSym = makeEq(imp(p, cTrue()), imp(p, p));
        assertFalse(resSym.containsAnyHypothesis());
        assertEquals(expectedSym.traducBD(), resSym.type().traducBD());

        // Transitivity: [true = p] and [p = q] -> [true = q]
        Term axPQ = makeAxiom(makeEq(p, q), "axPQ");
        Term trueEqQ = new TypedApp(trueEqP, axPQ);

        Term resTrans = DeductionTransformer.transform(hEq, trueEqQ, axioms);
        Term expectedTrans = makeEq(imp(p, cTrue()), imp(p, q));
        assertFalse(resTrans.containsAnyHypothesis());
        assertEquals(expectedTrans.traducBD(), resTrans.type().traducBD());
    }

    public void testEquanimityUsingH() throws Exception {
        Var p = new Var(112);
        Var q = new Var(113);
        Term hEq = makeTruthEq(p);
        TypedH hLeaf = new TypedH(hEq, "H1");

        // Suppose we have [p = q] and hypothesis [p = T] -> Equanimity gives [q = T]
        Term axPQ = makeAxiom(makeEq(p, q), "axPQ");
        Term qTrue = new TypedApp(axPQ, hLeaf);

        Term result = DeductionTransformer.transform(hEq, qTrue, axioms);
        Term expected = makeTruthEq(imp(p, q));

        assertFalse(result.containsAnyHypothesis());
        assertEquals(expected.traducBD(), result.type().traducBD());
    }

    public void testLeibnizUsingH() throws Exception {
        Var p = new Var(112);
        Var q = new Var(113);
        Var z = new Var(122);
        Term hEq = makeTruthEq(p);
        TypedH hLeaf = new TypedH(hEq, "H1");

        // From [p = true] (uses H), apply Leibniz with E.z = (q /\ z)
        Term pEqTrue = axioms.makeM3(hLeaf);
        Term leib = new TypedL(new Bracket(z, and(q, z)));
        Term applied = new TypedApp(leib, pEqTrue);

        Term result = DeductionTransformer.transform(hEq, applied, axioms);
        Term expected = makeEq(imp(p, and(q, p)), imp(p, and(q, cTrue())));

        assertFalse(result.containsAnyHypothesis());
        assertEquals(expected.traducBD(), result.type().traducBD());
    }

    public void testModusPonensBothCases() throws Exception {
        Var p = new Var(112);
        Var q = new Var(113);
        Term hEq = makeTruthEq(p);
        TypedH hLeaf = new TypedH(hEq, "H1");

        // Case A: [p => q = T] (independent of H) and [p = T] (H) -> MP gives [q = T]
        Term axPImpQ = makeAxiom(makeTruthEq(imp(p, q)), "axPImpQ");
        Term mpIndependentMajor = new TypedApp(axPImpQ, hLeaf);

        Term resA = DeductionTransformer.transform(hEq, mpIndependentMajor, axioms);
        Term expectedA = makeTruthEq(imp(p, q));
        assertFalse(resA.containsAnyHypothesis());
        assertEquals(expectedA.traducBD(), resA.type().traducBD());

        // Case B: major uses H (H = [p => q = T]) and minor = [p = T] (axiom)
        Term hImp = makeTruthEq(imp(p, q));
        TypedH hImpLeaf = new TypedH(hImp, "H1");
        Term axP = makeAxiom(hEq, "axP");
        Term mpDependentMajor = new TypedApp(hImpLeaf, axP);

        Term resB = DeductionTransformer.transform(hImp, mpDependentMajor, axioms);
        Term expectedB = makeTruthEq(imp(imp(p, q), q));
        assertFalse(resB.containsAnyHypothesis());
        assertEquals(expectedB.traducBD(), resB.type().traducBD());
    }

    public void testNestedDeduction() throws Exception {
        Var p = new Var(112);
        Var q = new Var(113);
        Term h1Eq = makeTruthEq(p);
        Term h2Eq = makeTruthEq(q);

        // Inner subproof of [p = T] under H1=[p=T], H2=[q=T] uses H1 (independent of H2)
        TypedH h1Leaf = new TypedH(h1Eq, "H1");
        Term afterInner = DeductionTransformer.transform(h2Eq, h1Leaf, axioms);
        assertTrue("Still depends on H1", afterInner.usesHypothesis(h1Eq));
        assertFalse("Must no longer depend on H2", afterInner.usesHypothesis(h2Eq));
        assertEquals(makeTruthEq(imp(q, p)).traducBD(), afterInner.type().traducBD());

        // Outer DE eliminates H1 -> [p => (q => p) = T]
        Term afterOuter = DeductionTransformer.transform(h1Eq, afterInner, axioms);
        assertFalse("All hypotheses eliminated", afterOuter.containsAnyHypothesis());
        assertEquals(makeTruthEq(imp(p, imp(q, p))).traducBD(), afterOuter.type().traducBD());
    }

    public void testTypedIOnHypothesisIsRejected() throws Exception {
        Var p = new Var(112);
        Var q = new Var(113);
        Term hEq = makeTruthEq(p);
        TypedH hLeaf = new TypedH(hEq, "H1");

        ArrayList<Var> vars = new ArrayList<Var>();
        vars.add(p);
        ArrayList<Term> terms = new ArrayList<Term>();
        terms.add(q);
        TypedI inst = new TypedI(new Sust(vars, terms));

        try {
            new TypedApp(inst, hLeaf);
            fail("Expected TypeVerificationException when instantiating a local hypothesis TypedH");
        } catch (TypeVerificationException expected) {
            // Soundness invariant upheld
        }
    }

    public void testCombGrammarParsesTypedH() throws Exception {
        Var q = new Var(113);
        Term hEq = makeTruthEq(q);
        TypedH hLeaf = new TypedH(hEq, "H1");

        String serialized = hLeaf.toString();
        assertTrue("TypedH should serialize with H^{...}", serialized.startsWith("H^{"));

        Term reparsed = parseComb(serialized);
        assertTrue("Reparsed term should be TypedH", reparsed instanceof TypedH);
        assertEquals("Variable name q (x_113) must be preserved across round-trip", hEq, reparsed.type());
    }

    public void testTypedDRoundTripParse() throws Exception {
        Var p = new Var(112);
        Term hEq = makeTruthEq(p);
        TypedH hLeaf = new TypedH(hEq, "H1");

        TypedD td = new TypedD(hEq, hLeaf, null, stubSm);
        Term expected = makeTruthEq(imp(p, p));
        assertEquals(expected.traducBD(), td.type().traducBD());
        assertFalse(td.containsAnyHypothesis());

        String serialized = td.toString();
        assertTrue("TypedD should serialize with D^{...}: " + serialized,
            serialized.startsWith("D^{") || serialized.startsWith("(D^{"));

        Term reparsed = parseComb(serialized);
        assertTrue("Reparsed term should be TypedD", reparsed instanceof TypedD);
        assertEquals(expected.traducBD(), reparsed.type().traducBD());
    }

    public void testEquivalenceHypothesisWithM4() throws Exception {
        Var p = new Var(112);
        Var q = new Var(113);
        Term hEq = makeTruthEq(eqv(p, q)); // [p == q = T]
        TypedH hLeaf = new TypedH(hEq, "H1");

        // Transparently wrap equivalence hypothesis in M_4 to obtain [p = q]
        TypedM eqFromHyp = new TypedM(4, 0, hLeaf, "", "testuser");
        assertTrue("M_4 wrapping TypedH must report usesHypothesis(hEq)", eqFromHyp.usesHypothesis(hEq));
        assertEquals(makeEq(p, q).traducBD(), eqFromHyp.type().traducBD());

        // Eliminate hypothesis via DE -> [(p == q) => p = (p == q) => q]
        Term result = DeductionTransformer.transform(hEq, eqFromHyp, axioms);
        Term expected = makeEq(imp(eqv(p, q), p), imp(eqv(p, q), q));
        assertFalse(result.containsAnyHypothesis());
        assertEquals(expected.traducBD(), result.type().traducBD());
    }

    /**
     * Edge case raised by Prof. Flaviani (13/12/2026):
     * Trying to prove the FALSE statement  P(a) => (\forall a : Q(a))
     * by assuming H = [P(a)] (so 'a' is free in H) and then rewriting inside
     * E^z = (\forall a : z /\ Q(a)) using H + M3 ([true = P(a)]).
     *
     * Because 3.85.a (replace by true) uses capture-avoiding functional application E.H,
     * the bound 'a' in \forall a is alpha-renamed, whereas the inductive step captures 'a'.
     * Therefore D_R MUST reject the step with TypeVerificationException (preserving soundness).
     */
    public void testQuantifierVariableCaptureRejectedInDR() throws Exception {
        Var a = new Var(97);  // 'a'
        Var z = new Var(122); // 'z'
        Const predP = new Const(20, "c_{20}", "p->p");       // represents (a != 0)
        Const predQ = new Const(21, "c_{21}", "p->p");       // represents (a*b/a = b)
        Const forallOp = new Const(61, "c_{61}", "(p->p)->p"); // represents (\forall a | : body)

        Term pOfA = new App(predP, a);
        Term qOfA = new App(predQ, a);

        // Local hypothesis H = [P(a) = T]
        Term hEq = makeTruthEq(pOfA);
        TypedH hLeaf = new TypedH(hEq, "H1");

        // Derive [true = P(a)] via S(M_3(H1))
        Term pEqTrue = axioms.makeM3(hLeaf);
        Term trueEqP = new TypedApp(new TypedS(pEqTrue.type()), pEqTrue);

        // Apply Leibniz with E^z = \forall (\lambda a. z /\ Q(a))
        // In the subproof (under everywhere operator [true = P(a)]), Leibniz produces:
        //   [\forall a : true /\ Q(a)  =  \forall a : P(a) /\ Q(a)]
        Term eBody = new App(forallOp, new Bracket(a, and(z, qOfA)));
        TypedL leib = new TypedL(new Bracket(z, eBody));
        Term badStep = new TypedApp(leib, trueEqP);

        // Eliminating H via D_H must REJECT this capture-inducing replacement step
        try {
            Term result = DeductionTransformer.transform(hEq, badStep, axioms);
            fail("Expected TypeVerificationException for variable capture in quantifier under DE, but got: "
                 + result.type());
        } catch (TypeVerificationException expected) {
            // Soundness preserved!
        }
    }

    /**
     * Complementary positive case:
     * When the hypothesis H = [P(b)] does NOT clash with the bound variable 'a' of
     * E^z = (\forall a : z /\ Q(a)), D_R must SUCCEED and produce:
     *   [P(b) => (\forall a : true /\ Q(a))  =  P(b) => (\forall a : P(b) /\ Q(a))]
     */
    public void testQuantifierWithoutVariableCaptureSucceedsInDR() throws Exception {
        Var a = new Var(97);  // 'a' (bound by forall)
        Var b = new Var(98);  // 'b' (free in H, disjoint from 'a')
        Var z = new Var(122); // 'z'
        Const predP = new Const(20, "c_{20}", "p->p");
        Const predQ = new Const(21, "c_{21}", "p->p");
        Const forallOp = new Const(61, "c_{61}", "(p->p)->p");

        Term pOfB = new App(predP, b);
        Term qOfA = new App(predQ, a);

        Term hEq = makeTruthEq(pOfB);
        TypedH hLeaf = new TypedH(hEq, "H1");

        Term pEqTrue = axioms.makeM3(hLeaf);
        Term trueEqP = new TypedApp(new TypedS(pEqTrue.type()), pEqTrue);

        Term eBody = new App(forallOp, new Bracket(a, and(z, qOfA)));
        TypedL leib = new TypedL(new Bracket(z, eBody));
        Term goodStep = new TypedApp(leib, trueEqP);

        Term result = DeductionTransformer.transform(hEq, goodStep, axioms);
        Term expectedLhs = imp(pOfB, new App(forallOp, new Bracket(a, and(cTrue(), qOfA))));
        Term expectedRhs = imp(pOfB, new App(forallOp, new Bracket(a, and(pOfB, qOfA))));
        Term expected = makeEq(expectedLhs, expectedRhs);

        assertFalse("Eliminated proof must not contain any hypothesis", result.containsAnyHypothesis());
        assertEquals(expected.traducBD(), result.type().traducBD());
    }

    /**
     * UX improvement discussed with Prof. Flaviani (13/12/2026):
     * Using avoidCaptureForHypothesis on E^z = (\forall a : z /\ R(a, b)) with H = [P(a)]
     * alpha-renames the bound variable 'a' to fresh 'c', keeping 'a' free (constant):
     *   - Step produces [\forall c : true /\ R(c, b)  =  \forall c : P(a) /\ R(c, b)]
     *   - Chains cleanly via transitivity with [\forall a : R(a, b) = \forall a : true /\ R(a, b)]
     *   - Eliminates H cleanly via D_H, yielding:
     *       [P(a) => (\forall a : R(a, b))  =  P(a) => (\forall c : P(a) /\ R(c, b))]
     */
    public void testAvoidCaptureAlphaRenamesAndSucceedsInDR() throws Exception {
        Var a = new Var(97);  // 'a' (free in H, bound in forall)
        Var b = new Var(98);  // 'b' (free in R(a, b))
        Var c = new Var(99);  // 'c' (expected fresh renamed binder)
        Var z = new Var(122); // 'z'
        Const predP = new Const(20, "c_{20}", "p->p");         // P(a): a != 0
        Const predR = new Const(22, "c_{22}", "p->p->p");      // R(a, b): a*b/a = b
        Const forallOp = new Const(61, "c_{61}", "(p->p)->p"); // \forall

        Term pOfA = new App(predP, a);
        Term rOfAB = new App(new App(predR, b), a);
        Term rOfCB = new App(new App(predR, b), c);

        // H = [P(a) = T], derive [true = P(a)]
        Term hEq = makeTruthEq(pOfA);
        TypedH hLeaf = new TypedH(hEq, "H1");
        Term pEqTrue = axioms.makeM3(hLeaf);
        Term trueEqP = new TypedApp(new TypedS(pEqTrue.type()), pEqTrue);

        // Previous step in subproof: [\forall a : R(a,b) = \forall a : true /\ R(a,b)]
        Term prevStep = makeAxiom(
            makeEq(
                new App(forallOp, new Bracket(a, rOfAB)),
                new App(forallOp, new Bracket(a, and(cTrue(), rOfAB)))
            ),
            "prevStep"
        );

        // User's Leibniz E^z = (\forall a : z /\ R(a, b))
        Bracket userLeib = new Bracket(z, new App(forallOp, new Bracket(a, and(z, rOfAB))));
        Bracket safeLeib = DeductionTransformer.avoidCaptureForHypothesis(userLeib, trueEqP);

        // Bound variable must have been alpha-renamed from 'a' (97) to 'c' (99)
        Bracket renamedQuant = (Bracket) ((App) safeLeib.t).q;
        assertEquals("Clashing bound var 'a' should be alpha-renamed to 'c'", 99, renamedQuant.x.indice);

        // Apply Leibniz step and chain via transitivity with prevStep
        Term safeStep = new TypedApp(new TypedL(safeLeib), trueEqP);
        Term chained = new TypedApp(prevStep, safeStep);

        // Eliminate H via D_H: must succeed cleanly and keep 'a' free in P(a) while 'c' is bound
        Term result = DeductionTransformer.transform(hEq, chained, axioms);
        Term expectedLhs = imp(pOfA, new App(forallOp, new Bracket(a, rOfAB)));
        Term expectedRhs = imp(pOfA, new App(forallOp, new Bracket(c, and(pOfA, rOfCB))));
        Term expected = makeEq(expectedLhs, expectedRhs);

        assertFalse("Eliminated proof must not contain any hypothesis", result.containsAnyHypothesis());
        assertEquals(expected.traducBD(), result.type().traducBD());
    }

    /**
     * Verifies that CalcLogic's full quantifier AST node:
     *   ((c_{62} c_{5}) (\lambda a. Range(a))) (\lambda a. z /\ Body(a, b))
     * renames BOTH the range Bracket and the body Bracket to the SAME fresh variable 'c'.
     */
    public void testAvoidCaptureSynchronizesRangeAndBodyInC62Quantifier() throws Exception {
        Var a = new Var(97);  // 'a' (free in H, bound in both range and body)
        Var b = new Var(98);  // 'b'
        Var z = new Var(122); // 'z'
        Const predP = new Const(20, "c_{20}", "p->p");
        Const predR = new Const(22, "c_{22}", "p->p->p");
        Const quantCtor = new Const(62, "c_{62}", "(p->p->p)->(p->p)->(p->p)->p");
        Const andOp = new Const(5, "c_{5}", "p->p->p");

        Term pOfA = new App(predP, a);
        Term rOfAB = new App(new App(predR, b), a);

        Term hEq = makeTruthEq(pOfA);
        TypedH hLeaf = new TypedH(hEq, "H1");
        Term trueEqP = new TypedApp(new TypedS(axioms.makeM3(hLeaf).type()), axioms.makeM3(hLeaf));

        // ((c_{62} c_{5}) (\lambda a. true)) (\lambda a. z /\ R(a, b))
        Term quantExpr = new App(
            new App(new App(quantCtor, andOp), new Bracket(a, cTrue())),
            new Bracket(a, and(z, rOfAB))
        );
        Bracket userLeib = new Bracket(z, quantExpr);
        Bracket safeLeib = DeductionTransformer.avoidCaptureForHypothesis(userLeib, trueEqP);

        App outer = (App) safeLeib.t;
        Bracket renamedBody = (Bracket) outer.q;
        Bracket renamedRange = (Bracket) ((App) outer.p).q;

        assertEquals("Body binder should be renamed to 'c' (99)", 99, renamedBody.x.indice);
        assertEquals("Range binder must also be synchronized to 'c' (99)", 99, renamedRange.x.indice);
    }
}
