package com.calclogic.lambdacalculo;

/**
 * Parser placeholder for the Deduction Metatheorem operator D^{H} in Comb.g4.
 * Applied to a TypedTerm subproof in Comb.g4 to build a TypedD.
 */
public class D extends Const {

    private final Term hypothesis_;

    public D(Term hypothesis) {
        super("D");
        this.hypothesis_ = hypothesis;
    }

    public Term getHypothesis() {
        return hypothesis_;
    }
}
