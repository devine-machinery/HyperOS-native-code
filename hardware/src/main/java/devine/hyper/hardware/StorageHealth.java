package devine.hyper.hardware;

import java.util.Locale;

/** JEDEC-style UFS used-life estimate; not exact remaining NAND health. */
public final class StorageHealth {
    private StorageHealth() {}
    public enum State { UNKNOWN, RANGE, EXCEEDED }
    public static final class Estimate {
        public final State state;
        public final int code;
        /** Lower/upper used-life bounds; -1 means unavailable. */
        public final int lowerUsedPercent, upperUsedPercent;
        private Estimate(State state, int code, int lower, int upper) {
            this.state=state; this.code=code; lowerUsedPercent=lower; upperUsedPercent=upper;
        }
    }
    public static Estimate decode(int code) {
        if (code >= 1 && code <= 10) return new Estimate(State.RANGE,code,(code-1)*10,code*10);
        if (code == 11) return new Estimate(State.EXCEEDED,code,100,-1);
        return new Estimate(State.UNKNOWN,code,-1,-1);
    }
    /** CIT interprets both prefixed and unprefixed strings as hexadecimal. */
    public static Estimate decodeHex(String value) {
        if (value == null) return decode(-1);
        String s=value.trim().toLowerCase(Locale.ROOT);
        if (s.startsWith("0x")) s=s.substring(2);
        if (!s.matches("[0-9a-f]{1,2}")) return decode(-1);
        return decode(Integer.parseInt(s,16));
    }
    public static String manufacturer(int id) {
        switch(id) {
            case 0x01ce:return "Samsung";
            case 0x01ad:return "SK Hynix";
            case 0x0198:return "Toshiba";
            case 0x0145:return "SanDisk";
            case 0x012c:return "Micron";
            case 0x0a9b:return "YMTC";
            case 0x0f86:return "XBSTOR";
            default:return "Unknown";
        }
    }
}
