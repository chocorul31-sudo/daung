package kr.blueping.localmarket;
final class RegionGroups {
 static final String[] LABELS={"서울","경기도","강원도","충청도","경상도","전라도","제주도"};
 static int index(String name){String p=name.split("\\s+",2)[0];if(p.startsWith("서울"))return 0;if(p.startsWith("경기")||p.startsWith("인천"))return 1;if(p.startsWith("강원"))return 2;if(p.startsWith("충청")||p.startsWith("대전")||p.startsWith("세종"))return 3;if(p.startsWith("경상")||p.startsWith("부산")||p.startsWith("대구")||p.startsWith("울산"))return 4;if(p.startsWith("전")||p.startsWith("광주"))return 5;if(p.startsWith("제주"))return 6;throw new IllegalArgumentException("Unclassified region: "+p);}
}
