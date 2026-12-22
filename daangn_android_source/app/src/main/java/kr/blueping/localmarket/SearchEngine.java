package kr.blueping.localmarket;

import org.json.*;
import org.jsoup.Jsoup;
import org.jsoup.nodes.*;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.regex.Pattern;

final class SearchEngine {
 static final String BASE="https://www.daangn.com";
 static final class Item {
  String title,url,image,description="",region="소재지 미표시"; double price=Double.NaN; boolean available,directBuy; long createdAt=0, displayedAt=0;
 }
 static final class Parsed { final LinkedHashMap<String,Item> items=new LinkedHashMap<>(); int raw,invalid; boolean keywordRoute; String partial; }
 static final class Restricted extends IOException { Restricted(String s){super(s);} }
 static final class Unknown extends IOException { Unknown(String s){super(s);} }
 private final RequestPace pace=new RequestPace(100);
 final SearchStats metrics=new SearchStats();
 private final ThreadLocal<SearchStats.Region> current=new ThreadLocal<>();
 private final ThreadLocal<Stage> activeStage=new ThreadLocal<>();
 private void phase(String text){Stage s=activeStage.get();if(s!=null)s.report(text);}
 private android.content.SharedPreferences regionPrefs;
 private static final RegionResolution regionResolution=new RegionResolution();
 void init(android.content.Context c){regionPrefs=c.getSharedPreferences("region_ids_v1",0);}
 static String enc(String s) throws UnsupportedEncodingException {return URLEncoder.encode(s,"UTF-8").replace("+","%20");}
 static String read(InputStream in)throws IOException {return read(in,null);}
 static String read(InputStream in,AtomicBoolean stop)throws IOException { ByteArrayOutputStream b=new ByteArrayOutputStream(); byte[] buf=new byte[8192]; int n; while((n=in.read(buf))!=-1){if(Thread.currentThread().isInterrupted()||(stop!=null&&stop.get()))throw new InterruptedIOException("중지");if(b.size()+n>12000000)throw new IOException("응답 크기 초과");b.write(buf,0,n);}return new String(b.toByteArray(),StandardCharsets.UTF_8); }
 static boolean matches(String title,String query){String q=clean(java.text.Normalizer.normalize(query,java.text.Normalizer.Form.NFKC)).toLowerCase(Locale.ROOT);if(q.isEmpty())return false;String t=java.text.Normalizer.normalize(title,java.text.Normalizer.Form.NFKC).toLowerCase(Locale.ROOT);for(String k:q.split("[\\s\\p{Z}]+"))if(!t.contains(k))return false;return true;}
 static String article(String raw){try{URI u=URI.create(raw.startsWith("/kr/")?BASE+raw:raw);if(!"https".equals(u.getScheme())||!("www.daangn.com".equalsIgnoreCase(u.getHost())||"daangn.com".equalsIgnoreCase(u.getHost()))||u.getUserInfo()!=null||u.getPort()!=-1)return null;String p=u.getPath();if(p==null||!p.matches("/kr/buy-sell/[^/\\s\\\\]+/?"))return null;String slug=p.substring(13).replaceFirst("/$","");if(slug.equals(".")||slug.equals(".."))return null;return BASE+"/kr/buy-sell/"+enc(slug)+"/";}catch(Exception e){return null;}}
 static String image(Object o){if(o instanceof JSONArray)o=((JSONArray)o).opt(0);if(o instanceof JSONObject)o=((JSONObject)o).opt("url");if(!(o instanceof String))return "";try{URI u=URI.create((String)o);return "https".equals(u.getScheme())&&u.getHost()!=null?(String)o:"";}catch(Exception e){return "";}}
 static String clean(String v){return v==null?"":v.replaceAll("[\\s\\p{Z}]+"," ").trim();}
 static String first(String... values){for(String v:values)if(v!=null&&!clean(v).isEmpty())return clean(v);return "";}
 static String scalar(Object v){return v instanceof String||v instanceof Number?String.valueOf(v):"";}
 static double price(Object v){String t=clean(scalar(v));if(t.equals("나눔")||t.equals("무료나눔")||t.equals("무료 나눔"))return 0;if(!t.matches("[0-9][0-9,]*(?:\\.[0-9]+)?(?: ?원)?"))return Double.NaN;try{return Double.parseDouble(t.replace(",","").replace("원","").trim());}catch(Exception e){return Double.NaN;}}
 static boolean inStock(String v){return v!=null&&v.matches("(?i)(?:https?://schema.org/)?InStock");}
 static void enrich(Item into,Item from){if(Double.isNaN(into.price)&&!Double.isNaN(from.price))into.price=from.price;if(into.image.isEmpty())into.image=from.image;if(into.description.isEmpty())into.description=from.description;if(into.region.equals("소재지 미표시"))into.region=from.region;if(into.createdAt==0)into.createdAt=from.createdAt;if(into.displayedAt==0)into.displayedAt=from.displayedAt;into.directBuy|=from.directBuy;}
 static Item copy(Item x){Item v=new Item();v.title=x.title;v.url=x.url;v.image=x.image;v.description=x.description;v.region=x.region;v.price=x.price;v.available=x.available;v.directBuy=x.directBuy;v.createdAt=x.createdAt;v.displayedAt=x.displayedAt;return v;}
 static void put(Parsed p,Item x){Item old=p.items.get(x.url);if(old==null)p.items.put(x.url,x);else enrich(old,x);}
 static boolean type(JSONObject x,String type){Object t=x.opt("@type");if(t instanceof JSONArray){JSONArray a=(JSONArray)t;for(int i=0;i<a.length();i++)if(type.equals(a.optString(i))||("https://schema.org/"+type).equals(a.optString(i)))return true;return false;}return type.equals(t)||("https://schema.org/"+type).equals(t)||("http://schema.org/"+type).equals(t);}
 static JSONObject offer(JSONObject x){JSONObject o=x.optJSONObject("offers");if(o==null&&x.optJSONArray("offers")!=null){JSONArray a=x.optJSONArray("offers");for(int i=0;i<a.length()&&o==null;i++)o=a.optJSONObject(i);}return o;}
 static void collect(Object obj,Parsed p)throws JSONException {
  if(obj instanceof JSONArray){JSONArray a=(JSONArray)obj;for(int i=0;i<a.length();i++)collect(a.opt(i),p);return;}
  if(!(obj instanceof JSONObject))return;JSONObject j=(JSONObject)obj;
  if(type(j,"ItemList")){JSONArray a=j.optJSONArray("itemListElement");if(a!=null)for(int i=0;i<a.length();i++){JSONObject entry=a.optJSONObject(i);if(entry==null)continue;JSONObject x=entry.optJSONObject("item");if(x==null)x=entry;readProduct(x,entry,p);}return;}
  if(type(j,"Product")){readProduct(j,j,p);return;}
  Iterator<String> keys=j.keys();while(keys.hasNext())collect(j.opt(keys.next()),p);
 }
 static void readProduct(JSONObject x,JSONObject entry,Parsed p){
  if(!type(x,"Product"))return;p.raw++;
  String url=article(first(x.optString("url"),entry.optString("url"),x.optString("@id")));
  JSONObject o=offer(x);double amount=o==null?Double.NaN:price(o.opt("price"));
  if(Double.isNaN(amount)&&o!=null&&o.optJSONObject("priceSpecification")!=null)amount=price(o.optJSONObject("priceSpecification").opt("price"));
  String title=first(x.optString("name"),x.optString("title"));
  if(url==null||title.isEmpty()){p.invalid++;return;}if(Double.isInfinite(amount)||amount<0)amount=Double.NaN;
  Item item=new Item();item.title=title;item.url=url;item.price=amount;item.image=image(x.opt("image"));item.description=x.optString("description","");item.createdAt=ListingTime.parse(x.optString("datePublished"));item.available=o!=null&&inStock(o.optString("availability"));item.directBuy=directJson(x);put(p,item);
 }
 static String cardRegion(ArrayList<String> parts){for(int i=0;i+2<parts.size();i++)if(!Double.isNaN(price(parts.get(i)))&&parts.get(i+1).matches("[가-힣0-9]+(?: [가-힣0-9]+)*(?:동|읍|면|리|가)")&&parts.get(i+2).equals("·"))return parts.get(i+1);return "";}
 static boolean directLabel(String text){return clean(text).matches("바로 ?구매(?: ?가능| ?하기| ?상품)?");}
 static boolean directJson(JSONObject j){return Boolean.TRUE.equals(j.opt("directBuy"))||Boolean.TRUE.equals(j.opt("isDirectBuy"))||Boolean.TRUE.equals(j.opt("isDirectBuyAvailable"))||directLabel(j.optString("purchaseType"));}
 static Set<String> cards(Document doc,Parsed p){
  Set<String> visible=new HashSet<>();
  for(Element a:doc.select("a[href*=/kr/buy-sell/]")){
   String url=article(a.attr("href"));if(url==null)continue;visible.add(url);Item item=p.items.get(url);
   ArrayList<String> parts=new ArrayList<>();boolean direct=false;
   for(Element n:a.getAllElements()){direct|=directLabel(n.attr("aria-label"))||directLabel(n.attr("title"));if(n.childrenSize()==0&&!n.tagName().matches("script|style")){String t=clean(n.text());if(!t.isEmpty())parts.add(t);}}
   boolean sold=false,sale=false;for(String t:parts){direct|=directLabel(t);sold|=t.equals("판매완료")||t.equals("거래완료")||t.equals("예약중")||t.equals("예약 중");sale|=t.equals("판매중")||t.equals("판매 중");}
   Element time=a.selectFirst("time[datetime]");
   double amount=Double.NaN;int priceAt=-1;
   for(int i=0;i<parts.size();i++){String t=parts.get(i);if(!t.endsWith("원")&&!t.matches("무료 ?나눔|나눔"))continue;double v=price(t);if(!Double.isNaN(v)&&!Double.isInfinite(v)){amount=v;priceAt=i;break;}}
   if(item==null){
    Element heading=a.selectFirst("h1,h2,h3,h4,[data-testid=article-title],[data-testid=product-title],[itemprop=name]");
    String title=heading==null?"":clean(heading.text());
    if(title.isEmpty()&&priceAt>0){for(int i=priceAt-1;i>=0;i--){String t=parts.get(i);if(!t.matches("판매 ?완료|거래 ?완료|예약 ?중|판매 ?중|끌올|광고")&&!directLabel(t)&&!t.equals("·")){title=t;break;}}}
    if(title.isEmpty()&&priceAt>=0){Element pic=a.selectFirst("img[alt]");if(pic!=null)title=clean(pic.attr("alt"));}
    if(title.isEmpty()||title.matches("상품 이미지|상품 사진|이미지|사진")||directLabel(title))continue;
    item=new Item();item.url=url;item.title=title;item.price=amount;item.image="";Element pic=a.selectFirst("img[src],img[data-src]");if(pic!=null){String source=first(pic.absUrl("src"),pic.absUrl("data-src"));item.image=image(source);}
    item.available=!sold&&(sale||direct);p.raw++;put(p,item);
   }
   if(Double.isNaN(item.price)&&!Double.isNaN(amount))item.price=amount;
   item.directBuy|=direct;if(sold)item.available=false;else if(sale)item.available=true;
   if(time!=null&&item.displayedAt==0)item.displayedAt=ListingTime.parse(time.attr("datetime"));
   String region=cardRegion(parts);if(!region.isEmpty()&&item.region.equals("소재지 미표시"))item.region=region;
  }return visible;
 }
 static void embeddedCards(Document doc,Parsed p,Set<String> visible){
  for(Element script:doc.select("script")){String data=script.data();if(!data.contains("buySellArticles"))continue;String prefix="window.__remixContext = ";int start=data.indexOf(prefix);if(start<0)continue;try{Object root=new JSONTokener(data.substring(start+prefix.length())).nextValue();embeddedNodes(root,p,visible);}catch(JSONException ignored){}}
 }
 static void embeddedNodes(Object o,Parsed p,Set<String> visible){
  if(o instanceof JSONArray){JSONArray a=(JSONArray)o;for(int i=0;i<a.length();i++)embeddedNodes(a.opt(i),p,visible);return;}if(!(o instanceof JSONObject))return;
  JSONObject j=(JSONObject)o;JSONArray rows=j.optJSONArray("buySellArticles");if(rows!=null)for(int i=0;i<rows.length();i++){
   JSONObject x=rows.optJSONObject(i);if(x==null)continue;String url=article(first(x.optString("href"),x.optString("url")));if(url==null)continue;
   Item old=p.items.get(url);if(old==null&&!visible.contains(url))continue;
   String title=first(x.optString("title"),x.optString("name"));double amount=price(x.opt("price"));if(Double.isInfinite(amount)||amount<0)amount=Double.NaN;
   if(old==null&&title.isEmpty())continue;
   Item v=new Item();v.url=url;v.title=title;v.price=amount;v.image=image(x.opt("image"));v.description=x.optString("description","");v.createdAt=ListingTime.parse(x.optString("createdAt"));v.available=inStock(x.optString("availability"));v.directBuy=directJson(x);
   if(old==null)p.raw++;put(p,v);
  }
  Iterator<String> keys=j.keys();while(keys.hasNext()){String k=keys.next();if(!k.equals("buySellArticles"))embeddedNodes(j.opt(k),p,visible);}
 }
 static boolean explicitEmpty(Document doc){
  for(Element e:doc.select("main h1,main h2,main h3,main p,[role=status]")){String t=clean(e.text());if(t.matches("(검색 결과가 없어요|검색 결과가 없습니다|검색 결과가 없네요|검색결과가 없어요|검색 결과 없음|해당 검색어의 검색 결과가 없어요)[.!]?"))return true;}return false;
 }
 static Parsed parse(String html)throws Exception{return parseDocument(Jsoup.parse(html,BASE),html.getBytes(StandardCharsets.UTF_8).length);}
 static Parsed parseDocument(Document doc,int bytes)throws Exception{
  Parsed p=new Parsed();int ld=0;for(Element node:doc.select("script[type=application/ld+json]")){ld++;try{collect(new JSONTokener(node.data()).nextValue(),p);}catch(JSONException ignored){}}
  Set<String> visible=cards(doc,p);int before=p.items.size();embeddedCards(doc,p,visible);if(p.items.size()>before)cards(doc,p);
  // An embedded record may recover a card whose visible label was incomplete.
  if(!visible.isEmpty()&&p.items.keySet().containsAll(visible)==false){int unresolved=0;for(String url:visible)if(!p.items.containsKey(url))unresolved++;p.partial="미분석 공개 매물 카드 "+unresolved+"개";}else if(p.invalid>0)p.partial="분석 제외 후보 "+p.invalid+"개";
  if(p.items.isEmpty()&&(!visible.isEmpty()||!explicitEmpty(doc)))throw new Unknown("원본 상품 미확인 · HTML "+bytes+"B · JSON-LD "+ld+" · "+doc.title());
  return p;
 }
 private void waitSlot(AtomicBoolean stop)throws Exception {long t=android.os.SystemClock.elapsedRealtime();metrics.waiting.incrementAndGet();try{pace.await(stop);}finally{metrics.waiting.decrementAndGet();SearchStats.Region r=current.get();if(r!=null)r.waitMs+=android.os.SystemClock.elapsedRealtime()-t;}}
 static final class Response {String body; URI uri; Response(String b,URI u){body=b;uri=u;}}
 Response fetch(String path,boolean html,AtomicBoolean stop)throws Exception {URI u=URI.create(BASE+path);CookieManager cookies=new CookieManager(null,CookiePolicy.ACCEPT_ORIGINAL_SERVER);for(int hop=0;hop<4;hop++){if(stop.get())throw new InterruptedIOException("중지");if(!"https".equals(u.getScheme())||!("www.daangn.com".equals(u.getHost())||"daangn.com".equals(u.getHost()))||u.getUserInfo()!=null||(u.getPort()!=-1&&u.getPort()!=443))throw new IOException("허용하지 않는 리디렉션");phase(html?"매물 요청 간격 대기":"지역 조회 요청 간격 대기");waitSlot(stop);if(stop.get()||Thread.currentThread().isInterrupted())throw new InterruptedIOException("중지");HttpURLConnection c=(HttpURLConnection)u.toURL().openConnection();long netStart=android.os.SystemClock.elapsedRealtime();SearchStats.Region metric=current.get();if(metric!=null){metric.requests++;metrics.enter();}try{c.setInstanceFollowRedirects(false);c.setConnectTimeout(8000);c.setReadTimeout(15000);c.setRequestProperty("User-Agent","CityCountySearch/1.1");c.setRequestProperty("Accept",html?"text/html,application/xhtml+xml":"application/json");for(Map.Entry<String,List<String>> h:cookies.get(u,Collections.emptyMap()).entrySet())for(String v:h.getValue())c.addRequestProperty(h.getKey(),v);phase(html?"매물 서버 응답 대기":"지역 서버 응답 대기");int status;try{status=c.getResponseCode();}finally{if(metric!=null)metric.headerMs+=android.os.SystemClock.elapsedRealtime()-netStart;}cookies.put(u,c.getHeaderFields());if(status==401||status==403||status==429){stop.set(true);throw new Restricted("당근 접근 제한 HTTP "+status);}if(status==301||status==302||status==303||status==307||status==308){if(metric!=null)metric.redirects++;String loc=c.getHeaderField("Location");if(loc==null)throw new IOException("리디렉션 누락");u=u.resolve(loc);continue;}if(status!=200)throw new IOException("HTTP "+status);phase(html?"매물 HTML 수신 중":"지역 데이터 수신 중");long bodyStart=android.os.SystemClock.elapsedRealtime();try(InputStream in=c.getInputStream()){return new Response(read(in,stop),u);}finally{if(metric!=null)metric.bodyMs+=android.os.SystemClock.elapsedRealtime()-bodyStart;}}finally{c.disconnect();if(metric!=null){metric.netMs+=android.os.SystemClock.elapsedRealtime()-netStart;metrics.leave();}}}throw new IOException("리디렉션 횟수 초과");}
 String diagnose(String q,AtomicBoolean stop)throws Exception {long begin=android.os.SystemClock.elapsedRealtime();URI u=URI.create(BASE+"/kr/search/buy-sell/?q="+enc(q));waitSlot(stop);if(stop.get())throw new InterruptedIOException("중지");HttpURLConnection c=(HttpURLConnection)u.toURL().openConnection();try{c.setInstanceFollowRedirects(false);c.setConnectTimeout(12000);c.setReadTimeout(25000);c.setRequestProperty("User-Agent","CityCountySearch/1.1");c.setRequestProperty("Accept","text/html,application/xhtml+xml");int status=c.getResponseCode();String prefix="검색어: "+q+"\nHTTP: "+status+"\n응답 형식: "+c.getContentType();if(status!=200)return prefix+"\n추가 요청 없음 · "+(status==401||status==403||status==429?"접근 제한 응답":"정상 검색 응답 아님");String html;try(InputStream in=c.getInputStream()){html=read(in);}byte[] bytes=html.getBytes(StandardCharsets.UTF_8);byte[] digest=java.security.MessageDigest.getInstance("SHA-256").digest(bytes);StringBuilder hash=new StringBuilder();for(byte b:digest)hash.append(String.format(Locale.ROOT,"%02x",b&255));Document doc=Jsoup.parse(html,BASE);String detail;try{Parsed p=parse(html);int matches=0;for(Item item:p.items.values())if(matches(item.title,q))matches++;detail="원본 매물: "+p.raw+"\n유효 고유 매물: "+p.items.size()+"\n제목 AND 일치: "+matches;}catch(Unknown e){detail="상품 데이터 미확인 · IP 차단 확정 불가";}return prefix+"\nHTML UTF-8 크기: "+bytes.length+"B\n페이지 제목: "+doc.title()+"\nJSON-LD: "+doc.select("script[type=application/ld+json]").size()+"\n"+detail+"\nSHA-256: "+hash+"\n소요: "+(android.os.SystemClock.elapsedRealtime()-begin)+"ms";}finally{c.disconnect();}}
 static String norm(String s){
  String n=clean(s).replaceAll("\\s+","");
  String[][] aliases={{"서울특별시","서울"},{"서울시","서울"},{"인천광역시","인천"},{"인천시","인천"},{"부산광역시","부산"},{"대구광역시","대구"},{"광주광역시","광주"},{"대전광역시","대전"},{"울산광역시","울산"},{"세종특별자치시","세종"},{"강원특별자치도","강원"},{"강원도","강원"},{"전북특별자치도","전북"},{"전라북도","전북"},{"전라남도","전남"},{"충청북도","충북"},{"충청남도","충남"},{"경상북도","경북"},{"경상남도","경남"},{"경기도","경기"},{"제주특별자치도","제주"},{"제주도","제주"}};
  for(String[] pair:aliases)if(n.startsWith(pair[0]))return pair[1]+n.substring(pair[0].length());return n;
 }
 static void ids(Object o,String name,Set<String> out){
  if(o instanceof JSONArray){JSONArray a=(JSONArray)o;for(int i=0;i<a.length();i++)ids(a.opt(i),name,out);return;}
  if(!(o instanceof JSONObject))return;JSONObject j=(JSONObject)o;
  String id=j.optString("name3Id",j.optString("id"));String full=j.optString("name1")+" "+j.optString("name2")+" "+j.optString("name3");
  if(id.matches("[0-9]+")&&(norm(full).equals(norm(name))||norm(j.optString("name")).equals(norm(name))||norm(j.optString("fullName")).equals(norm(name))))out.add(id);
  Iterator<String> keys=j.keys();while(keys.hasNext())ids(j.opt(keys.next()),name,out);
 }
 interface Stage { void report(String message); }
 interface PageResult {void accept(Parsed p);}
 // Follow only public, explicitly supplied same-search pagination URLs.
 String searchBase(String q,AtomicBoolean stop,Stage stage,PageResult result)throws Exception {
  SearchStats.Region m=new SearchStats.Region("기본매물");current.set(m);activeStage.set(stage);long begin=android.os.SystemClock.elapsedRealtime();metrics.jobs.incrementAndGet();
  try{String path="/kr/search/buy-sell/?q="+enc(q);Set<String> visited=new HashSet<>();int page=0;String partial=null;
   while(!stop.get()){
    if(!visited.add(path))return "다음 페이지 반복";
    stage.report("기본매물 "+(++page)+"페이지 요청");Response res=fetch(path,true,stop);
    if(!validBase(res.uri,q))throw new Unknown("기본 검색 주소 확인 실패");
    long t=android.os.SystemClock.elapsedRealtime();Parsed parsed;Document doc;try{doc=Jsoup.parse(res.body,res.uri.toString());parsed=parseDocument(doc,res.body.getBytes(StandardCharsets.UTF_8).length);}finally{m.parseMs+=android.os.SystemClock.elapsedRealtime()-t;}
    result.accept(parsed);if(parsed.partial!=null){partial=parsed.partial;stage.report("기본매물 · "+partial);}stage.report("기본매물 "+page+"페이지 수신");
    URI next=nextPage(doc,res.uri);
    if(next==null)return hasMore(doc)?"더보기 버튼의 공개 페이지 주소 미확인":partial;
    path=next.getRawPath()+"?"+next.getRawQuery();
   }return "검색 중지";
  }catch(Exception e){m.failed=true;m.timeout=e instanceof java.net.SocketTimeoutException;throw e;}finally{m.totalMs=android.os.SystemClock.elapsedRealtime()-begin;metrics.regions.add(m);metrics.jobs.decrementAndGet();current.remove();activeStage.remove();}
 }
 static boolean searchPath(URI u){String p=u.getPath();return "https".equals(u.getScheme())&&Arrays.asList("www.daangn.com","daangn.com").contains(u.getHost())&&u.getUserInfo()==null&&(u.getPort()==-1||u.getPort()==443)&&("/kr/search/buy-sell/".equals(p)||"/kr/search/buy-sell".equals(p));}
 static Map<String,String> queryParams(URI u)throws UnsupportedEncodingException{Map<String,String> params=new HashMap<>();if(u.getRawQuery()!=null)for(String part:u.getRawQuery().split("&")){String[] kv=part.split("=",2);if(kv.length==2){String k=URLDecoder.decode(kv[0],"UTF-8");if(params.containsKey(k))throw new IllegalArgumentException("중복 검색 변수");params.put(k,URLDecoder.decode(kv[1],"UTF-8"));}}return params;}
 static String actualQuery(Map<String,String> params){String q=params.get("q"),s=params.get("search");if(q!=null&&s!=null&&!clean(q).equals(clean(s)))return null;return q==null?s:q;}
 static boolean validBase(URI u,String q){try{if(!searchPath(u))return false;Map<String,String> p=queryParams(u);return !p.containsKey("in")&&!p.containsKey("region")&&clean(q).equals(clean(actualQuery(p)));}catch(Exception e){return false;}}
 static String finalQuery(Response res,String q)throws UnsupportedEncodingException {if(!searchPath(res.uri))return null;String actual=clean(actualQuery(queryParams(res.uri))),term=clean(q);return actual.equals(term)||actual.endsWith(" "+term)?actual:null;}
 static boolean validRegion(Response res,String q,String slug,String name)throws UnsupportedEncodingException{
  String actual=finalQuery(res,q);if(actual==null)return false;Map<String,String> params=queryParams(res.uri);String in=params.get("in");if(in!=null&&!in.equals(slug))return false;
  if(actual.equals(clean(q)))return slug!=null&&slug.equals(in);
  String prefix=actual.substring(0,actual.length()-clean(q).length()).trim();String leaf=name.substring(name.lastIndexOf(' ')+1);
  String n=norm(name),p=norm(prefix);return p.equals(norm(leaf))||p.equals(n)||(!p.isEmpty()&&n.endsWith(p)&&p.endsWith(norm(leaf)));
 }
 // Only explicit public links for the exact same query and geographic/sale scope.
 static boolean sameSearch(URI from,URI to){try{if(!searchPath(from)||!searchPath(to))return false;Map<String,String> a=queryParams(from),b=queryParams(to);String q=actualQuery(a);if(q==null||!clean(q).equals(clean(actualQuery(b))))return false;for(String k:Arrays.asList("in","region","only_on_sale"))if(!Objects.equals(a.get(k),b.get(k)))return false;return true;}catch(Exception e){return false;}}
 static URI nextPage(Document doc,URI current){
  for(Element a:doc.select("a[href], link[rel=next][href]")){String label=first(a.text(),a.attr("aria-label"));boolean next=Arrays.asList(a.attr("rel").split("\\s+")).contains("next")||label.matches("다음|다음 페이지|더보기|더 보기|다음으로");if(!next)continue;try{URI u=current.resolve(a.attr("href"));if(!u.equals(current)&&sameSearch(current,u))return u;}catch(Exception ignored){}}
  return null;
 }
 static boolean hasMore(Document doc){for(Element a:doc.select("button,a[href],link[rel=next]")){String label=first(a.text(),a.attr("aria-label"));if(!a.hasAttr("aria-haspopup")&&!a.hasAttr("disabled")&&!a.attr("aria-disabled").equals("true")&&(label.matches("더보기|더 보기|다음|다음 페이지|다음으로")||Arrays.asList(a.attr("rel").split("\\s+")).contains("next")))return true;}return false;}
 static void mergePage(Parsed total,Parsed page){total.raw+=page.raw;total.invalid+=page.invalid;for(Item x:page.items.values())put(total,copy(x));if(page.partial!=null)total.partial=page.partial;}
 private Parsed collectRegion(Response initial,AtomicBoolean stop,Stage stage,SearchStats.Region m,boolean keyword,PageResult result)throws Exception{
  Parsed total=new Parsed();total.keywordRoute=keyword;Response response=initial;URI scope=initial.uri;Set<URI> visited=new HashSet<>();int page=0;
  while(true){
   if(!visited.add(response.uri)){total.partial="다음 페이지 반복";break;}
   Document doc;Parsed one;long t=android.os.SystemClock.elapsedRealtime();
   try{doc=Jsoup.parse(response.body,response.uri.toString());one=parseDocument(doc,response.body.getBytes(StandardCharsets.UTF_8).length);}
   catch(Exception e){if(page==0)throw e;total.partial="다음 페이지 분석 실패 · "+e.getMessage();break;}
   finally{m.parseMs+=android.os.SystemClock.elapsedRealtime()-t;}
   page++;one.keywordRoute=keyword;mergePage(total,one);result.accept(one);stage.report("지역매물 "+page+"페이지 · 유효 "+one.items.size()+"개");
   if(stop.get()){total.partial="검색 중지 · 수신분 유지";break;}
   URI next=nextPage(doc,response.uri);if(next==null){if(hasMore(doc))total.partial="더보기 공개 URL 미확인";break;}
   if(visited.contains(next)){total.partial="다음 페이지 반복";break;}
   long net=android.os.SystemClock.elapsedRealtime();
   try{response=fetch(next.getRawPath()+"?"+next.getRawQuery(),true,stop);if(!sameSearch(scope,response.uri))throw new Unknown("다음 페이지 검색 범위 불일치");}
   catch(Exception e){total.partial="다음 페이지 실패 · "+e.getMessage();m.failed=true;m.timeout=e instanceof java.net.SocketTimeoutException;break;}
   finally{m.searchMs+=android.os.SystemClock.elapsedRealtime()-net;}
  }return total;
 }
 private Parsed keywordSearch(String prefix,String q,boolean sale,AtomicBoolean stop,Stage stage,SearchStats.Region m,PageResult result)throws Exception{
  String searchTerm=prefix+" "+q;String sp=sale?"&only_on_sale=true":"";
  stage.report("지역명 키워드 검색 · "+prefix);long start=android.os.SystemClock.elapsedRealtime();Response direct;
  try{direct=fetch("/kr/search/buy-sell/?q="+enc(searchTerm)+sp,true,stop);if(!validBase(direct.uri,searchTerm))throw new Unknown("지역명 검색 최종 주소 미확인");}finally{m.searchMs=android.os.SystemClock.elapsedRealtime()-start;}
  return collectRegion(direct,stop,stage,m,true,result);
 }
 private String resolveRegion(String code,String name,AtomicBoolean stop,Stage stage)throws Exception{
  String leaf=name.substring(name.lastIndexOf(' ')+1);
  // Existing verified IDs survive app restarts; check the local format only on first use.
  String saved=regionPrefs==null?null:regionPrefs.getString(code,null);
  if(saved!=null&&saved.startsWith(leaf+"-")&&saved.substring(leaf.length()+1).matches("[0-9]+"))return saved;
  stage.report("최초 지역 ID 조회 · "+leaf);Response rr=fetch("/kr/api/v1/regions/keyword?keyword="+enc(leaf),false,stop);
  Set<String> found=new HashSet<>();try{ids(new JSONTokener(rr.body).nextValue(),name,found);}catch(JSONException bad){throw new Unknown("지역 조회 JSON 형식 미확인");}
  if(found.size()!=1)return null;
  String slug=leaf+"-"+found.iterator().next();if(regionPrefs!=null)regionPrefs.edit().putString(code,slug).apply();return slug;
 }
 Parsed search(JSONObject r,String q,boolean sale,AtomicBoolean stop,Stage stage,PageResult result)throws Exception {
  SearchStats.Region m=new SearchStats.Region(r.optString("office"));current.set(m);activeStage.set(stage);long begin=android.os.SystemClock.elapsedRealtime();metrics.jobs.incrementAndGet();
  try{if(stop.get())throw new InterruptedIOException("중지");String name=r.optString("name"),code=r.optString("code");
   // A search action always hits the server. No result-memory or disk-cache reads.
   if(code.equals("2871025000"))return keywordSearch("강화읍",q,sale,stop,stage,m,result);
   String slug;long lookup=android.os.SystemClock.elapsedRealtime();
   try{RegionResolution.Hit hit=regionResolution.get(code,()->resolveRegion(code,name,stop,stage));slug=hit.slug;m.regionHit=hit.reused;if(hit.reused)stage.report("최초 확인 지역 정보 재사용");}finally{m.lookupMs=android.os.SystemClock.elapsedRealtime()-lookup;}
   if(slug==null){stage.report("정확한 지역 ID 없음 · 지역명 키워드 검색(범위 미인증)");return keywordSearch(name,q,sale,stop,stage,m,result);}
   String sp=sale?"&only_on_sale=true":"";String kw=regionPrefs==null?null:regionPrefs.getString(slug+"_kw",null);
   stage.report("매물 검색 요청 · 응답 대기 중");long search=android.os.SystemClock.elapsedRealtime();Response res=null;String actual=null;try{
    if(kw!=null){try{res=fetch("/kr/search/buy-sell/?q="+enc(kw+" "+q)+sp,true,stop);actual=finalQuery(res,q);if(actual==null||!actual.equals(clean(kw+" "+q))||!validRegion(res,q,slug,name))res=null;}catch(Unknown e){res=null;}if(res==null&&regionPrefs!=null)regionPrefs.edit().remove(slug+"_kw").apply();}
    if(res==null){res=fetch("/kr/search/buy-sell/?in="+enc(slug)+"&q="+enc(q)+sp,true,stop);actual=finalQuery(res,q);if(actual==null||!validRegion(res,q,slug,name))throw new Unknown("최종 검색 경로 또는 지역 정보 미확인");if(actual.endsWith(" "+clean(q))&&regionPrefs!=null){String learned=actual.substring(0,actual.length()-clean(q).length()-1).trim();if(!learned.isEmpty())regionPrefs.edit().putString(slug+"_kw",learned).apply();}}
   }finally{m.searchMs=android.os.SystemClock.elapsedRealtime()-search;}
   return collectRegion(res,stop,stage,m,false,result);
  }catch(Exception e){m.failed=true;m.timeout=e instanceof java.net.SocketTimeoutException;throw e;}finally{m.totalMs=android.os.SystemClock.elapsedRealtime()-begin;metrics.regions.add(m);metrics.jobs.decrementAndGet();current.remove();activeStage.remove();}
 }
}
