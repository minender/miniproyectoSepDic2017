package com.calclogic.controller;

import com.calclogic.entity.PureCombsTheorem;
import com.calclogic.entity.Resuelve;
import com.calclogic.entity.Simbolo;
import com.calclogic.entity.Solucion;
import com.calclogic.entity.Teorema;
import com.calclogic.entity.Usuario;
import org.calclogic.kernel.lambdacalculo.Const;
import org.calclogic.kernel.lambdacalculo.ProofAnalogyEngine;
import org.calclogic.kernel.lambdacalculo.Term;
import org.calclogic.kernel.lambdacalculo.TypeVerificationException;
import org.calclogic.kernel.lambdacalculo.TypedA;
import org.calclogic.kernel.parse.CombUtilities;
import org.calclogic.kernel.proof.CrudOperations;
import com.calclogic.service.PredicadoManager;
import com.calclogic.service.ResuelveManager;
import com.calclogic.service.SimboloManager;
import com.calclogic.service.SolucionManager;
import com.calclogic.service.TeoremaManager;
import com.calclogic.service.UsuarioManager;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import javax.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

/**
 * Web controller exposing ProofAnalogyEngine (duality / cross-theory proof transfer)
 * inside the legacy My Theorems view.
 */
@Controller
@RequestMapping(value = "/perfil")
public class AnalogyController {

    @Autowired
    private HttpSession session;
    @Autowired
    private UsuarioManager usuarioManager;
    @Autowired
    private ResuelveManager resuelveManager;
    @Autowired
    private SolucionManager solucionManager;
    @Autowired
    private TeoremaManager teoremaManager;
    @Autowired
    private SimboloManager simboloManager;
    @Autowired
    private PredicadoManager predicadoManager;
    @Autowired
    private CrudOperations proofCrudOperations;

    private static class SolvedSource {
        final Resuelve resuelve;
        final Solucion solucion;
        final Term proofTerm;

        SolvedSource(Resuelve resuelve, Solucion solucion, Term proofTerm) {
            this.resuelve = resuelve;
            this.solucion = solucion;
            this.proofTerm = proofTerm;
        }
    }

    private SolvedSource loadSolvedSource(String username, int idTeo) {
        Resuelve res = resuelveManager.getResuelveByUserAndTeorema(username, idTeo, true, simboloManager);
        if (res == null) {
            res = resuelveManager.getResuelveByUserAndTeorema("AdminTeoremas", idTeo, true, simboloManager);
        }
        if (res == null) {
            return null;
        }
        java.util.HashMap<String, Integer> solIds = solucionManager.getAllSolucionesIdByResuelve(res.getId());
        if (solIds == null || solIds.isEmpty()) {
            return null;
        }
        for (Integer solId : solIds.values()) {
            Solucion sol = solucionManager.getSolucion(solId, username);
            if (sol != null && sol.isResuelto() && sol.getDemostracion() != null && !sol.getDemostracion().trim().isEmpty()) {
                Term proof = sol.getTypedTerm();
                if (proof == null) {
                    proof = CombUtilities.getTerm(sol.getDemostracion(), username, com.calclogic.adapter.LegacyAdapters.symbols(simboloManager));
                }
                if (proof != null) {
                    return new SolvedSource(res, sol, proof);
                }
            }
        }
        return null;
    }

