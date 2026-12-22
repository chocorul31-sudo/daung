package kr.blueping.localmarket;
import java.net.URI;
public class SearchRouteCheck {
 static void check(boolean b,String name){if(!b)throw new AssertionError(name);System.out.println("PASS: "+name);}
 public static void main(String[] args)throws Exception{
  String base="https://www.daangn.com/kr/search/buy-sell/";
  String term="아이폰 16", q=SearchEngine.enc(term),g=SearchEngine.enc("강화읍 "+term);
  check(SearchEngine.validBase(URI.create(base+"?q="+g),"강화읍 "+term),"reported Ganghwa direct URL");
  check(SearchEngine.validBase(URI.create(base.substring(0,base.length()-1)+"?search="+q),term),"trailing slash and search alias");
  check(!SearchEngine.validBase(URI.create(base+"?q="+q+"&in=123"),term),"base cannot accept regional parameter");
  check(!SearchEngine.validBase(URI.create(base+"?q="+q+"&q="+q),term),"duplicate query rejected");
  check(SearchEngine.validRegion(new SearchEngine.Response("",URI.create(base+"?q="+g)),term,"강화읍-123","인천광역시 강화군 강화읍"),"expected regional redirect");
  check(!SearchEngine.validRegion(new SearchEngine.Response("",URI.create(base+"?q="+q)),term,"강화읍-123","인천광역시 강화군 강화읍"),"lost region not accepted");
  check(!SearchEngine.validRegion(new SearchEngine.Response("",URI.create(base+"?q="+SearchEngine.enc("다른동 "+term))),term,"강화읍-123","인천광역시 강화군 강화읍"),"wrong region not accepted");
  check(SearchEngine.norm("인천 강화군 강화읍").equals(SearchEngine.norm("인천광역시 강화군 강화읍")),"region name alias");
  check(SearchEngine.matches("아이폰 １６ 프로",term),"title AND with fullwidth numbers");
  check(!SearchEngine.matches("아이폰 15",term),"title AND still enforced");
  check(SearchEngine.price("760,000원")==760000,"display price");
  check(SearchEngine.price("무료 나눔")==0,"free listing price");
  check(Double.isNaN(SearchEngine.price("가격 미정")),"unknown price not fabricated");
  check(SearchEngine.article("/kr/buy-sell/abc/?q=123").equals("https://www.daangn.com/kr/buy-sell/abc/"),"dedup canonical listing URL");
 }
}
