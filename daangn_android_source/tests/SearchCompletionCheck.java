package kr.blueping.localmarket;
public class SearchCompletionCheck {
 private static void check(boolean b,String name){if(!b)throw new AssertionError(name);System.out.println("PASS: "+name);}
 public static void main(String[] args){
  SearchCompletion c=new SearchCompletion();
  c.reset();check(!c.ready(),"new search not completed");c.regionsDone();check(!c.ready(),"region finishes first: keep base results");c.baseDone();check(c.ready(),"both done after region first");
  c.reset();c.baseDone();check(!c.ready(),"base finishes first: keep region results");c.regionsDone();check(c.ready(),"both done after base first");
  c.reset();check(!c.ready(),"next generation reset");c.regionsDone();c.regionsDone();check(!c.ready(),"duplicate region completion is not enough");
 }
}
