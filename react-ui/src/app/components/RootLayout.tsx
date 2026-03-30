import { Outlet, useNavigate, useLocation } from "react-router";
import { Map, Plus, MessageSquare, User, LogOut } from "lucide-react";
import { useState, useEffect } from "react";

export default function RootLayout() {
  const navigate = useNavigate();
  const location = useLocation();
  const [isLoggedIn, setIsLoggedIn] = useState(false);

  // Mock: 실제로는 localStorage나 context에서 인증 상태 확인
  useEffect(() => {
    // TODO: 실제 인증 확인
    // const token = localStorage.getItem('token');
    // setIsLoggedIn(!!token);
    setIsLoggedIn(true); // Mock: 항상 로그인된 상태로 표시
  }, []);

  const handleLogout = () => {
    // TODO: 실제 로그아웃 처리
    // localStorage.removeItem('token');
    // localStorage.removeItem('user');
    alert("로그아웃 되었습니다.");
    navigate("/login");
  };

  const navItems = [
    { path: "/", icon: Map, label: "지도" },
    { path: "/register", icon: Plus, label: "등록" },
    { path: "/chats", icon: MessageSquare, label: "채팅" },
  ];

  return (
    <div className="size-full flex flex-col">
      {/* 상단 헤더 */}
      <header className="bg-white border-b px-4 py-3 flex items-center justify-between">
        <div className="flex items-center gap-8">
          {/* 로고 영역 */}
          <div
            className="flex items-center gap-2 cursor-pointer"
            onClick={() => navigate("/")}
          >
            <Map className="w-6 h-6 text-blue-600" />
            <h1 className="font-bold text-lg hidden sm:block">분실물 찾기</h1>
          </div>

          {/* 🌟 데스크탑용 네비게이션 (모바일에서는 숨김, md 이상에서 표시) */}
          <nav className="hidden md:flex items-center gap-6">
            {navItems.map((item) => {
              const isActive = location.pathname === item.path;
              return (
                <button
                  key={item.path}
                  onClick={() => navigate(item.path)}
                  className={`flex items-center gap-2 text-sm font-medium transition-colors ${
                    isActive
                      ? "text-blue-600"
                      : "text-gray-600 hover:text-blue-600"
                  }`}
                >
                  <item.icon className="w-4 h-4" />
                  {item.label}
                </button>
              );
            })}
          </nav>
        </div>

        {isLoggedIn ? (
          <div className="flex items-center gap-1 sm:gap-3">
            <button
              onClick={() => navigate("/profile")}
              className="flex items-center gap-2 px-2 sm:px-3 py-1.5 hover:bg-gray-100 rounded-lg transition-colors"
            >
              <User className="w-5 h-5" />
              <span className="text-sm hidden sm:inline">내 정보</span>
            </button>
            <button
              onClick={handleLogout}
              className="flex items-center gap-2 px-2 sm:px-3 py-1.5 text-red-600 hover:bg-red-50 rounded-lg transition-colors"
            >
              <LogOut className="w-5 h-5" />
              <span className="text-sm hidden sm:inline">로그아웃</span>
            </button>
          </div>
        ) : (
          <button
            onClick={() => navigate("/login")}
            className="px-4 py-2 bg-blue-600 text-white text-sm rounded-lg hover:bg-blue-700 transition-colors"
          >
            로그인
          </button>
        )}
      </header>

      {/* 메인 콘텐츠 */}
      <main className="flex-1 overflow-hidden relative">
        <Outlet />
      </main>

      {/* 🌟 하단 네비게이션 (모바일용 - 데스크탑에서는 숨김) */}
      <nav className="bg-white border-t px-2 py-2 flex items-center justify-around md:hidden z-50">
        {navItems.map((item) => {
          const isActive = location.pathname === item.path;
          const Icon = item.icon;

          return (
            <button
              key={item.path}
              onClick={() => navigate(item.path)}
              className={`flex flex-col items-center gap-1 px-4 py-2 rounded-lg transition-colors ${
                isActive
                  ? "text-blue-600 bg-blue-50"
                  : "text-gray-600 hover:bg-gray-100"
              }`}
            >
              <Icon className="w-5 h-5" />
              <span className="text-xs">{item.label}</span>
            </button>
          );
        })}
      </nav>
    </div>
  );
}