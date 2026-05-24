package util;

import java.util.HashMap;
import java.util.Map;

public class PriceUtil {

    public static final int GIA_SAN = 120000;
    public static final int GIA_VOT = 60000;
    public static final int GIA_BONG = 30000;
    public static final int GIA_REDBULL = 15000;
    public static final int GIA_REVIVE = 12000;
    public static final int GIA_POCARI = 13000;
    public static final int GIA_STING = 10000;
    public static final int GIA_NUOC_SUOI = 8000;

    public static Map<String, Integer> getPriceMap() {
        Map<String, Integer> map = new HashMap<>();
        map.put("Vợt Pickleball", GIA_VOT);
        map.put("Bóng Pickleball", GIA_BONG);
        map.put("RedBull", GIA_REDBULL);
        map.put("Revive", GIA_REVIVE);
        map.put("Pocari", GIA_POCARI);
        map.put("Sting", GIA_STING);
        map.put("Nước suối", GIA_NUOC_SUOI);
        return map;
    }

    public static String formatMoney(int amount) {
        return String.format("%,d VND", amount);
    }
}