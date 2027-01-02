package com.fatihkoc.playpanel.owner;

import java.time.Instant;
import java.time.ZoneId;
import java.util.Map;

public final class OwnerCountCore {
    static final long WINDOW_MS=120_000L;
    public static final String[] SLUGS={"arena","derbi","fspeed","resetnight","empires","apex","ftv","testpro"};
    private static boolean timestamp(Object value,long min,long max) {
        return (value instanceof Long || value instanceof Integer) && ((Number)value).longValue()>=min && ((Number)value).longValue()<=max;
    }
    public static Long current(Map<String,?> presence,long serverMillis) {
        if (presence==null || serverMillis<=0) return null;
        long result=0;
        for (Object sessions:presence.values()) {
            if (!(sessions instanceof Map)) return null;
            boolean any=false;
            for (Object time:((Map<?,?>)sessions).values()) {
                if (!(time instanceof Long || time instanceof Integer)) return null;
                any |= timestamp(time,serverMillis-WINDOW_MS,serverMillis);
            }
            if(any)result++;
        }
        return result;
    }
    public static Long recentPlay(Map<String,?> lastSeen,long serverMillis) {
        if(retained(lastSeen,serverMillis)==null)return null;
        long count=0;for(Object v:lastSeen.values())if(timestamp(v,serverMillis-WINDOW_MS,serverMillis))count++;
        return count;
    }
    public static Long retainedPlay(Map<String,?> lastSeen,long serverMillis) {
        if(retained(lastSeen,serverMillis)==null)return null;
        long count=0;for(Object v:lastSeen.values())if(timestamp(v,serverMillis-604800000L,serverMillis))count++;
        // No measured retained history must not be presented as all users = zero.
        return count==0?null:count;
    }
    /** Retained, opted-in pseudonymous installations only; not lifetime Play acquisitions. */
    public static Long retained(Map<String,?> lastSeen,long serverMillis) {
        if(lastSeen==null || lastSeen.isEmpty() || serverMillis<=0) return null;
        long count=0;
        for(Object v:lastSeen.values()){
            if(!timestamp(v,1,serverMillis)) return null;
            count++;
        }
        return count;
    }
    /** Newest accepted server timestamp for one app; null when there is none. */
    public static Long latest(Map<String,?> lastSeen,long serverMillis) {
        if(lastSeen==null || serverMillis<=0) return null;
        long best=0;
        for(Object v:lastSeen.values()) if(timestamp(v,1,serverMillis+60_000L)) best=Math.max(best,((Number)v).longValue());
        return best==0?null:best;
    }
    /** Each open is one record: opens/{app}/{uid}/{openId}=server time. Counts opens in [min,max]. */
    public static Long opens(Map<String,?> opens,long min,long max) {
        if(opens==null) return 0L;
        long n=0;
        for(Object perInstall:opens.values()){
            if(!(perInstall instanceof Map)) return null;
            for(Object t:((Map<?,?>)perInstall).values()){
                if(!(t instanceof Long || t instanceof Integer)) return null;
                if(timestamp(t,min,max)) n++;
            }
        }
        return n;
    }
    public static long istanbulMidnight(long serverMillis){
        return Instant.ofEpochMilli(serverMillis).atZone(ZoneId.of("Europe/Istanbul")).toLocalDate().atStartOfDay(ZoneId.of("Europe/Istanbul")).toInstant().toEpochMilli();
    }
    public static Long today(Map<String,?> lastSeen,long serverMillis) {
        if(lastSeen==null || serverMillis<=0) return null;
        long midnight=Instant.ofEpochMilli(serverMillis).atZone(ZoneId.of("Europe/Istanbul")).toLocalDate().atStartOfDay(ZoneId.of("Europe/Istanbul")).toInstant().toEpochMilli();
        long result=0;
        for(Object time:lastSeen.values()){
            if (!(time instanceof Long || time instanceof Integer)) return null;
            if(timestamp(time,midnight,serverMillis))result++;
        }
        return result;
    }
}
