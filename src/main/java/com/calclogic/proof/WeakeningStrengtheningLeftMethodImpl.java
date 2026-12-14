package com.calclogic.proof;

import com.calclogic.lambdacalculo.App;
import com.calclogic.lambdacalculo.Bracket;
import com.calclogic.lambdacalculo.Const;
import com.calclogic.lambdacalculo.Phi;
import com.calclogic.lambdacalculo.Sust;
import com.calclogic.lambdacalculo.Term;
import com.calclogic.lambdacalculo.TypeVerificationException;
import com.calclogic.lambdacalculo.TypedA;
import com.calclogic.lambdacalculo.TypedApp;
import com.calclogic.lambdacalculo.TypedI;
import com.calclogic.lambdacalculo.TypedM;
import com.calclogic.lambdacalculo.TypedS;
import com.calclogic.lambdacalculo.Var;
import com.calclogic.service.ResuelveManager;
import com.calclogic.service.SimboloManager;
import com.calclogic.parse.CombUtilities;
import org.springframework.beans.factory.annotation.Autowired;

import org.springframework.stereotype.Service;

/**
 *
 * @author ronald
 */
@Service
public class WeakeningStrengtheningLeftMethodImpl extends TransitivityFromLeftMethodImpl implements WeakeningStrengtheningLeftMethod {
    

    public WeakeningStrengtheningLeftMethodImpl(){
        Bool = true;
        setInitVariables("WL");
    }

    /**
     * Indicates the header that a proof that starts with weakening method must have.
     *  
     * @param nTeo: Number of the theorem to be proved, expressed in a string
     * @return The header message to be added to the proof
     */
    @Override
    public String header(String nTeo, Term formulaBeingProved, String usr){
        String word = "";
        if (formulaBeingProved instanceof App && ((App)formulaBeingProved).q.body() instanceof App && 
            ((App)((App)formulaBeingProved).q.body()).p instanceof App && 
            ((App)((App)((App)formulaBeingProved).q.body()).p).p instanceof Const &&
            ((Const)((App)((App)((App)formulaBeingProved).q.body()).p).p).getId() == 2)
            word = "weakening";
        else
            word = "strengthening";
        return "By "+word+" method<br>";
    }

