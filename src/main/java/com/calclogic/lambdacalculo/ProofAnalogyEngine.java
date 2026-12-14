package com.calclogic.lambdacalculo;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Discovers and reconstructs kernel-verified analogous proofs within a theory (e.g. duality
 * in Boolean Algebra or additive/multiplicative duality) or across different theories
 * (e.g. Set Theory -> Boolean Algebra / Arithmetic / Rings) using pure combinator hashes.
 *
 * Algorithm (Prof. Federico Flaviani, 13/12/2026):
 *   1. Extract all premise leaves (TypedA) from a source derivation tree nabla_A.
 *   2. Abstract theory-specific constants (id > 15) from each leaf via Term.abstractConstEq
 *      to obtain (pureCombinator, constList). Logic axioms (empty constList) stay invariant.
 *   3. Look up candidate theorems in the target theory sharing each leaf's pureCombinator,
 *      and backtrack to find all mutually consistent non-trivial operator mappings
 *      sigma: ConstId_A -> ConstId_B.
 *   4. Reconstruct the target derivation tree nabla_B by substituting mapped TypedA leaves
 *      and applying sigma to constants inside TypedL / TypedI / TypedM / TypedD, verifying
 *      every inference step through CalcLogic's kernel (new TypedApp).
 */
public class ProofAnalogyEngine {

    /**
     * Representation of an axiom/theorem available in the target theory library.
     */
    public static class CandidateTheorem {
        public final String name;
        public final String pureCombinator;
        public final List<Integer> constList;
        public final TypedA typedA;

        public CandidateTheorem(String name, String pureCombinator, List<Integer> constList, TypedA typedA) {
            this.name = name;
            this.pureCombinator = pureCombinator;
            this.constList = constList;
            this.typedA = typedA;
        }
    }

    /**
     * Provider interface decoupling ProofAnalogyEngine from Hibernate/Spring DAOs.
     */
    public interface TheoryLibraryProvider {
        /**
         * Returns all proved theorems/axioms available in the target theory (and its
         * included ancestor theories) whose pure combinator equals pureCombinator.
         */
        List<CandidateTheorem> findByPureCombinator(String pureCombinator);

        /**
         * Returns a Const node with the proper type for the given target symbol id.
         */
        Const getConst(int symbolId) throws TypeVerificationException;
    }

    /**
     * A kernel-verified analogous theorem and proof produced by ProofAnalogyEngine.
     */
    public static class AnalogyResult {
        public final Term targetProof;
        public final Term targetStatement;
        public final Map<Integer, Integer> operatorMapping;
        public final Map<String, String> premiseMapping;

        public AnalogyResult(Term targetProof, Term targetStatement,
                             Map<Integer, Integer> operatorMapping,
                             Map<String, String> premiseMapping) {
            this.targetProof = targetProof;
            this.targetStatement = targetStatement;
            this.operatorMapping = Collections.unmodifiableMap(operatorMapping);
            this.premiseMapping = Collections.unmodifiableMap(premiseMapping);
        }
    }

    private static class LeafInfo {
        final String key;
        final String label;
        final String pureCombinator;
        final List<Integer> constList;

        LeafInfo(String key, String label, String pureCombinator, List<Integer> constList) {
            this.key = key;
            this.label = label;
            this.pureCombinator = pureCombinator;
            this.constList = constList;
        }
    }

    /**
     * Parses a comma-separated constant id list produced by Term.abstractConstEq (e.g. "55,42").
     */
    public static List<Integer> parseConstList(String consStr) {
        if (consStr == null || consStr.trim().isEmpty()) {
            return Collections.emptyList();
        }
        String[] parts = consStr.split(",");
        List<Integer> list = new ArrayList<Integer>(parts.length);
        for (String p : parts) {
            String trimmed = p.trim();
            if (!trimmed.isEmpty()) {
                list.add(Integer.parseInt(trimmed));
            }
        }
        return list;
    }

    /**
     * Computes (pureCombinator, constList) for a theorem equation term using CalcLogic's
     * standard Term.abstractConstEq canonicalization.
     */
    public static CandidateTheorem createCandidate(String name, TypedA typedA) {
        String[] cons = new String[1];
        String pure = typedA.type().traducBD().abstractConstEq(cons).toString();
        return new CandidateTheorem(name, pure, parseConstList(cons[0]), typedA);
    }