    private ProofAnalogyEngine.TheoryLibraryProvider buildLibraryProvider(
            String username, List<Resuelve> availableProved) {
        final Map<String, List<ProofAnalogyEngine.CandidateTheorem>> index =
            new HashMap<String, List<ProofAnalogyEngine.CandidateTheorem>>();

        if (availableProved != null) {
            Set<String> seenTeoIds = new HashSet<String>();
            for (Resuelve r : availableProved) {
                Teorema t = r.getTeorema();
                if (t == null) {
                    continue;
                }
                String dedupKey = t.getId() + ":" + r.getNumeroteorema();
                if (!seenTeoIds.add(dedupKey)) {
                    continue;
                }
                PureCombsTheorem pct = t.getPureCombsTheorem();
                if (pct == null || pct.getStatement() == null) {
                    continue;
                }
                List<Integer> constIds = ProofAnalogyEngine.parseConstList(t.getConstlist());
                if (constIds.isEmpty()) {
                    continue;
                }
                Term teoComb = CombUtilities.getTerm(t.getEnunciado(), username, com.calclogic.adapter.LegacyAdapters.symbols(simboloManager));
                if (teoComb == null) {
                    continue;
                }
                TypedA typedA = new TypedA(teoComb, r.getVariables(), r.getNumeroteorema(), t.getEnunciado());
                ProofAnalogyEngine.CandidateTheorem cand =
                    new ProofAnalogyEngine.CandidateTheorem(
                        r.getNumeroteorema(), pct.getStatement(), constIds, typedA);
                List<ProofAnalogyEngine.CandidateTheorem> bucket = index.get(pct.getStatement());
                if (bucket == null) {
                    bucket = new ArrayList<ProofAnalogyEngine.CandidateTheorem>();
                    index.put(pct.getStatement(), bucket);
                }
                bucket.add(cand);
            }
        }

        return new ProofAnalogyEngine.TheoryLibraryProvider() {
            @Override
            public List<ProofAnalogyEngine.CandidateTheorem> findByPureCombinator(String pureCombinator) {
                List<ProofAnalogyEngine.CandidateTheorem> bucket = index.get(pureCombinator);
                return bucket != null ? bucket : new ArrayList<ProofAnalogyEngine.CandidateTheorem>();
            }

            @Override
            public Const getConst(int symbolId) throws TypeVerificationException {
                Simbolo s = simboloManager.getSimbolo(symbolId);
                if (s == null) {
                    throw new TypeVerificationException();
                }
                return new Const(symbolId, "c_{" + symbolId + "}", s.getTipo());
            }
        };
    }

