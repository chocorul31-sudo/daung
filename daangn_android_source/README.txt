현재 수정본: 3.0.7 Final. 사용법/변경사항/검증 범위는 FINAL_README.txt와 tests/RESULTS_FINAL.txt 참조. 아래는 이전 버전 이력입니다.

현재 수정본: 3.0.6-fix. 정확한 변경점 및 검증 범위는 FIX_README.txt와 tests/RESULTS_FIX.txt를 참조. 아래는 기존 버전의 변경 이력이며 Fast ZIP의 현재 설정을 나타내지 않습니다.

토끼의 보물찾기 3.0.2 — 속도 및 화면 공간 개선판
기준: 사용자가 제공한 daangn_native_v301_popup(1).zip

화면: 토끼 마스코트/파스텔 유지. 전국 167곳 검색/선택 지역 검색/중지 버튼은 기본 화면에서 별도 노출.
상세설정은 기본 접힘. 펼치면 지역 선택, 판매 가능만, 새로 검색(캐시 제외), 상세 집계/최근 로그 표시.
검색 시작 시 상세설정 자동 접힘. 기존 작업 팝업은 닫아도 검색 계속, 진행 상태를 누르면 다시 표시.
검색 종료 후 최신순 정렬과 속도 분석 자동 계산. 상태줄을 누르면 속도 분석/지역별 기록 열기(결과 목록을 가리지 않도록 자동 팝업은 생략).
카드는 64dp 썸네일, 작은 여백, 1줄 제목으로 축소. 전체 제목/설명은 상세 팝업에서 확인. 표시 매물 개수는 화면 크기/글자 크기에 따름.
상세 팝업 상단 X, 주소 복사, 당근보기 유지. 명시적으로 당근보기를 누를 때만 공식 당근 앱에 링크 전달.

검색 엔진: 기존 전국 167개 지역, 최대 5개 지역 작업 및 개별 1개 유지. 기존 1.2초 HTTP 시작 간격과 기존 공개 검색 경로 유지.
401/403/429 또는 상품 데이터 미확인 3회 연속 시 기존처럼 추가 검색 중단. IP 변경, 프록시, 제한 우회, 자동 재시도 없음. 허용된 접근 범위에서만 사용.
대기 장치가 잠금 상태로 sleep 하지 않도록 변경. HTTP 진행 수/최대치, 간격 대기 수, 작업 수를 분리 기록.
연결 제한 12초→8초, 읽기 제한 25초→15초(각 요청). 읽기 제한은 소켓 읽기 대기 기준이며 전체 응답 제한이 아님. 느린 정상 요청도 실패할 수 있음.
지역 ID SharedPreferences 7일 캐시. 최근 정상 결과 메모리 2분/디스크 최대 10분, 32MB 제한. 캐시 없이 새로 검색은 결과 캐시 건너뜀(지역 ID는 유지).
실패/미확인 응답은 저장하지 않음. 같은 검색어 및 지역/판매 조건에만 결과 재사용.
HTML 분석에서 매물 링크만 탐색, 소재지 중복 분석 생략. 텍스트 우선 첫 표시, 이후 목록 갱신 200ms 단위 묶음.
이미지는 별도 2개 작업, 썸네일 대기 최대 4개, 캐시 및 화면 노출 우선 재충전. 상세 사진은 기존 별도 크기로 로딩. 실패 이미지는 검색 중 반복 요청하지 않음.
속도 분석: 전체/첫 표시, 지역별 총 시간, 조회/매물 단계, HTTP 헤더 대기/본문 수신, 간격 대기/HTML 분석, 리디렉션, 캐시, 시간 초과 및 최대 HTTP 진행 수.

테스트: tests/RESULTS.txt 참조. 실제 Java RegionBatch/RequestPace/SearchStats 로컬 테스트.
테스트 서버의 응답 지연 및 간격은 실제 당근과 다르므로 배속은 실제 서비스 성능 예측값이 아님.
5개 지역 작업이 항상 5개 HTTP 연결을 의미하지 않음. 기존 1.2초 간격에서 0.25초 응답이면 실제 동시 요청은 1개일 수 있음.
실제 APK 컴파일/휴대폰 UI/당근 응답 및 전국 검색 소요시간은 미검증.
GitHub 기존 .github/workflows/build.yml과 프로젝트 경로 유지. 전체 daangn_android_source 폴더를 업로드 후 빌드.

3.0.3: compact four-row header, search magnifier, scrollable scope selector (all / seven geographic groups / individual offices), single-line work status with tap-to-open details, settings collapsed by default. Nationwide retains existing five-worker engine; group and single-office scopes use one worker. No changes to HTTP engine, cache, request pacing or detail popup. Region assignment uses supplied names; Incheon in Gyeonggi, Daejeon/Sejong in Chungcheong, Busan/Daegu/Ulsan in Gyeongsang, Gwangju in Jeolla. Android build and screen testing not performed here.

3.0.4: 중지 즉시 지역 선택 활성화. 기존 요청 종료 후 새 검색 가능.

3.0.5 변경사항: 공개 기본 검색 먼저 표시, 명시적 다음 페이지 링크만 순차 수집, 지역 결과 URL 중복 제거 및 추가매물 주황색 이미지 테두리, 기본/추가 개수와 추가매물 필터, 투명 작업 상태, 시/군 표시명. 공개 HTML의 더보기 버튼에 다음 페이지 URL이 없으면 기본매물* 표기 및 상세 보고에 미완료 안내. 추가매물은 실제 수집한 기본 결과 기준. 접근 제한 시 중지 유지. Android SDK/Jsoup 미설치로 APK 빌드 및 실제 기기 실행 미검증. 기존 1.2초 요청 간격 유지.

v3.0.6
- 167개 지역 코드와 연결한 개략 벡터 지도. 실제 행정 경계 아님.
- 미니 지도 및 화면 95% x 90% 상세 팝업 지도. 검색 상태 공통 사용.
- 검색 카드의 명시적 바로구매 span 표시만 사용, 캐시 저장 및 상세 표시.
- 기존 요청 정책과 병렬 설정 변경 없음.
- 기존 기본 검색 더보기 제한 유지. Android SDK 부재로 APK 빌드 및 기기 확인 미실시.
