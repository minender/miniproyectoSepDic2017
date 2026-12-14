package com.calclogic.adapter;

import com.calclogic.entity.Resuelve;
import com.calclogic.entity.Teorema;
import com.calclogic.service.ResuelveManager;
import com.calclogic.service.SimboloManager;
import org.calclogic.kernel.spi.TheoremRef;
import org.calclogic.kernel.spi.TheoremRegistry;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Hexagonal adapter bridging legacy {@link ResuelveManager} to the decoupled kernel's
 * {@link TheoremRegistry} SPI.
 */
public class LegacyTheoremRegistryAdapter implements TheoremRegistry {

    @Autowired
    private ResuelveManager resuelveManager;

    @Autowired
    private SimboloManager simboloManager;

    public LegacyTheoremRegistryAdapter() {
    }

    public LegacyTheoremRegistryAdapter(ResuelveManager resuelveManager, SimboloManager simboloManager) {
        this.resuelveManager = resuelveManager;
        this.simboloManager = simboloManager;
    }

    public void setResuelveManager(ResuelveManager resuelveManager) {
        this.resuelveManager = resuelveManager;
    }

    public void setSimboloManager(SimboloManager simboloManager) {
        this.simboloManager = simboloManager;
    }

    public static TheoremRef toTheoremRef(Resuelve r) {
        if (r == null || r.getTeorema() == null) {
            return null;
        }
        Teorema t = r.getTeorema();
        List<Integer> consts = new ArrayList<Integer>();
        if (t.getConstlist() != null && !t.getConstlist().trim().isEmpty()) {
            for (String part : t.getConstlist().split(",")) {
                try {
                    consts.add(Integer.parseInt(part.trim()));
                } catch (NumberFormatException ignored) {
                }
            }
        }
        String pureComb = (t.getPureCombsTheorem() != null) ? t.getPureCombsTheorem().getStatement() : null;
        int theoryId = (r.getTeoria() != null) ? r.getTeoria().getId() : 1;
        return new TheoremRef(
                r.getNumeroteorema() != null ? r.getNumeroteorema() : "",
                t.getEnunciado() != null ? t.getEnunciado() : "",
                r.getNombreteorema() != null ? r.getNombreteorema() : "",
                r.getVariables() != null ? r.getVariables() : "",
                theoryId,
                t.isEsquema(),
                r.isResuelto(),
                pureComb,
                consts
        );
    }

    @Override
    public TheoremRef findByCombinator(String combinatorStatement, Integer theoryId) {
        Resuelve r = resuelveManager.getResuelveByUserAndTeorema(LegacyUserContext.get(), combinatorStatement, true);
        return toTheoremRef(r);
    }

    @Override
    public TheoremRef findByNumber(String number, Integer theoryId) {
        Resuelve r = resuelveManager.getResuelveByUserAndTeoNum(LegacyUserContext.get(), number, true, simboloManager);
        return toTheoremRef(r);
    }

    @Override
    public TheoremRef findById(int id) {
        Resuelve r = resuelveManager.getResuelveByUserAndTeorema(LegacyUserContext.get(), id, true, simboloManager);
        if (r == null) {
            r = resuelveManager.getResuelve(id);
        }
        return toTheoremRef(r);
    }

    @Override
    public List<TheoremRef> findAllProved(Integer theoryId) {
        List<Resuelve> list = resuelveManager.getAllResuelveByUserResuelto(LegacyUserContext.get(), true, simboloManager);
        if (list == null || list.isEmpty()) {
            return Collections.emptyList();
        }
        List<TheoremRef> out = new ArrayList<TheoremRef>(list.size());
        for (Resuelve r : list) {
            TheoremRef ref = toTheoremRef(r);
            if (ref != null) {
                out.add(ref);
            }
        }
        return out;
    }

    @Override
    public List<TheoremRef> findByPureCombinator(String pureCombinator, Integer theoryId) {
        List<TheoremRef> all = findAllProved(theoryId);
        List<TheoremRef> matching = new ArrayList<TheoremRef>();
        for (TheoremRef ref : all) {
            if (pureCombinator.equals(ref.getPureCombinator())) {
                matching.add(ref);
            }
        }
        return matching;
    }

    @Override
    public int isReflexiveOperator(String operatorStr) {
        return resuelveManager.isReflexiveOperatorForUser(LegacyUserContext.get(), operatorStr);
    }
}
