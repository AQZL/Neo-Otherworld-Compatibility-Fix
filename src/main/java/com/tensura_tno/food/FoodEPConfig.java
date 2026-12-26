package com.tensura_tno.food;

import com.google.gson.annotations.SerializedName;
import org.jetbrains.annotations.Nullable;

public class FoodEPConfig {
    @SerializedName("ep")
    private @Nullable String ep;

    @SerializedName("mp")
    private @Nullable String mp;

    @SerializedName("ap")
    private @Nullable String ap;

    public FoodEPConfig(@Nullable String ep, @Nullable String mp, @Nullable String ap) {
        this.ep = ep;
        this.mp = mp;
        this.ap = ap;
    }

    public @Nullable String getEp() { return ep; }
    public @Nullable String getMp() { return mp; }
    public @Nullable String getAp() { return ap; }

    public static boolean isPercent(String value) {
        return value != null && value.trim().endsWith("%");
    }

    public static double resolve(@Nullable String value, double maxRef) {
        if (value == null || value.isBlank()) return 0;
        value = value.trim();
        try {
            if (isPercent(value)) {
                double pct = Double.parseDouble(value.substring(0, value.length() - 1));
                return maxRef * (pct / 100.0);
            }
            return Double.parseDouble(value);
        } catch (NumberFormatException e) {
            return 0;
        }
    }
}