    @RequestMapping(value = "/{username}/myTheorems/buscarAnalogias",
                    method = RequestMethod.POST,
                    produces = MediaType.APPLICATION_JSON_VALUE)
    public @ResponseBody Map<String, Object> buscarAnalogias(
            @PathVariable String username,
            @RequestParam(value = "idTeo") int idTeo) {
        Map<String, Object> response = new HashMap<String, Object>();
        Usuario sessionUser = (Usuario) session.getAttribute("user");
        if (sessionUser == null || !sessionUser.getLogin().equals(username)) {
            response.put("historial", "<p class='text-danger'>Session expired. Please log in again.</p>");
            response.put("count", 0);
            return response;
        }

        // Context is bound per-request by KernelContextInterceptor
        SolvedSource source = loadSolvedSource(username, idTeo);
        if (source == null) {
            response.put("historial",
                "<div class='alert alert-info'>No completed proof found for this theorem (axioms have no derivation tree to transfer).</div>");
            response.put("count", 0);
            return response;
        }

        List<Resuelve> available = resuelveManager.getAllResuelveByUserResuelto(username, true, simboloManager);
        Set<String> existingStatements = new HashSet<String>();
        if (available != null) {
            for (Resuelve r : available) {
                if (r.getTeorema() != null && r.getTeorema().getEnunciado() != null) {
                    existingStatements.add(r.getTeorema().getEnunciado());
                }
            }
        }

        ProofAnalogyEngine.TheoryLibraryProvider provider = buildLibraryProvider(username, available);
        List<ProofAnalogyEngine.AnalogyResult> analogies =
            ProofAnalogyEngine.findAnalogies(source.proofTerm, provider);

        if (analogies.isEmpty()) {
            response.put("historial",
                "<div class='alert alert-secondary'>No analogous or dual theorems found in the current theory hierarchy for <strong>("
                + escapeHtml(source.resuelve.getNumeroteorema()) + ")</strong>.</div>");
            response.put("count", 0);
            return response;
        }

        StringBuilder html = new StringBuilder();
        html.append("<div id='analogiesPanel'>");
        html.append("<h4>Analogous / Dual Theorems for (")
            .append(escapeHtml(source.resuelve.getNumeroteorema())).append(")</h4>");

        for (int i = 0; i < analogies.size(); i++) {
            ProofAnalogyEngine.AnalogyResult res = analogies.get(i);
            String combStr = res.targetStatement.traducBD().toString();
            boolean alreadyProved = existingStatements.contains(combStr);
            String latex = res.targetStatement.toStringLaTeX(com.calclogic.adapter.LegacyAdapters.symbols(simboloManager), "", null);

            String defaultNum = source.resuelve.getNumeroteorema() + ".analog" + (i + 1);
            String origName = source.resuelve.getNombreteorema();
            String defaultName = (origName != null && !origName.trim().isEmpty())
                ? "Analog of " + origName : "Analog of " + source.resuelve.getNumeroteorema();

            html.append("<div class='card mb-3 p-3' style='border:1px solid #ccc; border-radius:6px;' data-analogy-index='")
                .append(i).append("'>");
            html.append("<div class='mb-2'><strong>Theorem #").append(i + 1).append(":</strong> $$")
                .append(latex).append("$$</div>");

            // Operator mapping
            html.append("<div class='small text-muted mb-1'><strong>Operator mapping:</strong> ");
            int opCount = 0;
            for (Map.Entry<Integer, Integer> e : res.operatorMapping.entrySet()) {
                if (opCount++ > 0) html.append(", ");
                html.append("$").append(symbolLatex(e.getKey())).append(" \\mapsto ")
                    .append(symbolLatex(e.getValue())).append("$");
            }
            html.append("</div>");

            // Premise mapping
            html.append("<div class='small text-muted mb-2'><strong>Premises mapped:</strong> ");
            int pCount = 0;
            for (Map.Entry<String, String> e : res.premiseMapping.entrySet()) {
                if (pCount++ > 0) html.append(", ");
                html.append("(").append(escapeHtml(e.getKey())).append(" &rarr; ")
                    .append(escapeHtml(e.getValue())).append(")");
            }
            html.append("</div>");

            if (alreadyProved) {
                html.append("<span class='badge badge-success' style='white-space:normal;'>Already proved in this theory</span>");
            } else {
                html.append("<div class='form-inline mt-2'>");
                html.append("<input type='text' id='analogyNum_").append(i)
                    .append("' class='form-control form-control-sm mr-2' style='width:140px;' value='")
                    .append(escapeHtml(defaultNum)).append("' placeholder='Number'/>");
                html.append("<input type='text' id='analogyName_").append(i)
                    .append("' class='form-control form-control-sm mr-2' style='width:200px;' value='")
                    .append(escapeHtml(defaultName)).append("' placeholder='Name'/>");
                html.append("<button type='button' class='btn btn-sm btn-primary' onclick='importAnalogy(")
                    .append(idTeo).append(",").append(i).append(")'>Import Theorem &amp; Proof</button>");
                html.append("</div>");
            }
            html.append("</div>");
        }
        html.append("</div>");

        response.put("historial", html.toString());
        response.put("count", analogies.size());
        return response;
    }

