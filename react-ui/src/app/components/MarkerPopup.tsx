import { useState, useRef, useEffect } from "react";
import { motion } from "motion/react";
import { X, ChevronLeft, ChevronRight, MessageSquare } from "lucide-react";
import { useNavigate } from "react-router-dom";

interface LostItem {
  id: string;
  name: string;
  description: string;
  category: string;
  images: string[];
  lostDate: string;
  location: string;
  userId?: string;
  userName?: string;
}

interface MarkerData {
  id: string;
  position: { lat: number; lng: number };
  name: string;
  type: "police" | "user";
  category?: string;
  items?: LostItem[];
  itemInfo?: LostItem;
}

interface MarkerPopupProps {
  marker: MarkerData;
  onClose: () => void;
}

export default function MarkerPopup({ marker, onClose }: MarkerPopupProps) {
  const navigate = useNavigate();
  const [currentImageIndex, setCurrentImageIndex] = useState(0);
  const [displayedItems, setDisplayedItems] = useState<LostItem[]>([]);
  const [page, setPage] = useState(1);
  const [hasMore, setHasMore] = useState(true);
  const loaderRef = useRef<HTMLDivElement>(null);

  const ITEMS_PER_PAGE = 10;

  // 경찰서 마커인 경우 무한 스크롤 초기화
  useEffect(() => {
    if (marker.type === "police" && marker.items) {
      setDisplayedItems(marker.items.slice(0, ITEMS_PER_PAGE));
      setPage(1);
      setHasMore(marker.items.length > ITEMS_PER_PAGE);
    }
  }, [marker]);

  // 무한 스크롤 Observer
  useEffect(() => {
    if (marker.type !== "police" || !marker.items) return;

    const observer = new IntersectionObserver(
      (entries) => {
        if (entries[0].isIntersecting && hasMore) {
          loadMoreItems();
        }
      },
      { threshold: 1.0 }
    );

    if (loaderRef.current) {
      observer.observe(loaderRef.current);
    }

    return () => observer.disconnect();
  }, [hasMore, page, marker]);

  const loadMoreItems = () => {
    if (!marker.items) return;

    const nextPage = page + 1;
    const startIndex = page * ITEMS_PER_PAGE;
    const endIndex = startIndex + ITEMS_PER_PAGE;
    const newItems = marker.items.slice(startIndex, endIndex);

    if (newItems.length > 0) {
      setDisplayedItems((prev) => [...prev, ...newItems]);
      setPage(nextPage);
      setHasMore(endIndex < marker.items.length);
    } else {
      setHasMore(false);
    }
  };

  const handleChatClick = (item: LostItem) => {
    // TODO: 실제 백엔드 API 호출하여 채팅방 생성
    // const response = await fetch('/api/chats', {
    //   method: 'POST',
    //   body: JSON.stringify({ itemId: item.id, userId: item.userId })
    // });

    // Mock: 채팅방 ID 생성
    const chatId = `chat-${item.id}`;
    navigate(`/chats/${chatId}`);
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
        className="bg-white rounded-lg shadow-xl max-w-2xl w-full max-h-[80vh] overflow-hidden"
        onClick={(e) => e.stopPropagation()}
      >
        {/* 헤더 */}
        <div className="flex items-center justify-between p-4 border-b">
          <h2 className="text-lg font-bold">{marker.name}</h2>
          <button
            onClick={onClose}
            className="p-1 hover:bg-gray-100 rounded-full transition-colors"
          >
            <X className="w-5 h-5" />
          </button>
        </div>

        {/* 콘텐츠 */}
        <div className="overflow-y-auto max-h-[calc(80vh-80px)]">
          {marker.type === "police" ? (
            // 경찰서 마커 - 분실물 목록 (무한 스크롤)
            <div className="p-4">
              <div className="grid gap-3">
                {displayedItems.map((item) => (
                  <div
                    key={item.id}
                    className="flex gap-3 p-3 border rounded-lg hover:bg-gray-50 transition-colors"
                  >
                    <img
                      src={item.images[0]}
                      alt={item.name}
                      className="w-20 h-20 object-cover rounded"
                    />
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
              {hasMore && (
                <div ref={loaderRef} className="flex justify-center py-4">
                  <div className="animate-spin rounded-full h-8 w-8 border-b-2 border-blue-600"></div>
                </div>
              )}

              {!hasMore && displayedItems.length > 0 && (
                <div className="text-center py-4 text-sm text-gray-500">
                  모든 항목을 불러왔습니다
                </div>
              )}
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
                    <div className="text-gray-800">{marker.itemInfo.userName}</div>
                  </div>

                  {/* 채팅하기 버튼 */}
                  <button
                    onClick={() => handleChatClick(marker.itemInfo!)}
                    className="w-full bg-blue-600 text-white py-3 rounded-lg hover:bg-blue-700 transition-colors flex items-center justify-center gap-2"
                  >
                    <MessageSquare className="w-5 h-5" />
                    채팅하기
                  </button>
                </div>
              </div>
            )
          )}
        </div>
      </motion.div>
    </motion.div>
  );
}
