/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package com.calclogic.forms;

import com.calclogic.entity.Resuelve;
import org.calclogic.kernel.proof.ProofBoolean;
import org.calclogic.kernel.lambdacalculo.App;
import org.calclogic.kernel.lambdacalculo.Const;
import org.calclogic.kernel.lambdacalculo.Term;
import com.calclogic.service.DisponeManager;
import com.calclogic.service.ResuelveManager;
import com.calclogic.service.SimboloManager;
import com.calclogic.externalservices.MicroServices;
import org.calclogic.kernel.lambdacalculo.TypedA;
import org.calclogic.kernel.lambdacalculo.TypedH;
import org.calclogic.kernel.lambdacalculo.TypedM;
import org.calclogic.kernel.lambdacalculo.TypedTerm;
import org.calclogic.kernel.parse.CombUtilities;
import org.calclogic.kernel.parse.TermUtilities;
import org.calclogic.kernel.proof.CaseAnalysisMethodImpl;
import org.calclogic.kernel.proof.CrudOperations;
import org.calclogic.kernel.proof.EqualityToOperator;
import org.calclogic.kernel.proof.EquanimityFromLeftMethodImpl;
import org.calclogic.kernel.proof.EquanimityFromRightMethodImpl;
import org.calclogic.kernel.proof.GenericProofMethod;
import org.calclogic.kernel.proof.ModusPonensMethodImpl;
import org.calclogic.kernel.proof.OperatorToEquality;
import java.util.logging.Level;
import java.util.logging.Logger;
import com.calclogic.service.ProofTemplateManager;

/**
 *
 * @author francisco
 */
public class InferResponse extends GenericResponse{
    
    // Has all the proof made at this point, written in LaTeX.
    private String historial = "<center>No valid proof</center>"; // Default case, that will be overwritten

    // Indicates if the proof there was an error in the "generarHistorial" function,
    private Boolean errorParser1 = false;

    private String errorParser2;
    private String errorParser3;
    private String kernelError;

    // Indicates if the users are at a step in which they have to select the proof method.
    // When it is "0", the option to select method does not appear.
    // When it is "1", the option to select method appears, but not the button "Go back".
    // When it is "2", the option to select method appears and also the "Go back" button.
    private String cambiarMetodo; 

    // Each demonstration that is attempted will have a different value in the database,
    // despite that they are made by different users. "nSol" is that unique value.
    private String nSol; 

    // When the proof method is starting from one side, this indicates the side: 
    // 'd' for the right one (derecho) and 'i' for the left one (izquierdo).
    // It is also "1" when a clickable statement must be splitted into two sides.
    private String lado;

    // Determines if the proof was solved so a congratulatory message should be displayed
    private String resuelto;

    // HTML fragment displaying active DE hypotheses (H1, H2, ...) in the Theorems panel
    private String hypothesesHtml = "";

    // This is not included in the JSON response. Its purpose is local for the "generarHistorial" method.
    private boolean valid;

    // Represents if the solution is ending a case.
    private boolean endCase = false;

    // Portion of HTML to center a formula, but also the formula is aligned to the left in its own block
    private final String centerBegin = "<center style='display:flex; flex-direction:row'><div style='flex-grow:1'></div>";
    private final String centerEnd = "<div style='flex-grow:1'></div></center>";

    private String centeredBlock(String content){
        return this.centerBegin + content + this.centerEnd;
    }

    private final CrudOperations proofCrudOperations;
    private final ResuelveManager resuelveManager;
    private final DisponeManager disponeManager;
    private final SimboloManager simboloManager;

    public InferResponse(CrudOperations proofCrudOperations, ResuelveManager res, DisponeManager dis, SimboloManager sim) {
        this.proofCrudOperations = proofCrudOperations;
        this.resuelveManager = res;
        this.disponeManager = dis;
        this.simboloManager = sim;
    }

    public void setEndCase(boolean endCase) {
        this.endCase = endCase;
    };

    public boolean getEndCase() {
        return endCase;
    }

    public String getResuelto() {
        return resuelto;
    }

    public void setResuelto(String resuelto) {
        this.resuelto = resuelto;
    }

    public String getLado() {
        return lado;
    }

    public void setLado(String lado) {
        this.lado = lado;
    }

