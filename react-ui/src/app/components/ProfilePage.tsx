import { useState, useEffect } from "react";
import { useNavigate } from "react-router-dom";
import { User, Lock, MapPin, Camera, Trash2, CheckCircle, Settings } from "lucide-react";
import api from "../utils/axiosInstance";
import axios from "axios";

interface MyItem {
  id: string;
  name: string;
  category: string;
  lostDate: string;
  location: string;
  images: string[];
  status: string;
}

export default function ProfilePage() {
  const navigate = useNavigate();

  // 상태 관리
  const [user, setUser] = useState<any>(null);
  const [nicknameInput, setNicknameInput] = useState("");
  const [activeTab, setActiveTab] = useState<"profile" | "myItems" | "security" | "admin">("profile");

  const [isSyncing, setIsSyncing] = useState(false);
  const [myItems, setMyItems] = useState<MyItem[]>([]);
  const [isLoadingItems, setIsLoadingItems] = useState(false);

  // 비밀번호 변경 상태
  const [currentPassword, setCurrentPassword] = useState("");
  const [newPassword, setNewPassword] = useState("");
  const [newPasswordConfirm, setNewPasswordConfirm] = useState("");

  useEffect(() => {
    // 1. 로컬 스토리지에서 먼저 로드 (깜빡임 방지)
    const userString = localStorage.getItem("user");
    if (userString) {
      const parsedUser = JSON.parse(userString);
      setUser(parsedUser);
      setNicknameInput(parsedUser.displayName || parsedUser.name); // 백엔드 DTO(displayName) 대응
    }

    const abortController = new AbortController();
    // 2. 백엔드에서 최신 유저 정보 조회
    fetchUserProfile(abortController.signal);

    return () => {
      abortController.abort();
    }
  }, []);

  useEffect(() => {
    if (activeTab === "myItems") fetchMyItems();
  }, [activeTab]);

  // ==========================================
  // 👤 1. 내 정보 연동 (조회 / 수정)
  // ==========================================
  const fetchUserProfile = async (signal?: AbortSignal) => {
    try {
      const response = await api.get('/api/users/me', {
        signal: signal
      });
      setUser(response.data);
      setNicknameInput(response.data.displayName);

      // 최신 정보를 로컬 스토리지에도 동기화
      localStorage.setItem("user", JSON.stringify(response.data));
    } catch (error: any) {
       if (axios.isCancel(error) || error.name === 'CanceledError' || error.message === 'canceled') {
          return;
       }
      console.error("유저 정보를 불러오지 못했습니다.", error);
    }
  };

  const handleProfileImageUpload = async (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    if (!file) return;

    try {
      // 1) S3 Presigned URL 요청
      const presignedResponse = await api.post("/api/presigned-url", {
        filename: file.name,
        imageType: "PROFILE_IMAGE"
      });
      const presignedUrl = presignedResponse.data;

      // 2) S3에 이미지 업로드
      await axios.put(presignedUrl, file, {
        headers: { "Content-Type": file.type },
      });

      // 3) 백엔드에 새 이미지 URL 반영 (MemberUpdateRequestDto)
      const finalImageUrl = presignedUrl.split("?")[0];
      const updateResponse = await api.put("/api/users/me", {
        profileImage: finalImageUrl
      });

      // 4) UI 및 로컬 스토리지 업데이트
      const updatedData = updateResponse.data;
      const updatedUser = { ...user, profileImage: updatedData.profileImage };

      setUser(updatedUser);
      localStorage.setItem("user", JSON.stringify(updatedUser));

      // 🌟 핵심: 새로 발급된 토큰을 로컬 스토리지에 덮어쓰기!
      if (updatedData.token) {
        localStorage.setItem("token", updatedData.token);
      }

      alert("프로필 이미지가 변경되었습니다.");

    } catch (error: any) {
        console.error("프로필 이미지 변경 실패:", error);
        // 🌟 JSON 파싱 에러 처리 추가
        const errorMessage = error.response?.data?.message || "프로필 이미지 업로드에 실패했습니다.";
        alert(errorMessage);
    }
  };

  const handleProfileUpdate = async () => {
    if (!nicknameInput.trim()) {
      alert("닉네임을 입력해주세요.");
      return;
    }

    try {
      const response = await api.put("/api/users/me", {
        displayName: nicknameInput // MemberUpdateRequestDto 필드명 일치
      });

      const updatedData = response.data;
      const updatedUser = { ...user, displayName: updatedData.displayName };

      setUser(updatedUser);
      localStorage.setItem("user", JSON.stringify(updatedUser));

      // 🌟 핵심: 새로 발급된 토큰을 로컬 스토리지에 덮어쓰기!
      if (updatedData.token) {
        localStorage.setItem("token", updatedData.token);
      }

      alert("닉네임이 성공적으로 변경되었습니다.");
    } catch (error: any) {
      console.error("닉네임 변경 실패:", error);
      alert(error.response?.data?.message || "닉네임 변경에 실패했습니다.");
    }
  };

  // ==========================================
  // 📍 2. 나의 분실물 연동
  // ==========================================
  const fetchMyItems = async () => {
    setIsLoadingItems(true);
    try {
      const response = await api.get('/api/markers/me');
      setMyItems(response.data.markers || []);
    } catch (error) {
      console.error("나의 분실물 목록을 불러오지 못했습니다.", error);
    } finally {
      setIsLoadingItems(false);
    }
  };

  const handleResolveItem = async (markerId: string) => {
    if (!window.confirm("물건을 찾으셨나요? '찾음 완료' 처리하시겠습니까?")) return;

    try {
      await api.patch(`/api/markers/${markerId}/status`, { status: "RESOLVED" });
      alert("찾음 처리되었습니다. 축하합니다! 🎉");
      fetchMyItems();
    } catch (error: any) {
      console.error("상태 변경 실패:", error);
      alert(error.response?.data?.message || "상태 변경에 실패했습니다.");
    }
  };

  const handleDeleteItem = async (markerId: string) => {
    if (!window.confirm("정말로 이 분실물 마커를 삭제하시겠습니까? 이 작업은 되돌릴 수 없습니다.")) return;

    try {
      await api.delete(`/api/markers/${markerId}`);
      alert("삭제되었습니다.");
      fetchMyItems();
    } catch (error: any) {
      console.error("삭제 실패:", error);
      alert(error.response?.data?.message || "삭제에 실패했습니다.");
    }
  };

  // ==========================================
  // 🔒 3. 보안 및 계정 연동 (비밀번호 변경 / 탈퇴)
  // ==========================================
  const handlePasswordChange = async () => {
    if (!currentPassword || !newPassword || !newPasswordConfirm) {
      alert("모든 비밀번호 필드를 입력해주세요.");
      return;
    }
    if (newPassword !== newPasswordConfirm) {
      alert("새 비밀번호와 비밀번호 확인이 일치하지 않습니다.");
      return;
    }

    try {
      await api.put("/api/users/password", {
        currentPassword,
        newPassword
      });
      alert("비밀번호가 성공적으로 변경되었습니다.");
      setCurrentPassword("");
      setNewPassword("");
      setNewPasswordConfirm("");
    } catch (error: any) {
      console.error("비밀번호 변경 실패:", error);
      alert(error.response?.data?.message || "비밀번호 변경에 실패했습니다. 현재 비밀번호를 확인해주세요.");
    }
  };

  const handleDeleteAccount = async () => {
    const confirmDelete = window.confirm(
      "정말로 탈퇴하시겠습니까? 모든 데이터가 삭제되며 이 작업은 되돌릴 수 없습니다."
    );
    if (!confirmDelete) return;

    try {
      await api.delete("/api/users/me");
      alert("회원 탈퇴가 완료되었습니다. 이용해 주셔서 감사합니다.");

      // 로그아웃 처리 (로컬 스토리지 비우기)
      localStorage.removeItem("token");
      localStorage.removeItem("user");
      navigate("/login");
    } catch (error: any) {
      console.error("회원 탈퇴 실패:", error);
      alert(error.response?.data?.message || "회원 탈퇴 처리에 실패했습니다.");
    }
  };

  // ==========================================
  // 🚨 4. 관리자 전용 기능 (어드민 판별 및 수동 동기화)
  // ==========================================
  const isAdmin = user?.role === "ADMIN" || user?.role === "ROLE_ADMIN";

  const handleForceSync = async () => {
    if (!window.confirm("수동으로 전국 분실물 동기화를 시작하시겠습니까?\n(서버 백그라운드에서 실행됩니다)")) return;

    setIsSyncing(true);
    try {
      const response = await api.post("/api/police-stations/admin/force-sync");
      alert(response.data); // 백엔드에서 보낸 성공 메시지 출력
    } catch (error: any) {
      console.error("수동 동기화 실패:", error);
      alert(error.response?.data?.message || "동기화 요청에 실패했습니다.");
    } finally {
      setIsSyncing(false);
    }
  };

  const handleForceAllSync = async () => {
      if (!window.confirm("수동으로 전국 분실물 동기화를 시작하시겠습니까?\n(서버 백그라운드에서 실행됩니다)")) return;

      setIsSyncing(true);
      try {
        const response = await api.post("/api/police-stations/admin/force-sync-all");
        alert(response.data); // 백엔드에서 보낸 성공 메시지 출력
      } catch (error: any) {
        console.error("수동 동기화 실패:", error);
        alert(error.response?.data?.message || "동기화 요청에 실패했습니다.");
      } finally {
        setIsSyncing(false);
      }
    };

  // ==========================================

  if (!user) return <div className="p-8 text-center">로딩 중...</div>;

  // 백엔드 provider 필드 (LOCAL, GOOGLE, KAKAO, NAVER 등) 확인
  const isOAuthUser = user.provider && user.provider.toUpperCase() !== "LOCAL";

  return (
    <div className="size-full overflow-y-auto bg-gray-50 flex flex-col items-center">
      {/* 상단 탭 네비게이션 */}
      <div className="w-full max-w-3xl bg-white border-b px-4 flex gap-6 pt-4 sticky top-0 z-10">
        <button onClick={() => setActiveTab("profile")} className={`pb-3 font-medium transition-colors ${activeTab === "profile" ? "border-b-2 border-blue-600 text-blue-600" : "text-gray-500"}`}>내 정보</button>
        <button onClick={() => setActiveTab("myItems")} className={`pb-3 font-medium transition-colors ${activeTab === "myItems" ? "border-b-2 border-blue-600 text-blue-600" : "text-gray-500"}`}>나의 분실물</button>
        <button onClick={() => setActiveTab("security")} className={`pb-3 font-medium transition-colors ${activeTab === "security" ? "border-b-2 border-blue-600 text-blue-600" : "text-gray-500"}`}>보안</button>

        {/* 🌟 관리자일 때만 노출되는 탭 */}
        {isAdmin && (
          <button
            onClick={() => setActiveTab("admin")}
            className={`pb-3 font-bold transition-colors ${activeTab === "admin" ? "border-b-2 border-red-600 text-red-600" : "text-red-300 hover:text-red-500"}`}
          >
            관리자 툴
          </button>
        )}
      </div>

      <div className="w-full max-w-3xl p-6 space-y-6">

        {/* 1. 내 정보 탭 */}
        {activeTab === "profile" && (
          <div className="bg-white p-6 rounded-lg shadow space-y-6">
            <h2 className="text-xl font-bold flex items-center gap-2"><User className="w-6 h-6 text-blue-600"/> 프로필 설정</h2>

            <div className="flex flex-col items-center gap-3">
              <div className="relative">
                <img src={user.profileImage || "https://placehold.co/100x100?text=Profile"} alt="프로필" className="w-24 h-24 rounded-full object-cover border" />
                <label className="absolute bottom-0 right-0 p-2 bg-white rounded-full shadow border hover:bg-gray-50 cursor-pointer">
                  <Camera className="w-4 h-4 text-gray-600" />
                  <input type="file" accept="image/*" className="hidden" onChange={handleProfileImageUpload} />
                </label>
              </div>
            </div>

            <div className="space-y-4">
              <div>
                <label className="block text-sm font-medium text-gray-700 mb-1">이메일 (로그인 계정)</label>
                <div className="flex gap-2 items-center">
                  <input type="text" value={user.email || ""} readOnly className="w-full px-3 py-2 border rounded-lg bg-gray-100 text-gray-500" />
                  {isOAuthUser && <span className="bg-yellow-100 text-yellow-800 text-xs px-2 py-1 rounded font-bold uppercase">{user.provider}</span>}
                </div>
              </div>
              <div>
                <label className="block text-sm font-medium text-gray-700 mb-1">닉네임</label>
                <input
                  type="text"
                  value={nicknameInput}
                  onChange={(e) => setNicknameInput(e.target.value)}
                  className="w-full px-3 py-2 border rounded-lg focus:ring-2 focus:ring-blue-500"
                />
              </div>
              <button onClick={handleProfileUpdate} className="w-full bg-blue-600 text-white py-2 rounded-lg hover:bg-blue-700">
                변경사항 저장
              </button>
            </div>
          </div>
        )}

        {/* 2. 나의 분실물 탭 */}
        {activeTab === "myItems" && (
          <div className="bg-white p-6 rounded-lg shadow space-y-4">
            <h2 className="text-xl font-bold flex items-center gap-2"><MapPin className="w-6 h-6 text-blue-600"/> 내가 등록한 분실물</h2>

            {isLoadingItems ? (
              <div className="text-center py-8"><div className="animate-spin rounded-full h-8 w-8 border-b-2 border-blue-600 mx-auto"></div></div>
            ) : myItems.length === 0 ? (
              <div className="text-center text-gray-500 py-10 bg-gray-50 rounded-lg border border-dashed">
                등록한 분실물이 없습니다.
              </div>
            ) : (
              <div className="space-y-3">
                {myItems.map((item) => (
                  <div key={item.id} className={`border rounded-lg p-4 flex gap-4 items-center transition-all ${item.status === 'RESOLVED' ? 'bg-gray-50 opacity-70' : 'bg-white'}`}>
                    <img
                      src={item.images && item.images.length > 0 ? item.images[0] : "https://via.placeholder.com/80"}
                      className="w-20 h-20 rounded-lg object-cover border"
                      alt={item.name}
                    />
                    <div className="flex-1 min-w-0">
                      <div className="font-bold text-lg flex items-center gap-2 truncate">
                        {item.name}
                        {item.status === 'RESOLVED' && <span className="text-xs font-medium bg-gray-200 text-gray-600 px-2 py-0.5 rounded shrink-0">찾음 완료</span>}
                      </div>
                      <div className="text-sm text-gray-500 mt-1 truncate">{item.location}</div>
                      <div className="text-xs text-gray-400 mt-1">{item.lostDate} 등록</div>
                    </div>

                    <div className="flex flex-col gap-2 shrink-0">
                      {item.status !== 'RESOLVED' && (
                        <button onClick={() => handleResolveItem(item.id)} className="flex items-center justify-center gap-1 text-sm bg-green-50 text-green-600 px-3 py-1.5 rounded hover:bg-green-100 transition-colors">
                          <CheckCircle className="w-4 h-4"/> 찾음
                        </button>
                      )}
                      <button onClick={() => handleDeleteItem(item.id)} className="flex items-center justify-center gap-1 text-sm bg-red-50 text-red-600 px-3 py-1.5 rounded hover:bg-red-100 transition-colors">
                        <Trash2 className="w-4 h-4"/> 삭제
                      </button>
                    </div>
                  </div>
                ))}
              </div>
            )}
          </div>
        )}

        {/* 3. 보안 탭 */}
        {activeTab === "security" && (
          <div className="bg-white p-6 rounded-lg shadow space-y-6">
            <h2 className="text-xl font-bold flex items-center gap-2"><Lock className="w-6 h-6 text-blue-600"/> 보안 및 계정</h2>

            {/* 🌟 소셜 로그인 유저가 아닐(LOCAL) 때만 비밀번호 변경 영역 렌더링 */}
            {!isOAuthUser && (
              <div className="space-y-4 border-b pb-6">
                <h3 className="font-medium text-gray-800">비밀번호 변경</h3>
                <input
                  type="password"
                  placeholder="현재 비밀번호"
                  value={currentPassword}
                  onChange={(e) => setCurrentPassword(e.target.value)}
                  className="w-full px-3 py-2 border rounded-lg focus:ring-2 focus:ring-blue-500"
                />
                <input
                  type="password"
                  placeholder="새 비밀번호"
                  value={newPassword}
                  onChange={(e) => setNewPassword(e.target.value)}
                  className="w-full px-3 py-2 border rounded-lg focus:ring-2 focus:ring-blue-500"
                />
                <input
                  type="password"
                  placeholder="새 비밀번호 확인"
                  value={newPasswordConfirm}
                  onChange={(e) => setNewPasswordConfirm(e.target.value)}
                  className="w-full px-3 py-2 border rounded-lg focus:ring-2 focus:ring-blue-500"
                />
                <button onClick={handlePasswordChange} className="w-full bg-blue-600 text-white py-2 rounded-lg hover:bg-blue-700">
                  비밀번호 변경
                </button>
              </div>
            )}

            {/* 🌟 회원 탈퇴 영역은 모든 유저에게 공통 노출 */}
            <div className="pt-2">
              <h3 className="font-medium text-red-600 mb-2">위험 구역</h3>
              <button onClick={handleDeleteAccount} className="w-full border border-red-200 text-red-600 py-2 rounded-lg hover:bg-red-50 transition-colors">
                회원 탈퇴
              </button>
            </div>
          </div>
        )}
      </div>
      {/* 4. 🚨 관리자 전용 탭 */}
      {activeTab === "admin" && isAdmin && (
        <div className="bg-white p-6 rounded-lg shadow space-y-6 border border-red-100">
          <h2 className="text-xl font-bold flex items-center gap-2 text-red-600">
            <Settings className="w-6 h-6"/> 관리자 전용 도구
          </h2>

          <div className="p-5 bg-red-50 rounded-lg border border-red-200">
            <h3 className="font-bold text-red-800 mb-2">경찰청 분실물 데이터 강제 동기화</h3>
            <p className="text-sm text-red-600 mb-4">
              새벽 3시에 자동으로 동작하는 정기 동기화(과거 데이터 청소 + 최근 3일치 신규 수집)를 즉시 백그라운드에서 실행합니다. 진행 완료 여부는 서버 로그에서 확인할 수 있습니다.
            </p>
            <button
              onClick={handleForceSync}
              disabled={isSyncing}
              className="bg-red-600 text-white px-5 py-2.5 rounded-lg hover:bg-red-700 transition-colors disabled:bg-red-400 font-medium flex items-center gap-2"
            >
              {isSyncing ? (
                <>
                  <div className="animate-spin rounded-full h-4 w-4 border-2 border-white border-t-transparent"></div>
                  동기화 요청 중...
                </>
              ) : (
                "전국 분실물 수동 동기화 실행"
              )}
            </button>
            <p className="text-sm text-red-600 mb-4">
              현재 기준 90일 이전 데이터를 즉시 백그라운드에서 실행합니다. 진행 완료 여부는 서버 로그에서 확인할 수 있습니다.
            </p>
            <button
              onClick={handleForceAllSync}
              disabled={isSyncing}
              className="bg-red-600 text-white px-5 py-2.5 rounded-lg hover:bg-red-700 transition-colors disabled:bg-red-400 font-medium flex items-center gap-2"
            >
              {isSyncing ? (
                <>
                  <div className="animate-spin rounded-full h-4 w-4 border-2 border-white border-t-transparent"></div>
                  동기화 요청 중...
                </>
              ) : (
                "전국 분실물 과거 90일어치 동기화 실행"
              )}
            </button>
          </div>
        </div>
      )}
    </div>
  );
}