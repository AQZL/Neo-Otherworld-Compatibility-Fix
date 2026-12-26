package com.tensura_tno.race;

import net.minecraft.resources.ResourceLocation;

public enum RaceModelFamily {
    GOBLIN, MERFOLK, HARPY, ELF, FAIRY, BEASTFOLK, DIREWOLF, WIGHT, OTHER;

    public static RaceModelFamily of(ResourceLocation id) {
        if (id == null) return OTHER;
        return switch (id.getNamespace()) {
            case "tensura" -> switch (id.getPath()) {
                case "goblin", "hobgoblin", "enlightened_hobgoblin", "hobgoblin_saint",
                        "ogre", "kijin", "enlightened_ogre", "mystic_oni", "wicked_oni",
                        "spirit_oni", "death_oni", "divine_oni", "divine_fighter" -> GOBLIN;
                case "merfolk", "enlightened_merfolk", "merfolk_saint", "divine_fish" -> MERFOLK;
                case "harpy", "harpy_queen", "spirit_bird", "divine_bird" -> HARPY;
                case "elf", "enlightened_elf", "elf_saint", "divine_elf" -> ELF;
                case "beastfolk", "beast_lord", "spirit_beast", "divine_beast" -> BEASTFOLK;
                case "wight", "wight_king", "spirit_skeleton", "divine_skeleton" -> WIGHT;
                default -> OTHER;
            };
            case "mysticism" -> switch (id.getPath()) {
                case "direwolf", "divine_wolf",
                        "black_fang", "mystical_black_fang", "magic_spirit_wolf",
                        "blue_fang", "mystical_blue_fang", "ocean_spirit_wolf",
                        "brown_fang", "mystical_brown_fang", "mountain_spirit_wolf",
                        "darkness_fang", "mystical_darkness_fang", "penumbra_spirit_wolf",
                        "frost_wolf", "nivalis_frost_wolf", "glacier_spirit_wolf",
                        "green_fang", "mystical_green_fang", "gale_spirit_wolf",
                        "guitar_wolf", "amped_guitar_wolf", "string_spirit_wolf",
                        "light_fang", "mystical_light_fang", "antumbra_spirit_wolf",
                        "purple_fang", "mystical_purple_fang", "planet_spirit_wolf",
                        "red_fang", "mystical_red_fang", "volcanic_spirit_wolf",
                        "scorch_wolf", "blazing_scorch_wolf", "molten_spirit_wolf",
                        "star_wolf", "tempest_star_wolf", "storm_spirit_wolf" -> DIREWOLF;
                case "lesser_elemental", "medium_elemental", "greater_elemental", "elemental_lord",
                        "divine_elemental", "majin_lord", "divine_majin_elemental" -> FAIRY;
                default -> OTHER;
            };
            default -> OTHER;
        };
    }
}
