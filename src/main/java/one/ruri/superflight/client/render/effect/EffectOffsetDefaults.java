package one.ruri.superflight.client.render.effect;

public final class EffectOffsetDefaults {
    private static final double[] JETPACK_SHELL = new double[] {-0.011, 0.888, 0.109};
    private static final double[] JETPACK_PLUME = new double[] {-0.011, 0.648, 0.348};

    private static final double[] AIRFLOW_DEFAULT = new double[] {0.0, 0.949, -0.197};
    private static final double[] VAPOUR_DEFAULT = new double[] {0.0, 0.0, -0.607};
    private static final double[] ORB_DEFAULT = new double[] {0.0, -0.112, -0.026};

    public static final double COMPONENT_MIN = -8.0;
    public static final double COMPONENT_MAX = 8.0;

    private EffectOffsetDefaults() {}

    private static boolean meteor(String id) {
        return "odmeteor".equals(id);
    }

    static double scaleMin(String id) {
        return meteor(id) ? 0.05 : 0.06;
    }

    static double scaleMax(String id) {
        return meteor(id) ? 6.0 : 2.5;
    }

    static double[] fresh(String id) {
        double[] v = new double[] {0.0, 0.0, 0.0, defaultScale(id), 1.0, defaultSpacing(id)};
        if ("thruster".equals(id)) {
            v[0] = JETPACK_SHELL[0];
            v[1] = JETPACK_SHELL[1];
            v[2] = JETPACK_SHELL[2];
        } else if ("afterburner".equals(id)) {
            v[0] = JETPACK_PLUME[0];
            v[1] = JETPACK_PLUME[1];
            v[2] = JETPACK_PLUME[2];
        } else if ("airflow".equals(id)) {
            v[0] = AIRFLOW_DEFAULT[0];
            v[1] = AIRFLOW_DEFAULT[1];
            v[2] = AIRFLOW_DEFAULT[2];
        } else if ("vapour".equals(id)) {
            v[0] = VAPOUR_DEFAULT[0];
            v[1] = VAPOUR_DEFAULT[1];
            v[2] = VAPOUR_DEFAULT[2];
        } else if ("orb".equals(id)) {
            v[0] = ORB_DEFAULT[0];
            v[1] = ORB_DEFAULT[1];
            v[2] = ORB_DEFAULT[2];
        }

        return v;
    }

    private static double defaultScale(String id) {
        return switch (id) {
            case "thruster" -> 0.85;
            case "afterburner" -> 0.292;
            case "odmeteor" -> 0.402;
            default -> 1.0;
        };
    }

    private static double defaultSpacing(String id) {
        return "afterburner".equals(id) ? 0.949 : 0.0;
    }

    static double lengthMin(String id) {
        return meteor(id) ? 0.05 : 0.25;
    }

    static double lengthMax(String id) {
        return meteor(id) ? 8.0 : 3.0;
    }

    public static double componentMin(String id, int index) {
        return switch (index) {
            case 3 -> scaleMin(id);
            case 4 -> lengthMin(id);
            case 5 -> 0.0;
            default -> -8.0;
        };
    }

    public static double componentMax(String id, int index) {
        return switch (index) {
            case 3 -> scaleMax(id);
            case 4 -> lengthMax(id);
            case 5 -> 2.5;
            default -> 8.0;
        };
    }

    public static double componentDefault(String id, int index) {
        double[] d = fresh(id);
        return index >= 0 && index <= 5 ? d[index] : 0.0;
    }
}
