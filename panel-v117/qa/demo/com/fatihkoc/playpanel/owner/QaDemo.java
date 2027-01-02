package com.fatihkoc.playpanel.owner;
import java.util.*;
/** Only compiled into the qademo build for the emulator screenshot. Never in release. */
public final class QaDemo {
    public static Map<String,ProductionOwnerAdapter.Counts> counts(){
        long now=System.currentTimeMillis();Map<String,ProductionOwnerAdapter.Counts> m=new LinkedHashMap<>();
        m.put("arena",new ProductionOwnerAdapter.Counts(1L,1L,1L,now-40_000L,1L,5L,9L,now));
        m.put("resetnight",new ProductionOwnerAdapter.Counts(0L,1L,1L,now-2*3600_000L,0L,2L,2L,now));
        m.put("ftv",new ProductionOwnerAdapter.Counts(0L,1L,1L,now-2*3600_000L-30_000L,0L,1L,3L,now));
        m.put("apex",new ProductionOwnerAdapter.Counts(0L,0L,1L,now-26*3600_000L,0L,0L,1L,now));
        for(String s:OwnerCountCore.SLUGS)if(!m.containsKey(s))m.put(s,new ProductionOwnerAdapter.Counts(null,null,null,null,now));
        return m;
    }
}