    public String getnSol() {
        return nSol;
    }

    public void setnSol(String nSol) {
        this.nSol = nSol;
    }

    public String getCambiarMetodo() {
        return cambiarMetodo;
    }

    public void setCambiarMetodo(String cambiarMetodo) {
        this.cambiarMetodo = cambiarMetodo;
    }

    public String getHistorial() {
        return historial;
    }
    
    public boolean getValid() {
        return valid;
    }

    public void setHistorial(String formula) {
        this.historial = formula;
    }

    public Boolean getErrorParser1() {
        return errorParser1;
    }

    public void setErrorParser1(Boolean errorParser1) {
        this.errorParser1 = errorParser1;
    }

    // We need to have the same name as in the other response classes
    @Override
    public String getError() {
        return getErrorParser2();
    }

    // We need to have the same name as in the other response classes
    @Override
    public void setError(String error) {
        setErrorParser2(error);
    }

    public String getErrorParser2() {
        return errorParser2;
    }

    public void setErrorParser2(String errorParser2) {
        this.errorParser2 = errorParser2;
    }

    public String getErrorParser3() {
        return errorParser3;
    }

    public void setErrorParser3(String errorParser3) {
        this.errorParser3 = errorParser3;
    }

    public String getKernelError() {
        return kernelError;
    }

    public void setKernelError(String kernelError) {
        this.kernelError = kernelError;
    }
    /**
     * This function adds a proof of just one step into a bigger proof, 
     * when the demonstration method is "And Introduction" (Conjunction by parts) or "Case Analysis"
     * @param user 
     * @param typedTerm
     * @param header
     * @param clickable
     * @param methodTerm
     * @param valida
     * @param labeled
     * @param formula
     * @param nTeo
     * @param objectMethod
     * @return Nothing.
     */
    private void setLinearRecursiveMethodProof(String user, Term typedTerm, String header, String clickable, Term methodTerm,
            Boolean valida, Boolean labeled, Term formula, Term caseA, String nTeo, GenericProofMethod objectMethod)
    {
        boolean hasDBid = objectMethod instanceof ModusPonensMethodImpl || 
                                  objectMethod instanceof EquanimityFromLeftMethodImpl ||
                                  objectMethod instanceof EquanimityFromRightMethodImpl;
        Term newFormula = objectMethod.initFormula(formula,(objectMethod instanceof CaseAnalysisMethodImpl?caseA:typedTerm),(hasDBid?nTeo+":"+user:user) );
        String statement;
        try {
            statement = centeredBlock("$" + clickableST(user, newFormula, clickable, methodTerm, false, simboloManager) + "$");
        }
        catch (Exception e) {
            Logger.getLogger(InferResponse.class.getName()).log(Level.SEVERE, null, e);
            this.setErrorParser1(true);
            return;
        }
        String closingComment = "";
        // By <current> method, the following must be proved: <statement> 
        if (!(objectMethod instanceof OperatorToEquality || objectMethod instanceof EqualityToOperator))
            header += objectMethod.header((hasDBid?nTeo+":"+statement:statement), formula, user);
        if (methodTerm instanceof App) {
            if ( typedTerm!=null && typedTerm instanceof TypedTerm/*typedTerm.type()!=null*/ && typedTerm.type().traducBD().equals(formula.traducBD())){
              closingComment = objectMethod.closingComment(typedTerm, formula, (hasDBid?nTeo+":"+user:user));
              if (typedTerm instanceof TypedM && ((TypedM)typedTerm).getNumber() == 4)
                typedTerm = ((App)((TypedM)((App)((App)((App)((App)((App)((TypedM)typedTerm).getProof()).q).q).q).p).q).getProof()).p;
              else if (typedTerm instanceof TypedM && ((TypedM)typedTerm).getNumber() == 1)
                typedTerm = ((App)((App)((TypedM)typedTerm).getProof()).p).q;
              else
                typedTerm = objectMethod.deleteFinishProof(typedTerm);//typedTerm = ((App)typedTerm).q;
            }
            privateGenerarHistorial(user, newFormula, header, nTeo, typedTerm, valida, labeled, 
                                        ((App)methodTerm).q, caseA, clickable, false);
            this.setHistorial(historial + closingComment);
        }
        else{
            if (typedTerm != null && typedTerm instanceof TypedTerm
                    && typedTerm.type().traducBD().equals(formula.traducBD())) {
                Term inner = objectMethod.deleteFinishProof(typedTerm);
                if (inner instanceof TypedH) {
                    String hLatex = ((App) inner.type()).q.body().toStringLaTeX(com.calclogic.adapter.LegacyAdapters.symbols(simboloManager), "", null);
                    header += centeredBlock("$" + hLatex + "~~~-~\\text{st}~(H)$");
                }
                closingComment = objectMethod.closingComment(typedTerm, formula, (hasDBid?nTeo+":"+user:user));
            }
            this.setHistorial(header + closingComment);
        }
    }

