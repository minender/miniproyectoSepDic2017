package com.calclogic.adapter;

import com.calclogic.entity.PredicadoId;
import com.calclogic.service.DisponeManager;
import com.calclogic.service.PredicadoManager;
import com.calclogic.service.ResuelveManager;
import com.calclogic.service.SimboloManager;
import org.calclogic.kernel.spi.AbbreviationKey;
import org.calclogic.kernel.spi.AbbreviationRegistry;
import org.calclogic.kernel.spi.MetatheoremRegistry;
import org.calclogic.kernel.spi.SymbolRegistry;
import org.calclogic.kernel.spi.TheoremRegistry;

/**
 * Convenience factory methods wrapping legacy Spring managers into kernel SPI adapters.
 */
public final class LegacyAdapters {

    private LegacyAdapters() {
    }

    public static SymbolRegistry symbols(SimboloManager s) {
        return s == null ? null : new LegacySymbolRegistryAdapter(s);
    }

    public static TheoremRegistry theorems(ResuelveManager r, SimboloManager s) {
        return r == null ? null : new LegacyTheoremRegistryAdapter(r, s);
    }

    public static AbbreviationRegistry abbreviations(PredicadoManager p) {
        return p == null ? null : new LegacyAbbreviationRegistryAdapter(p);
    }

    public static MetatheoremRegistry metatheorems(DisponeManager d) {
        return d == null ? null : new LegacyMetatheoremRegistryAdapter(d);
    }

    public static AbbreviationKey key(PredicadoId id) {
        return id == null ? null : new AbbreviationKey(
            id.getAlias() == null ? "" : id.getAlias(),
            id.getLogin() == null ? "" : id.getLogin()
        );
    }
}