    @RequestMapping(value = "/{username}/myTheorems/importAnalogy",
                    method = RequestMethod.POST,
                    produces = MediaType.APPLICATION_JSON_VALUE)
    public @ResponseBody Map<String, Object> importAnalogy(
            @PathVariable String username,
            @RequestParam(value = "idTeo") int idTeo,
            @RequestParam(value = "analogyIndex") int analogyIndex,
            @RequestParam(value = "numero") String numero,
            @RequestParam(value = "nombre") String nombre) {
        Map<String, Object> response = new HashMap<String, Object>();
        Usuario sessionUser = (Usuario) session.getAttribute("user");
        if (sessionUser == null || !sessionUser.getLogin().equals(username)) {
            response.put("success", false);
            response.put("message", "Session expired. Please log in again.");
            return response;
        }

        // Context is bound per-request by KernelContextInterceptor
        Usuario usuario = usuarioManager.getUsuario(username);
        SolvedSource source = loadSolvedSource(username, idTeo);
        if (source == null) {
            response.put("success", false);
            response.put("message", "Source theorem proof not found.");
            return response;
        }

        List<Resuelve> available = resuelveManager.getAllResuelveByUserResuelto(username, true, simboloManager);
        ProofAnalogyEngine.TheoryLibraryProvider provider = buildLibraryProvider(username, available);
        List<ProofAnalogyEngine.AnalogyResult> analogies =
            ProofAnalogyEngine.findAnalogies(source.proofTerm, provider);

        if (analogyIndex < 0 || analogyIndex >= analogies.size()) {
            response.put("success", false);
            response.put("message", "Analogy index out of range.");
            return response;
        }

        ProofAnalogyEngine.AnalogyResult chosen = analogies.get(analogyIndex);
        Term stmtComb = chosen.targetStatement.traducBD();
        String enunciado = stmtComb.toString();

        // 1. Persist or reuse Teorema (computes pureCombsTheorem + constlist automatically)
        Teorema teo = new Teorema(enunciado, stmtComb, false, "");
        teo = teoremaManager.addTeorema(teo);

        // 2. Persist or update Resuelve for current user
        String freeVars = chosen.targetStatement.freeVarsFromAbstractedEq();
        String boundVars = chosen.targetStatement.getBoundVarsComma();
        String vars = (boundVars != null ? boundVars : "") + ";" + (freeVars != null ? freeVars : "");

        Resuelve existing = resuelveManager.getResuelveByUserAndTeorema(username, teo.getId(), false, simboloManager);
        Resuelve resuelve;
        if (existing != null) {
            resuelve = existing;
            resuelve.setResuelto(true);
            resuelveManager.updateResuelve(resuelve);
        } else {
            resuelve = new Resuelve(
                usuario,
                teo,
                nombre != null ? nombre.trim() : "",
                numero != null ? numero.trim() : "",
                true,
                source.resuelve.getCategoria(),
                vars,
                usuario.getTeoria()
            );
            resuelve = resuelveManager.addResuelve(resuelve);
        }

        // 3. Persist the kernel-verified Solucion
        String method = source.solucion.getMetodo();
        if (method == null || method.trim().isEmpty()) {
            method = "SL";
        }
        Solucion sol = new Solucion(resuelve, true, chosen.targetProof, method, proofCrudOperations);
        solucionManager.addSolucion(sol);

        response.put("success", true);
        response.put("message", "Imported analogous theorem (" + resuelve.getNumeroteorema() + ") with verified proof!");
        response.put("teoremaId", teo.getId());
        return response;
    }