    /**
     * This function adds a proof of just one step into a bigger proof, 
     * when the demonstration method is "And Introduction" (Conjunction by parts)
     * @param user 
     * @param typedTerm
     * @param header
     * @param clickable
     * @param methodTerm
     * @param valida
     * @param labeled
     * @param formula
     * @param nTeo
     * @return Nothing.
     */
    private void setBranchedRecursiveMethodProof(String user, Term typedTerm, String header, String clickable, Term methodTerm, 
        Boolean valida, Boolean labeled, Term formula,Term caseA, String nTeo, GenericProofMethod objectMethod)
    {
        try{
            String statement;
            Term aux = ((App)formula).q.body();
            Term newFormula = ((App)aux).q; // First branch
            newFormula = new App(new App(new Const(0,"="),((App)((App)formula).p).q.body()),newFormula).abstractEq(null);
            statement = centeredBlock("$" + clickableST(user, newFormula, clickable, methodTerm, false, simboloManager) + "$");
            header += objectMethod.header("", formula, user) + objectMethod.subProofInit(statement);

            if (methodTerm instanceof Const){
                historial = header;
            }
            // Proof of the first sub-case
            else if ( ((App)methodTerm).p instanceof Const  ) {
                privateGenerarHistorial(user, newFormula, header, nTeo, typedTerm, valida, labeled, 
                                            ((App)methodTerm).q, caseA, clickable, false);
                if (typedTerm == null || !(typedTerm instanceof TypedTerm)/*typedTerm.type()==null*/ 
                        || !typedTerm.type().equals(newFormula)){
                    if (typedTerm != null)
                       cambiarMetodo = "0";
                }
                else { // This only occurs when the user has just finalized the previous sub-proof
                    if (!clickable.equals("n")){
                        cambiarMetodo = "0"; 
                    }
                    newFormula = ((App)((App)aux).p).q;
                    newFormula = new App(new App(new Const(0,"="),((App)((App)formula).p).q.body()),newFormula).abstractEq(null); // Second branch
                    statement = centeredBlock("$" + clickableST(user, newFormula, clickable, new Const("AI"), false,simboloManager) + "$");
                    historial += objectMethod.subProofInit(statement);
                }
            }
            // Proof of a sub-case that is not the first one (sure?)
            else{
                privateGenerarHistorial(user, newFormula, header, nTeo,
                                (ProofBoolean.isBranchedProof2Started(methodTerm)?((App)typedTerm).q:typedTerm), 
                                 valida, labeled, ((App)((App)methodTerm).p).q,caseA, clickable, false);
                newFormula = ((App)((App)aux).p).q;
                newFormula = new App(new App(new Const(0,"="),((App)((App)formula).p).q.body()),newFormula).abstractEq(null);
                statement = centeredBlock("$" + clickableST(user, newFormula, clickable, methodTerm, false,simboloManager) + "$");
                header = historial + objectMethod.subProofInit(statement);
                historial = "";
                Term newTypedTerm;
                newTypedTerm = proofCrudOperations.getSubProof(typedTerm, methodTerm);
                privateGenerarHistorial(user, newFormula, header, nTeo, newTypedTerm, valida, labeled, 
                                            ((App)methodTerm).q,caseA, clickable, false);
            }
        } catch (Exception e) {
            this.setErrorParser1(true);
            return;
        }
    }