    /**
     * This method will return the typedTerm that represents the sub derivation
     * tree that infer de use on Leibniz in weakening/strengthening 
     * @param leibniz: Term that represent de Leibniz expression 
     * @param nabla: derivation with root P op Q. The root is to be use as argument 
     *             for Leibniz rule with op in {Rightarrow,Leftarrow}
     * @return new TypedTerm that represent a derivation with root 
     *         (lambda z.E)P op_2 (lambda z.E)Q with op_2 in {Rightarrow,Leftarrow}
     * @throws com.calclogic.lambdacalculo.TypeVerificationException
     */
    @Override
    protected Term parityLeibniz(Term leibniz, Term nabla) throws TypeVerificationException {    
        Term t = leibniz.deleteLambdAtZScope(((Bracket)leibniz).x).bracketAbsBD(((Bracket)leibniz).x);//leibniz.traducBD(); 
        int ind = 0;
        
        while (t instanceof App) {
            Term nabla2 = nabla; // si no entra en ninguna guardia aborta el TApp(nabla,nabla)
            
            // este es el caso del cuantificador cuerpo
            if (t instanceof App && ((App)t).q instanceof App && 
                     ((App)((App)t).q).p instanceof App &&
                     ((App)((App)((App)t).q).p).p instanceof Const &&
                     ((App)((App)((App)t).q).p).q instanceof Const
                    ) {
                if (((Const)((App)((App)((App)t).q).p).p).getId() == 62 &&
                    ((ind=((Const)((App)((App)((App)t).q).p).q).getId()) == 5 || ind==4)    ) {

                    Term root = ((App)nabla.type()).q.body();
                    Var x = ((Bracket)((App)((App)t).q).q).x;
                    nabla = new TypedM(11,x.indice,nabla,nabla.type().traducBD().toString(),"AdminTeoremas");
                    if (ind == 5)
                       nabla2 = wsuc2(((App)((App)root).p).q, ((App)root).q,    
                                             (Const)((App)((App)root).p).p, ((App)((App)t).q).q );
                    else if (ind == 4)
                       nabla2 = wsec2(((App)((App)root).p).q, ((App)root).q,    
                                             (Const)((App)((App)root).p).p, ((App)((App)t).q).q );
                }
                t = ((App)t).p;
            }
            // este es el caso del cuantificador rango
            else if (t instanceof App && ((App)t).q instanceof App && 
                     ((App)((App)t).q).p instanceof Const &&
                     ((App)((App)t).q).q instanceof Const
                    ) {
                if (((Const)((App)((App)t).q).p).getId() == 62 &&
                    ((ind=((Const)((App)((App)t).q).q).getId()) == 5 || ind==4)   ) {
                    
                    Term root = ((App)nabla.type()).q.body();
                    Var x = ((Bracket)((App)((App)t).p).q).x;
                    nabla = new TypedM(11,x.indice,nabla,nabla.type().traducBD().toString(),"AdminTeoremas");
                    if (ind == 5)
                       nabla2 = wsub2(((App)((App)t).p).q, ((App)root).q,    
                                             (Const)((App)((App)root).p).p, ((App)((App)root).p).q);
                    else if (ind == 4)
                       nabla2 = wseb2(((App)((App)t).p).q, ((App)root).q,    
                                             (Const)((App)((App)root).p).p, ((App)((App)root).p).q);
                }
                t = ((App)((App)t).p).p;
            }
            else if (((App)t).q instanceof Const && ((Const)((App)t).q).getId() == 7 ) {
                Term root = ((App)nabla.type()).q.body();
                nabla2 = neg(((App)root).q, ((App)((App)root).p).q, 
                                             (Const)((App)((App)root).p).p);
                t = ((App)t).p;
            }
            else if (((App)t).q instanceof App && ((App)((App)t).q).p instanceof Const) {
                if (((Const)((App)((App)t).q).p).getId() == 2 ) {
                    Term root = ((App)nabla.type()).q.body();
                    nabla2 = wsl2(((App)root).q, ((App)((App)root).p).q, 
                                             (Const)((App)((App)root).p).p, ((App)((App)t).q).q);
                }
                else if ( (((Const)((App)((App)t).q).p).getId() != 1 ) ) {
                    Term root = ((App)nabla.type()).q.body();
                    nabla2 = wsl1(((App)root).q, ((App)((App)root).p).q, 
                                             (Const)((App)((App)root).p).p, ((App)((App)t).q).q,
                                             (Const)((App)((App)t).q).p);
                }
                t = ((App)t).p;
            }
            else if (((App)t).q instanceof Const && ((App)t).p instanceof App) {
                if ( ((Const)((App)t).q).getId()==3 ) {
                    Term root = ((App)nabla.type()).q.body();
                    nabla2 = wsr2(((App)root).q, ((App)((App)root).p).q, 
                                             (Const)((App)((App)root).p).p, ((App)((App)t).p).q);
                }
                else if (((Const)((App)t).q).getId() != 1) {
                    Term root = ((App)nabla.type()).q.body();
                    nabla2 = wsr1(((App)root).q, ((App)((App)root).p).q, 
                                             (Const)((App)((App)root).p).p, ((App)((App)t).p).q,
                                             (Const)((App)t).q);
                }
                t = ((App)((App)t).p).p;
            }
            nabla = new TypedApp(nabla2,nabla);
        }
        return nabla;
    }

    /**
     * This method returns a derivation tree of the form: 
     *
     *     Gamma |- (x op y) == (!x op' !y)
     *     -------------------------------- I [x,y:=p,q]
     *     Gamma |- (p op q) == (!p op' !q)
     * 
     * where op' is ==> when op is <== and op' is <== when op is ==>
     * 
     * @param p: formula to be substituted in the tree
     * @param q: formula to be substituted in the tree
     * @param op: Constant that can be ==> or <==
     * @return typed term that represent the derivation tree before
     */
    private Term neg(Term p, Term q, Const op) {
        
        String op2 = (op.getId() == 2?"c_{3}":"c_{2}");
        String P = p.toString();
        String Q = q.toString();                              
        String neg = "I^{[x_{113}, x_{112} := "+Q+", "+P+"]}A^{= (\\Phi_{cbbb} c_{7} \\Phi_{bb} "+op2+" c_{7}) (\\Phi_{bb} \\Phi_{b} "+op+")}";
        
        return CombUtilities.getTerm(neg,"AdminTeoremas",TypedA.sm_);
    }
    
