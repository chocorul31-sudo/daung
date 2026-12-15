package kr.blueping.localmarket;
import android.content.Context;
import android.graphics.*;
import android.os.SystemClock;
import android.view.View;
import org.json.*;
import java.io.*;
import java.util.*;
final class SearchMapView extends View {
 static final class Cell {String code,office;Path path;Region hit;}
 static List<Cell> cells;
 final Map<String,Integer> states;final boolean large;final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);boolean animate;
 SearchMapView(Context c,Map<String,Integer> states,boolean large){super(c);this.states=states;this.large=large;setContentDescription("전국 167개 검색 지역 현황");if(cells==null)load(c);}
 static synchronized void load(Context c){if(cells!=null)return;ArrayList<Cell> list=new ArrayList<>();try(InputStream in=c.getAssets().open("progress_map.json")){JSONArray arr=new JSONArray(SearchEngine.read(in));for(int i=0;i<arr.length();i++){JSONObject obj=arr.getJSONObject(i);Cell cell=new Cell();cell.code=obj.getString("code");cell.office=obj.getString("office");cell.path=new Path();cell.path.setFillType(Path.FillType.EVEN_ODD);JSONArray rings=obj.getJSONArray("rings");for(int k=0;k<rings.length();k++){JSONArray ring=rings.getJSONArray(k);for(int n=0;n<ring.length();n++){JSONArray xy=ring.getJSONArray(n);float x=(float)xy.getDouble(0),y=(float)xy.getDouble(1);if(n==0)cell.path.moveTo(x,y);else cell.path.lineTo(x,y);}cell.path.close();}cell.hit=new Region();cell.hit.setPath(cell.path,new Region(0,0,300,340));list.add(cell);}}catch(Exception e){list.clear();}cells=list;}
 void refresh(boolean animate){this.animate=animate;invalidate();}
 float scale(){return Math.min(getWidth()/255f,getHeight()/335f);}
 @Override protected void onDraw(Canvas c){super.onDraw(c);float s=scale();if(s<=0)return;c.save();c.translate((getWidth()-255*s)/2-20*s,(getHeight()-335*s)/2);c.scale(s,s);boolean blink=(SystemClock.elapsedRealtime()/650)%2==0;for(Cell cell:cells){int state=states.containsKey(cell.code)?states.get(cell.code):0;paint.setStyle(Paint.Style.FILL);paint.setColor(state==2?0xff59c778:state==3?0xffe46b65:state==1?(animate&&blink?0xffffdc9f:0xffffaa40):0xffffffff);c.drawPath(cell.path,paint);paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(large?.65f:1.8f);paint.setColor(0xff82918a);c.drawPath(cell.path,paint);}c.restore();}
 @Override public boolean onTouchEvent(android.view.MotionEvent e){if(!large)return super.onTouchEvent(e);if(e.getAction()==android.view.MotionEvent.ACTION_UP){float s=scale();if(s>0){int x=(int)((e.getX()-(getWidth()-255*s)/2)/s+20),y=(int)((e.getY()-(getHeight()-335*s)/2)/s);for(Cell cell:cells)if(cell.hit.contains(x,y)){int st=states.containsKey(cell.code)?states.get(cell.code):0;android.widget.Toast.makeText(getContext(),MainActivity.officeLabel(cell.office)+" · "+new String[]{"대기","검색 중","완료","실패"}[st],android.widget.Toast.LENGTH_SHORT).show();break;}}performClick();}return true;}
 @Override public boolean performClick(){super.performClick();return true;}
}
