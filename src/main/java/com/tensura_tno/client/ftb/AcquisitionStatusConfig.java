package com.tensura_tno.client.ftb;

import dev.ftb.mods.ftblibrary.config.ConfigCallback;
import dev.ftb.mods.ftblibrary.config.ConfigGroup;
import dev.ftb.mods.ftblibrary.config.EnumConfig;
import dev.ftb.mods.ftblibrary.config.NameMap;
import dev.ftb.mods.ftblibrary.config.StringConfig;
import dev.ftb.mods.ftblibrary.icon.Icon;
import dev.ftb.mods.ftblibrary.icon.Icons;
import dev.ftb.mods.ftblibrary.ui.ContextMenuItem;
import dev.ftb.mods.ftblibrary.ui.Widget;
import dev.ftb.mods.ftblibrary.ui.input.MouseButton;
import dev.ftb.mods.ftblibrary.util.TooltipList;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.network.chat.Component;

public final class AcquisitionStatusConfig extends EnumConfig<String> {
    private AcquisitionStatusConfig() {
        super(NameMap.of("LEARNT", List.of("AVAILABLE", "LEARNT", "MASTERED"))
                .id(status -> status)
                .nameKey(AcquisitionStatusConfig::translationKey)
                .create());
    }

    private static String translationKey(String status) {
        return "tensura_tno.ftb.acquisition_status." + status.toLowerCase(Locale.ROOT);
    }

    public static void replaceStatusOption(ConfigGroup group) {
        StringConfig original = group.getValues().stream()
                .filter(value -> "status".equals(value.id) && value instanceof StringConfig)
                .map(StringConfig.class::cast).findFirst().orElse(null);
        if (original == null) return;
        group.add(original.id, new AcquisitionStatusConfig(), original.getValue(), selected -> {
            original.setValue(selected);
            original.applyValue();
        }, original.getDefaultValue()).setNameKey(original.getNameKey()).setCanEdit(original.getCanEdit());
    }

    @Override
    public void onClicked(Widget clicked, MouseButton button, ConfigCallback callback) {
        if (getCanEdit()) clicked.getGui().openContextMenu(choices(callback));
    }

    List<ContextMenuItem> choices(ConfigCallback callback) {
        List<ContextMenuItem> choices = new ArrayList<>();
        for (String status : nameMap.values) {
            choices.add(new ContextMenuItem(nameMap.getDisplayName(status),
                    status.equals(getValue()) ? Icons.CHECK : Icon.empty(),
                    clicked -> callback.save(setCurrentValue(status))) {
                @Override
                public void addMouseOverText(TooltipList list) {
                    list.add(Component.translatable(translationKey(status) + ".description"));
                }
            });
        }
        return choices;
    }

    @Override
    public void addInfo(TooltipList list) {
        super.addInfo(list);
        list.add(Component.translatable(translationKey(getValue()) + ".description"));
    }
}
