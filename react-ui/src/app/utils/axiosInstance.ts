import axios from 'axios';

// 1. 커스텀 Axios 인스턴스 생성
const api = axios.create({
  // baseURL: 'http://localhost:8080', // 백엔드 주소가 다르다면 설정 필요 (보통 Vite proxy를 쓰면 생략 가능)
  timeout: 5000,
  headers: {
    'Content-Type': 'application/json',
  },
});

// 2. 요청(Request) 인터셉터: API를 찌르기 전에 무조건 실행됨
api.interceptors.request.use(
  (config) => {
    // 매번 헤더에 직접 넣을 필요 없이, 여기서 한 번만 localStorage에서 꺼내서 세팅해줍니다.
    const token = localStorage.getItem('token');
    if (token) {
      config.headers.Authorization = `Bearer ${token}`;
    }
    return config;
  },
  (error) => {
    return Promise.reject(error);
  }
);

// 3. 응답(Response) 인터셉터: 백엔드에서 응답이 오면 컴포넌트로 가기 전에 가로챔
api.interceptors.response.use(
  (response) => {
    // 정상 응답은 그대로 통과
    return response;
  },
  async (error) => {
    const originalRequest = error.config;

    // 백엔드에서 401(Unauthorized) 에러가 왔고, 아직 재시도를 안 한 요청이라면?
    if (error.response?.status === 401 && !originalRequest._retry) {
      originalRequest._retry = true; // 무한 루프 방지용 플래그 세팅

      try {
        // 백엔드에 리프레시 토큰을 보내서 새로운 액세스 토큰을 발급받음
        // (경로는 실제 백엔드 API에 맞게 수정하세요)
        const refreshToken = localStorage.getItem('refreshToken');

        // 🚨 여기서 커스텀 api 객체 대신 그냥 axios를 써야 인터셉터 무한루프에 빠지지 않습니다.
        const response = await axios.post('/api/auth/refresh', {
          refreshToken: refreshToken,
        });

        // 갱신된 새로운 토큰 받기
        const newAccessToken = response.data.token; // 백엔드 응답 형태에 따라 수정 (.accessToken 등)

        // 로컬 스토리지 업데이트
        localStorage.setItem('token', newAccessToken);

        // 방금 401 에러가 났던 원래 요청의 헤더를 새 토큰으로 교체!
        originalRequest.headers.Authorization = `Bearer ${newAccessToken}`;

        // 원래 하려던 요청을 새 토큰으로 다시 보냄 (사용자는 에러가 났는지도 모르게 됨!)
        return api(originalRequest);

      } catch (refreshError) {
        // 리프레시 토큰마저 만료되었거나 갱신에 실패한 경우 -> 로그아웃 처리
        console.error('세션이 만료되었습니다. 다시 로그인해주세요.');
        localStorage.removeItem('token');
        localStorage.removeItem('refreshToken');
        // 로그인 페이지로 튕겨냄
        window.location.href = '/login';

        return Promise.reject(refreshError);
      }
    }

    // 401 에러가 아니거나 재시도해도 안 되면 그냥 에러 반환
    return Promise.reject(error);
  }
);

export default api;