    /**
     * Creates a LaTeX string that can be clicked by the user.
     * @param newTerm
     * @param clickable
     * @param method
     * @param isRootTeorem
     * @return The string that the user can click.
     */
    private String clickableST(String user, Term newTerm, String clickable, Term method, boolean isRootTeorem,
                               SimboloManager s) 
            throws Exception
    {
        if ( (method != null && !(method instanceof Const))||(isRootTeorem && method instanceof Const) ){ // en plena recursion
            return newTerm.toStringLaTeX(com.calclogic.adapter.LegacyAdapters.symbols(simboloManager),"",null);
        }
        else if ("DS".equals(clickable))  // End of the impression
            return "\\cssId{teoremaMD}{\\style{cursor:pointer; color:#08c;}{"+ newTerm.toStringLaTeX(com.calclogic.adapter.LegacyAdapters.symbols(simboloManager),"",null) + "}}";
        else if ("SL".equals(clickable) || "TL".equals(clickable)) { // End of the impression
            newTerm = newTerm.setToPrint(com.calclogic.adapter.LegacyAdapters.symbols(s));
            String formulaDer = ((App)((App)newTerm).p).q.toStringLaTeX(com.calclogic.adapter.LegacyAdapters.symbols(simboloManager),"",null);
            String formulaIzq = ((App)newTerm).q.toStringLaTeX(com.calclogic.adapter.LegacyAdapters.symbols(simboloManager),"",null);
            Term operatorTerm = ((App)((App)newTerm).p).p;
            
            // The Starting From One Side method only admits reflexive operators
            if( ("SL".equals(clickable) && 
                 resuelveManager.isReflexiveOperatorForUser(user, operatorTerm.toString()) == 0
                ) || 
                ("TL".equals(clickable) &&
                 simboloManager.isTransitiveOp(((Const)operatorTerm).getId()).charAt(0) == 'n'
                )
              )
            {
                throw new Exception();
            }
            
            formulaDer = "\\cssId{d}{\\class{teoremaClick}{\\style{cursor:pointer; color:#08c;}{"+ formulaDer + "}}}";
            formulaIzq = "\\cssId{i}{\\class{teoremaClick}{\\style{cursor:pointer; color:#08c;}{"+ formulaIzq + "}}}";

            String operatorLaTeX = operatorTerm.toStringLaTeX(com.calclogic.adapter.LegacyAdapters.symbols(simboloManager),"",null);
            return formulaIzq+"$ $"+ operatorLaTeX +"$ $" + formulaDer;
        }
        else{ // clickable.equals("n")
            return newTerm.toStringLaTeX(com.calclogic.adapter.LegacyAdapters.symbols(simboloManager),"",null);
        }
    }
    
    /**
     * Calls function privateGenerarHistorial assuming that it is always a root theorem and thus it 
     * doesn't contain identation. It tries to convert the LaTeX code of the result into HTML.
     * 
     * @param user
     * @param formula
     * @param nTeo
     * @param typedTerm
     * @param valida
     * @param labeled
     * @param methodTerm
     */
    public void generarHistorial(String user, Term formula, String nTeo, Term typedTerm, Boolean valida, Boolean labeled, Term methodTerm, Term caseAnalysis){
        generarHistorial(user, formula, "", nTeo, typedTerm, valida, labeled, methodTerm, caseAnalysis, "n", true); 
    }

    /**
     * Prints all the demonstration made at the moment. Note that if a new step will be added, all the proof
     * from the beginning will be printed again. It tries to convert the LaTeX code of the result into HTML.
     * 
     * @param user
     * @param formula
     * @param header
     * @param nTeo
     * @param typedTerm
     * @param valida
     * @param labeled
     * @param methodTerm
     * @param clickable
     * @param isRootTeorem
     */
    public void generarHistorial(String user, Term formula, String header, String nTeo, Term typedTerm, Boolean valida, 
                Boolean labeled, Term methodTerm, Term caseAnalisis, String clickable, Boolean isRootTeorem)
    {
        privateGenerarHistorial(user, formula, header, nTeo, typedTerm, valida, labeled, 
                                methodTerm, caseAnalisis, clickable, isRootTeorem);
        historial = MicroServices.transformLaTexToHTML(historial);
        buildHypothesesHtml(user, formula, methodTerm, caseAnalisis);
    }

