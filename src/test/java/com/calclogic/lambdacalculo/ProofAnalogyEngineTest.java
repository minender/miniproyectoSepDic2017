package com.calclogic.lambdacalculo;

import com.calclogic.entity.Simbolo;
import com.calclogic.parse.CombUtilities;
import com.calclogic.service.SimboloManager;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import junit.framework.TestCase;

/**
 * Unit tests for ProofAnalogyEngine:
 *   - Boolean Algebra Duality (automatic dual theorem discovery & verified proof reconstruction)
 *   - Cross-theory proof transfer (Set Theory -> Arithmetic additive & multiplicative)
 *   - Missing premise rejection & inconsistent operator mapping rejection
 *   - Mixed logic (id <= 15) + theory (id > 15) proofs including TypedD (DE)
 */
public class ProofAnalogyEngineTest extends TestCase {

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
                        s.setTipo(typeForSymbol(id));
                        return s;
                    }
                    return null;
                }
            }
        );
        TypedA.sm_ = stubSm;
    }

    private static String typeForSymbol(int id) {
        switch (id) {
            case 8:  return "p";          // true
            case 25: // empty set
            case 42: // 0
            case 43: // 1
            case 72: // Boolean 0
            case 73: // Boolean 1
                return "t";
            case 24: // union
            case 55: // +
            case 57: // *
            case 70: // Boolean join (+)
            case 71: // Boolean meet (*)
            case 74: // extra binary op
                return "t->t->t";
            case 75: // Boolean unary predicate / equality on t
                return "t->t->p";
            default:
                return "p->p->p";
        }
    }

    private static Const sym(int id) {
        return new Const(id, "c_{" + id + "}", typeForSymbol(id));
    }

    private static Term bin(int opId, Term left, Term right) {
        return new App(new App(sym(opId), right), left);
    }

    private static Term makeEq(Term lhs, Term rhs) {
        return new App(new App(new Const(0, "=", "x0->x0->p"), rhs), lhs).abstractEq(null);
    }

    private static Term makeTruthEq(Term body) {
        return new App(new App(new Const(0, "=", "x0->x0->p"), new Const(-1, "T", "p")), body).abstractEq(null);
    }

    private TypedA makeAxiom(Term eq, String name) {
        String combStr = eq.traducBD().toString();
        Term parsedComb = CombUtilities.getTerm(combStr, null, stubSm);
        assertNotNull("Failed to parse combinator: " + combStr, parsedComb);
        String freeVars = eq.freeVarsFromAbstractedEq();
        String boundVars = eq.getBoundVarsComma();
        String vars = (boundVars != null ? boundVars : "") + ";" + (freeVars != null ? freeVars : "");
        if (";".equals(vars)) {
            vars = "";
        }
        return new TypedA(parsedComb, vars, name, combStr);
    }

    private static class InMemoryLibrary implements ProofAnalogyEngine.TheoryLibraryProvider {
        private final Map<String, List<ProofAnalogyEngine.CandidateTheorem>> byPure =
            new HashMap<String, List<ProofAnalogyEngine.CandidateTheorem>>();

        void add(String name, TypedA axiom) {
            ProofAnalogyEngine.CandidateTheorem cand = ProofAnalogyEngine.createCandidate(name, axiom);
            List<ProofAnalogyEngine.CandidateTheorem> list = byPure.get(cand.pureCombinator);
            if (list == null) {
                list = new ArrayList<ProofAnalogyEngine.CandidateTheorem>();
                byPure.put(cand.pureCombinator, list);
            }
            list.add(cand);
        }

        @Override
        public List<ProofAnalogyEngine.CandidateTheorem> findByPureCombinator(String pureCombinator) {
            List<ProofAnalogyEngine.CandidateTheorem> list = byPure.get(pureCombinator);
            return list != null ? list : new ArrayList<ProofAnalogyEngine.CandidateTheorem>();
        }

        @Override
        public Const getConst(int symbolId) {
            return sym(symbolId);
        }
    }

    /**
     * Boolean Algebra Duality MVP:
     * Given axioms for (+, 0) = (70, 72) and (*, 1) = (71, 73), prove:
     *   [(x + 0) + y = y + x]
     * using Leibniz (TypedL with E^z = z + y), right-identity [x + 0 = x], and commutativity [x + y = y + x].
     * ProofAnalogyEngine must automatically discover and kernel-verify the dual:
     *   [(x * 1) * y = y * x]
     * with sigma = {70 -> 71, 72 -> 73}.
     */
    public void testBooleanAlgebraDualityWithLeibnizAndTransitivity() throws Exception {
        Var x = new Var(120); // 'x'
        Var y = new Var(121); // 'y'
        Var z = new Var(122); // 'z'

        TypedA idJoin   = makeAxiom(makeEq(bin(70, x, sym(72)), x), "BA.IdJoin");
        TypedA commJoin = makeAxiom(makeEq(bin(70, x, y), bin(70, y, x)), "BA.CommJoin");
        TypedA idMeet   = makeAxiom(makeEq(bin(71, x, sym(73)), x), "BA.IdMeet");
        TypedA commMeet = makeAxiom(makeEq(bin(71, x, y), bin(71, y, x)), "BA.CommMeet");

        InMemoryLibrary boolLib = new InMemoryLibrary();
        boolLib.add("BA.IdJoin", idJoin);
        boolLib.add("BA.CommJoin", commJoin);
        boolLib.add("BA.IdMeet", idMeet);
        boolLib.add("BA.CommMeet", commMeet);

        // Proof of [(x + 0) + y = y + x]:
        //   step1 = L^{\lambda z. z + y} BA.IdJoin   : [(x + 0) + y = x + y]
        //   step2 = BA.CommJoin                      : [x + y = y + x]
        //   proof = step1 step2                      : [(x + 0) + y = y + x]
        Term step1 = new TypedApp(new TypedL(new Bracket(z, bin(70, z, y))), idJoin);
        Term proof = new TypedApp(step1, commJoin);

        List<ProofAnalogyEngine.AnalogyResult> results = ProofAnalogyEngine.findAnalogies(proof, boolLib);
        assertEquals("Should discover exactly 1 dual theorem", 1, results.size());

        ProofAnalogyEngine.AnalogyResult dual = results.get(0);
        Term expectedDual = makeEq(bin(71, bin(71, x, sym(73)), y), bin(71, y, x));
        assertEquals(expectedDual.traducBD(), dual.targetStatement.traducBD());
        assertEquals(Integer.valueOf(71), dual.operatorMapping.get(70));
        assertEquals(Integer.valueOf(73), dual.operatorMapping.get(72));
        assertEquals("BA.IdMeet", dual.premiseMapping.get("BA.IdJoin"));
        assertEquals("BA.CommMeet", dual.premiseMapping.get("BA.CommJoin"));
    }

    /**
     * Cross-Theory Transfer (Set Theory -> Arithmetic):
     * Prove [empty U A = A] in Set Theory (24=U, 25=empty) via Instantiation + Transitivity:
     *   step1 = I^{[A:=empty, B:=A]} (A U B = B U A)  : [empty U A = A U empty]
     *   step2 = (A U empty = A)                       : [A U empty = A]
     * Transfer to Arithmetic library containing BOTH (+, 0) = (55, 42) and (*, 1) = (57, 43).
     * Must discover BOTH [0 + x = x] AND [1 * x = x], both kernel-verified!
     */
    public void testCrossTheoryTransferSetTheoryToArithmetic() throws Exception {
        Var a = new Var(97);  // 'a'
        Var b = new Var(98);  // 'b'
        Var x = new Var(120); // 'x'
        Var y = new Var(121); // 'y'

        // Source (Set Theory)
        TypedA setId   = makeAxiom(makeEq(bin(24, a, sym(25)), a), "Set.IdUnion");
        TypedA setComm = makeAxiom(makeEq(bin(24, a, b), bin(24, b, a)), "Set.CommUnion");

        // Proof of [empty U a = a]:
        //   commInst : [empty U a = a U empty]  (substituting a := empty, b := a)
        ArrayList<Var> vars = new ArrayList<Var>();
        vars.add(a);
        vars.add(b);
        ArrayList<Term> terms = new ArrayList<Term>();
        terms.add(sym(25));
        terms.add(a);
        Term commInst = new TypedApp(new TypedI(new Sust(vars, terms)), setComm);
        Term setProof = new TypedApp(commInst, setId);

        // Target (Arithmetic: both +/0 and */1)
        InMemoryLibrary arithLib = new InMemoryLibrary();
        arithLib.add("A.2", makeAxiom(makeEq(bin(55, x, sym(42)), x), "A.2"));
        arithLib.add("A.4", makeAxiom(makeEq(bin(55, x, y), bin(55, y, x)), "A.4"));
        arithLib.add("A.6", makeAxiom(makeEq(bin(57, x, sym(43)), x), "A.6"));
        arithLib.add("A.9", makeAxiom(makeEq(bin(57, x, y), bin(57, y, x)), "A.9"));

        List<ProofAnalogyEngine.AnalogyResult> results = ProofAnalogyEngine.findAnalogies(setProof, arithLib);
        assertEquals("Should discover both additive and multiplicative analogies", 2, results.size());

        Set<String> discovered = new HashSet<String>();
        for (ProofAnalogyEngine.AnalogyResult r : results) {
            discovered.add(r.targetStatement.traducBD().toString());
        }
        String expectedAdd = makeEq(bin(55, sym(42), x), x).traducBD().toString();
        String expectedMul = makeEq(bin(57, sym(43), x), x).traducBD().toString();
        assertTrue("Must discover [0 + x = x]", discovered.contains(expectedAdd));
        assertTrue("Must discover [1 * x = x]", discovered.contains(expectedMul));
    }

    /**
     * If a required premise is missing in the target theory, no analogy is produced.
     */
    public void testMissingPremiseReturnsEmpty() throws Exception {
        Var x = new Var(120);
        Var y = new Var(121);
        Var z = new Var(122);

        TypedA idJoin   = makeAxiom(makeEq(bin(70, x, sym(72)), x), "BA.IdJoin");
        TypedA commJoin = makeAxiom(makeEq(bin(70, x, y), bin(70, y, x)), "BA.CommJoin");
        Term proof = new TypedApp(new TypedApp(new TypedL(new Bracket(z, bin(70, z, y))), idJoin), commJoin);

        // Target library only has idMeet, missing commMeet
        InMemoryLibrary incompleteLib = new InMemoryLibrary();
        incompleteLib.add("BA.IdMeet", makeAxiom(makeEq(bin(71, x, sym(73)), x), "BA.IdMeet"));

        List<ProofAnalogyEngine.AnalogyResult> results = ProofAnalogyEngine.findAnalogies(proof, incompleteLib);
        assertTrue("Missing required premise must return empty list", results.isEmpty());
    }

    /**
     * If leaf 1 forces 70 -> 71 while leaf 2 only has a candidate forcing 70 -> 74,
     * backtracking must reject the inconsistent operator mapping.
     */
    public void testInconsistentOperatorMappingIsRejected() throws Exception {
        Var x = new Var(120);
        Var y = new Var(121);
        Var z = new Var(122);

        TypedA idJoin   = makeAxiom(makeEq(bin(70, x, sym(72)), x), "BA.IdJoin");
        TypedA commJoin = makeAxiom(makeEq(bin(70, x, y), bin(70, y, x)), "BA.CommJoin");
        Term proof = new TypedApp(new TypedApp(new TypedL(new Bracket(z, bin(70, z, y))), idJoin), commJoin);

        InMemoryLibrary inconsistentLib = new InMemoryLibrary();
        inconsistentLib.add("Other.Id", makeAxiom(makeEq(bin(71, x, sym(73)), x), "Other.Id"));
        inconsistentLib.add("Other.Comm", makeAxiom(makeEq(bin(74, x, y), bin(74, y, x)), "Other.Comm"));

        List<ProofAnalogyEngine.AnalogyResult> results = ProofAnalogyEngine.findAnalogies(proof, inconsistentLib);
        assertTrue("Inconsistent operator mapping (70->71 vs 70->74) must be rejected", results.isEmpty());
    }

    /**
     * Mixed logic (id <= 15) + theory (id > 15) proof:
     * Combine a logic axiom (true => p = p, id <= 15) with a theory equality axiom (x + 0 = x)
     * via Symmetry + Transitivity on a propositional predicate c_{75}(x, y) (e.g. x <= y).
     */
    public void testMixedLogicAndTheoryAxiomsPreserveLogicConstants() throws Exception {
        Var x = new Var(120);
        Var y = new Var(121);
        Var z = new Var(122);

        // Theory axiom: [x + 0 = x] -> analog [x * 1 = x]
        TypedA idJoin = makeAxiom(makeEq(bin(70, x, sym(72)), x), "BA.IdJoin");
        TypedA idMeet = makeAxiom(makeEq(bin(71, x, sym(73)), x), "BA.IdMeet");

        // Proof using Symmetry (TypedS) + Leibniz with a logic implication c_{2} (id <= 15)
        // [p => (x = y) = p => (x + 0 = y)] where '=' is c_{75}(x, y)
        Var p = new Var(112);
        Term relZ = new App(new App(sym(75), y), z);
        Term impRel = new App(new App(new Const(2, "c_{2}", "p->p->p"), relZ), p);
        Term symId = new TypedApp(new TypedS(), idJoin); // [x = x + 0]
        Term proof = new TypedApp(new TypedL(new Bracket(z, impRel)), symId);

        InMemoryLibrary targetLib = new InMemoryLibrary();
        targetLib.add("BA.IdMeet", idMeet);

        List<ProofAnalogyEngine.AnalogyResult> results = ProofAnalogyEngine.findAnalogies(proof, targetLib);
        assertEquals(1, results.size());

        Term expectedLhs = new App(new App(new Const(2, "c_{2}", "p->p->p"), new App(new App(sym(75), y), x)), p);
        Term expectedRhs = new App(new App(new Const(2, "c_{2}", "p->p->p"), new App(new App(sym(75), y), bin(71, x, sym(73)))), p);
        Term expected = makeEq(expectedLhs, expectedRhs);
        assertEquals(expected.traducBD(), results.get(0).targetStatement.traducBD());
    }
}