    /**
     * Finds all kernel-verified analogous proofs of sourceProof in the library provided
     * by targetLibrary.
     */
    public static List<AnalogyResult> findAnalogies(Term sourceProof, TheoryLibraryProvider targetLibrary) {
        if (sourceProof == null || targetLibrary == null) {
            return Collections.emptyList();
        }

        // 1. Collect all distinct theory premise leaves (constList non-empty)
        Map<String, LeafInfo> theoryLeaves = new LinkedHashMap<String, LeafInfo>();
        collectTheoryLeaves(sourceProof, theoryLeaves);

        if (theoryLeaves.isEmpty()) {
            // Purely propositional/logic proof with no theory-specific operators (id > 15)
            return Collections.emptyList();
        }

        List<LeafInfo> leaves = new ArrayList<LeafInfo>(theoryLeaves.values());
        List<List<CandidateTheorem>> candidatesPerLeaf = new ArrayList<List<CandidateTheorem>>(leaves.size());
        for (LeafInfo leaf : leaves) {
            List<CandidateTheorem> cands = targetLibrary.findByPureCombinator(leaf.pureCombinator);
            if (cands == null || cands.isEmpty()) {
                return Collections.emptyList();
            }
            candidatesPerLeaf.add(cands);
        }

        // 2. Backtrack to find all consistent non-trivial operator mappings sigma
        List<AnalogyResult> results = new ArrayList<AnalogyResult>();
        Set<String> seenStatements = new HashSet<String>();
        String sourceStmtBD = sourceProof.type().traducBD().toString();

        Map<Integer, Integer> sigma = new LinkedHashMap<Integer, Integer>();
        Map<String, CandidateTheorem> assignedLeaves = new LinkedHashMap<String, CandidateTheorem>();

        backtrack(0, leaves, candidatesPerLeaf, sigma, assignedLeaves,
                  sourceProof, sourceStmtBD, targetLibrary, seenStatements, results);

        return results;
    }

    private static void collectTheoryLeaves(Term term, Map<String, LeafInfo> out) {
        if (term == null) {
            return;
        }
        if (term instanceof TypedA) {
            TypedA ta = (TypedA) term;
            String key = leafKey(ta);
            if (!out.containsKey(key)) {
                String[] cons = new String[1];
                Term pureTerm = ta.type().traducBD().abstractConstEq(cons);
                if (pureTerm != null) {
                    List<Integer> constIds = parseConstList(cons[0]);
                    if (!constIds.isEmpty()) {
                        String label = (ta.getNSt() != null && !ta.getNSt().isEmpty()) ? ta.getNSt() : key;
                        out.put(key, new LeafInfo(key, label, pureTerm.toString(), constIds));
                    }
                }
            }
        } else if (term instanceof TypedApp) {
            TypedApp app = (TypedApp) term;
            collectTheoryLeaves(app.p, out);
            collectTheoryLeaves(app.q, out);
        } else if (term instanceof TypedM) {
            collectTheoryLeaves(((TypedM) term).getProof(), out);
        } else if (term instanceof TypedD) {
            collectTheoryLeaves(((TypedD) term).getProof(), out);
        } else if (term instanceof App) {
            App app = (App) term;
            collectTheoryLeaves(app.p, out);
            collectTheoryLeaves(app.q, out);
        }
    }

    private static String leafKey(TypedA ta) {
        if (ta.getCombDBType() != null && !ta.getCombDBType().isEmpty()) {
            return ta.getCombDBType();
        }
        return ta.type().traducBD().toString();
    }