    private void buildHypothesesHtml(String user, Term formula, Term methodTerm, Term caseAnalisis) {
        if (proofCrudOperations == null || formula == null || methodTerm == null) {
            this.hypothesesHtml = "";
            return;
        }
        java.util.List<Term> hyps = proofCrudOperations.getActiveHypotheses(formula, methodTerm, caseAnalisis, user);
        if (hyps == null || hyps.isEmpty()) {
            this.hypothesesHtml = "";
            return;
        }
        StringBuilder sb = new StringBuilder();
        sb.append("<h6 style=\"margin-top:8px; margin-bottom:4px; color:#08c;\">Active Hypotheses</h6>");
        sb.append("<ul style=\"list-style-type:none; padding-left:5px; margin-bottom:10px;\">");
        for (int i = 0; i < hyps.size(); i++) {
            int num = i + 1;
            String latex = hyps.get(i).toStringLaTeX(com.calclogic.adapter.LegacyAdapters.symbols(simboloManager), "", null);
            sb.append("<li style=\"margin-bottom:4px;\">");
            sb.append("<span id=\"hypIdName").append(num).append("\" class=\"teoIdName\" ")
              .append("onclick=\"selectHypothesisInitial('HY-").append(num).append("');\" ")
              .append("style=\"font-weight:bold; cursor:pointer; color:#08c;\">(H").append(num).append(")</span> ");
            sb.append("<span id=\"clickHY").append(num).append("\" class=\"operator\" ")
              .append("onclick=\"selectHypothesisHint('HY-").append(num).append("');\" ")
              .append("style=\"cursor:pointer; color:#08c;\">$").append(latex).append("$</span>");
            sb.append("</li>");
        }
        sb.append("</ul><hr style=\"margin:6px 0;\"/>");
        this.hypothesesHtml = sb.toString();
    }

    public String getHypothesesHtml() {
        return hypothesesHtml;
    }

    public void setHypothesesHtml(String hypothesesHtml) {
        this.hypothesesHtml = hypothesesHtml;
    }

