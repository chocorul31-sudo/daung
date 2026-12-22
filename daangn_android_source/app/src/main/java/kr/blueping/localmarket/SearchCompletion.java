package kr.blueping.localmarket;
/** Main-thread-only completion gate; no network or executor policy. */
final class SearchCompletion {
 private boolean base,regions;
 void reset(){base=false;regions=false;}
 void baseDone(){base=true;}
 void regionsDone(){regions=true;}
 boolean ready(){return base&&regions;}
}