    private static void backtrack(int idx,
                                  List<LeafInfo> leaves,
                                  List<List<CandidateTheorem>> candidatesPerLeaf,
                                  Map<Integer, Integer> sigma,
                                  Map<String, CandidateTheorem> assignedLeaves,
                                  Term sourceProof,
                                  String sourceStmtBD,
                                  TheoryLibraryProvider targetLibrary,
                                  Set<String> seenStatements,
                                  List<AnalogyResult> results) {
        if (idx == leaves.size()) {
            if (isIdentityMapping(sigma)) {
                return;
            }
            try {
                Term translated = translateProof(sourceProof, sigma, assignedLeaves, targetLibrary);
                Term targetStmt = translated.type();
                String targetStmtBD = targetStmt.traducBD().toString();
                if (targetStmtBD.equals(sourceStmtBD)) {
                    return;
                }
                if (seenStatements.add(targetStmtBD)) {
                    Map<String, String> premiseNames = new LinkedHashMap<String, String>();
                    for (LeafInfo leaf : leaves) {
                        CandidateTheorem cand = assignedLeaves.get(leaf.key);
                        premiseNames.put(leaf.label, cand.name);
                    }
                    results.add(new AnalogyResult(
                        translated,
                        targetStmt,
                        new LinkedHashMap<Integer, Integer>(sigma),
                        premiseNames
                    ));
                }
            } catch (TypeVerificationException ignored) {
                // Kernel rejected this candidate mapping (e.g., type mismatch between operators)
            }
            return;
        }

        LeafInfo leaf = leaves.get(idx);
        for (CandidateTheorem cand : candidatesPerLeaf.get(idx)) {
            if (cand.constList.size() != leaf.constList.size()) {
                continue;
            }
            // Check compatibility with current partial sigma and record newly added entries
            List<Integer> newlyBound = new ArrayList<Integer>();
            boolean compatible = true;
            for (int k = 0; k < leaf.constList.size(); k++) {
                Integer srcId = leaf.constList.get(k);
                Integer dstId = cand.constList.get(k);
                Integer existing = sigma.get(srcId);
                if (existing != null) {
                    if (!existing.equals(dstId)) {
                        compatible = false;
                        break;
                    }
                } else {
                    sigma.put(srcId, dstId);
                    newlyBound.add(srcId);
                }
            }

            if (compatible) {
                assignedLeaves.put(leaf.key, cand);
                backtrack(idx + 1, leaves, candidatesPerLeaf, sigma, assignedLeaves,
                          sourceProof, sourceStmtBD, targetLibrary, seenStatements, results);
                assignedLeaves.remove(leaf.key);
            }

            // Rollback newly bound entries
            for (Integer srcId : newlyBound) {
                sigma.remove(srcId);
            }
        }
    }

    private static boolean isIdentityMapping(Map<Integer, Integer> sigma) {
        for (Map.Entry<Integer, Integer> e : sigma.entrySet()) {
            if (!e.getKey().equals(e.getValue())) {
                return false;
            }
        }
        return true;
    }

    /**
     * Reconstructs a derivation tree by applying operator mapping sigma and leaf substitution
     * leafMap, verifying every inference step through CalcLogic's kernel constructors.
     */
    public static Term translateProof(Term proof,
                                      Map<Integer, Integer> sigma,
                                      Map<String, CandidateTheorem> leafMap,
                                      TheoryLibraryProvider targetLibrary)
            throws TypeVerificationException {
        if (proof instanceof TypedA) {
            TypedA ta = (TypedA) proof;
            String key = leafKey(ta);
            CandidateTheorem mapped = leafMap.get(key);
            if (mapped != null) {
                return alignLeafVariables(ta, mapped.typedA);
            }
            return ta; // Pure logic axiom (id <= 15)
        }
        if (proof instanceof TypedS) {
            return new TypedS();
        }
        if (proof instanceof TypedL) {
            Bracket orig = (Bracket) proof.type();
            Term translatedBody = translateTerm(orig.t, sigma, targetLibrary);
            return new TypedL(new Bracket(orig.x, translatedBody, orig.tipo));
        }
        if (proof instanceof TypedI) {
            Sust orig = (Sust) proof.type();
            ArrayList<Var> newVars = new ArrayList<Var>(orig.vars);
            ArrayList<Term> newTerms = new ArrayList<Term>(orig.terms.size());
            for (Term t : orig.terms) {
                newTerms.add(translateTerm(t, sigma, targetLibrary));
            }
            return new TypedI(new Sust(newVars, newTerms));
        }
        if (proof instanceof TypedM) {
            return translateProof(((TypedM) proof).getProof(), sigma, leafMap, targetLibrary);
        }
        if (proof instanceof TypedD) {
            return translateProof(((TypedD) proof).getProof(), sigma, leafMap, targetLibrary);
        }
        if (proof instanceof TypedApp) {
            TypedApp app = (TypedApp) proof;
            if (app.inferType == 'i' && app.p instanceof TypedI) {
                // If app.q is a mapped TypedA leaf, avoid double-instantiation by remapping
                // TypedI's variable names directly to the raw target leaf's outer variables.
                Term newQ;
                if (app.q instanceof TypedA) {
                    CandidateTheorem mapped = leafMap.get(leafKey((TypedA) app.q));
                    newQ = (mapped != null) ? mapped.typedA : app.q;
                } else {
                    newQ = translateProof(app.q, sigma, leafMap, targetLibrary);
                }
                Term newP = translateInstantiation((TypedI) app.p, app.q.type(), newQ.type(), sigma, targetLibrary);
                return new TypedApp(newP, newQ);
            }
            Term newP = translateProof(app.p, sigma, leafMap, targetLibrary);
            Term newQ = translateProof(app.q, sigma, leafMap, targetLibrary);
            return new TypedApp(newP, newQ);
        }
        throw new TypeVerificationException();
    }

