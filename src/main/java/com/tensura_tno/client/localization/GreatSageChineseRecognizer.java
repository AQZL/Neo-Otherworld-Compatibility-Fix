package com.tensura_tno.client.localization;

import java.lang.reflect.Constructor;

public final class GreatSageChineseRecognizer {
    private GreatSageChineseRecognizer() { }

    public static Object create(Constructor<?> grammarConstructor, Object[] arguments) throws ReflectiveOperationException {
        Class<?> type = grammarConstructor.getDeclaringClass();
        Object recognizer = type.getConstructor(grammarConstructor.getParameterTypes()[0], float.class)
                .newInstance(arguments[0], arguments[1]);
        try {
            type.getMethod("setWords", boolean.class).invoke(recognizer, true);
            return recognizer;
        } catch (ReflectiveOperationException failure) {
            try { type.getMethod("close").invoke(recognizer); }
            catch (ReflectiveOperationException closeFailure) { failure.addSuppressed(closeFailure); }
            throw failure;
        }
    }
}
