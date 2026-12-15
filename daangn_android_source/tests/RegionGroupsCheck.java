package kr.blueping.localmarket;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
public class RegionGroupsCheck {
 public static void main(String[] args)throws Exception{
  BufferedReader r=new BufferedReader(new InputStreamReader(System.in,StandardCharsets.UTF_8));Set<String> codes=new HashSet<>();int[] counts=new int[7];String line;while((line=r.readLine())!=null){String[] p=line.split("\t",2);if(!codes.add(p[0]))throw new AssertionError("duplicate");counts[RegionGroups.index(p[1])]++;}
  if(codes.size()!=167||!Arrays.equals(counts,new int[]{1,34,18,28,47,37,2}))throw new AssertionError(Arrays.toString(counts));
  for(int i=0;i<counts.length;i++)System.out.println(RegionGroups.LABELS[i]+": "+counts[i]);System.out.println("PASS: 167 unique regions in seven groups");
 }
}