    /**
     * When transferring across theories that name their free variables differently
     * (e.g., Set Theory uses A,B while Arithmetic uses x,y), wraps targetLeaf in a
     * variable-renaming TypedI so its outer variable names match origLeaf's names.
     */
    private static Term alignLeafVariables(TypedA origLeaf, TypedA targetLeaf)
            throws TypeVerificationException {
        List<Var> origVars = outerVars(origLeaf.type());
        List<Var> targetVars = outerVars(targetLeaf.type());
        if (origVars.size() != targetVars.size() || origVars.isEmpty()) {
            return targetLeaf;
        }
        boolean differs = false;
        for (int i = 0; i < origVars.size(); i++) {
            if (origVars.get(i).indice != targetVars.get(i).indice) {
                differs = true;
                break;
            }
        }
        if (!differs) {
            return targetLeaf;
        }
        ArrayList<Var> vars = new ArrayList<Var>(targetVars.size());
        ArrayList<Term> terms = new ArrayList<Term>(origVars.size());
        for (int i = 0; i < targetVars.size(); i++) {
            vars.add(new Var(targetVars.get(i).indice));
            terms.add(new Var(origVars.get(i).indice));
        }
        return new TypedApp(new TypedI(new Sust(vars, terms)), targetLeaf);
    }

    /**
     * Translates a TypedI substitution for cross-theory transfer: remaps substitution
     * variable names positionally from origTargetType's outer lambda binders (e.g. a, b
     * in Set Theory) to newTargetType's outer lambda binders (e.g. x, y in Arithmetic),
     * and translates any theory constants inside the substituted terms via sigma.
     */
    private static Term translateInstantiation(TypedI origInst,
                                               Term origTargetType,
                                               Term newTargetType,
                                               Map<Integer, Integer> sigma,
                                               TheoryLibraryProvider targetLibrary)
            throws TypeVerificationException {
        List<Var> origVars = outerVars(origTargetType);
        List<Var> newVars = outerVars(newTargetType);
        Map<Integer, Var> varMap = new LinkedHashMap<Integer, Var>();
        int n = Math.min(origVars.size(), newVars.size());
        for (int i = 0; i < n; i++) {
            varMap.put(origVars.get(i).indice, newVars.get(i));
        }

        Sust orig = (Sust) origInst.type();
        ArrayList<Var> remappedVars = new ArrayList<Var>(orig.vars.size());
        ArrayList<Term> translatedTerms = new ArrayList<Term>(orig.terms.size());
        for (int i = 0; i < orig.vars.size(); i++) {
            Var v = orig.vars.get(i);
            Var mapped = varMap.get(v.indice);
            remappedVars.add(mapped != null ? new Var(mapped.indice) : new Var(v.indice));
            translatedTerms.add(translateTerm(orig.terms.get(i), sigma, targetLibrary));
        }
        return new TypedI(new Sust(remappedVars, translatedTerms));
    }

    private static List<Var> outerVars(Term eqType) {
        List<Var> vars = new ArrayList<Var>();
        if (eqType instanceof App) {
            Term cur = ((App) eqType).q;
            while (cur instanceof Bracket) {
                vars.add(((Bracket) cur).x);
                cur = ((Bracket) cur).t;
            }
        }
        return vars;
    }

    private static Term translateTerm(Term t,
                                      Map<Integer, Integer> sigma,
                                      TheoryLibraryProvider targetLibrary)
            throws TypeVerificationException {
        if (t instanceof Const) {
            Const c = (Const) t;
            if (c.getId() > 15 && sigma.containsKey(c.getId())) {
                return targetLibrary.getConst(sigma.get(c.getId()));
            }
            return c;
        }
        if (t instanceof Var) {
            return new Var(((Var) t).indice);
        }
        if (t instanceof App) {
            App a = (App) t;
            return new App(
                translateTerm(a.p, sigma, targetLibrary),
                translateTerm(a.q, sigma, targetLibrary)
            );
        }
        if (t instanceof Bracket) {
            Bracket b = (Bracket) t;
            return new Bracket(b.x, translateTerm(b.t, sigma, targetLibrary), b.tipo);
        }
        return t;
    }
}
