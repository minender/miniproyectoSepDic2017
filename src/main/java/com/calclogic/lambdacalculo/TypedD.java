package com.calclogic.lambdacalculo;

import com.calclogic.service.SimboloManager;

/**
 * Compact, self-verifying proof term wrapping an application of the Deduction Metatheorem (DE).
 * Stores the assumed hypothesis [H = T] and the subproof of [Q = T], and immediately constructs
 * and verifies the expanded derivation proof_ of [H => Q = T] via DeductionTransformer.
 *
 * Serializes compactly as: (D^{<H_comb>} (<subProof>))
 */
public class TypedD extends TypedA implements TypedTerm {

    private final Term hypothesis_;
    private final String hypStr_;
    private final Term subProof_;
    private final Term proof_;

    public TypedD(Term hypothesis, Term subProof, String user) throws TypeVerificationException {
        this(hypothesis, subProof, user, TypedA.sm_);
    }

    public TypedD(Term hypothesis, Term subProof, String user, SimboloManager sm)
            throws TypeVerificationException {
        super(
            buildExpandedProof(hypothesis, subProof, user, sm),
            "",
            "",
            ""
        );
        this.hypothesis_ = hypothesis.evaluar();
        this.hypStr_ = this.hypothesis_.toString();
        this.subProof_ = subProof;
        this.proof_ = this.type_; // super stored expanded proof in type_; keep clean reference
        this.type_ = this.proof_.type();
    }

    private static Term buildExpandedProof(Term hypothesis, Term subProof, String user, SimboloManager sm)
            throws TypeVerificationException {
        return DeductionTransformer.transform(hypothesis, subProof, user, sm);
    }

    @Override
    public Term type() {
        return proof_.type();
    }

    @Override
    public String getCombDBType() {
        return proof_.type().traducBD().toString();
    }

    public Term getHypothesis() {
        return hypothesis_;
    }

    public Term getSubProof() {
        return subProof_;
    }

    public Term getProof() {
        return proof_;
    }

    @Override
    public boolean usesHypothesis(Term h) {
        return proof_ != null && proof_.usesHypothesis(h);
    }

    @Override
    public boolean containsAnyHypothesis() {
        return proof_ != null && proof_.containsAnyHypothesis();
    }

    @Override
    public String toStringAll() {
        return "(D^{" + hypStr_ + "} (" + subProof_.toString() + "))";
    }
}
