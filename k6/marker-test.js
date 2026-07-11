import http from 'k6/http';
import { check, sleep } from 'k6';
import { Counter, Rate, Trend } from 'k6/metrics';
import exec from 'k6/execution';

/*
 * ============================================================
 * 실행 예시
 * ============================================================
 *
 * 로컬 k6:
 *
 * k6 run marker-test.js
 *
 * PowerShell + Docker:
 *
 * Get-Content .\marker-test.js | docker run --rm -i `
 *   -e BASE_URL=http://host.docker.internal `
 *   grafana/k6 run -
 *
 * 테스트 시간 변경:
 *
 * k6 run `
 *   -e TEST_DURATION=2m `
 *   -e WARMUP_DURATION=20s `
 *   -e COOLDOWN_SECONDS=20 `
 *   marker-test.js
 *
 * sleep 변경:
 *
 * k6 run -e SLEEP_SECONDS=2 marker-test.js
 *
 * 전체 결과 JSON 저장:
 *
 * k6 run --summary-export=marker-summary.json marker-test.js
 *
 * ============================================================
 */

const BASE_URL =
  __ENV.BASE_URL || 'http://host.docker.internal';

const TEST_DURATION =
  __ENV.TEST_DURATION || '2m';

const WARMUP_DURATION =
  __ENV.WARMUP_DURATION || '20s';

const SLEEP_SECONDS =
  toPositiveNumber(__ENV.SLEEP_SECONDS, 2);

const COOLDOWN_SECONDS =
  toPositiveNumber(__ENV.COOLDOWN_SECONDS, 20);

const REQUEST_TIMEOUT =
  __ENV.REQUEST_TIMEOUT || '10s';

/*
 * 비교할 VU 단계
 */
const LOAD_LEVELS = [1, 3, 5, 10, 30, 50];

/*
 * startTime 계산을 위해 duration을 초로 변환한다.
 *
 * 기본 설정:
 * 워밍업 20초 + 본 측정 120초 + 휴식 20초
 * 단계당 총 160초
 */
const WARMUP_SECONDS =
  parseDurationToSeconds(WARMUP_DURATION);

const TEST_SECONDS =
  parseDurationToSeconds(TEST_DURATION);

/*
 * ============================================================
 * 사용자 정의 지표
 * ============================================================
 */

/*
 * 200 응답의 처리시간만 기록한다.
 *
 * 429나 5xx처럼 빠르게 실패한 응답이 전체 평균을 낮추는 문제를
 * 방지하기 위한 핵심 지표다.
 */
const markerSuccessDuration = new Trend(
  'marker_success_duration',
  true
);

/*
 * 모든 응답의 처리시간을 기록한다.
 */
const markerAllDuration = new Trend(
  'marker_all_duration',
  true
);

/*
 * HTTP 상태 코드가 200이 아닌 비율
 */
const markerHttpFailureRate = new Rate(
  'marker_http_failure_rate'
);

/*
 * 200 응답 중 500ms 이상인 비율
 */
const markerSlowSuccessRate = new Rate(
  'marker_slow_success_rate'
);

/*
 * 요청 및 상태 코드별 개수
 */
const markerRequestCount = new Counter(
  'marker_request_count'
);

const markerSuccessCount = new Counter(
  'marker_success_count'
);

const status429Count = new Counter(
  'status_429_count'
);

const status4xxCount = new Counter(
  'status_4xx_count'
);

const status5xxCount = new Counter(
  'status_5xx_count'
);

const networkErrorCount = new Counter(
  'network_error_count'
);

/*
 * ============================================================
 * 시나리오와 threshold 생성
 * ============================================================
 */

const scenarios = {};
const thresholds = {};

let stageStartSeconds = 0;

