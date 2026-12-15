package kr.blueping.localmarket;
import java.text.*;
import java.util.*;
final class ListingTime {
 static long parse(String value){if(value==null||!value.matches("[0-9]{4}-[0-9]{2}-[0-9]{2}T[0-9]{2}:[0-9]{2}:[0-9]{2}(?:\\.[0-9]{1,9})?(?:Z|[+-][0-9]{2}:[0-9]{2})"))return 0;String v=value.replaceFirst("(\\.[0-9]{3})[0-9]+", "$1");java.util.regex.Matcher frac=java.util.regex.Pattern.compile("\\.([0-9]{1,3})(?=Z|[+-])").matcher(v);if(frac.find()){String digits=(frac.group(1)+"000").substring(0,3);v=v.substring(0,frac.start())+"."+digits+v.substring(frac.end());}v=v.replaceFirst("Z$","+0000").replaceFirst("([+-][0-9]{2}):([0-9]{2})$","$1$2");String pattern=v.contains(".")?"yyyy-MM-dd'T'HH:mm:ss.SSSZ":"yyyy-MM-dd'T'HH:mm:ssZ";SimpleDateFormat f=new SimpleDateFormat(pattern,Locale.ROOT);f.setLenient(false);try{Date d=f.parse(v);return d==null?0:d.getTime();}catch(ParseException e){return 0;}}
 static String age(long time,long now){if(time<=0)return "등록 시간 미확인";long m=Math.max(0,now-time)/60000;if(m<1)return "방금 전";if(m<60)return m+"분 전";if(m<1440)return m/60+"시간 전";return m/1440+"일 전";}
 static String exact(long time){if(time<=0)return "미확인";SimpleDateFormat f=new SimpleDateFormat("yyyy.MM.dd HH:mm",Locale.KOREA);f.setTimeZone(TimeZone.getTimeZone("Asia/Seoul"));return f.format(new Date(time));}
 static int newest(long a,long b){return Long.compare(b,a);}
}
