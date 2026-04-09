import { useState, useRef, useEffect, useCallback } from "react";
import { motion } from "motion/react";
import { X, ChevronLeft, ChevronRight, MessageSquare, ImageOff } from "lucide-react";
import { useNavigate } from "react-router-dom"; // react-router-dom을 사용하신다면 변경 확인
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

  // 2. 이 마커가 내 마커인지 판별
  const isMyMarker = String(currentUserId) === String(marker.itemInfo?.userId || marker.userId);

  const [currentImageIndex, setCurrentImageIndex] = useState(0);

  // 🌟 실제 서버 연동 무한 스크롤을 위한 상태들
  const [displayedItems, setDisplayedItems] = useState<LostItem[]>([]);
  const [page, setPage] = useState(1);
  const [isLoading, setIsLoading] = useState(false);
  const [hasMore, setHasMore] = useState(true);
  const loaderRef = useRef<HTMLDivElement>(null);

  // 🌟 핵심 1: 찰나의 틈도 허용하지 않는 동기적 잠금장치 (Strict Mode 방어)
  const isFetchingRef = useRef(false);

  const ITEMS_PER_PAGE = 30;

  // 🌟 백엔드에서 페이징된 데이터를 가져오는 함수
  const fetchPoliceItems = useCallback(async (pageNumber: number) => {
    // 문이 잠겨있으면 즉시 돌아감
    if (isFetchingRef.current) return;

    isFetchingRef.current = true; // 즉시 문 잠금
    setIsLoading(true);

    try {
      // 백엔드 페이징 API 호출
      const response = await api.get(`/api/markers/police/${marker.id}/items`, {
        params: {
          page: pageNumber,
          size: ITEMS_PER_PAGE
        },
        // 경찰서 데이터 조회는 오래 걸릴 수 있으므로 15초 넉넉하게 대기
        timeout: 15000
      });

      // Spring Data JPA의 Page 객체 형태({ content: [...], last: boolean }) 또는 일반 리스트 형태 대응
      const newItems = response.data.items || response.data.content || response.data || [];
      const isLastPage = response.data.last ?? (newItems.length < ITEMS_PER_PAGE);

      setDisplayedItems((prev) => {
        if (pageNumber === 1) return newItems;

        // 🌟 핵심 2: 백엔드에서 중복 데이터가 오더라도 무시하는 2중 방어막
        const prevIds = new Set(prev.map((item) => item.id));
        const uniqueNewItems = newItems.filter((item: LostItem) => !prevIds.has(item.id));

        return [...prev, ...uniqueNewItems];
      });

      setPage(pageNumber);
      setHasMore(!isLastPage); // 마지막 페이지가 아니면 더 불러올 수 있음

    } catch (error) {
      console.error("경찰서 분실물 데이터를 불러오는데 실패했습니다.", error);
      if (pageNumber === 1) setDisplayedItems([]);
      setHasMore(false);
    } finally {
      // 모든 작업이 끝나면 문 잠금 해제
      isFetchingRef.current = false;
      setIsLoading(false);
    }
  }, [marker.id]); // 의존성 배열에서 isLoading 제거

  // 🌟 경찰서 마커 클릭 시(혹은 마커가 변경될 때) 초기화 및 첫 페이지 호출
  useEffect(() => {
    if (marker.type === "police") {
      setDisplayedItems([]);
      setPage(1);
      setHasMore(true);
      fetchPoliceItems(1);
    }
  }, [marker.id, fetchPoliceItems]); // marker.id가 바뀔 때만 실행되도록 분리

  // 🌟 무한 스크롤 Observer
  useEffect(() => {
    // 🌟 핵심 3: displayedItems.length === 0 일 때는 옵저버 작동 차단!
    if (marker.type !== "police" || isLoading || !hasMore || displayedItems.length === 0) return;

    const observer = new IntersectionObserver(
      (entries) => {
        // 로더(바닥)가 화면에 보이면 다음 페이지 호출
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

  const handleChatClick = async (item: LostItem) => {
    try {
      const response = await api.post('/api/chats', {
        markerId: item.id,
        userId: item.itemInfo ? item.itemInfo.userId : item.userId
      });

      // 🌟 백엔드 응답 키값이 chatId, id, chatRoomId 중 무엇이든 다 잡아냅니다.
      // 만약 response.data 자체가 문자열 ID라면 그것을 그대로 씁니다.
      const chatId = response.data.chatId || response.data.id || response.data.chatRoomId || response.data;

      // 🌟 방어 로직: ID를 못 찾았으면 이동하지 않고 경고창을 띄웁니다.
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
    const images = marker.itemInfo?.images || [];
    setCurrentImageIndex((prev) => (prev + 1) % images.length);
  };

  const prevImage = () => {
    const images = marker.itemInfo?.images || [];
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
          <h2 className="text-lg font-bold">{marker.name}</h2>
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
            // 경찰서 마커 - 분실물 목록 (서버 연동형 무한 스크롤)
            <div className="p-4">
              <div className="grid gap-3">
                {displayedItems.map((item, index) => (
                  <div
                    key={`${item.id}-${index}`} // 🌟 중복 데이터가 와도 터지지 않도록 index 조합 방어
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

              {/* 무한 스크롤 로더 (화면에 보이면 fetch 로직 실행됨) */}
              <div ref={loaderRef} className="flex justify-center py-6">
                {isLoading && (
                  <div className="animate-spin rounded-full h-8 w-8 border-b-2 border-blue-600"></div>
                )}
                {!hasMore && displayedItems.length > 0 && (
                  <div className="text-sm text-gray-500">모든 항목을 불러왔습니다</div>
                )}
                {!hasMore && displayedItems.length === 0 && (
                  <div className="text-sm text-gray-500">보관 중인 분실물이 없습니다.</div>
                )}
              </div>
            </div>
          ) : (
            // 유저 마커 - 상세 정보
            marker.itemInfo && (
              <div className="p-4">
                {/* 이미지 갤러리 */}
                <div className="relative mb-4">
                  <img
                    src={marker.itemInfo.images[currentImageIndex]}
                    alt={marker.itemInfo.name}
                    className="w-full h-64 object-cover rounded-lg"
                  />

                  {marker.itemInfo.images.length > 1 && (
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
                        {marker.itemInfo.images.map((_, index) => (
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
                    <h3 className="font-bold text-lg">{marker.itemInfo.name}</h3>
                    <span className="inline-block bg-blue-100 text-blue-700 px-2 py-1 rounded text-sm mt-1">
                      {marker.itemInfo.category}
                    </span>
                  </div>

                  <div>
                    <div className="text-sm text-gray-600 mb-1">설명</div>
                    <p className="text-gray-800">{marker.itemInfo.description}</p>
                  </div>

                  <div className="grid grid-cols-2 gap-3 text-sm">
                    <div>
                      <div className="text-gray-600 mb-1">분실 날짜</div>
                      <div className="text-gray-800">{marker.itemInfo.lostDate}</div>
                    </div>
                    <div>
                      <div className="text-gray-600 mb-1">분실 장소</div>
                      <div className="text-gray-800">{marker.itemInfo.location}</div>
                    </div>
                  </div>

                  <div>
                    <div className="text-sm text-gray-600 mb-1">등록자</div>
                    <div className="text-gray-800">{marker.itemInfo.displayName}</div>
                  </div>

                  {/* 🌟 조건부 렌더링: 내 마커일 때는 채팅 버튼 숨김 처리 */}
                  {!isMyMarker ? (
                    <button
                      onClick={() => handleChatClick(marker.itemInfo!)}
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