for (const vus of LOAD_LEVELS) {
  const loadTag = `vu_${vus}`;

  /*
   * 각 VU 단계 직전 워밍업
   *
   * 워밍업 결과에는 phase=warmup 태그가 붙고,
   * 본 측정 threshold에는 포함되지 않는다.
   */
  scenarios[`warmup_${loadTag}`] = {
    executor: 'constant-vus',
    exec: 'warmupMarkers',
    vus,
    duration: WARMUP_DURATION,
    startTime: `${stageStartSeconds}s`,
    gracefulStop: '5s',

    tags: {
      load: loadTag,
      phase: 'warmup',
      target_vus: String(vus),
    },
  };

  const measurementStart =
    stageStartSeconds + WARMUP_SECONDS;

  /*
   * 실제 측정 구간
   */
  scenarios[`test_${loadTag}`] = {
    executor: 'constant-vus',
    exec: 'testMarkers',
    vus,
    duration: TEST_DURATION,
    startTime: `${measurementStart}s`,
    gracefulStop: '10s',

    tags: {
      load: loadTag,
      phase: 'measurement',
      target_vus: String(vus),
    },
  };

  /*
   * 다음 단계 시작 시점:
   *
   * 워밍업 + 본 측정 + 휴식
   */
  stageStartSeconds +=
    WARMUP_SECONDS +
    TEST_SECONDS +
    COOLDOWN_SECONDS;

  /*
   * 각 단계별 threshold를 분리한다.
   *
   * 현실적인 현재 기준:
   * - HTTP 실패율 1% 미만
   * - 성공 응답 평균 200ms 미만
   * - p90 300ms 미만
   * - p95 400ms 미만
   * - p99 700ms 미만
   * - 성공 응답 중 500ms 이상 비율 1% 미만
   */
  thresholds[
    `marker_http_failure_rate{load:${loadTag},phase:measurement}`
  ] = ['rate<0.01'];

  thresholds[
    `marker_slow_success_rate{load:${loadTag},phase:measurement}`
  ] = ['rate<0.01'];

  thresholds[
    `marker_success_duration{load:${loadTag},phase:measurement}`
  ] = [
    'avg<200',
    'p(90)<300',
    'p(95)<400',
    'p(99)<700',
  ];
}

export const options = {
  scenarios,
  thresholds,

  /*
   * URL 전체 대신 지정한 name을 기준으로 집계한다.
   */
  systemTags: [
    'status',
    'method',
    'name',
    'scenario',
    'expected_response',
  ],

  /*
   * HTTP 응답 본문을 summary용으로 별도 저장하지 않는다.
   */
  discardResponseBodies: false,

  summaryTrendStats: [
    'avg',
    'min',
    'med',
    'max',
    'p(90)',
    'p(95)',
    'p(99)',
    'count',
  ],
};

/*
 * ============================================================
 * 워밍업 시나리오
 * ============================================================
 */

export function warmupMarkers() {
  const response = http.get(createMarkerSearchUrl(), {
    tags: {
      name: 'GET /api/markers',
      phase: 'warmup',
    },

    headers: {
      Accept: 'application/json',
    },

    timeout: REQUEST_TIMEOUT,

    /*
     * 워밍업 응답은 본문 검사가 필요 없으므로 버린다.
     */
    responseType: 'none',
  });

  check(
    response,
    {
      'warmup status is 200': (res) =>
        res.status === 200,
    },
    {
      phase: 'warmup',
    }
  );

  sleep(SLEEP_SECONDS);
}

/*
 * ============================================================
 * 실제 측정 시나리오
 * ============================================================
 */

