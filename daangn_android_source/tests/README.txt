Offline test only; does not make network requests. From the project root with JDK installed:
javac -encoding UTF-8 -d test-out app/src/main/java/kr/blueping/localmarket/RegionBatch.java app/src/main/java/kr/blueping/localmarket/ListingTime.java tests/BatchCheck.java
java -cp test-out kr.blueping.localmarket.BatchCheck
The test verifies all 167 job indices exactly once, peak 5, single mode, failure continuation, cancellation, and time ordering. Android compile/device test is separate.
