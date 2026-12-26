package com.tensura_tno.client.compat;

import com.tensura_tno.client.localization.GreatSageBirthBeatText;

import java.util.List;
import java.util.Set;

public final class GreatSageEp1BirthFilter {
    private static final List<String> TITLES = List.of(
            "", "", "", "", "", "痛い", "刺突耐性", "刺突耐性", "続", "", "物理攻撃耐性",
            "獲得", "成功しました。", "", "", "痛覚", "血液が不要な身体を", "", "", "耐熱耐性",
            "", "", "", "理論値に整合性が認められません。", "代行措置を執行", "電流耐性", "付",
            "麻痺耐性", "成功しました。", "", "", "", "", "捕食者", "", "", "", "賢者",
            "賢者をユニークスキル", "", "大賢者", "", "");

    private GreatSageEp1BirthFilter() { }

    public static boolean matchesScript(List<?> beats) {
        if (beats.size() != TITLES.size()) return false;
        for (int i = 0; i < beats.size(); i++) {
            if (!(beats.get(i) instanceof GreatSageBirthBeatText beat)
                    || !TITLES.get(i).equals(beat.tensura_tno$originalTitle())) return false;
        }
        return true;
    }

    public static int filter(List<?> beats, Set<String> blocked) {
        if (blocked.isEmpty() || !matchesScript(beats)) return 0;
        int removed = 0;
        for (int i = beats.size() - 1; i >= 0; i--) {
            if (skip(i, blocked)) {
                beats.remove(i);
                removed++;
            }
        }
        return removed;
    }

    private static boolean skip(int index, Set<String> blocked) {
        return switch (index) {
            case 2, 3 -> has(blocked, "heat_resistance");
            case 5, 6, 7 -> has(blocked, "pierce_resistance");
            case 8, 9, 10, 11, 12 -> has(blocked, "physical_attack_resistance");
            case 14, 15 -> has(blocked, "pain_nullification");
            case 18 -> has(blocked, "cold_resistance");

            case 19 -> has(blocked, "heat_resistance") || has(blocked, "cold_resistance")
                    || has(blocked, "thermal_fluctuation_resistance");

            case 22, 23, 24, 28 -> has(blocked, "electricity_resistance") && has(blocked, "paralysis_resistance");
            case 25 -> has(blocked, "electricity_resistance");
            case 26 -> has(blocked, "electricity_resistance") || has(blocked, "paralysis_resistance");
            case 27 -> has(blocked, "paralysis_resistance");
            case 31, 32, 33 -> has(blocked, "predator");
            case 36, 37 -> has(blocked, "sage");
            case 38 -> has(blocked, "sage") || has(blocked, "great_sage");
            case 39, 40 -> has(blocked, "great_sage");

            default -> false;
        };
    }

    private static boolean has(Set<String> blocked, String path) {
        return blocked.contains("tensura:" + path);
    }
}
