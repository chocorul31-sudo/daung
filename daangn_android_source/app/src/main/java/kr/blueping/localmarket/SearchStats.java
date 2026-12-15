package kr.blueping.localmarket;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.*;
final class SearchStats {
 static final class Region {final String name;long headerMs,bodyMs,waitMs,netMs,lookupMs,searchMs,parseMs,totalMs;int requests,redirects;boolean regionHit,resultHit,failed,timeout;Region(String n){name=n;}}
 final AtomicInteger jobs=new AtomicInteger(),http=new AtomicInteger(),peak=new AtomicInteger(),waiting=new AtomicInteger();final ConcurrentLinkedQueue<Region> regions=new ConcurrentLinkedQueue<>();
 void enter(){int n=http.incrementAndGet();peak.accumulateAndGet(n,Math::max);}void leave(){http.decrementAndGet();}
 void reset(){regions.clear();jobs.set(0);http.set(0);peak.set(0);waiting.set(0);}
 String report(long wall,long first){long header=0,body=0,wait=0,net=0,parse=0,lookup=0,search=0,sum=0;int n=0,req=0,red=0,rh=0,ch=0,fail=0,to=0;Region slow=null;for(Region r:regions){n++;header+=r.headerMs;body+=r.bodyMs;wait+=r.waitMs;net+=r.netMs;parse+=r.parseMs;lookup+=r.lookupMs;search+=r.searchMs;sum+=r.totalMs;req+=r.requests;red+=r.redirects;if(r.regionHit)rh++;if(r.resultHit)ch++;if(r.failed)fail++;if(r.timeout)to++;if(slow==null||r.totalMs>slow.totalMs)slow=r;}
 String bottleneck=wait>=net&&wait>=parse?"요청 간격 대기":net>=parse?"HTTP 응답/연결":"HTML 분석";return "전체 "+wall+"ms · 첫 표시 "+(first<0?"없음":first+"ms")+"\n최대 실제 HTTP 진행 "+peak.get()+" · 요청 "+req+" · 리디렉션 "+red+"\n지역 캐시 "+rh+"/"+(n-ch)+" · 결과 캐시 "+ch+"/"+n+"\n평균 지역 "+(n==0?0:sum/n)+"ms · 실패 "+fail+" · 시간 초과 "+to+"\n누적 대기 "+wait+"ms / HTTP "+net+"ms / 분석 "+parse+"ms\n응답 헤더 대기 "+header+"ms / 본문 수신 "+body+"ms\n지역 조회 단계 "+lookup+"ms / 매물 단계 "+search+"ms (대기 포함)\n주 병목: "+(req==0?"네트워크 요청 없음":bottleneck)+"\n가장 느린 지역: "+(slow==null?"없음":slow.name+" "+slow.totalMs+"ms")+"\n※ 누적 시간은 병렬 작업의 합으로 실제 경과 시간과 다릅니다.";}
 String details(){StringBuilder b=new StringBuilder();for(Region r:regions)b.append(r.name).append(" · 전체 ").append(r.totalMs).append("ms · 조회 ").append(r.lookupMs).append(" · 매물 ").append(r.searchMs).append(" · 대기 ").append(r.waitMs).append(" · HTTP ").append(r.netMs).append(" · 헤더 ").append(r.headerMs).append(" · 본문 ").append(r.bodyMs).append(" · 분석 ").append(r.parseMs).append(" · 요청 ").append(r.requests).append(" · 리디렉션 ").append(r.redirects).append(r.resultHit?" · 결과 캐시":"").append(r.regionHit?" · 지역 캐시":"").append(r.failed?" · 실패":"").append('\n');return b.toString();}
}