    /**
     * This method returns a derivation tree of the form: 
     *
     *     Gamma |- (x op y) ==> ((x op1 z) op (y op1 z))
     *     ---------------------------------------------- I [x,y,z:=p,q,r]
     *     Gamma |- (p op q) ==> ((p op1 r) op (q op1 r))
     * 
     * where op' is ==> when op is <== and op' is <== when op is ==> 
     * and op1 can be /\, \/, or <==
     * 
     * @param p: formula to be substituted in the tree
     * @param q: formula to be substituted in the tree
     * @param op: Constant that can be ==> or <==
     * @param r: formula to be substituted in the tree
     * @param op1: Constant that can be /\, \/, or <==
     * @return typed term that represent the derivation tree before
     */
    private Term wsl1(Term p, Term q, Const op, Term r, Const op1) {
        
        String P = p.toString();
        String Q = q.toString();
        String R = r.toString();                                           
        String wsl1 = "I^{[x_{114}, x_{113}, x_{112} := "+R+", "+Q+", "+P+"]}A^{= (\\Phi_{K} (\\Phi_{K} (\\Phi_{K} T))) (\\Phi_{c(ccbb,b)} "+op+" "+op+" (\\Phi_{(bbb,b)} c_{2}) \\Phi_{(cbbb,b)} "+op1+" "+op1+")}";

        return CombUtilities.getTerm(wsl1,"AdminTeoremas",TypedA.sm_);
    }
    
    /**
     * This method returns a derivation tree of the form: 
     *
     *     Gamma |- (x op y) ==> ((x ==> z) op' (y ==> z))
     *     ---------------------------------------------- I [x,y,z:=p,q,r]
     *     Gamma |- (p op q) ==> ((p ==> r) op' (q ==> r))
     * 
     * where op' is ==> when op is <== and op' is <== when op is ==> 
     * and op1 can be /\, \/, or <==
     * 
     * @param p: formula to be substituted in the tree
     * @param q: formula to be substituted in the tree
     * @param op: Constant that can be ==> or <==
     * @param r: formula to be substituted in the tree
     * @return typed term that represent the derivation tree before
     */
    private Term wsl2(Term p, Term q, Const op, Term r) {
        
        String op2 = (op.getId() == 2?"c_{3}":"c_{2}");
        String P = p.toString();
        String Q = q.toString();
        String R = r.toString();                                              //= (\\Phi_{K} (\\Phi_{K} (\\Phi_{K} T))) (\\Phi_{c(ccbb,b)} c_{3} c_{2} (\\Phi_{(bbb,b)} c_{2}) \\Phi_{(cbbb,b)} c_{2} c_{2})
        String wsl2 = "I^{[x_{114}, x_{113}, x_{112} := "+R+", "+Q+", "+P+"]}A^{= (\\Phi_{K} (\\Phi_{K} (\\Phi_{K} T))) (\\Phi_{c(ccbb,b)} "+op+" "+op2+" (\\Phi_{(bbb,b)} c_{2}) \\Phi_{(cbbb,b)} c_{2} c_{2})}";
        
        return CombUtilities.getTerm(wsl2,"AdminTeoremas",TypedA.sm_);
    }
    
    private Term wsuc2(Term p, Term q, Const op, Term r) {

        //String op2 = (op.getId() == 2?"c_{2}":"c_{3}");
        String x = ((Bracket)r).x.toString();
        String P = p.toString();
        String Q = q.toString();
        String R = r.toString();                                              //= (\\Phi_{K} (\\Phi_{K} (\\Phi_{K} T))) (\\Phi_{c(ccbb,b)} c_{3} c_{2} (\\Phi_{(bbb,b)} c_{2}) \\Phi_{(cbbb,b)} c_{2} c_{2})
        String wsl2 = "I^{[x_{82}, "+(op.getId()==2?"x_{80}":"x_{81}")+", "+(op.getId()==2?"x_{81}":"x_{80}")+" := "+R+", \\lambda "+x+". "+P+", \\lambda "+x+". "+Q+"]} A^{= (\\Phi_{K} (\\Phi_{K} (\\Phi_{K} T))) (\\Phi_{cc(ccbbb,bb)} (\\Phi_{(bb,b)} "+op+") \\Phi_{b} "+op+" (\\Phi_{(bbbb,bb)} c_{2}) (\\Phi_{(cccbbbb,b)} (c_{62} c_{5} (\\Phi_{K} c_{8})) \\Phi_{b}) (c_{62} c_{5}) \\Phi_{b} (c_{62} c_{5}) \\Phi_{b})}";

        return CombUtilities.getTerm(wsl2,"AdminTeoremas",TypedA.sm_);
    }
    
