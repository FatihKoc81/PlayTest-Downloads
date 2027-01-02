package com.fatihkoc.playpanel.owner;
import java.util.*;
public final class CountSelfTest {
    static long WINDOW(){return OwnerCountCore.WINDOW_MS;}
    static void check(boolean x){if(!x)throw new AssertionError();}
    public static void main(String[] args){
       long now=java.time.Instant.parse("2026-12-30T15:00:00Z").toEpochMilli();
       check(OwnerCountCore.retained(null,now)==null);
       check(OwnerCountCore.retained(Collections.emptyMap(),now)==null);
       Map<String,Long> l=Map.of("a",now-1000,"b",now-86400000);
       check(OwnerCountCore.retained(l,now)==2L);
       check(OwnerCountCore.today(l,now)==1L);
       check(OwnerCountCore.current(Map.of("a",Map.of("x",now-1200,"y",now-1000),"b",Map.of("x",now-120001)),now)==1L);
       check(OwnerCountCore.current(Collections.emptyMap(),now)==0L);
       check(OwnerCountCore.retained(Map.of("a",now+1),now)==null);
       check(OwnerCountCore.recentPlay(l,now)==1L);
       check(OwnerCountCore.recentPlay(null,now)==null);
       check(OwnerCountCore.retainedPlay(Map.of("a",now-604800001L),now)==null);
       check(OwnerCountCore.retainedPlay(Map.of("a",now-604800001L,"b",now-1000),now)==1L);
       check(OwnerCountCore.retainedPlay(Map.of("a",now+1),now)==null);
       check(OwnerCountCore.latest(l,now)==now-1000);
       check(OwnerCountCore.latest(null,now)==null);
       check(OwnerCountCore.latest(Map.of("a",now+3_600_000L),now)==null);
       Map<String,Object> o=Map.of("a",Map.of("k1",now-1000,"k2",now-30_000,"k3",now-86400000L),"b",Map.of("k4",now-10_000));
       check(OwnerCountCore.opens(o,now-WINDOW(),now)==3L);
       check(OwnerCountCore.opens(o,now-604800000L,now)==4L);
       check(OwnerCountCore.opens(null,0,now)==0L);
       check(OwnerCountCore.opens(Map.of("a",5L),0,now)==null);
       System.out.println("QA count logic passed: no data null, distinct connections deduped, TSİ today, retained totals");
    }
}
