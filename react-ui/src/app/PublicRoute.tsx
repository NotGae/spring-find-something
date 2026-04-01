import { Navigate } from "react-router-dom";

// React.PropsWithChildren 타입을 사용하면 children prop을 타입스크립트에서 쉽게 처리할 수 있습니다.
type PublicRouteProps = React.PropsWithChildren;

/**
 * 로그인한 사용자는 접근할 수 없는 페이지를 위한 라우트입니다.
 * (예: 로그인 페이지, 회원가입 페이지)
 *
 * 이미 로그인한 사용자가 이 라우트에 접근하면 메인 페이지('/')로 리다이렉트시킵니다.
 */
export default function PublicRoute({ children }: PublicRouteProps) {
  // localStorage에서 토큰을 가져와 로그인 상태를 확인합니다.
  const isAuthenticated = !!localStorage.getItem("token");

  // 만약 로그인한 상태라면,
  if (isAuthenticated) {
    // children(로그인 페이지 등)을 렌더링하는 대신 메인 페이지로 강제 이동시킵니다.
    // replace={true} 옵션은 브라우저 히스토리에 현재 경로(/login)를 남기지 않아,
    // 사용자가 '뒤로 가기' 버튼을 눌렀을 때 다시 로그인 페이지로 돌아오는 현상을 방지합니다.
    return <Navigate to="/" replace />;
  }

  // 로그인하지 않은 상태라면, 자식 컴포넌트(LoginPage 등)를 그대로 보여줍니다.
  return children;
}