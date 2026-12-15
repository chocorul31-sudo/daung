Local checks only. From project root with JDK installed:
mkdir -p test-out
javac -encoding UTF-8 -d test-out app/src/main/java/kr/blueping/localmarket/{RegionBatch,RequestPace,ListingTime,SearchStats}.java tests/{BatchCheck,PaceCheck,LocalHttpCheck,ProductionPaceCheck}.java
java -cp test-out kr.blueping.localmarket.BatchCheck
java -cp test-out kr.blueping.localmarket.PaceCheck
java -cp test-out kr.blueping.localmarket.LocalHttpCheck
java -cp test-out kr.blueping.localmarket.ProductionPaceCheck
Tests verify 167 jobs, peak five region workers, single mode, cancellation, failure continuation, timestamp ordering, pacing, and loopback HTTP overlap. The final test uses the app's 1200ms interval with artificial 250ms responses. No Daangn requests. Android build, UI and parsing are separate and not executed here.

3.0.4: 중지 즉시 지역 선택 활성화. 기존 요청 종료 후 새 검색 가능.
