package com.calclogic.proof;

import com.calclogic.entity.Resuelve;
import com.calclogic.entity.Simbolo;
import com.calclogic.lambdacalculo.App;
import com.calclogic.lambdacalculo.Const;
import com.calclogic.lambdacalculo.Term;
import com.calclogic.lambdacalculo.TypedA;
import com.calclogic.lambdacalculo.TypedApp;
import com.calclogic.lambdacalculo.TypedD;
import com.calclogic.lambdacalculo.TypedH;
import com.calclogic.lambdacalculo.Var;
import com.calclogic.parse.ProofMethodUtilities;
import com.calclogic.service.ResuelveManager;
import com.calclogic.service.SimboloManager;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.List;
import junit.framework.TestCase;

/**
 * Unit tests for DeductionMethodImpl (implication c_{2} and consequence c_{3}),
 * ProofBoolean DE flags, and CrudOperationsImpl.getActiveHypotheses (single & nested DE).
 */
public class DeductionMethodImplTest extends TestCase {

    private DeductionMethodImpl method;
    private SimboloManager stubSm;

    @Override
    protected void setUp() throws Exception {
        super.setUp();
        stubSm = (SimboloManager) Proxy.newProxyInstance(
            SimboloManager.class.getClassLoader(),
            new Class<?>[]{SimboloManager.class},
            new InvocationHandler() {
                @Override
                public Object invoke(Object proxy, Method m, Object[] args) throws Throwable {
                    if ("getSimbolo".equals(m.getName()) && args != null && args.length == 1) {
                        int id = ((Integer) args[0]).intValue();
                        Simbolo s = new Simbolo();
                        s.setId(id);
                        s.setTipo(id == 8 ? "p" : "p->p->p");
                        if (id == 2) s.setNotacion_latex("%(a1) \\Rightarrow %(a2)");
                        if (id == 3) s.setNotacion_latex("%(a1) \\Leftarrow %(a2)");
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
                public Object invoke(Object proxy, Method m, Object[] args) throws Throwable {
                    if ("getResuelveByUserAndTeorema".equals(m.getName()) && args != null && args.length >= 2 && args[1] instanceof String) {
                        String comb = (String) args[1];
                        if ("= (\\Phi_{bb} \\Phi_{b} c_{2}) (\\Phi_{cb} c_{3} \\Phi_{cb})".equals(comb)) {
                            Resuelve r = new Resuelve();
                            r.setVariables(";p,q");
                            r.setNumeroteorema("3.58");
                            return r;
                        }
                    }
                    return null;
                }
            }
        );
        Field rmField = TypedA.class.getDeclaredField("rm_");
        rmField.setAccessible(true);
        rmField.set(null, stubRm);

        method = new DeductionMethodImpl();
        method.simboloManager = stubSm;
    }

    private static Term makeTruthEq(Term body) {
        return new App(new App(new Const(0, "=", "x0->x0->p"), new Const(-1, "T", "p")), body).abstractEq(null);
    }

    /** Implication P => Q is curried as (c_{2} Q P). */
    private static Term imp(Term p, Term q) {
        return new App(new App(new Const(2, "c_{2}", "p->p->p"), q), p);
    }

    /** Consequence Q <= H is curried as (c_{3} H Q). */
    private static Term cons(Term q, Term h) {
        return new App(new App(new Const(3, "c_{3}", "p->p->p"), h), q);
    }

    public void testMethodMetadataAndProofBooleanFlags() {
        assertEquals("DE", method.getMethodStr());
        assertTrue("DE must be marked recursive", method.getIsRecursiveMethod());

        Term deConst = new Const("DE");
        assertTrue("DE must be a waiting method", ProofBoolean.isWaitingMethod(deConst));
        assertTrue("DE must be a linear recursive method", ProofBoolean.isLinearRecursiveMethod(deConst));
    }

    public void testExtractAntecedentAndConsequentForImplication() {
        Var p = new Var(112);
        Var q = new Var(113);
        Term goal = makeTruthEq(imp(p, q)); // [p => q = T]

        assertEquals(2, DeductionMethodImpl.mainOperatorId(goal));
        assertEquals(makeTruthEq(p), DeductionMethodImpl.extractAntecedent(goal));
        assertEquals(makeTruthEq(q), DeductionMethodImpl.extractConsequent(goal));
        assertEquals(makeTruthEq(q), method.initFormula(goal, null, "testuser"));
    }

    public void testExtractAntecedentAndConsequentForConsequence() {
        Var p = new Var(112);
        Var q = new Var(113);
        Term goal = makeTruthEq(cons(q, p)); // [q <= p = T] (antecedent is p, consequent is q)

        assertEquals(3, DeductionMethodImpl.mainOperatorId(goal));
        assertEquals(makeTruthEq(p), DeductionMethodImpl.extractAntecedent(goal));
        assertEquals(makeTruthEq(q), DeductionMethodImpl.extractConsequent(goal));
        assertEquals(makeTruthEq(q), method.initFormula(goal, null, "testuser"));
    }

    public void testFinishedProofForImplicationAndDeleteFinishProof() {
        Var p = new Var(112);
        Term goal = makeTruthEq(imp(p, p)); // [p => p = T]
        TypedH subProof = new TypedH(makeTruthEq(p), "H1");

        Term finished = method.finishedLinearRecursiveMethodProof("testuser", goal, subProof);
        assertTrue("Implication DE must finish as TypedD", finished instanceof TypedD);
        assertFalse("Finished proof must not contain any open hypothesis", finished.containsAnyHypothesis());
        assertEquals(goal.traducBD(), finished.type().traducBD());

        // deleteFinishProof must unwrap back to subProof
        Term unwrapped = method.deleteFinishProof(finished);
        assertSame(subProof, unwrapped);
    }

    public void testFinishedProofForConsequenceAndDeleteFinishProof() {
        Var p = new Var(112);
        Term goal = makeTruthEq(cons(p, p)); // [p <= p = T]
        TypedH subProof = new TypedH(makeTruthEq(p), "H1");

        Term finished = method.finishedLinearRecursiveMethodProof("testuser", goal, subProof);
        assertTrue("Consequence DE must wrap TypedD with consequence symmetry", finished instanceof TypedApp);
        assertFalse("Finished consequence proof must not contain any open hypothesis", finished.containsAnyHypothesis());
        assertEquals(goal.traducBD(), finished.type().traducBD());

        // deleteFinishProof must unwrap through the symmetry TypedApp back to subProof
        Term unwrapped = method.deleteFinishProof(finished);
        assertSame(subProof, unwrapped);
    }

    public void testHeaderFormatting() {
        Var p = new Var(112);
        Var q = new Var(113);
        Term goal = makeTruthEq(imp(p, q));

        String hdr = method.header("<center>$q$</center>", goal, "testuser");
        assertTrue("Header should announce assumed hypothesis", hdr.startsWith("Assuming $"));
        assertTrue("Header should include subgoal statement", hdr.contains("<center>$q$</center>"));
        assertTrue("Header should end with Sub Proof:<br>", hdr.endsWith("Sub Proof:<br>"));
    }

    public void testGetActiveHypothesesForNestedDE() throws Exception {
        Var p = new Var(112);
        Var q = new Var(113);
        Var r = new Var(114);
        // Goal: p => (q => r)
        Term goal = makeTruthEq(imp(p, imp(q, r)));

        CrudOperationsImpl crud = new CrudOperationsImpl();
        Field deField = CrudOperationsImpl.class.getDeclaredField("deduction");
        deField.setAccessible(true);
        deField.set(crud, method);

        // Single DE: active hypotheses = [ [p = T] ]
        Term m1 = ProofMethodUtilities.getTerm("DE");
        List<Term> hyps1 = crud.getActiveHypotheses(goal, m1, null, "testuser");
        assertEquals(1, hyps1.size());
        assertEquals(makeTruthEq(p), hyps1.get(0));

        // Nested DE DE: active hypotheses = [ [p = T], [q = T] ]
        Term m2 = ProofMethodUtilities.getTerm("DE DE");
        List<Term> hyps2 = crud.getActiveHypotheses(goal, m2, null, "testuser");
        assertEquals(2, hyps2.size());
        assertEquals(makeTruthEq(p), hyps2.get(0));
        assertEquals(makeTruthEq(q), hyps2.get(1));
    }
}
