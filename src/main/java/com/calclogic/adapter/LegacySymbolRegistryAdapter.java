package com.calclogic.adapter;

import com.calclogic.entity.Simbolo;
import com.calclogic.service.SimboloManager;
import org.calclogic.kernel.spi.SymbolDef;
import org.calclogic.kernel.spi.SymbolRegistry;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Hexagonal adapter bridging legacy Hibernate/Spring {@link SimboloManager}
 * to the decoupled kernel's {@link SymbolRegistry} SPI.
 */
public class LegacySymbolRegistryAdapter implements SymbolRegistry {

    @Autowired
    private SimboloManager simboloManager;

    public LegacySymbolRegistryAdapter() {
    }

    public LegacySymbolRegistryAdapter(SimboloManager simboloManager) {
        this.simboloManager = simboloManager;
    }

    public void setSimboloManager(SimboloManager simboloManager) {
        this.simboloManager = simboloManager;
    }

    public static SymbolDef toSymbolDef(Simbolo s) {
        if (s == null) {
            return null;
        }
        int theoryId = (s.getTeoria() != null) ? s.getTeoria().getId() : 1;
        return new SymbolDef(
                s.getId(),
                s.getTipo() != null ? s.getTipo() : "",
                s.getNotacion_latex() != null ? s.getNotacion_latex() : "",
                s.getArgumentos(),
                s.isEsInfijo(),
                s.getAsociatividad(),
                s.getPrecedencia(),
                s.getNotacion() != null ? s.getNotacion() : "%(op)",
                theoryId
        );
    }

    private static List<SymbolDef> toSymbolDefs(List<Simbolo> list) {
        if (list == null || list.isEmpty()) {
            return Collections.emptyList();
        }
        List<SymbolDef> out = new ArrayList<SymbolDef>(list.size());
        for (Simbolo s : list) {
            out.add(toSymbolDef(s));
        }
        return out;
    }

    @Override
    public SymbolDef getSymbol(int id) {
        return toSymbolDef(simboloManager.getSimbolo(id));
    }

    @Override
    public List<SymbolDef> getAllSymbols() {
        return toSymbolDefs(simboloManager.getAllSimbolo());
    }

    @Override
    public List<SymbolDef> getSymbolsByTheory(int theoryId) {
        return toSymbolDefs(simboloManager.getAllSimboloByTeoria(theoryId));
    }

    @Override
    public boolean isSymmetAssociaBinaOpWithIdentity(int id) {
        return simboloManager.isSymmetAssociaBinaOpWithIdentity(id);
    }

    @Override
    public boolean isIdentityOfOp(int identityId, int opId) {
        return simboloManager.isIdentityOfOp(identityId, opId);
    }

    @Override
    public List<SymbolDef> getAllTransitiveOps() {
        return toSymbolDefs(simboloManager.getAllTransitiveOps());
    }

    @Override
    public String isTransitiveOp(int opId) {
        String res = simboloManager.isTransitiveOp(opId);
        return res != null ? res : "n";
    }

    @Override
    public SymbolDef getSymmetricOp(int opId) {
        String sym = simboloManager.isSymetric(opId);
        if (sym != null && sym.length() > 4 && (sym.charAt(0) == 's' || sym.charAt(0) == 'y')) {
            try {
                int dualId = Integer.parseInt(sym.substring(4, sym.length() - 1));
                return getSymbol(dualId);
            } catch (Exception ignored) {
            }
        }
        return null;
    }

    @Override
    public int getPropFunApp() {
        return simboloManager.getPropFunApp();
    }

    @Override
    public int getTermFunApp() {
        return simboloManager.getTermFunApp();
    }

    @Override
    public int getVarBinaryOpId() {
        return simboloManager.getVarBinaryOpId();
    }

    @Override
    public SymbolDef getVarBinaryOp() {
        return toSymbolDef(simboloManager.getVarBinaryOp());
    }

    @Override
    public String propFunAppSym() {
        return simboloManager.propFunAppSym();
    }

    @Override
    public String termFunAppSym() {
        return simboloManager.termFunAppSym();
    }

    @Override
    public String isSymetric(int opId) {
        String res = simboloManager.isSymetric(opId);
        return res != null ? res : "n";
    }
}
