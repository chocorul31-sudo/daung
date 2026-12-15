package kr.blueping.localmarket;
import java.io.InterruptedIOException;
import java.util.concurrent.atomic.AtomicBoolean;
final class RequestPace {
 private final long interval; private long next;
 RequestPace(long interval){this.interval=interval;}
 void await(AtomicBoolean stop)throws InterruptedException,InterruptedIOException{
  while(!stop.get()){
   long delay; synchronized(this){long now=System.nanoTime()/1000000L;delay=next-now;if(delay<=0){next=now+interval;return;}}
   Thread.sleep(Math.min(100,delay));
  }throw new InterruptedIOException("중지");
 }
}
