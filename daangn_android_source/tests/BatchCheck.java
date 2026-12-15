package kr.blueping.localmarket;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;
public class BatchCheck {
 static void check(boolean ok,String msg){if(!ok)throw new AssertionError(msg);System.out.println("PASS: "+msg);}
 public static void main(String[] args)throws Exception{
  ExecutorService pool=Executors.newFixedThreadPool(5);AtomicBoolean stop=new AtomicBoolean();AtomicInteger active=new AtomicInteger(),peak=new AtomicInteger(),results=new AtomicInteger(),finished=new AtomicInteger();Set<Integer> seen=ConcurrentHashMap.newKeySet();CountDownLatch wave=new CountDownLatch(5), end=new CountDownLatch(1);
  RegionBatch.<Integer>launch(pool,167,5,stop,i->{int n=active.incrementAndGet();peak.accumulateAndGet(n,Math::max);wave.countDown();if(!wave.await(3,TimeUnit.SECONDS))throw new IllegalStateException("first wave");try{Thread.sleep(3);return i;}finally{active.decrementAndGet();}},(i,data,error)->{if(error==null&&data!=null&&data==i&&seen.add(i))results.incrementAndGet();},()->{finished.incrementAndGet();end.countDown();});pool.shutdown();
  check(end.await(8,TimeUnit.SECONDS),"167 jobs completed");check(pool.awaitTermination(3,TimeUnit.SECONDS),"worker shutdown");check(results.get()==167&&seen.size()==167,"all regions exactly once");check(peak.get()==5,"peak exactly 5 concurrent jobs");check(finished.get()==1,"completion exactly once");
  ExecutorService one=Executors.newSingleThreadExecutor();CountDownLatch oneEnd=new CountDownLatch(1);AtomicInteger oneCount=new AtomicInteger();RegionBatch.<Integer>launch(one,1,1,new AtomicBoolean(),i->i,(i,d,e)->oneCount.incrementAndGet(),oneEnd::countDown);one.shutdown();check(oneEnd.await(2,TimeUnit.SECONDS)&&oneCount.get()==1,"single-region mode only one job");
  ExecutorService abort=Executors.newFixedThreadPool(5);AtomicBoolean abortFlag=new AtomicBoolean();CountDownLatch initial=new CountDownLatch(5),aborted=new CountDownLatch(1);AtomicInteger started=new AtomicInteger();RegionBatch.<Integer>launch(abort,167,5,abortFlag,i->{started.incrementAndGet();initial.countDown();if(!initial.await(3,TimeUnit.SECONDS))throw new IllegalStateException("wave");abortFlag.set(true);return i;},(i,d,e)->{},aborted::countDown);abort.shutdown();check(aborted.await(5,TimeUnit.SECONDS)&&started.get()==5,"stop prevents next wave");
  ExecutorService fail=Executors.newFixedThreadPool(5);CountDownLatch failureEnd=new CountDownLatch(1);AtomicInteger errors=new AtomicInteger(),success=new AtomicInteger();RegionBatch.<Integer>launch(fail,167,5,new AtomicBoolean(),i->{if(i==22)throw new java.io.IOException("test");return i;},(i,d,e)->{if(e!=null)errors.incrementAndGet();else success.incrementAndGet();},failureEnd::countDown);fail.shutdown();check(failureEnd.await(4,TimeUnit.SECONDS)&&errors.get()==1&&success.get()==166,"single failure does not lose remaining jobs");
  long a=ListingTime.parse("2026-12-13T22:39:13.624Z"),b=ListingTime.parse("2026-12-14T22:39:13.624Z");check(a>0&&b>a&&ListingTime.newest(b,a)<0&&ListingTime.newest(a,0)<0,"latest first, unknown timestamps last");
 }
}
