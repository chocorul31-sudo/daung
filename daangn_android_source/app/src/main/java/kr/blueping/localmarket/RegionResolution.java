package kr.blueping.localmarket;
import java.util.concurrent.ConcurrentHashMap;
/** One successful or inconclusive region resolution per app session; no lock across regions. */
final class RegionResolution {
 interface Lookup {String resolve() throws Exception;}
 static final class Hit {final String slug;final boolean reused;Hit(String slug,boolean reused){this.slug=slug;this.reused=reused;}}
 private static final class Entry {boolean done;String slug;}
 private final ConcurrentHashMap<String,Entry> entries=new ConcurrentHashMap<>();
 Hit get(String code,Lookup lookup)throws Exception{
  Entry candidate=new Entry();Entry existing=entries.putIfAbsent(code,candidate);Entry e=existing==null?candidate:existing;
  synchronized(e){if(e.done)return new Hit(e.slug,true);String value=lookup.resolve();e.slug=value;e.done=true;return new Hit(value,false);}
 }
}