    private Term wsub2(Term r, Term q, Const op, Term p) {

        String op2 = (op.getId() == 2?"c_{3}":"c_{2}");
        String x = ((Bracket)r).x.toString();
        String P = p.toString();
        String Q = q.toString();//
        String R = r.toString();                                            //= (\\Phi_{K} (\\Phi_{K} (\\Phi_{K} T))) (\\Phi_{cc(cccccbb,bb)} \\Phi_{b} \\Phi_{b} "+op2+" (\\Phi_{(bbcbb,bb)} c_{2}) (c_{62} c_{5}) \\Phi_{b} (c_{62} c_{5} (\\Phi_{K} c_{8})) \\Phi_{cccc(bbbb,b)} (\\Phi_{(bb,b)} "+op+") (c_{62} c_{5}) \\Phi_{b})
        String wsl2 = "I^{["+(op.getId()==2?"x_{80}":"x_{81}")+", x_{82}, "+(op.getId()==2?"x_{81}":"x_{80}")+" := \\lambda "+x+". "+P+", "+R+", \\lambda "+x+". "+Q+"]} A^{= (\\Phi_{K} (\\Phi_{K} (\\Phi_{K} T))) (\\Phi_{cc(cccccbb,bb)} \\Phi_{b} \\Phi_{b} "+op2+" (\\Phi_{(bbcbb,bb)} c_{2}) (c_{62} c_{5}) \\Phi_{b} (c_{62} c_{5} (\\Phi_{K} c_{8})) \\Phi_{cccc(bbbb,b)} (\\Phi_{(bb,b)} "+op+") (c_{62} c_{5}) \\Phi_{b})}}";

        return CombUtilities.getTerm(wsl2,"AdminTeoremas",TypedA.sm_);
    }
    
    private Term wsec2(Term p, Term q, Const op, Term r) {

        String op2 = (op.getId() == 2?"c_{2}":"c_{3}");
        String x = ((Bracket)r).x.toString();
        String P = p.toString();
        String Q = q.toString();
        String R = r.toString();                                              //= (\\Phi_{K} (\\Phi_{K} (\\Phi_{K} T))) (\\Phi_{c(ccbb,b)} c_{3} c_{2} (\\Phi_{(bbb,b)} c_{2}) \\Phi_{(cbbb,b)} c_{2} c_{2})
        String wsl2 = "I^{[x_{82}, "+(op.getId()==2?"x_{80}":"x_{81}")+", "+(op.getId()==2?"x_{81}":"x_{80}")+" := "+R+", \\lambda "+x+". "+P+", \\lambda "+x+". "+Q+"]} A^{= (\\Phi_{K} (\\Phi_{K} (\\Phi_{K} T))) (\\Phi_{cc(ccbbb,bb)} (\\Phi_{(bb,b)} "+op+") \\Phi_{b} "+op+" (\\Phi_{(bbbb,bb)} c_{2}) (\\Phi_{(cccbbbb,b)} (c_{62} c_{5} (\\Phi_{K} c_{8})) \\Phi_{b}) (c_{62} c_{4}) \\Phi_{b} (c_{62} c_{4}) \\Phi_{b})}";

        return CombUtilities.getTerm(wsl2,"AdminTeoremas",TypedA.sm_);
    }
    
