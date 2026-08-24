import axios from "axios";

// 환경변수에서 가져온 Base URL (기본값 세팅)
const BASE_URL = window.__ENV?.VITE_API_BASE_URL || "http://localhost:8080";


const api = axios.create({
  baseURL: BASE_URL,
});

interface RefreshResponse {
  token: string;
  refreshToken: string;
  user: unknown;
}

let refreshPromise: Promise<RefreshResponse> | null = null;

const refreshTokens = async (): Promise<RefreshResponse> => {
  const refreshToken = localStorage.getItem("refreshToken");
  if (!refreshToken) throw new Error("리프레시 토큰 없음");

  const response = await axios.post<RefreshResponse>(`${BASE_URL}/api/auth/refresh`, {
    refreshToken,
  });
  return response.data;
};

api.interceptors.request.use(
  (config) => {
    const token = localStorage.getItem("token");
    if (token) {
      config.headers.Authorization = `Bearer ${token}`;
    }
    return config;
  },
  (error) => Promise.reject(error)
);

api.interceptors.response.use(
  (response) => response,
  async (error) => {
    const originalRequest = error.config;

    if (error.response?.status === 401 && !originalRequest._retry) {
      originalRequest._retry = true;

      try {
        refreshPromise ??= refreshTokens();
        const refreshed = await refreshPromise;

        const newToken = refreshed.token;
        const newRefreshToken = refreshed.refreshToken;

        localStorage.setItem("token", newToken);
        localStorage.setItem("refreshToken", newRefreshToken);
        localStorage.setItem("user", JSON.stringify(refreshed.user));

        originalRequest.headers.Authorization = `Bearer ${newToken}`;

        return api(originalRequest);

      } catch (refreshError) {
        console.error("토큰 갱신 실패, 다시 로그인해주세요.");
        localStorage.removeItem("token");
        localStorage.removeItem("refreshToken");
        localStorage.removeItem("user");
        window.location.href = "/login";
        return Promise.reject(refreshError);
      } finally {
        refreshPromise = null;
      }
    }

    return Promise.reject(error);
  }
);

export default api;
