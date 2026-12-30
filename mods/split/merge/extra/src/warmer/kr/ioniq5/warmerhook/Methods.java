/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package kr.ioniq5.warmerhook;

import java.lang.reflect.Method;
import java.util.concurrent.ConcurrentHashMap;

/** The stock methods, looked up once: every press and every look at the car's state calls some twenty of them. */
final class Methods {
    private static final ConcurrentHashMap<Class<?>,ConcurrentHashMap<String,Method>> known=new ConcurrentHashMap<Class<?>,ConcurrentHashMap<String,Method>>();
    static Method of(Class<?> type,String name,Class<?>... arguments)throws NoSuchMethodException{
        ConcurrentHashMap<String,Method> all=known.get(type);
        if(all==null){known.putIfAbsent(type,new ConcurrentHashMap<String,Method>());all=known.get(type);}
        String key=arguments.length==0?name:name+java.util.Arrays.toString(arguments);
        Method found=all.get(key);
        if(found==null){found=type.getMethod(name,arguments);all.put(key,found);}
        return found;
    }
    private Methods(){}
}