    private Term wseb2(Term r, Term q, Const op, Term p) {

        //String op2 = (op.getId() == 2?"c_{3}":"c_{2}");
        String x = ((Bracket)r).x.toString();
        String P = p.toString();
        String Q = q.toString();//
        String R = r.toString();                                            //= (\\Phi_{K} (\\Phi_{K} (\\Phi_{K} T))) (\\Phi_{cc(cccccbb,bb)} \\Phi_{b} \\Phi_{b} "+op2+" (\\Phi_{(bbcbb,bb)} c_{2}) (c_{62} c_{5}) \\Phi_{b} (c_{62} c_{5} (\\Phi_{K} c_{8})) \\Phi_{cccc(bbbb,b)} (\\Phi_{(bb,b)} "+op+") (c_{62} c_{5}) \\Phi_{b})
        String wsl2 = "I^{["+(op.getId()==2?"x_{80}":"x_{81}")+", x_{82}, "+(op.getId()==2?"x_{81}":"x_{80}")+" := \\lambda "+x+". "+P+", "+R+", \\lambda "+x+". "+Q+"]} A^{= (\\Phi_{K} (\\Phi_{K} (\\Phi_{K} T))) (\\Phi_{cc(cccccbb,bb)} \\Phi_{b} \\Phi_{b} "+op+" (\\Phi_{(bbcbb,bb)} c_{2}) (c_{62} c_{4}) \\Phi_{b} (c_{62} c_{5} (\\Phi_{K} c_{8})) \\Phi_{cccc(bbbb,b)} (\\Phi_{(bb,b)} "+op+") (c_{62} c_{4}) \\Phi_{b})}";

        return CombUtilities.getTerm(wsl2,"AdminTeoremas",TypedA.sm_);
    }
    
    /**
     * This method returns a derivation tree of the form: 
     *
     *     Gamma |- (x op y) ==> ((z op1 x) op (z op1 y))
     *     ---------------------------------------------- I [x,y,z:=p,q,r]
     *     Gamma |- (p op q) ==> ((r op1 p) op (r op1 q))
     * 
     * where op is ==> or <== and op1 can be /\, \/, or ==>
     * 
     * @param p: formula to be substituted in the tree
     * @param q: formula to be substituted in the tree
     * @param op: Constant that can be ==> or <==
     * @param r: formula to be substituted in the tree
     * @param op1: Constant that can be /\, \/, or ==>
     * @return typed term that represent the derivation tree before
     */
    private Term wsr1(Term p, Term q, Const op, Term r, Const op1) {
        
        String P = p.toString();
        String Q = q.toString();
        String R = r.toString();                                              
        String wsr1 = "I^{[x_{113}, x_{114}, x_{112} := "+Q+", "+R+", "+P+"]}A^{= (\\Phi_{K} (\\Phi_{K} (\\Phi_{K} T))) (\\Phi_{(cccbb,b)} "+op+" (\\Phi_{(bbcb,b)} c_{2}) "+op1+" \\Phi_{cc(bbb,)} "+op+" "+op1+")}";
        
        return CombUtilities.getTerm(wsr1,"AdminTeoremas",TypedA.sm_);
    }
    
    /**
     * This method returns a derivation tree of the form: 
     *
     *     Gamma |- (x op y) ==> ((z <== x) op' (z <== y))
     *     ----------------------------------------------- I [x,y,z:=p,q,r]
     *     Gamma |- (p op q) ==> ((r <== p) op' (r <== q))
     * 
     * where where op' is ==> when op is <== and op' is <== when op is ==> 
     * 
     * @param p: formula to be substituted in the tree
     * @param q: formula to be substituted in the tree
     * @param op: Constant that can be ==> or <==
     * @param r: formula to be substituted in the tree
     * @return typed term that represent the derivation tree before
     */
    private Term wsr2(Term p, Term q, Const op, Term r) {
        
        String op2 = (op.getId() == 2?"c_{3}":"c_{2}");
        String P = p.toString();
        String Q = q.toString();
        String R = r.toString();                                              
        String wsr2 = "I^{[x_{113}, x_{114}, x_{112} := "+Q+", "+R+", "+P+"]}A^{= (\\Phi_{K} (\\Phi_{K} (\\Phi_{K} T))) (\\Phi_{(cccbb,b)} "+op+" (\\Phi_{(bbcb,b)} c_{2}) c_{3} \\Phi_{cc(bbb,)} "+op+" c_{3})}";
        
        return CombUtilities.getTerm(wsr2,"AdminTeoremas",TypedA.sm_);
    }

