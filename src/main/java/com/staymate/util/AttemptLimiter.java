package com.staymate.util;

import java.util.HashMap;

// Process-local limits for a single Tomcat instance.
public final class AttemptLimiter {
    private record Window(long until, int count) {}
    private final HashMap<String,Window> counters = new HashMap<>();

    public synchronized boolean allow(String key,int max,long now) {
        Window old = counters.get(key);
        if (old==null || old.until()<=now) {
            if (counters.size()>=10000) {
                counters.values().removeIf(w -> w.until()<=now);
                if (counters.size()>=10000) return false;
            }
            old = new Window(now+600_000,0);
        }
        if (old.count()>=max) return false;
        counters.put(key,new Window(old.until(),old.count()+1));
        return true;
    }
}