    @RequestMapping(value = "/{username}/myTheorems/proveByAnalogy",
                    method = RequestMethod.POST,
                    produces = MediaType.APPLICATION_JSON_VALUE)
    public @ResponseBody Map<String, Object> proveByAnalogy(
            @PathVariable String username,
            @RequestParam(value = "idTeo") int idTeo) {
        Map<String, Object> response = new HashMap<String, Object>();
        Usuario sessionUser = (Usuario) session.getAttribute("user");
        if (sessionUser == null || !sessionUser.getLogin().equals(username)) {
            response.put("historial", "<p class='text-danger'>Session expired. Please log in again.</p>");
            response.put("count", 0);
            return response;
        }

        // Context is bound per-request by KernelContextInterceptor
        Teorema goalTeo = teoremaManager.getTeorema(idTeo, simboloManager);
        if (goalTeo == null || goalTeo.getPureCombsTheorem() == null) {
            response.put("historial", "<div class='alert alert-secondary'>Theorem not found or has no pure combinator hash.</div>");
            response.put("count", 0);
            return response;
        }

        Resuelve goalRes = resuelveManager.getResuelveByUserAndTeorema(username, idTeo, true, simboloManager);
        String goalLabel = (goalRes != null && goalRes.getNumeroteorema() != null)
                ? goalRes.getNumeroteorema() : ("#" + idTeo);

        int goalPctId = goalTeo.getPureCombsTheorem().getId();
        String goalComb = goalTeo.getEnunciado();

        List<Resuelve> available = resuelveManager.getAllResuelveByUserResuelto(username, true, simboloManager);
        ProofAnalogyEngine.TheoryLibraryProvider provider = buildLibraryProvider(username, available);

        StringBuilder html = new StringBuilder();
        html.append("<div id='proveByAnalogyPanel'>");
        html.append("<h4>Automatic Proof by Analogy for (").append(escapeHtml(goalLabel)).append(")</h4>");

        int foundCount = 0;
        Set<Integer> checkedSrcTeos = new HashSet<Integer>();
        if (available != null) {
            // Check theorems with matching purecombstheoid first, then any other solved theorem
            // (so non-injective mappings like AT.30 (4+3=7) -> AT.31 (4+4=8) are also discovered)
            List<Resuelve> ordered = new ArrayList<Resuelve>(available.size());
            for (Resuelve candRes : available) {
                if (candRes.getTeorema() != null && candRes.getTeorema().getPureCombsTheorem() != null
                        && candRes.getTeorema().getPureCombsTheorem().getId() == goalPctId) {
                    ordered.add(candRes);
                }
            }
            for (Resuelve candRes : available) {
                if (candRes.getTeorema() != null && (candRes.getTeorema().getPureCombsTheorem() == null
                        || candRes.getTeorema().getPureCombsTheorem().getId() != goalPctId)) {
                    ordered.add(candRes);
                }
            }
            for (Resuelve candRes : ordered) {
                Teorema srcTeo = candRes.getTeorema();
                if (srcTeo == null || srcTeo.getId() == idTeo || !checkedSrcTeos.add(srcTeo.getId())) {
                    continue;
                }
                if (srcTeo.getConstlist() == null || srcTeo.getConstlist().trim().isEmpty()) {
                    continue;
                }
                SolvedSource src = loadSolvedSource(username, srcTeo.getId());
                if (src == null) {
                    continue; // Source is an axiom with no derivation tree
                }
                List<ProofAnalogyEngine.AnalogyResult> analogies =
                    ProofAnalogyEngine.findAnalogies(src.proofTerm, provider);
                for (int i = 0; i < analogies.size(); i++) {
                    ProofAnalogyEngine.AnalogyResult res = analogies.get(i);
                    if (res.targetStatement.traducBD().toString().equals(goalComb)) {
                        foundCount++;
                        String latex = res.targetStatement.toStringLaTeX(com.calclogic.adapter.LegacyAdapters.symbols(simboloManager), "", null);
                        html.append("<div class='card mb-3 p-3' style='border:1px solid #28a745; border-radius:6px;'>");
                        html.append("<div class='mb-2'><strong>Verified Proof Found from (")
                            .append(escapeHtml(src.resuelve.getNumeroteorema())).append("):</strong> $$")
                            .append(latex).append("$$</div>");

                        html.append("<div class='small text-muted mb-1'><strong>Operator mapping:</strong> ");
                        int opCount = 0;
                        for (Map.Entry<Integer, Integer> e : res.operatorMapping.entrySet()) {
                            if (opCount++ > 0) html.append(", ");
                            html.append("$").append(symbolLatex(e.getKey())).append(" \\mapsto ")
                                .append(symbolLatex(e.getValue())).append("$");
                        }
                        html.append("</div>");

                        html.append("<div class='small text-muted mb-2'><strong>Premises mapped:</strong> ");
                        int pCount = 0;
                        for (Map.Entry<String, String> e : res.premiseMapping.entrySet()) {
                            if (pCount++ > 0) html.append(", ");
                            html.append("(").append(escapeHtml(e.getKey())).append(" &rarr; ")
                                .append(escapeHtml(e.getValue())).append(")");
                        }
                        html.append("</div>");

                        html.append("<button type='button' class='btn btn-sm btn-success' onclick='saveAnalogyProof(")
                            .append(idTeo).append(",").append(srcTeo.getId()).append(",").append(i)
                            .append(")'>Accept &amp; Save Proof</button>");
                        html.append("</div>");
                        break;
                    }
                }
            }
        }
        html.append("</div>");

        if (foundCount == 0) {
            response.put("historial",
                "<div class='alert alert-secondary'>No analogous proved theorem found in the current theory hierarchy to automatically prove <strong>("
                + escapeHtml(goalLabel) + ")</strong>.</div>");
        } else {
            response.put("historial", html.toString());
        }
        response.put("count", foundCount);
        return response;
    }

