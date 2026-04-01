import { useState, useEffect } from "react";
import { Map, MapMarker, useKakaoLoader } from "react-kakao-maps-sdk";
import { AnimatePresence } from "motion/react";
import MarkerPopup from "./MarkerPopup";

// 마커 타입 정의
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

export default function MapPage() {
  // react-kakao-maps-sdk 내장 훅 사용
  const [loading, error] = useKakaoLoader({
    appkey: import.meta.env.VITE_KAKAO_DEFAULT_JS_KEY, // 발급받은 JS 키
  });

  const [selectedMarker, setSelectedMarker] = useState<MarkerData | null>(null);
  const [markers, setMarkers] = useState<MarkerData[]>([]);
  const [selectedCategories, setSelectedCategories] = useState<string[]>([
    "지갑",
    "핸드폰",
    "가방",
    "귀중품",
    "기타",
  ]);
  const [mapCenter, setMapCenter] = useState({ lat: 37.5665, lng: 126.978 });
  const [isLoadingLocation, setIsLoadingLocation] = useState(true);

  const categories = ["지갑", "핸드폰", "가방", "귀중품", "기타"];

  // 사용자 위치 가져오기
  useEffect(() => {
    if (navigator.geolocation) {
      navigator.geolocation.getCurrentPosition(
        (position) => {
          setMapCenter({
            lat: position.coords.latitude,
            lng: position.coords.longitude,
          });
          setIsLoadingLocation(false);
        },
        (error) => {
          console.log("위치 정보를 가져올 수 없습니다:", error.message);
          // 위치 정보 실패 시 기본값(서울 시청) 사용
          setIsLoadingLocation(false);
        },
        {
          enableHighAccuracy: true,
          timeout: 5000,
          maximumAge: 0,
        }
      );
    } else {
      console.log("브라우저가 Geolocation을 지원하지 않습니다.");
      setIsLoadingLocation(false);
    }
  }, []);
  // 카카오맵 스크립트 로드 완료 후 마커 데이터 가져오기
  useEffect(() => {
    if (!loading && !error) {
      loadMarkers();
    }
  }, [loading, error]);

  const loadMarkers = async () => {
    // TODO: 실제 API 호출
    // const response = await fetch('/api/markers');
    // const data = await response.json();

    // Mock 데이터
    const mockMarkers: MarkerData[] = [
      // 경찰서 마커
      {
        id: "police1",
        position: { lat: 37.5665, lng: 126.978 },
        name: "서울중부경찰서",
        type: "police",
        items: Array.from({ length: 50 }, (_, i) => ({
          id: `police-item-${i}`,
          name: `분실물 ${i + 1}`,
          description: "경찰서에 접수된 분실물입니다.",
          category: categories[i % categories.length],
          images: [`https://picsum.photos/400/300?random=${i}`],
          lostDate: "2026-03-20",
          location: "서울중부경찰서",
        })),
      },
      {
        id: "police2",
        position: { lat: 37.5800, lng: 126.990 },
        name: "종로경찰서",
        type: "police",
        items: Array.from({ length: 30 }, (_, i) => ({
          id: `police2-item-${i}`,
          name: `분실물 ${i + 1}`,
          description: "경찰서에 접수된 분실물입니다.",
          category: categories[i % categories.length],
          images: [`https://picsum.photos/400/300?random=${i + 100}`],
          lostDate: "2026-03-21",
          location: "종로경찰서",
        })),
      },
      // 유저가 등록한 마커
      {
        id: "user1",
        position: { lat: 37.5700, lng: 126.983 },
        name: "분실 아이폰",
        type: "user",
        category: "핸드폰",
        itemInfo: {
          id: "user-item-1",
          name: "아이폰 15 Pro",
          description: "검은색 케이스를 씌운 아이폰 15 Pro를 잃어버렸습니다.",
          category: "핸드폰",
          images: [
            "https://picsum.photos/400/300?random=201",
            "https://picsum.photos/400/300?random=202",
            "https://picsum.photos/400/300?random=203",
          ],
          lostDate: "2026-03-25",
          location: "서울 중구 명동",
          userId: "user123",
          userName: "김철수",
        },
      },
      {
        id: "user2",
        position: { lat: 37.5600, lng: 126.973 },
        name: "분실 지갑",
        type: "user",
        category: "지갑",
        itemInfo: {
          id: "user-item-2",
          name: "갈색 가죽 지갑",
          description: "신분증과 카드가 들어있는 갈색 가죽 지갑입니다.",
          category: "지갑",
          images: ["https://picsum.photos/400/300?random=301"],
          lostDate: "2026-03-26",
          location: "서울 중구 을지로",
          userId: "user456",
          userName: "이영희",
        },
      },
    ];

    setMarkers(mockMarkers);
  };

  const toggleCategory = (category: string) => {
    setSelectedCategories((prev) =>
      prev.includes(category)
        ? prev.filter((c) => c !== category)
        : [...prev, category]
    );
  };

  const filteredMarkers = markers.filter((marker) => {
    if (marker.type === "police") return true;
    return marker.category && selectedCategories.includes(marker.category);
  });

  // 에러 발생 시 처리
  if (error) {
    return (
      <div className="size-full flex items-center justify-center bg-gray-50">
        <p className="text-red-600">지도를 불러오는데 실패했습니다. API 키나 도메인 설정을 확인해주세요.</p>
      </div>
    );
  }

  // 맵 로딩 중 처리
  if (loading || isLoadingLocation) {
      return (
        <div className="size-full flex items-center justify-center bg-gray-50">
          <div className="text-center">
            <div className="animate-spin rounded-full h-12 w-12 border-b-2 border-blue-600 mx-auto mb-4"></div>
            <p className="text-gray-600">
              {loading ? "지도를 불러오는 중..." : "현재 위치를 찾는 중..."}
            </p>
          </div>
        </div>
      );
    }

  return (
    <div className="size-full relative">
      {/* 카테고리 필터 */}
      <div className="absolute top-4 left-4 z-10 bg-white rounded-lg shadow-lg p-3">
        <div className="text-sm font-medium mb-2">카테고리 필터</div>
        <div className="flex flex-col gap-2">
          {categories.map((category) => (
            <label key={category} className="flex items-center gap-2 cursor-pointer">
              <input
                type="checkbox"
                checked={selectedCategories.includes(category)}
                onChange={() => toggleCategory(category)}
                className="w-4 h-4"
              />
              <span className="text-sm">{category}</span>
            </label>
          ))}
        </div>
      </div>

      {/* 카카오맵 */}
      <Map
        center={mapCenter}
        style={{ width: "100%", height: "100%" }}
        level={5}
      >
        {filteredMarkers.map((marker) => (
          <MapMarker
            key={marker.id}
            position={marker.position}
            onClick={() => setSelectedMarker(marker)}
            image={{
              src: marker.type === "police"
                ? "https://t1.daumcdn.net/localimg/localimages/07/mapapidoc/markerStar.png"
                : "https://t1.daumcdn.net/localimg/localimages/07/mapapidoc/marker_red.png",
              size: { width: 24, height: 35 },
            }}
          />
        ))}
      </Map>

      {/* 마커 클릭 시 팝업 */}
      <AnimatePresence>
        {selectedMarker && (
          <MarkerPopup
            marker={selectedMarker}
            onClose={() => setSelectedMarker(null)}
          />
        )}
      </AnimatePresence>
    </div>
  );
}