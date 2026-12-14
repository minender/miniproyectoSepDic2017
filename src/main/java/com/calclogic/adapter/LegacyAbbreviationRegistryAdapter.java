package com.calclogic.adapter;

import com.calclogic.entity.Predicado;
import com.calclogic.entity.PredicadoId;
import com.calclogic.service.PredicadoManager;
import org.calclogic.kernel.spi.AbbreviationDef;
import org.calclogic.kernel.spi.AbbreviationKey;
import org.calclogic.kernel.spi.AbbreviationRegistry;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Hexagonal adapter bridging legacy {@link PredicadoManager} to the decoupled kernel's
 * {@link AbbreviationRegistry} SPI.
 */
public class LegacyAbbreviationRegistryAdapter implements AbbreviationRegistry {

    @Autowired
    private PredicadoManager predicadoManager;

    public LegacyAbbreviationRegistryAdapter() {
    }

    public LegacyAbbreviationRegistryAdapter(PredicadoManager predicadoManager) {
        this.predicadoManager = predicadoManager;
    }

    public void setPredicadoManager(PredicadoManager predicadoManager) {
        this.predicadoManager = predicadoManager;
    }

    private static AbbreviationDef toAbbreviationDef(Predicado p) {
        if (p == null) {
            return null;
        }
        String alias = (p.getId() != null && p.getId().getAlias() != null) ? p.getId().getAlias() : "";
        int argsCount = 0;
        if (p.getArgumentos() != null && !p.getArgumentos().trim().isEmpty()) {
            argsCount = p.getArgumentos().split(",").length;
        }
        return new AbbreviationDef(
                alias,
                argsCount,
                p.getPredicado() != null ? p.getPredicado() : "",
                p.getNotacion() != null ? p.getNotacion() : "",
                p.getArgumentos() != null ? p.getArgumentos() : "",
                p.getAliases() != null ? p.getAliases() : ""
        );
    }

    @Override
    public AbbreviationDef findByAlias(String alias) {
        Predicado p = predicadoManager.getPredicado(new PredicadoId(alias, LegacyUserContext.get()));
        if (p == null) {
            p = predicadoManager.getPredicado(new PredicadoId(alias, "AdminTeoremas"));
        }
        return toAbbreviationDef(p);
    }

    @Override
    public AbbreviationDef findByKey(AbbreviationKey key) {
        if (key == null) {
            return null;
        }
        String owner = (key.getOwner() != null && !key.getOwner().isEmpty())
                ? key.getOwner()
                : LegacyUserContext.get();
        Predicado p = predicadoManager.getPredicado(new PredicadoId(key.getAlias(), owner));
        if (p == null && !"AdminTeoremas".equals(owner)) {
            p = predicadoManager.getPredicado(new PredicadoId(key.getAlias(), "AdminTeoremas"));
        }
        return toAbbreviationDef(p);
    }

    @Override
    public List<AbbreviationDef> findAll() {
        List<Predicado> list = predicadoManager.getAllPredicadosByUser(LegacyUserContext.get());
        if (list == null || list.isEmpty()) {
            return Collections.emptyList();
        }
        List<AbbreviationDef> out = new ArrayList<AbbreviationDef>(list.size());
        for (Predicado p : list) {
            out.add(toAbbreviationDef(p));
        }
        return out;
    }
}
