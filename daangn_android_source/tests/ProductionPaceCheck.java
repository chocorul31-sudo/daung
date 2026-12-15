package kr.blueping.localmarket;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;
public class ProductionPaceCheck {
 public static void main(String[] args)throws Exception{
  ExecutorService ex=Executors.newFixedThreadPool(5);AtomicBoolean stop=new AtomicBoolean();RequestPace pace=new RequestPace(1200);SearchStats stats=new SearchStats();CountDownLatch end=new CountDownLatch(1);AtomicInteger completed=new AtomicInteger();long start=System.nanoTime();
  RegionBatch.<Integer>launch(ex,5,5,stop,i->{stats.jobs.incrementAndGet();try{pace.await(stop);stats.enter();try{Thread.sleep(250);return i;}finally{stats.leave();}}finally{stats.jobs.decrementAndGet();}},(i,d,e)->{if(e==null)completed.incrementAndGet();},end::countDown);ex.shutdown();if(!end.await(10,TimeUnit.SECONDS)||completed.get()!=5||stats.peak.get()!=1||stats.http.get()!=0)throw new AssertionError("production pace check failed");System.out.println("PASS: production 1200ms pacing, 5 workers, 250ms simulated response, peak HTTP="+stats.peak.get()+", elapsed="+((System.nanoTime()-start)/1000000)+"ms");
 }
}
