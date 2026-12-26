package com.tensura_tno.client.race;

import software.bernie.geckolib.cache.object.GeoBone;

record InsectLegPose(float thigh, float knee, float ankle) {
    static final InsectLegPose REST = new InsectLegPose(0, 0, 0);

    static InsectLegPose crouch(GeoBone ankle, float drop) {
        GeoBone knee = ankle.getParent();
        GeoBone hip = knee.getParent();
        return bend(hip.getPivotY() - knee.getPivotY(), hip.getPivotZ() - knee.getPivotZ(),
                knee.getPivotY() - ankle.getPivotY(), knee.getPivotZ() - ankle.getPivotZ(),
                hip.getRotX(), knee.getRotX(), drop);
    }

    static InsectLegPose bend(double upperY, double upperZ, double lowerY, double lowerZ,
                              double hipPitch, double kneePitch, double drop) {
        double upper = Math.hypot(upperY, upperZ), lower = Math.hypot(lowerY, lowerZ);
        double u = Math.atan2(upperZ, upperY) + hipPitch;
        double v = Math.atan2(lowerZ, lowerY) + hipPitch + kneePitch;
        double down = upper * Math.cos(u) + lower * Math.cos(v) - drop;
        double forward = upper * Math.sin(u) + lower * Math.sin(v);
        double reach = Math.hypot(down, forward);
        if (upper == 0 || lower == 0 || reach == 0) return REST;
        double direction = Math.atan2(forward, down);
        double hip = direction + angle(upper, reach, lower) - u;
        double shin = direction - angle(lower, reach, upper) - v;
        return new InsectLegPose((float) hip, (float) (shin - hip), (float) -shin);
    }

    private static double angle(double a, double b, double opposite) {
        return Math.acos(Math.clamp((a * a + b * b - opposite * opposite) / (2 * a * b), -1, 1));
    }
}
