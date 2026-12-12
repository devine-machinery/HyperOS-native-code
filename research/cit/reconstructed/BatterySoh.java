/** Independent semantic reconstruction of the normal paths in CIT 2.0.5.
 * DEX getUiSohShow 0x114bf4, getBatteryFg1CapacityWeight 0x114b20.
 * No system API calls. Inputs represent parsed values; null represents no parsed value.
 */
public final class BatterySoh {
    public static int calculate(Integer newer, Integer main, Integer slave,
                                String batteryNum, String slaveAuthentic,
                                float capacity1, float capacity2) {
        if (newer != null) return newer > 0 ? newer : -1;
        if (main == null || main < 0) return -1;
        boolean dual = "1".equals(batteryNum) || "1".equals(slaveAuthentic);
        boolean single = "0".equals(batteryNum) || "0".equals(slaveAuthentic);
        if (dual) {
            float total = capacity1 + capacity2;
            if (Float.isNaN(total) || total == 0 || slave == null || slave < 0) return -1;
            float w = Math.round(capacity1 / total * 100f) / 100f;
            return (int)(main * w + slave * (1f - w));
        }
        return single ? main : -1;
    }
    public static void main(String[] args) {
        if (calculate(98,90,90,"1","1",3000,3000)!=98 ||
            calculate(0,90,90,"1","1",3000,3000)!=-1 ||
            calculate(null,96,92,"1","1",3000,2000)!=94 ||
            calculate(null,97,null,"0","0",0,0)!=97 ||
            calculate(null,97,null,"","",0,0)!=-1) throw new AssertionError();
        System.out.println("PASS: five synthetic normal-path scenarios");
    }
}
