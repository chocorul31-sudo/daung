package kr.blueping.localmarket;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.net.URI;
public class FinalPolicyCheck {
 static void check(boolean ok,String name){if(!ok)throw new AssertionError(name);System.out.println("PASS: "+name);}
 public static void main(String[] args)throws Exception{
  check(ResultVisibility.show(false,false,true),"all mode keeps base direct-buy");
  check(ResultVisibility.show(false,true,true),"all mode keeps extra direct-buy");
  check(!ResultVisibility.show(true,true,true),"extra-only hides direct-buy");
  check(ResultVisibility.show(true,true,false),"extra-only keeps normal extra");
  check(!ResultVisibility.show(true,false,false),"extra-only hides base");
  check(ResultVisibility.priceOrder(Double.NaN,200,true)>0&&ResultVisibility.priceOrder(Double.NaN,200,false)>0,"unknown prices always last");
  check(SearchEngine.directLabel("바로 구매 가능")&&!SearchEngine.directLabel("아이폰 바로구매 문의"),"explicit direct-buy label only");
  RegionResolution r=new RegionResolution();AtomicInteger calls=new AtomicInteger();ExecutorService e=Executors.newFixedThreadPool(4);
  java.util.ArrayList<Future<String>> jobs=new java.util.ArrayList<>();
  for(int i=0;i<16;i++)jobs.add(e.submit(()->r.get("same",()->{calls.incrementAndGet();Thread.sleep(30);return "강화읍-1";}).slug));
  for(Future<String> f:jobs)if(!"강화읍-1".equals(f.get()))throw new AssertionError("slug");e.shutdown();check(calls.get()==1,"concurrent first region lookup exactly once");
  check(r.get("missing",()->{calls.incrementAndGet();return null;}).slug==null,"inconclusive region resolved");
  check(r.get("missing",()->{calls.incrementAndGet();return "wrong";}).slug==null&&calls.get()==2,"inconclusive lookup cached for session");
  try{r.get("failed",()->{throw new java.io.IOException("timeout");});throw new AssertionError();}catch(java.io.IOException expected){}
  check("ok".equals(r.get("failed",()->"ok").slug),"transient failure retry on next search");
  URI base=URI.create("https://www.daangn.com/kr/search/buy-sell/?q=iphone&in=abc&only_on_sale=true");
  check(SearchEngine.sameSearch(base,URI.create(base+"&page=2")),"explicit same-scope next page");
  check(!SearchEngine.sameSearch(base,URI.create("https://www.daangn.com/kr/search/buy-sell/?q=iphone&in=xyz&only_on_sale=true&page=2")),"reject other region pagination");
  check(!SearchEngine.sameSearch(base,URI.create("https://www.daangn.com/kr/search/buy-sell/?q=iphone&in=abc&page=2")),"reject changed sale filter");
  SearchEngine.Parsed aggregate=new SearchEngine.Parsed(),page=new SearchEngine.Parsed();
  SearchEngine.Item x=new SearchEngine.Item();x.url="https://www.daangn.com/kr/buy-sell/a/";x.title="아이폰 16";x.image="";page.items.put(x.url,x);page.raw=1;
  SearchEngine.mergePage(aggregate,page);check(aggregate.items.size()==1&&Double.isNaN(aggregate.items.get(x.url).price),"unknown price item retained");
  x.price=700000;x.directBuy=true;SearchEngine.mergePage(aggregate,page);
  check(aggregate.items.size()==1&&aggregate.items.get(x.url).directBuy&&aggregate.items.get(x.url).price==700000,"duplicate enriches direct-buy and price");
 }
}
