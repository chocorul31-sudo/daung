package kr.blueping.localmarket;
import java.util.*;import java.util.concurrent.*;import java.util.concurrent.atomic.*;
public class PaceCheck {
 public static void main(String[] a)throws Exception{
  RequestPace pace=new RequestPace(40);SearchStats stats=new SearchStats();ExecutorService ex=Executors.newFixedThreadPool(5);AtomicBoolean stop=new AtomicBoolean();List<Long> starts=Collections.synchronizedList(new ArrayList<>());CountDownLatch end=new CountDownLatch(1);
  RegionBatch.<Integer>launch(ex,20,5,stop,i->{stats.jobs.incrementAndGet();pace.await(stop);starts.add(System.nanoTime()/1000000);stats.enter();try{Thread.sleep(240);return i;}finally{stats.leave();stats.jobs.decrementAndGet();}},(i,d,e)->{if(e!=null)throw new AssertionError(e);},end::countDown);
  ex.shutdown();if(!end.await(10,TimeUnit.SECONDS)||starts.size()!=20||stats.peak.get()!=5||stats.http.get()!=0)throw new AssertionError("parallel failure");Collections.sort(starts);for(int i=1;i<starts.size();i++)if(starts.get(i)-starts.get(i-1)<35)throw new AssertionError("pace failure");System.out.println("PASS: 20 simulated HTTP jobs; peak 5; pacing retained; active 0 at end");
 }
}