export function testMarkers() {
  const loadTag = getCurrentLoadTag();

  const metricTags = {
    load: loadTag,
    phase: 'measurement',
    target_vus: getTargetVus(loadTag),
  };

  const response = http.get(createMarkerSearchUrl(), {
    tags: {
      name: 'GET /api/markers',
      ...metricTags,
    },

    headers: {
      Accept: 'application/json',
    },

    timeout: REQUEST_TIMEOUT,
  });

  const duration = response.timings.duration;
  const isStatus200 = response.status === 200;
  const isNetworkError = response.status === 0;
  const isJson = hasJsonContentType(response);
  const isSlowSuccess =
    isStatus200 && duration >= 500;

  /*
   * 전체 요청 지표
   */
  markerRequestCount.add(1, metricTags);
  markerAllDuration.add(duration, metricTags);
  markerHttpFailureRate.add(
    !isStatus200,
    metricTags
  );

  /*
   * 상태 코드별 개수
   */
  if (isStatus200) {
    markerSuccessCount.add(1, metricTags);

    /*
     * 성공한 요청만 별도로 응답시간을 기록한다.
     */
    markerSuccessDuration.add(
      duration,
      metricTags
    );

    markerSlowSuccessRate.add(
      isSlowSuccess,
      metricTags
    );
  } else {
    /*
     * 실패 응답은 slow success 계산 대상이 아니다.
     */
    if (isNetworkError) {
      networkErrorCount.add(1, metricTags);
    } else if (response.status === 429) {
      status429Count.add(1, metricTags);
    } else if (
      response.status >= 400 &&
      response.status < 500
    ) {
      status4xxCount.add(1, metricTags);
    } else if (response.status >= 500) {
      status5xxCount.add(1, metricTags);
    }
  }

  /*
   * check 결과도 VU 단계별로 구분한다.
   */
  check(
    response,
    {
      'status is 200': () =>
        isStatus200,

      'response is JSON': () =>
        isStatus200 && isJson,

      'successful response is below 500ms': () =>
        isStatus200 && !isSlowSuccess,
    },
    metricTags
  );

  /*
   * 실패 응답을 무한히 출력하지 않도록
   * 각 VU의 초기 반복에서만 로그를 남긴다.
   */
  if (
    !isStatus200 &&
    exec.vu.iterationInScenario < 2
  ) {
    console.warn(
      [
        `load=${loadTag}`,
        `status=${response.status}`,
        `duration=${duration.toFixed(2)}ms`,
        `error=${response.error || 'none'}`,
        `body=${truncateBody(response.body, 200)}`,
      ].join(', ')
    );
  }

  sleep(SLEEP_SECONDS);
}

/*
 * ============================================================
 * 테스트 종료
 * ============================================================
 */

export function teardown() {
  const totalSeconds =
    stageStartSeconds - COOLDOWN_SECONDS;

  console.log(
    [
      'Marker API comparison completed.',
      `VU levels=${LOAD_LEVELS.join(',')}`,
      `warmup=${WARMUP_DURATION}`,
      `measurement=${TEST_DURATION}`,
      `cooldown=${COOLDOWN_SECONDS}s`,
      `approximate total=${formatSeconds(totalSeconds)}`,
    ].join(' ')
  );
}

/*
 * ============================================================
 * 헬퍼 함수
 * ============================================================
 */

function createMarkerSearchUrl() {
  return (
    `${BASE_URL}/api/markers` +
    '?swLat=37.45' +
    '&swLng=126.90' +
    '&neLat=37.60' +
    '&neLng=127.10'
  );
}

function getCurrentLoadTag() {
  /*
   * test_vu_10 → vu_10
   */
  return exec.scenario.name.replace(
    /^test_/,
    ''
  );
}

function getTargetVus(loadTag) {
  return loadTag.replace(/^vu_/, '');
}

function hasJsonContentType(response) {
  const contentType =
    response.headers['Content-Type'] ||
    response.headers['content-type'] ||
    '';

  return contentType
    .toLowerCase()
    .includes('application/json');
}

function truncateBody(body, maximumLength) {
  if (body === null || body === undefined) {
    return 'empty';
  }

  const text = String(body)
    .replace(/\s+/g, ' ')
    .trim();

  if (text.length <= maximumLength) {
    return text;
  }

  return `${text.slice(0, maximumLength)}...`;
}

function toPositiveNumber(value, fallback) {
  const parsed = Number(value);

  if (
    !Number.isFinite(parsed) ||
    parsed < 0
  ) {
    return fallback;
  }

  return parsed;
}

function parseDurationToSeconds(duration) {
  const value = String(duration).trim();

  const match = value.match(
    /^(\d+(?:\.\d+)?)(ms|s|m|h)$/
  );

  if (!match) {
    throw new Error(
      `Unsupported duration: ${duration}. ` +
      'Use formats such as 20s, 2m, or 1h.'
    );
  }

  const amount = Number(match[1]);
  const unit = match[2];

  switch (unit) {
    case 'ms':
      return amount / 1000;

    case 's':
      return amount;

    case 'm':
      return amount * 60;

    case 'h':
      return amount * 3600;

    default:
      throw new Error(
        `Unsupported duration unit: ${unit}`
      );
  }
}

function formatSeconds(totalSeconds) {
  const roundedSeconds =
    Math.round(totalSeconds);

  const minutes =
    Math.floor(roundedSeconds / 60);

  const seconds =
    roundedSeconds % 60;

  return `${minutes}m ${seconds}s`;
}
