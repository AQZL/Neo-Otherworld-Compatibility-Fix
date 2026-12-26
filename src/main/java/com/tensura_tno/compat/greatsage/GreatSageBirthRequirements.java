package com.tensura_tno.compat.greatsage;

public final class GreatSageBirthRequirements {
    private GreatSageBirthRequirements() {}

    public static boolean inheritsDefaultAcquisition(Class<?> skillClass, Class<?> defaultOwner,
                                                     Class<?> playerClass) {
        if (!defaultOwner.isAssignableFrom(skillClass)) return false;
        try {
            var method = skillClass.getMethod("checkAcquiringRequirement", playerClass, double.class);
            return method.getDeclaringClass() == defaultOwner && method.getReturnType() == boolean.class;
        } catch (ReflectiveOperationException | SecurityException | LinkageError unavailable) {
            return false;
        }
    }
}