    /**
     * Prints all the demonstration made at the moment. Note that if a new step will be added,
     * all the proof from the beginning will be printed again.
     * @param user
     * @param formula
     * @param header
     * @param nTeo
     * @param typedTerm
     * @param valida
     * @param labeled
     * @param methodTerm
     * @param clickable
     * @param isRootTeorem
     */
    private void privateGenerarHistorial(String user, Term formula, String header, String nTeo, Term typedTerm, Boolean valida, 
        Boolean labeled, Term methodTerm, Term caseA, String clickable, Boolean isRootTeorem)
    {
        try{
        // siempre que el metodo sea vacio o se este esperando un metodo, hay 
        // que pedirlo, salvo cuando no se haya terminado la primera prueba de
        // un metodo binario
        if (isRootTeorem && methodTerm == null)
            cambiarMetodo = "1";
        else if (isRootTeorem && ProofBoolean.isWaitingMethod(methodTerm)) 
            cambiarMetodo = "2";
        else if(isRootTeorem)
            cambiarMetodo ="0";

        // If we're printing a root teorem, print it as a theorem.
        if (isRootTeorem) {
            this.setHistorial("");
            try {
                header = "Theorem " + nTeo + ":<br> "+  
                         centeredBlock("$" + clickableST(user, formula, clickable, methodTerm, isRootTeorem, simboloManager) + "$") +
                         "Proof:<br>";
            }
            catch (Exception e) {
                this.setErrorParser1(true);
                return ;
            }
        }

        String strMethod = "   "; // We need substring(0,2) can always be applied
        if(methodTerm != null) {
            valid = valida;
            strMethod = methodTerm.toString();
        }

        strMethod = strMethod.substring(0, 2);
        GenericProofMethod objectMethod = proofCrudOperations.returnProofMethodObject(strMethod);
        if (strMethod.equals("MP") || strMethod.equals("EL") || strMethod.equals("ER"))
           nTeo = (methodTerm instanceof Const?((Const)methodTerm).getId()+"":((Const)((App)methodTerm).p).getId()+"" );

        boolean recursive = objectMethod.getIsRecursiveMethod();

        // If the method is recursive, the header will be built in the "setRecursiveMethod"
        header += (!recursive) ? objectMethod.header(nTeo, formula, user) : "";

        // PROVISIONAL <--- ESTO DEBE SER BORRADO
        Boolean naturalSide, naturalDirect;
        naturalSide = naturalDirect = false;
        // ---- FIN DE LO QUE DEBE SER BORRADO
        Term type = typedTerm==null?null:(typedTerm instanceof TypedTerm?typedTerm.type():null);

        if (typedTerm==null && methodTerm == null && !recursive){
            this.setHistorial(this.getHistorial() + header);
            return;
        }
        // This occurs when there is only one line in the proof and the first inference is invalid
        if (typedTerm!=null && type == null && !valida && !recursive){
            this.setHistorial(this.getHistorial() + header + centeredBlock("$"+typedTerm.toStringLaTeXLabeled(com.calclogic.adapter.LegacyAdapters.symbols(simboloManager))) + noValidInference());
            return;
        }
        if (typedTerm!=null && type == null && valida && !recursive) { // Case where what we want to print is the first line
            String firstLine;
            if(naturalSide){
                firstLine = ((App)((App)typedTerm).p).q.toStringLaTeXLabeled(com.calclogic.adapter.LegacyAdapters.symbols(simboloManager));  
                this.setHistorial(this.getHistorial() + header + "<br>Assuming H1: $" + ((App)typedTerm).q.toStringLaTeX(com.calclogic.adapter.LegacyAdapters.symbols(simboloManager), "", null) + "$" + centeredBlock("$"+firstLine));
            }else {
                firstLine = typedTerm.toStringLaTeXLabeled(com.calclogic.adapter.LegacyAdapters.symbols(simboloManager));
                this.setHistorial(this.getHistorial() + header + centeredBlock("$"+firstLine));
            }
            return;
        }

        boolean solved;
        if (/*labeled &&*/ !recursive){
            solved = type.traducBD().equals(formula.traducBD());
        }
        else
            solved = true; // importante: Se debe implementar setDirectProof y setWSProof sensible a
                           // si se pide labeled o no la ultima linea- Aqui se cablea con solved = true
                           // OJO: Recordar que ahora esas funciones se llaman "setProofMethod" y estan
                           // en la respectiva clase del metodo 
        // -- Here is where we really generate the proof record accoding to the demonstration method ---

        if (recursive){
            if ("B".equals(objectMethod.getGroupMethod())){
                // ******* I AM NOT SURE IF THIS LINE WILL ALWAYS REMAIN HERE
                Term editedFormula = objectMethod.initFormula(formula,(objectMethod instanceof CaseAnalysisMethodImpl?caseA:typedTerm),user);

                setBranchedRecursiveMethodProof(user, typedTerm, header, clickable, 
                    methodTerm, valida, labeled, editedFormula,caseA, nTeo, objectMethod);
                String closingComment = "";
                if (type != null && type.traducBD().equals(editedFormula.traducBD()))
                    closingComment = objectMethod.closingComment(typedTerm, editedFormula, user);
                this.setHistorial(historial + closingComment);
            }
            else {
                setLinearRecursiveMethodProof(user, typedTerm, header, clickable, 
                    methodTerm, valida, labeled, formula,caseA, nTeo, objectMethod);  
            }
        } else {
            this.setHistorial(objectMethod.setBaseMethodProof(
                this.getHistorial(), user, typedTerm, solved,
                com.calclogic.adapter.LegacyAdapters.theorems(resuelveManager, simboloManager),
                com.calclogic.adapter.LegacyAdapters.metatheorems(disponeManager),
                com.calclogic.adapter.LegacyAdapters.symbols(simboloManager)
            ));

            historial = header + centeredBlock("$"+historial);

            // This occurs when there is more than one line in the demonstration, and the next tried inference is invalid
            if (!valida){
                historial = historial + noValidInference();
            }
        }
        }catch(Exception e) {e.printStackTrace();}
    }

    // Returns a HTML centered block with the text "No valid inference" plus any kernel diagnostic detail
    private String noValidInference(){
        String base = centeredBlock(MicroServices.transformLaTexToHTML("$\\text{No valid inference}$"));
        if (this.kernelError != null && !this.kernelError.trim().isEmpty()) {
            String safe = this.kernelError
                .replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;");
            return base + "<div class='text-danger small text-center mt-1 kernel-diagnostic' style='font-family:monospace;'>" + safe + "</div>";
        }
        return base;
    }
}