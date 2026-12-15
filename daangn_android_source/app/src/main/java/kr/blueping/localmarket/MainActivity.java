package kr.blueping.localmarket;
import android.app.Activity;
import android.os.Bundle;
import android.content.Intent;
import android.net.Uri;
import android.view.View;
import android.widget.*;
import org.json.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.regex.*;

public class MainActivity extends Activity {
 EditText query; Spinner region, sort; LinearLayout results; TextView status;
 JSONArray regions; final Map<String,JSONObject> items=new LinkedHashMap<>();
 @Override public void onCreate(Bundle b){ super.onCreate(b);
  LinearLayout root=new LinearLayout(this); root.setOrientation(1); root.setPadding(24,48,24,24); setContentView(root);
  TextView title=new TextView(this); title.setText("지역 중고검색 도우미"); title.setTextSize(24); root.addView(title);
  query=new EditText(this); query.setSingleLine(true); query.setHint("검색어 (예: 아이폰 16)"); root.addView(query);
  region=new Spinner(this); ArrayList<String> names=new ArrayList<>(); names.add("지역 미지정");
  try(InputStream in=getAssets().open("regions.json")){regions=new JSONArray(read(in)); for(int i=0;i<regions.length();i++)names.add(regions.getJSONObject(i).getString("office"));}catch(Exception e){regions=new JSONArray();}
  region.setAdapter(new ArrayAdapter<>(this,android.R.layout.simple_spinner_dropdown_item,names)); root.addView(region);
  add(root,"공식 검색 페이지 열기",v->{String q=query.getText().toString().trim(); if(q.isEmpty()){status.setText("검색어를 입력하세요.");return;} try{int i=region.getSelectedItemPosition();if(i>0)q=regions.getJSONObject(i-1).getString("name")+" "+q; open("https://www.daangn.com/kr/search/buy-sell/?q="+Uri.encode(q));}catch(Exception e){status.setText("검색 페이지를 열 수 없습니다.");}});
  add(root,"저장한 HTML 가져오기",v->{Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);i.setType("*/*");i.addCategory(Intent.CATEGORY_OPENABLE);startActivityForResult(i,7);});
  sort=new Spinner(this);sort.setAdapter(new ArrayAdapter<>(this,android.R.layout.simple_spinner_dropdown_item,new String[]{"원본 순서","낮은 가격순","높은 가격순"}));root.addView(sort);
  add(root,"제목 AND 필터 적용",v->render()); add(root,"가져온 결과 초기화",v->{items.clear();render();});
  status=new TextView(this);status.setText("공식 페이지는 브라우저에서 열립니다. 지역명은 검색어에 추가되며 실제 검색 범위를 보장하지 않습니다.");root.addView(status);
  ScrollView sc=new ScrollView(this);results=new LinearLayout(this);results.setOrientation(1);sc.addView(results);root.addView(sc,new LinearLayout.LayoutParams(-1,0,1));
 }
 void add(LinearLayout l,String s,View.OnClickListener f){Button b=new Button(this);b.setText(s);b.setOnClickListener(f);l.addView(b);}
 void open(String url){startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(url)));}
 static String read(InputStream in)throws IOException{ByteArrayOutputStream out=new ByteArrayOutputStream();byte[] buf=new byte[8192];int n;while((n=in.read(buf))!=-1){if(out.size()+n>12000000)throw new IOException("파일 크기 제한 초과");out.write(buf,0,n);}return new String(out.toByteArray(),StandardCharsets.UTF_8);}
 @Override protected void onActivityResult(int r,int c,Intent d){super.onActivityResult(r,c,d);if(r!=7||c!=RESULT_OK||d==null)return;try(InputStream in=getContentResolver().openInputStream(d.getData())){if(in==null)throw new IOException();String html=read(in);Matcher m=Pattern.compile("<script\\b[^>]*type\\s*=\\s*['\"]application/ld\\+json['\"][^>]*>(.*?)</script\\s*>",Pattern.CASE_INSENSITIVE|Pattern.DOTALL).matcher(html);int old=items.size();while(m.find()){try{walk(new JSONTokener(m.group(1)).nextValue());}catch(JSONException ignored){}}render();status.append(" · 신규 "+(items.size()-old)+"개");}catch(Exception e){status.setText("파일 읽기 실패: "+e.getMessage());}}
 void walk(Object o)throws JSONException{if(o instanceof JSONArray){JSONArray a=(JSONArray)o;for(int i=0;i<a.length();i++)walk(a.get(i));}else if(o instanceof JSONObject){JSONObject j=(JSONObject)o;if("Product".equals(j.optString("@type"))){String u=j.optString("url");Uri uri=Uri.parse(u);if("https".equals(uri.getScheme())&&"www.daangn.com".equals(uri.getHost())&&uri.getPath()!=null&&uri.getPath().startsWith("/kr/buy-sell/")&&!j.optString("name").isEmpty())items.put(uri.buildUpon().clearQuery().fragment(null).build().toString(),j);}Iterator<String> keys=j.keys();while(keys.hasNext())walk(j.get(keys.next()));}}
 static double price(JSONObject j){JSONObject offer=j.optJSONObject("offers");return offer==null?Double.NaN:offer.optDouble("price",Double.NaN);}
 void render(){results.removeAllViews();String q=query.getText().toString().trim().toLowerCase(Locale.ROOT);ArrayList<JSONObject> shown=new ArrayList<>();for(JSONObject j:items.values()){String n=j.optString("name").toLowerCase(Locale.ROOT);boolean match=true;for(String token:q.split("\\s+"))if(!n.contains(token))match=false;if(match)shown.add(j);}int s=sort.getSelectedItemPosition();if(s!=0)shown.sort((a,b)->{double x=price(a),y=price(b);if(Double.isNaN(x))return Double.isNaN(y)?0:1;if(Double.isNaN(y))return -1;return s==1?Double.compare(x,y):Double.compare(y,x);});status.setText("저장 매물 "+items.size()+"개 / 표시 "+shown.size()+"개 (실시간 결과 아님)");for(JSONObject j:shown){double p=price(j);add(results,j.optString("name")+"\n"+(Double.isNaN(p)?"가격 미표시":String.format(Locale.KOREA,"%,.0f원",p)),v->open(j.optString("url")));}}
}
