package kr.blueping.localmarket;
final class ResultVisibility {
 static boolean show(boolean extraOnly,boolean extra,boolean directBuy){return !extraOnly||(extra&&!directBuy);}
 static int priceOrder(double a,double b,boolean highFirst){
  if(Double.isNaN(a))return Double.isNaN(b)?0:1;
  if(Double.isNaN(b))return -1;
  return highFirst?Double.compare(b,a):Double.compare(a,b);
 }
}