    @RequestMapping(value = "/{username}/myTheorems/saveAnalogyProof",
                    method = RequestMethod.POST,
                    produces = MediaType.APPLICATION_JSON_VALUE)
    public @ResponseBody Map<String, Object> saveAnalogyProof(
            @PathVariable String username,
            @RequestParam(value = "goalTeoId") int goalTeoId,
            @RequestParam(value = "srcTeoId") int srcTeoId,
            @RequestParam(value = "analogyIndex") int analogyIndex) {
        Map<String, Object> response = new HashMap<String, Object>();
        Usuario sessionUser = (Usuario) session.getAttribute("user");
        if (sessionUser == null || !sessionUser.getLogin().equals(username)) {
            response.put("success", false);
            response.put("message", "Session expired. Please log in again.");
            return response;
        }

        // Context is bound per-request by KernelContextInterceptor
        Usuario usuario = usuarioManager.getUsuario(username);
        Teorema goalTeo = teoremaManager.getTeorema(goalTeoId, simboloManager);
        SolvedSource src = loadSolvedSource(username, srcTeoId);
        if (goalTeo == null || src == null) {
            response.put("success", false);
            response.put("message", "Target theorem or source proof not found.");
            return response;
        }

        List<Resuelve> available = resuelveManager.getAllResuelveByUserResuelto(username, true, simboloManager);
        ProofAnalogyEngine.TheoryLibraryProvider provider = buildLibraryProvider(username, available);
        List<ProofAnalogyEngine.AnalogyResult> analogies =
            ProofAnalogyEngine.findAnalogies(src.proofTerm, provider);

        if (analogyIndex < 0 || analogyIndex >= analogies.size()) {
            response.put("success", false);
            response.put("message", "Analogy index out of range.");
            return response;
        }

        ProofAnalogyEngine.AnalogyResult chosen = analogies.get(analogyIndex);
        if (!chosen.targetStatement.traducBD().toString().equals(goalTeo.getEnunciado())) {
            response.put("success", false);
            response.put("message", "Verified proof statement does not match target theorem.");
            return response;
        }

        // Update or create user's Resuelve for goalTeo and unlock it (resuelto = true)
        Resuelve userRes = resuelveManager.getResuelveByUserAndTeorema(username, goalTeoId, false, simboloManager);
        if (userRes != null) {
            userRes.setResuelto(true);
            resuelveManager.updateResuelve(userRes);
        } else {
            Resuelve adminRes = resuelveManager.getResuelveByUserAndTeorema(username, goalTeoId, true, simboloManager);
            String nombre = adminRes != null ? adminRes.getNombreteorema() : "";
            String numero = adminRes != null ? adminRes.getNumeroteorema() : ("#" + goalTeoId);
            String vars = adminRes != null ? adminRes.getVariables() : (";");
            userRes = new Resuelve(
                usuario,
                goalTeo,
                nombre,
                numero,
                true,
                adminRes != null ? adminRes.getCategoria() : src.resuelve.getCategoria(),
                vars,
                adminRes != null ? adminRes.getTeoria() : usuario.getTeoria()
            );
            userRes = resuelveManager.addResuelve(userRes);
        }

        String method = src.solucion.getMetodo();
        if (method == null || method.trim().isEmpty()) {
            method = "SL";
        }
        Solucion sol = new Solucion(userRes, true, chosen.targetProof, method, proofCrudOperations);
        solucionManager.addSolucion(sol);

        response.put("success", true);
        response.put("message", "Theorem (" + userRes.getNumeroteorema() + ") proved automatically by analogy!");
        return response;
    }

    private String symbolLatex(int symbolId) {
        Simbolo s = simboloManager.getSimbolo(symbolId);
        if (s != null && s.getNotacion_latex() != null && !s.getNotacion_latex().trim().isEmpty()) {
            return s.getNotacion_latex();
        }
        return "c_{" + symbolId + "}";
    }

    private static String escapeHtml(String s) {
        if (s == null) return "";
        return s.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#39;");
    }
}
