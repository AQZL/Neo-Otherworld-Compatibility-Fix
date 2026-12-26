package com.tensura_tno.compat.greatsage;

import io.github.manasmods.manascore.network.api.util.Changeable;

public final class GreatSageMasteryAward extends Changeable<Double> {
    private final double before;
    private final double maximum;
    private final int roll;

    public GreatSageMasteryAward(double before, double maximum, int roll) {
        super(GreatSageAnalysisCycle.awardedMastery(before, maximum, roll, maximum));
        this.before = before;
        this.maximum = maximum;
        this.roll = roll;
    }

    @Override
    public void set(Double value) {
        super.set(GreatSageAnalysisCycle.awardedMastery(before, maximum, roll, value));
    }
}
