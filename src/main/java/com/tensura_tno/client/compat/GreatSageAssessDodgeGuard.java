package com.tensura_tno.client.compat;

public final class GreatSageAssessDodgeGuard {
    private boolean waitForRelease;

    public boolean blocksDodge(boolean assessmentActive, boolean usable, boolean physicalDodgeDown) {
        if (assessmentActive) waitForRelease = true;

        if (usable && !physicalDodgeDown) waitForRelease = false;
        return assessmentActive || waitForRelease;
    }

    public void reset() {
        waitForRelease = false;
    }
}
