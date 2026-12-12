package devine.hyper.weather;

import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import org.json.*;
import java.util.*;
import java.util.regex.*;

public final class WeatherData {
    public static final String[] MODES={"CLEAR","CLOUD","OVERCAST","RAIN","SNOW","FOG","THUNDER","SAND"};
    public final String city,condition,temp,humidity,source; public final int mode; public final long updated;
    WeatherData(String city,String condition,String temp,String humidity,int mode,long updated,String source){this.city=city;this.condition=condition;this.temp=temp;this.humidity=humidity;this.mode=mode;this.updated=updated;this.source=source;}
    public static WeatherData read(Context c,String city) throws Exception {
        if(city.trim().isEmpty())throw new IllegalArgumentException("Укажи название города в Xiaomi Weather");
        Uri base=Uri.parse("content://weather/weatherByCityName");
        Uri[] candidates={base.buildUpon().appendPath(city).build(),base.buildUpon().appendQueryParameter("city",city).build()};
        ArrayList<String> errors=new ArrayList<>();
        for(Uri uri:candidates){
            try(Cursor cur=c.getContentResolver().query(uri,null,null,null,null)){
                if(cur==null||!cur.moveToFirst()){errors.add("Пустой ответ: "+uri);continue;}
                LinkedHashMap<String,String> values=new LinkedHashMap<>();
                // Only current row; do not dump other user data or forecast tables.
                for(int i=0;i<cur.getColumnCount();i++){if(cur.getType(i)==Cursor.FIELD_TYPE_BLOB||cur.isNull(i))continue;String v=cur.getString(i);if(v==null||v.length()>262144)continue;String key=cur.getColumnName(i);values.put(key,v); flattenCurrent(v,values);}
                String t=first(values,"temperature","temp","current_temperature","realtime.temperature");
                String h=first(values,"humidity","relative_humidity","realtime.humidity");
                String cond=first(values,"weather_type","weatherType","weather_description","condition","weather","realtime.weather_type");
                int m=classify(cond);
                if(m<0){String desc=first(values,"weather_description","description","weather_name","weather_text","condition");m=classify(desc);if(m>=0)cond=desc;}
                if(m<0){errors.add("Неизвестный формат погоды: "+cond+"; поля: "+values.keySet());continue;}
                return new WeatherData(city,cond,t,h,m,System.currentTimeMillis(),"Xiaomi WeatherProvider · время чтения");
            }catch(RuntimeException e){errors.add(e.getClass().getSimpleName()+": "+e.getMessage());}
        }
        throw new IllegalStateException(String.join("\n",errors));
    }
    static void flattenCurrent(String raw,Map<String,String> out){
        try{JSONObject o=new JSONObject(raw);JSONObject realtime=o.optJSONObject("realtime");if(realtime!=null)o=realtime;
            for(String key:Arrays.asList("weather_type","weatherType","weather","weather_description","condition","temperature","temp","humidity","description")){
                Object v=o.opt(key);if(v instanceof JSONObject){JSONObject obj=(JSONObject)v;v=obj.opt("value");if(v==null)v=obj.opt("description");}
                if(v!=null&&v!=JSONObject.NULL&&!(v instanceof JSONArray)&&!(v instanceof JSONObject))out.putIfAbsent(key,String.valueOf(v));
            }
        }catch(JSONException ignored){}
    }
    static String first(Map<String,String> v,String... keys){for(String k:keys){String s=v.get(k);if(s!=null&&!s.isEmpty()&&!s.equals("null"))return s;}return "";}
    static int classify(String value){String s=value.toLowerCase(Locale.ROOT).trim();
        if(s.contains("thunder")||s.contains("雷")||s.contains("гроз"))return 6;
        if(s.contains("snow")||s.contains("雪")||s.contains("снег"))return 4;
        if(s.contains("rain")||s.contains("drizzle")||s.contains("雨")||s.contains("дожд"))return 3;
        if(s.contains("sand")||s.contains("dust")||s.contains("沙")||s.contains("пыль"))return 7;
        if(s.contains("fog")||s.contains("smog")||s.contains("haze")||s.contains("雾")||s.contains("霾")||s.contains("туман"))return 5;
        if(s.contains("overcast")||s.contains("阴")||s.contains("пасмур"))return 2;
        if(s.contains("cloud")||s.contains("多云")||s.contains("облач"))return 1;
        if(s.contains("sunny")||s.contains("clear")||s.contains("晴")||s.contains("ясно"))return 0;
        // Numeric provider codes not verified for this firmware. Do not silently guess.
        return -1;
    }
    public float humidityFraction(){Matcher m=Pattern.compile("[0-9]+(?:[.,][0-9]+)?").matcher(humidity);if(m.find())try{return Math.max(0,Math.min(1,Float.parseFloat(m.group().replace(',','.'))/100f));}catch(Exception ignored){}return .45f;}
}
