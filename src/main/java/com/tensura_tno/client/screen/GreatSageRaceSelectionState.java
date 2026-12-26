package com.tensura_tno.client.screen;

public final class GreatSageRaceSelectionState {
    public enum Submission {
        PROMPT, SUBMIT, IGNORE
    }

    private int selectedIndex = -1;
    private int confirmedIndex = -1;
    private boolean submitted;
    private Boolean spokenPath;

    public Submission requestSubmit(int selectedIndex) {
        if (submitted) return Submission.IGNORE;
        selectionChanged(selectedIndex);
        if (selectedIndex < 0) return Submission.IGNORE;
        if (confirmedIndex != selectedIndex) {
            confirmedIndex = selectedIndex;
            return Submission.PROMPT;
        }
        submitted = true;
        confirmedIndex = -1;
        return Submission.SUBMIT;
    }

    public boolean selectionChanged(int selectedIndex) {
        if (this.selectedIndex == selectedIndex) return false;
        boolean changed = this.selectedIndex >= 0 && selectedIndex >= 0 && !submitted;
        this.selectedIndex = selectedIndex;
        confirmedIndex = -1;
        return changed;
    }

    public boolean claimPathComment(Boolean hard, boolean voiceActive) {
        if (selectedIndex < 0 || hard == null || voiceActive || submitted || confirmedIndex >= 0
                || hard.equals(spokenPath)) return false;
        spokenPath = hard;
        return true;
    }

    public boolean confirming(int selectedIndex) {
        return !submitted && selectedIndex >= 0
                && this.selectedIndex == selectedIndex && confirmedIndex == selectedIndex;
    }

    public void cancelConfirmation() {
        confirmedIndex = -1;
    }

    public void submissionFailed() {
        submitted = false;
        cancelConfirmation();
    }

    public boolean submitted() {
        return submitted;
    }
}
