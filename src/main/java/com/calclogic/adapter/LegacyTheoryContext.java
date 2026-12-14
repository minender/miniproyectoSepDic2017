package com.calclogic.adapter;

import org.calclogic.kernel.spi.AbbreviationRegistry;
import org.calclogic.kernel.spi.SymbolRegistry;
import org.calclogic.kernel.spi.TheoremRegistry;
import org.calclogic.kernel.spi.TheoryContext;
import org.calclogic.kernel.theory.TheoryHierarchy;
import org.springframework.beans.factory.annotation.Autowired;

/**
 * Spring-managed {@link TheoryContext} aggregating the legacy Hibernate/DAO SPI adapters.
 */
public class LegacyTheoryContext implements TheoryContext {

    @Autowired
    private LegacySymbolRegistryAdapter symbols;

    @Autowired
    private LegacyTheoremRegistryAdapter theorems;

    @Autowired
    private LegacyAbbreviationRegistryAdapter abbreviations;

    private final TheoryHierarchy hierarchy = new TheoryHierarchy();

    @Override
    public SymbolRegistry getSymbols() {
        return symbols;
    }

    @Override
    public TheoremRegistry getTheorems() {
        return theorems;
    }

    @Override
    public AbbreviationRegistry getAbbreviations() {
        return abbreviations;
    }

    @Override
    public TheoryHierarchy getHierarchy() {
        return hierarchy;
    }
}
