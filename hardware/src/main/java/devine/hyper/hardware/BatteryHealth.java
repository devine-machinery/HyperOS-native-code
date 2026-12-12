package devine.hyper.hardware;

/** CIT 2.0.5 normal-path semantic model; no hidden API calls or device writes. */
public final class BatteryHealth {
    private BatteryHealth() {}
    public static final int UNKNOWN = -1;
    /** Parsed values from a trusted source; null means missing. Capacities must use the same units.
     * This SDK rejects implausible inputs more strictly than the observed vendor code.
     */
    public static int calculate(Integer newer, Integer main, Integer slave,
                                String batteryNum, String slaveAuthentic,
                                float capacity1, float capacity2) {
        if (newer != null) return newer > 0 && newer <= 100 ? newer : UNKNOWN;
        if (!valid(main)) return UNKNOWN;
        boolean dual = "1".equals(batteryNum) || "1".equals(slaveAuthentic);
        boolean single = "0".equals(batteryNum) || "0".equals(slaveAuthentic);
        if (dual) {
            float total = capacity1 + capacity2;
            if (!valid(slave) || !Float.isFinite(total) || capacity1 <= 0 ||
                capacity2 <= 0 || !Float.isFinite(capacity1) || !Float.isFinite(capacity2)) return UNKNOWN;
            float w = Math.round(capacity1 / total * 100f) / 100f;
            return (int)(main * w + slave * (1f - w));
        }
        return single ? main : UNKNOWN;
    }
    private static boolean valid(Integer n) { return n != null && n >= 0 && n <= 100; }
}
