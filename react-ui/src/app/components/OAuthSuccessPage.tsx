import { useEffect } from "react";
import { useNavigate, useSearchParams } from "react-router-dom";

export default function OAuthSuccessPage() {
  const [searchParams] = useSearchParams();
  const navigate = useNavigate();

  useEffect(() => {
    // URL 파라미터에서 데이터 추출
    const token = searchParams.get("token");
    const refreshToken = searchParams.get("refreshToken");
    const id = searchParams.get("id");
    const name = searchParams.get("name");
    const email = searchParams.get("email");

    if (token) {
      // 1. 로컬 스토리지에 토큰 저장
      localStorage.setItem("token", token);
      if (refreshToken) {
        localStorage.setItem("refreshToken", refreshToken);
      }

      // 2. 유저 정보 객체로 묶어서 저장 (일반 로그인과 동일한 형태)
      const user = { id, name, email };
      localStorage.setItem("user", JSON.stringify(user));

      // 3. 처리가 끝나면 메인 페이지로 이동 (상태 갱신을 위해 href 사용)
      window.location.href = "/";
    } else {
      // 토큰이 없는 경우 (비정상적인 접근)
      alert("로그인 처리에 실패했습니다. 다시 시도해 주세요.");
      navigate("/login");
    }
  }, [navigate, searchParams]);

  return (
    <div className="size-full flex items-center justify-center bg-gray-50 h-screen">
      <div className="text-center">
        <div className="animate-spin rounded-full h-12 w-12 border-b-2 border-blue-600 mx-auto mb-4"></div>
        <p className="text-gray-600 font-medium">로그인 처리 중입니다...</p>
      </div>
    </div>
  );
}