    /**
     * Auxiliar method for "finishedBaseMethodProof" that implements the corresponding
     * logic according to the weakening or strengthening method.It assumes we have a proof that so far has proved A == ...== F
     * 
     * 
     * @param formulaBeingProved: Formula that the user is trying to prove in this proof/sub-proof
     * @param proof: The proof tree so far
     * @param username: name of the user doing the proof
     * @param resuelveManager
     * @param simboloManager
     * @param expr: The root of the proof tree, which is the last line
     * @param initialExpr: The expression (could be a theorem) from which the user started the demonstration
     * @param finalExpr: The last line in the demonstration that the user has made
     * @return new proof if finished, else returns the same proof
     * @throws com.calclogic.lambdacalculo.TypeVerificationException
     */
    /*@Override
    public Term auxFinBaseMethodProof(Term formulaBeingProved, Term proof, String username,
                ResuelveManager resuelveManager, SimboloManager simboloManager, 
                Term expr, Term initialExpr, Term finalExpr) throws TypeVerificationException
    {
        String arrow = ((App)((App)formulaBeingProved).p).p.toString();
        Boolean rightArrow = arrow.equals("c_{2}"); // =>
        Boolean leftArrow = arrow.equals("c_{3}"); // <=

        // If we are weakening and the statement is A=>B or we are strengthening and the statement is A<=B
        if ((("WE".equals(this.methodStr)) && rightArrow) || (("ST".equals(this.methodStr)) && leftArrow)){
            // In this case we use the same finalization as in the transitivity method
            return transitivity.auxFinBaseMethodProof(formulaBeingProved,proof,username,resuelveManager,simboloManager,expr,initialExpr,finalExpr);
        }
        // If we are weakening and the statement is A<=B or we are strengthening and the statement is A=>B, 
        //   and at least one inference was made.
        //   >>>> NOTE: if the app forces to start from the left side, this case may be impossible (not sure)
        if (((("WE".equals(this.methodStr)) && leftArrow) || (("ST".equals(this.methodStr)) && rightArrow)) && (transFirstOpInferIndex(proof,true)!=0)){
            // Axiom: (q => p) == (p <= q)
            TypedA axiom = new TypedA(CombUtilities.getTerm("c_{1} (c_{2} x_{112} x_{113}) (c_{3} x_{113} x_{112})",null,null) );
            TypedI instantiation;

            if (isInverseImpl(expr,formulaBeingProved)){
                if ("WE".equals(this.methodStr)){
                    instantiation = new TypedI((Sust)CombUtilities.getTerm("[x_{112}, x_{113} := "+((App)((App)expr).p).q+", "+((App)expr).q+"]",null,null));
                }
                else {
                    instantiation = new TypedI((Sust)CombUtilities.getTerm("[x_{112}, x_{113} := "+((App)expr).q+", "+((App)((App)expr).p).q+"]",null,null));
                }
                return new TypedApp(new TypedApp(instantiation,axiom),proof);
            }
            if (isInverseImpl(((App)((App)expr).p).q,formulaBeingProved)){
                Term aux;
                if ("WE".equals(this.methodStr)){
                    instantiation = new TypedI((Sust)CombUtilities.getTerm("[x_{112}, x_{113} := "+((App)((App)((App)((App)expr).p).q).p).q+", "+((App)((App)((App)expr).p).q).q+"]",null,null));
                    aux = new TypedApp(instantiation,axiom);

                    return new TypedApp(new TypedApp(new TypedS(aux.type()),aux),new TypedApp(proof,new TypedA(new Const("c_{8}"))));
                }
                else {
                    instantiation = new TypedI((Sust)CombUtilities.getTerm("[x_{112}, x_{113} := "+((App)((App)((App)expr).p).q).q+", "+((App)((App)((App)((App)expr).p).q).p).q+"]",null,null));
                    aux = new TypedApp(instantiation,axiom);

                    return new TypedApp(aux,new TypedApp(proof,new TypedA(new Const("c_{8}"))));
                }
            }
        }
        return proof;
    }*/
    
    /**
     * This function delete the last part of the proof depends of the method
     * 
     * @param proof: The current proof
     * @return proof without the last part of the proof that finish the proof
     */
    public Term deleteFinishProof(Term proof) {
        return proof;
    }
}