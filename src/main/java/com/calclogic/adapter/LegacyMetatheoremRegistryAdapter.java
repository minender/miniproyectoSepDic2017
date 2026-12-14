package com.calclogic.adapter;

import com.calclogic.entity.Dispone;
import com.calclogic.entity.Metateorema;
import com.calclogic.service.DisponeManager;
import org.calclogic.kernel.spi.MetatheoremRegistry;
import org.calclogic.kernel.spi.TheoremRef;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.Collections;

/**
 * Hexagonal adapter bridging legacy {@link DisponeManager} to the decoupled kernel's
 * {@link MetatheoremRegistry} SPI.
 */
public class LegacyMetatheoremRegistryAdapter implements MetatheoremRegistry {

    @Autowired
    private DisponeManager disponeManager;

    public LegacyMetatheoremRegistryAdapter() {
    }

    public LegacyMetatheoremRegistryAdapter(DisponeManager disponeManager) {
        this.disponeManager = disponeManager;
    }

    public void setDisponeManager(DisponeManager disponeManager) {
        this.disponeManager = disponeManager;
    }

    private static TheoremRef toTheoremRef(Dispone d) {
        if (d == null || d.getMetateorema() == null) {
            return null;
        }
        Metateorema mt = d.getMetateorema();
        String stmt = mt.getEnunciado() != null ? mt.getEnunciado() : "";
        String num = d.getNumerometateorema() != null ? d.getNumerometateorema() : "";
        return new TheoremRef(num, stmt, "", "", 1, false, d.isResuelto(), null, Collections.<Integer>emptyList());
    }

    @Override
    public TheoremRef findByCombinator(String combinatorStatement) {
        Dispone d = disponeManager.getDisponeByUserAndMetaeorema(LegacyUserContext.get(), combinatorStatement);
        return toTheoremRef(d);
    }

    @Override
    public TheoremRef findByNumber(String number) {
        Dispone d = disponeManager.getDisponeByUserAndTeoNum(LegacyUserContext.get(), number);
        return toTheoremRef(d);
    }
}
