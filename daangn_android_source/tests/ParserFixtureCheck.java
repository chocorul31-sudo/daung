package kr.blueping.localmarket;
/** Run with actual Jsoup and Android-compatible org.json; not a live website test. */
public class ParserFixtureCheck {
 static void check(boolean b,String name){if(!b)throw new AssertionError(name);System.out.println("PASS: "+name);}
 public static void main(String[] args)throws Exception{
  String ld="<script type='application/ld+json'>{\"@type\":\"ItemList\",\"itemListElement\":[{\"item\":{\"@type\":\"Product\",\"name\":\"아이폰 16\",\"url\":\"/kr/buy-sell/a/\",\"offers\":{\"price\":\"760,000\",\"availability\":\"https://schema.org/InStock\"}}}]}</script>";
  String cards="<main><a href='/kr/buy-sell/a/?q=1'><h2>아이폰 16</h2><span>760,000원</span><span>강화읍</span><span>·</span></a><a href='/kr/buy-sell/b/'><h2>아이폰 16 프로</h2><span>900,000원</span><span>강화읍</span><span>·</span><span>판매중</span></a><a href='/kr/buy-sell/b/?q=2'><h2>아이폰 16 프로</h2><span>900,000원</span></a><a href='/kr/buy-sell/' >홈</a></main>";
  SearchEngine.Parsed p=SearchEngine.parse(ld+cards);check(p.items.size()==2,"JSON and HTML fallback, dedup");
  check(p.items.get(SearchEngine.article("/kr/buy-sell/a/")).price==760000,"comma numeric price");
  check(p.items.get(SearchEngine.article("/kr/buy-sell/b/")).region.equals("강화읍"),"visible card location");
  check(SearchEngine.parse("<main><p>검색 결과가 없어요</p></main>").items.isEmpty(),"explicit zero result is success");
  try{SearchEngine.parse("<main><p>잠시 기다려 주세요</p></main>");throw new AssertionError("unrecognized page accepted");}catch(SearchEngine.Unknown ok){System.out.println("PASS: unrecognized HTML remains failure");}
 }
}
