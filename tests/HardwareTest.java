import devine.hyper.hardware.*;
public final class HardwareTest {
    private static void check(boolean b,String label){if(!b)throw new AssertionError(label);System.out.println("PASS "+label);}
    public static void main(String[] args){
        check(BatteryHealth.calculate(98,90,90,"1","1",3000,3000)==98,"new SOH priority");
        check(BatteryHealth.calculate(0,90,90,"1","1",3000,3000)==-1,"invalid new SOH");
        check(BatteryHealth.calculate(null,96,92,"1","0",3000,2000)==94,"dual precedence and weighted SOH");
        check(BatteryHealth.calculate(null,97,null,"0","0",0,0)==97,"single");
        check(BatteryHealth.calculate(null,97,null,"","",0,0)==-1,"unknown topology");
        check(BatteryHealth.calculate(null,97,96,"1","1",Float.NaN,2000)==-1,"invalid capacity");
        check(BatteryHealth.calculate(120,90,90,"1","1",3000,3000)==-1,"range validation");
        check(StorageHealth.decodeHex("0x02").lowerUsedPercent==10&&StorageHealth.decodeHex("02").upperUsedPercent==20,"UFS range");
        check(StorageHealth.decodeHex("0a").upperUsedPercent==100,"UFS hex");
        check(StorageHealth.decode(11).state==StorageHealth.State.EXCEEDED,"UFS exceeded");
        check(StorageHealth.decodeHex("oops").state==StorageHealth.State.UNKNOWN,"UFS malformed");
        check(StorageHealth.manufacturer(0x01ce).equals("Samsung"),"manufacturer");
    }
}
