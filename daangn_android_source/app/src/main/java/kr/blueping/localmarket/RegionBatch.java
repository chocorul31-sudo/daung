package kr.blueping.localmarket;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
/** Fixed maximum of concurrent region jobs. No HTTP transport or retry policy here. */
final class RegionBatch {
 interface Task<T> { T run(int index) throws Exception; }
 interface Result<T> { void accept(int index,T data,Exception error); }
 static <T> void launch(ExecutorService pool,int count,int limit,AtomicBoolean stop,Task<T> task,Result<T> result,Runnable finished){
  if(count<1||limit<1||limit>167)throw new IllegalArgumentException("region count / limit");
  AtomicInteger next=new AtomicInteger(), workers=new AtomicInteger(Math.min(count,limit));
  for(int i=0;i<Math.min(count,limit);i++)pool.submit(()->{
   try{while(!stop.get()&&!Thread.currentThread().isInterrupted()){
    int index=next.getAndIncrement();if(index>=count||stop.get())break;
    T data=null;Exception error=null;try{data=task.run(index);}catch(Exception e){error=e;}result.accept(index,data,error);
   }}finally{if(workers.decrementAndGet()==0)finished.run();}
  });
 }
}
