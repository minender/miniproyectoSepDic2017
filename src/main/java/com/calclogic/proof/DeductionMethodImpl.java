package com.calclogic.proof;

import com.calclogic.lambdacalculo.App;
import com.calclogic.lambdacalculo.Bracket;
import com.calclogic.lambdacalculo.Const;
import com.calclogic.lambdacalculo.Sust;
import com.calclogic.lambdacalculo.Term;
import com.calclogic.lambdacalculo.TypeVerificationException;
import com.calclogic.lambdacalculo.TypedA;
import com.calclogic.lambdacalculo.TypedApp;
import com.calclogic.lambdacalculo.TypedD;
import com.calclogic.lambdacalculo.TypedI;
import com.calclogic.lambdacalculo.TypedS;
import com.calclogic.lambdacalculo.Var;
import com.calclogic.parse.CombUtilities;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;
import org.springframework.stereotype.Service;

/**
 * Deduction Metatheorem (Assume the Antecedent, DE) linear recursive proof method.
 * Supports both implication [H => Q] (c_{2}) and consequence [Q <= H] (c_{3}).
 */
@Service
public class DeductionMethodImpl extends GenericProofMethodImpl implements DeductionMethod {

    private static final String AX_CONS_DEF = "= (\\Phi_{bb} \\Phi_{b} c_{2}) (\\Phi_{cb} c_{3} \\Phi_{cb})"; // [p <= q = q => p]

    public DeductionMethodImpl() {
        setInitVariables("DE");
    }

    public static int mainOperatorId(Term beginFormula) {
        Term body = ((App) beginFormula).q.body();
        return ((Const) ((App) ((App) body).p).p).getId();
    }

    /**
     * Extracts the antecedent H as a closed abstracted equality [H = T].
     * For c_{2} (H => Q): curried as (c_{2} Q H), so H is body.q.
     * For c_{3} (Q <= H): curried as (c_{3} H Q), so H is body.p.q.
     */
    public static Term extractAntecedent(Term beginFormula) {
        Term body = ((App) beginFormula).q.body();
        int opId = ((Const) ((App) ((App) body).p).p).getId();
        Term hBody = (opId == 3) ? ((App) ((App) body).p).q : ((App) body).q;
        return new App(new App(new Const(0, "=", "x0->x0->p"), new Const(-1, "T", "p")), hBody).abstractEq(null);
    }

    /**
     * Extracts the consequent Q as a closed abstracted equality [Q = T].
     * For c_{2} (H => Q): curried as (c_{2} Q H), so Q is body.p.q.
     * For c_{3} (Q <= H): curried as (c_{3} H Q), so Q is body.q.
     */
    public static Term extractConsequent(Term beginFormula) {
        Term body = ((App) beginFormula).q.body();
        int opId = ((Const) ((App) ((App) body).p).p).getId();
        Term qBody = (opId == 3) ? ((App) body).q : ((App) ((App) body).p).q;
        return new App(new App(new Const(0, "=", "x0->x0->p"), new Const(-1, "T", "p")), qBody).abstractEq(null);
    }

    @Override
    public Term initFormula(Term beginFormula, Term proof, String usr) {
        return extractConsequent(beginFormula);
    }

    @Override
    public String header(String statement, Term beginFormula, String usr) {
        Term hypEq = extractAntecedent(beginFormula);
        String hypLatex = hypEq.toStringLaTeX(simboloManager, "", null);
        return "Assuming $" + hypLatex + "$, the following must be proved:<br>" + statement + "Sub Proof:<br>";
    }

    @Override
    public Term finishedLinearRecursiveMethodProof(String user, Term formulaBeingProved, Term proof) {
        try {
            Term hypEq = extractAntecedent(formulaBeingProved);
            Term dProof = new TypedD(hypEq, proof, user, TypedA.sm_);

            int opId = mainOperatorId(formulaBeingProved);
            if (opId == 3) {
                // Convert [H => Q = T] to [Q <= H = T] via [p <= q = q => p]
                Term body = ((App) formulaBeingProved).q.body();
                Term qBody = ((App) body).q;
                Term hBody = ((App) ((App) body).p).q;

                Term ax = CombUtilities.getTerm("A^{" + AX_CONS_DEF + "}", user, TypedA.sm_);
                ArrayList<Var> vars = new ArrayList<Var>();
                Term cur = ((App) ax.type()).q;
                while (cur instanceof Bracket) {
                    vars.add(((Bracket) cur).x);
                    cur = ((Bracket) cur).t;
                }
                ArrayList<Term> terms = new ArrayList<Term>();
                terms.add(qBody);
                terms.add(hBody);
                Term inst = new TypedApp(new TypedI(new Sust(vars, terms)), ax); // [Q <= H = H => Q]
                Term sym = new TypedApp(new TypedS(), inst);                      // [H => Q = Q <= H]
                return new TypedApp(sym, dProof);                                 // [Q <= H = T]
            }
            return dProof;
        } catch (TypeVerificationException e) {
            Logger.getLogger(DeductionMethodImpl.class.getName()).log(Level.SEVERE, null, e);
        }
        return proof;
    }

    @Override
    public String closingComment(Term proof, Term beginFormula, String usr) {
        return "$\\therefore~" + proof.type().toStringLaTeX(simboloManager, "", null) + "$";
    }

    @Override
    public Term deleteFinishProof(Term proof) {
        if (proof instanceof TypedD) {
            return ((TypedD) proof).getSubProof();
        }
        if (proof instanceof TypedApp && ((TypedApp) proof).q instanceof TypedD) {
            return ((TypedD) ((TypedApp) proof).q).getSubProof();
        }
        return proof;
    }
}
