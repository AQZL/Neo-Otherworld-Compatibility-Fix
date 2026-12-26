package com.tensura_tno.compat.greatsage;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class GreatSageCommandLocalization {
    private static final String PREFIX = "tensura_tno_greatsage_commands.";
    private static final String AWAKENINGS =
            "demon_lord_seed, true_demon_lord, hero_egg, true_hero, blessed, clear";
    private static final String EVENTS = "true_demon_lord, harvest_festival, true_hero";

    private static final Map<String, Template> EXACT = Map.of(
            "The worldVoice gamerule is off.", template("world_voice_disabled", "The worldVoice gamerule is off."),
            "Usage: /greatsage fusion <source> [source...] <result>",
            template("fusion_usage", "Usage: /greatsage fusion <source> [source...] <result>"),
            "Appris : ", template("learned", "Appris : "),
            "Raphael", template("raphael", "Raphael"),

            " (3 % : ", template("evolved_chance", " (3 %% : ")
    );

    private static final Pattern DIAGNOSE = Pattern.compile(
            "\\A([^\\r\\n]+): level (\\d+)/(\\d+), (-?\\d+) xp \\(next level at (-?\\d+)\\), "
                    + "(-?\\d+) free points; holds Great Sage: "
                    + "(yes|no \\(requireGreatSage is off\\)|NO \\(no experience without it\\)); "
                    + "growth tree: (on|off); species seen (\\d+), skills seen (\\d+), items appraised (\\d+)\\z");
    private static final Template DIAGNOSE_TEMPLATE = template("diagnose",
            "%s: level %s/%s, %s xp (next level at %s), %s free points; holds Great Sage: %s; "
                    + "growth tree: %s; species seen %s, skills seen %s, items appraised %s");

    private static final List<Dynamic> DYNAMIC = List.of(
            dynamic("([^\\r\\n]+): (-?\\d+) xp, level (\\d+)", "xp_changed", "%s: %s xp, level %s"),
            dynamic("Unknown awakening: ([^\\r\\n]+) \\((" + Pattern.quote(AWAKENINGS) + ")\\)",
                    "unknown_awakening", "Unknown awakening: %s (%s)"),
            dynamic("Marked (\\d+) creature\\(s\\): (demon_lord_seed|true_demon_lord|hero_egg|true_hero|blessed|clear)",
                    "marked", "Marked %s creature(s): %s"),
            dynamic("Unknown event: ([^\\r\\n]+) \\((" + Pattern.quote(EVENTS) + ")\\)",
                    "unknown_event", "Unknown event: %s (%s)"),
            dynamic("Figures -> uniques \\(tirage : (true|false)\\)",
                    "sigils_header", "Figures -> uniques (tirage : %s)"),
            dynamic("Vivier : (\\d+) paquets, dont (\\d+) d'addons", "sigils_pool",
                    "Vivier : %s paquets, dont %s d'addons"),
            dynamic("Skill inconnu : ([^\\r\\n]+)", "unknown_skill", "Skill inconnu : %s"),
            dynamic("Unknown skill: ([^\\r\\n]+)", "unknown_skill", "Unknown skill: %s"),
            dynamic("Deja appris : ([^\\r\\n]+)", "already_learned", "Deja appris : %s"),
            dynamic("Echec de l'apprentissage : ([^\\r\\n]+)", "learning_failed", "Echec de l'apprentissage : %s"),
            dynamic("Espece inconnue : ([^\\r\\n]+)", "unknown_species", "Espece inconnue : %s"),
            dynamic("Ceremonie inconnue : ([^\\r\\n]+)", "unknown_ceremony", "Ceremonie inconnue : %s")
    );

    private GreatSageCommandLocalization() {}

    @Nullable
    public static MutableComponent createComponent(String text) {
        Template exact = EXACT.get(text);
        if (exact != null) {
            return exact.create();
        }

        Matcher diagnose = DIAGNOSE.matcher(text);
        if (diagnose.matches()) {
            Object[] arguments = captures(diagnose);
            arguments[6] = switch (diagnose.group(7)) {
                case "yes" -> template("status.holds_sage", "yes").create();
                case "no (requireGreatSage is off)" -> template("status.sage_not_required",
                        "no (requireGreatSage is off)").create();
                default -> template("status.sage_required", "NO (no experience without it)").create();
            };
            arguments[7] = diagnose.group(8).equals("on")
                    ? template("status.growth_on", "on").create()
                    : template("status.growth_off", "off").create();
            return DIAGNOSE_TEMPLATE.create(arguments);
        }

        for (Dynamic dynamic : DYNAMIC) {
            Matcher matcher = dynamic.pattern().matcher(text);
            if (matcher.matches()) {
                return dynamic.template().create(captures(matcher));
            }
        }
        return null;
    }

    private static Object[] captures(Matcher matcher) {
        Object[] arguments = new Object[matcher.groupCount()];
        for (int i = 0; i < arguments.length; i++) {
            arguments[i] = matcher.group(i + 1);
        }
        return arguments;
    }

    private static Template template(String key, String fallback) {
        return new Template(PREFIX + key, fallback);
    }

    private static Dynamic dynamic(String pattern, String key, String fallback) {
        return new Dynamic(Pattern.compile("\\A" + pattern + "\\z"), template(key, fallback));
    }

    private record Template(String key, String fallback) {
        MutableComponent create(Object... arguments) {
            return Component.translatableWithFallback(key, fallback, arguments);
        }
    }

    private record Dynamic(Pattern pattern, Template template) {}
}
