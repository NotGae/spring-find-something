import { useState, useRef, useEffect, useCallback } from "react";
import { motion } from "motion/react";
import { X, ChevronLeft, ChevronRight, MessageSquare, ImageOff, Phone } from "lucide-react"; // 🌟 Phone 아이콘 추가
import { useNavigate } from "react-router-dom";
import api from "../utils/axiosInstance";

interface LostItem {
  id: string;
  name: string;
  description: string;
  category: string;
  images: string[];
  lostDate: string;
  location: string;
  userId?: string;
  displayName?: string;
}

interface MarkerData {
  id: string;
  position: { lat: number; lng: number };
  name: string;
  type: "police" | "user";
  category?: string;
  itemInfo?: LostItem;
  lastSyncedAt?: string;
  tel?: string;
  userId?: string;
}

interface MarkerPopupProps {
  marker: MarkerData;
  onClose: () => void;
}

export default function MarkerPopup({ marker, onClose }: MarkerPopupProps) {
  const navigate = useNavigate();

  // 1. 현재 로그인한 유저 정보 가져오기
  const userString = localStorage.getItem("user");
  const currentUser = userString ? JSON.parse(userString) : null;
  const currentUserId = currentUser?.id;

  const itemInfo = marker.itemInfo;

  // 2. 이 마커가 내 마커인지 판별
  const isMyMarker = String(currentUserId) === String(itemInfo?.userId || marker.userId);

  const [currentImageIndex, setCurrentImageIndex] = useState(0);

  // 무한 스크롤을 위한 상태들
  const [displayedItems, setDisplayedItems] = useState<LostItem[]>([]);
  const [page, setPage] = useState(1);
  const [isLoading, setIsLoading] = useState(false);
  const [hasMore, setHasMore] = useState(true);
  const loaderRef = useRef<HTMLDivElement>(null);

  // 동기화 버튼(On-Demand)을 위한 상태
  const [isSyncing, setIsSyncing] = useState(false);
  const [isSyncedToday, setIsSyncedToday] = useState(false);
  const [lastSynced, setLastSynced] = useState<string | undefined>(marker.lastSyncedAt);

  // 찰나의 틈도 허용하지 않는 동기적 잠금장치 (Strict Mode 방어)
  const isFetchingRef = useRef(false);

  const ITEMS_PER_PAGE = 30;

  // 🌟 경찰서/지구대/파출소 판별 및 전화번호 반환 로직
  const getPhoneNumber = () => {
    if (marker.type !== "police") return "";

    // 이름에 지구대, 파출소, 치안센터가 포함되어 있고 tel 데이터가 존재하면 해당 번호 반환
    if (
      (marker.name.includes("지구대") || marker.name.includes("파출소") || marker.name.includes("치안센터")) &&
      marker.tel
    ) {
      return marker.tel;
    }

    // 경찰서이거나 전화번호 정보가 없으면 무조건 112
    return "112";
  };

  const phoneNumber = getPhoneNumber();

  // 백엔드에서 페이징된 데이터를 가져오는 함수
  const fetchPoliceItems = useCallback(async (pageNumber: number) => {
    if (isFetchingRef.current) return;

    isFetchingRef.current = true;
    setIsLoading(true);

    try {
      const response = await api.get(`/api/markers/police/${marker.id}/items`, {
        params: {
          page: pageNumber,
          size: ITEMS_PER_PAGE
        },
        timeout: 15000
      });

      const responseData = response.data;
      const sliceData = responseData.items || responseData;

      const newItems = sliceData.content || sliceData || [];
      const nextExists = sliceData.hasNext ?? (newItems.length === ITEMS_PER_PAGE);

      setDisplayedItems((prev) => {
        if (pageNumber === 1) return newItems;

        const prevIds = new Set(prev.map((item) => item.id));
        const uniqueNewItems = newItems.filter((item: LostItem) => !prevIds.has(item.id));

        return [...prev, ...uniqueNewItems];
      });

      setPage(pageNumber);
      setHasMore(nextExists);

    } catch (error) {
      console.error("경찰서 분실물 데이터를 불러오는데 실패했습니다.", error);
      if (pageNumber === 1) setDisplayedItems([]);
      setHasMore(false);
    } finally {
      isFetchingRef.current = false;
      setIsLoading(false);
    }
  }, [marker.id]);

  // 마커 초기화 시 호출
  useEffect(() => {
    if (marker.type === "police") {
      setDisplayedItems([]);
      setPage(1);
      setHasMore(true);
      setIsSyncedToday(false); // 다른 경찰서 클릭 시 동기화 버튼 상태도 초기화
      fetchPoliceItems(1);
    }
  }, [marker.id, fetchPoliceItems]);

  // 무한 스크롤 Observer
  useEffect(() => {
    if (marker.type !== "police" || isLoading || !hasMore || displayedItems.length === 0) return;

    const observer = new IntersectionObserver(
      (entries) => {
        if (entries[0].isIntersecting) {
          fetchPoliceItems(page + 1);
        }
      },
      { threshold: 0.5 }
    );

    if (loaderRef.current) {
      observer.observe(loaderRef.current);
    }

    return () => observer.disconnect();
  }, [hasMore, page, isLoading, marker.type, fetchPoliceItems, displayedItems.length]);

  // 사용자 요청(On-Demand) 동기화 핸들러
    // 사용자 요청(On-Demand) 동기화 핸들러
    const handleSyncClick = async () => {
      setIsSyncing(true);

      try {
        const response = await api.post(`/api/police-stations/${marker.id}/sync`);

        alert(`✅ ${response.data}`);
        setIsSyncedToday(true);

        const now = new Date();
        const formattedDate = `${now.getFullYear()}-${String(now.getMonth() + 1).padStart(2, '0')}-${String(now.getDate()).padStart(2, '0')} ${String(now.getHours()).padStart(2, '0')}:${String(now.getMinutes()).padStart(2, '0')}`;
        setLastSynced(formattedDate);

        setDisplayedItems([]);
        setPage(1);
        setHasMore(true);
        fetchPoliceItems(1);

      } catch (error: any) {
        // 🌟 1. 백엔드의 ErrorResponse JSON에서 message 추출 (폴백 메시지 포함)
        const errorMessage = error.response?.data?.message || "서버와 통신 중 오류가 발생했습니다.";

        if (error.response && error.response.status === 400) {
          // 하루 1번 제한 (비즈니스 로직)
          alert(`ℹ️ ${errorMessage}`);
          setIsSyncedToday(true);
        } else if (error.response && error.response.status === 429) {
           alert(`${errorMessage}`);
        } else {
           alert(`${errorMessage}`);
        }
      } finally {
        setIsSyncing(false);
      }
    };

  const handleChatClick = async (item: LostItem) => {
    try {
      const response = await api.post('/api/chats', {
        markerId: item.id,
        userId: item.userId
      });

      const chatId = response.data.chatRoomId;

      if (!chatId || chatId === "undefined") {
        alert("채팅방 ID를 확인할 수 없습니다. 콘솔(F12)을 확인해 주세요.");
        return;
      }

      navigate(`/chats/${chatId}`);
    } catch (error) {
      console.error("채팅방을 생성하지 못했습니다.", error);
    }
  };

  const nextImage = () => {
    const images = itemInfo?.images || [];
    if (images.length === 0) return;
    setCurrentImageIndex((prev) => (prev + 1) % images.length);
  };

  const prevImage = () => {
    const images = itemInfo?.images || [];
    if (images.length === 0) return;
    setCurrentImageIndex((prev) => (prev - 1 + images.length) % images.length);
  };

  return (
    <motion.div
      initial={{ opacity: 0 }}
      animate={{ opacity: 1 }}
      exit={{ opacity: 0 }}
      className="fixed inset-0 bg-black/50 z-20 flex items-center justify-center p-4"
      onClick={onClose}
    >
      <motion.div
        initial={{ scale: 0.9, opacity: 0 }}
        animate={{ scale: 1, opacity: 1 }}
        exit={{ scale: 0.9, opacity: 0 }}
        className="bg-white rounded-lg shadow-xl max-w-2xl w-full max-h-[80vh] flex flex-col"
        onClick={(e) => e.stopPropagation()}
      >
        {/* 헤더 */}
        <div className="flex items-center justify-between p-4 border-b shrink-0">
          {/* 🌟 마커 이름과 전화걸기 버튼을 나란히 배치 */}
          <div className="flex items-center gap-3">
            <h2 className="text-lg font-bold">{marker.name}</h2>
            {marker.type === "police" && (
              <a
                href={`tel:${phoneNumber}`}
                className="flex items-center gap-1.5 px-3 py-1.5 bg-green-50 text-green-700 rounded-full text-sm font-medium hover:bg-green-100 transition-colors shadow-sm"
                onClick={(e) => e.stopPropagation()}
              >
                <Phone className="w-3.5 h-3.5" />
                {/* 🌟 "전화하기" 대신 실제 전화번호가 바로 출력되도록 수정 */}
                {phoneNumber}
              </a>
            )}
          </div>

          <button
            onClick={onClose}
            className="p-1 hover:bg-gray-100 rounded-full transition-colors"
          >
            <X className="w-5 h-5" />
          </button>
        </div>

        {/* 콘텐츠 영역 */}
        <div className="overflow-y-auto flex-1">
          {marker.type === "police" ? (
            <div className="p-4">

              {/* 최신 분실물 가져오기 버튼 영역 */}
              <div className="mb-4 flex justify-end">
                <div className="flex flex-col items-end">
                  <button
                    onClick={handleSyncClick}
                    disabled={isSyncing || isSyncedToday}
                    className={`px-4 py-2 rounded-lg text-sm font-medium flex items-center gap-2 transition-colors ${
                      isSyncedToday
                        ? "bg-gray-100 text-gray-500 cursor-not-allowed"
                        : "bg-blue-50 text-blue-600 hover:bg-blue-100"
                    }`}
                  >
                    {isSyncing ? (
                      <>
                        <div className="animate-spin rounded-full h-4 w-4 border-b-2 border-blue-600"></div>
                        가져오는 중...
                      </>
                    ) : isSyncedToday ? (
                      "✨ 오늘 최신화 완료"
                    ) : (
                      "🔄 최신 분실물 가져오기"
                    )}
                  </button>
                  <div className="text-xs text-gray-500 mt-2 flex items-center gap-1">
                    <span>마지막 업데이트:</span>
                    <span className="font-medium text-gray-700">
                      {lastSynced ? lastSynced.replace("T", " ").substring(0, 16) : "기록 없음"}
                    </span>
                  </div>
                </div>
              </div>

              {/* 경찰서 마커 - 분실물 목록 */}
              <div className="grid gap-3">
                {displayedItems.map((item, index) => (
                  <div
                    key={`${item.id}-${index}`}
                    className="flex gap-3 p-3 border rounded-lg hover:bg-gray-50 transition-colors"
                  >
                    {item.images && item.images.length > 0 ? (
                      <img
                        src={item.images[0]}
                        alt={item.name}
                        className="w-20 h-20 object-cover rounded shrink-0"
                      />
                    ) : (
                      <div className="w-20 h-20 bg-gray-100 border border-gray-200 rounded flex items-center justify-center shrink-0">
                        <ImageOff className="w-8 h-8 text-gray-400" />
                      </div>
                    )}
                    <div className="flex-1">
                      <div className="font-medium">{item.name}</div>
                      <div className="text-sm text-gray-600 line-clamp-2">
                        {item.description}
                      </div>
                      <div className="text-xs text-gray-500 mt-1">
                        <span className="inline-block bg-blue-100 text-blue-700 px-2 py-0.5 rounded mr-2">
                          {item.category}
                        </span>
                        {item.lostDate}
                      </div>
                    </div>
                  </div>
                ))}
              </div>

              {/* 무한 스크롤 로더 */}
              <div ref={loaderRef} className="flex justify-center py-6">
                {isLoading && (
                  <div className="animate-spin rounded-full h-8 w-8 border-b-2 border-blue-600"></div>
                )}
                {!hasMore && displayedItems.length > 0 && (
                  <div className="text-sm text-gray-500">모든 항목을 불러왔습니다</div>
                )}
                {!hasMore && displayedItems.length === 0 && !isLoading && (
                  <div className="text-sm text-gray-500">보관 중인 분실물이 없습니다.</div>
                )}
              </div>
            </div>
          ) : (
            // 유저 마커 - 상세 정보
            itemInfo && (
              <div className="p-4">
                {/* 이미지 갤러리 */}
                <div className="relative mb-4">
                  {itemInfo.images.length > 0 ? (
                    <img
                      src={itemInfo.images[currentImageIndex]}
                      alt={itemInfo.name}
                      className="w-full h-64 object-cover rounded-lg"
                    />
                  ) : (
                    <div className="w-full h-64 bg-gray-100 border border-gray-200 rounded-lg flex items-center justify-center">
                      <ImageOff className="w-12 h-12 text-gray-400" />
                    </div>
                  )}

                  {itemInfo.images.length > 1 && (
                    <>
                      <button
                        onClick={prevImage}
                        className="absolute left-2 top-1/2 -translate-y-1/2 bg-black/50 text-white p-2 rounded-full hover:bg-black/70 transition-colors"
                      >
                        <ChevronLeft className="w-5 h-5" />
                      </button>
                      <button
                        onClick={nextImage}
                        className="absolute right-2 top-1/2 -translate-y-1/2 bg-black/50 text-white p-2 rounded-full hover:bg-black/70 transition-colors"
                      >
                        <ChevronRight className="w-5 h-5" />
                      </button>

                      {/* 이미지 인디케이터 */}
                      <div className="absolute bottom-2 left-1/2 -translate-x-1/2 flex gap-1">
                        {itemInfo.images.map((_, index) => (
                          <div
                            key={index}
                            className={`w-2 h-2 rounded-full transition-colors ${
                              index === currentImageIndex
                                ? "bg-white"
                                : "bg-white/50"
                            }`}
                          />
                        ))}
                      </div>
                    </>
                  )}
                </div>

                {/* 상세 정보 */}
                <div className="space-y-3">
                  <div>
                    <h3 className="font-bold text-lg">{itemInfo.name}</h3>
                    <span className="inline-block bg-blue-100 text-blue-700 px-2 py-1 rounded text-sm mt-1">
                      {itemInfo.category}
                    </span>
                  </div>

                  <div>
                    <div className="text-sm text-gray-600 mb-1">설명</div>
                    <p className="text-gray-800">{itemInfo.description}</p>
                  </div>

                  <div className="grid grid-cols-2 gap-3 text-sm">
                    <div>
                      <div className="text-gray-600 mb-1">분실 날짜</div>
                      <div className="text-gray-800">{itemInfo.lostDate}</div>
                    </div>
                    <div>
                      <div className="text-gray-600 mb-1">분실 장소</div>
                      <div className="text-gray-800">{itemInfo.location}</div>
                    </div>
                  </div>

                  <div>
                    <div className="text-sm text-gray-600 mb-1">등록자</div>
                    <div className="text-gray-800">{itemInfo.displayName}</div>
                  </div>

                  {!isMyMarker ? (
                    <button
                      onClick={() => handleChatClick(itemInfo!)}
                      className="w-full bg-blue-600 text-white py-3 rounded-lg hover:bg-blue-700 transition-colors flex items-center justify-center gap-2"
                    >
                      <MessageSquare className="w-5 h-5" />
                      채팅하기
                    </button>
                  ) : (
                    <div className="w-full bg-gray-100 text-gray-500 py-3 rounded-lg text-center font-medium flex items-center justify-center gap-2">
                      내가 등록한 분실물
                    </div>
                  )}
                </div>
              </div>
            )
          )}
        </div>
      </motion.div>
    </motion.div>
  );
}