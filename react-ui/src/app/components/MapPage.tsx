import { useState, useEffect } from "react";
import { Map, MapMarker, MarkerClusterer, useKakaoLoader } from "react-kakao-maps-sdk";
import { AnimatePresence } from "motion/react";
import MarkerPopup from "./MarkerPopup";

// 마커 및 아이템 타입 정의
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
  items?: LostItem[];     // 경찰서 마커 클릭 시 채워질 리스트
  itemInfo?: LostItem;    // 유저 마커의 단일 상세 정보
}

export default function MapPage() {
  const [loading, error] = useKakaoLoader({
    appkey: import.meta.env.VITE_KAKAO_DEFAULT_JS_KEY,
    // clusterer 라이브러리를 사용하기 위해 라이브러리 파라미터를 추가할 수도 있습니다.
    // (react-kakao-maps-sdk 최신 버전에서는 자동으로 로드되기도 하지만, 혹시 클러스터가 안 뜬다면 libraries: ["clusterer"] 속성을 추가해주세요)
    libraries: ["clusterer", "services"],
  });

  const [selectedMarker, setSelectedMarker] = useState<MarkerData | null>(null);
  const [markers, setMarkers] = useState<MarkerData[]>([]);
  const [selectedCategories, setSelectedCategories] = useState<string[]>([
    "지갑", "핸드폰", "가방", "귀중품", "기타",
  ]);
  const [mapCenter, setMapCenter] = useState({ lat: 37.5665, lng: 126.978 });
  const [isLoadingLocation, setIsLoadingLocation] = useState(true);
  const [fetchingMarkerId, setFetchingMarkerId] = useState<string | null>(null);
  // 카카오맵 인스턴스를 저장할 state
  const [mapInstance, setMapInstance] = useState<kakao.maps.Map | null>(null);

  const categories = ["지갑", "핸드폰", "가방", "귀중품", "기타"];

  // 1. 초기 사용자 위치 가져오기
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
          setIsLoadingLocation(false);
        },
        { enableHighAccuracy: true, timeout: 5000, maximumAge: 0 }
      );
    } else {
      setIsLoadingLocation(false);
    }
  }, []);

  // 2. 영역 내 마커 가져오기 (지도 이동 완료 시 호출)
  const fetchMarkersInBounds = async (map: kakao.maps.Map) => {
    const bounds = map.getBounds();
    const sw = bounds.getSouthWest();
    const ne = bounds.getNorthEast();

    try {
      const token = localStorage.getItem("token");
      const query = `?swLat=${sw.getLat()}&swLng=${sw.getLng()}&neLat=${ne.getLat()}&neLng=${ne.getLng()}`;
      const response = await fetch(`/api/markers${query}`, {
        headers: { Authorization: `Bearer ${token}` }
      });
      const data = await response.json();
      setMarkers(data.markers);
    } catch (error) {
      console.error("마커를 불러오는데 실패했습니다.", error);
    }
  };

  // 3. 마커 클릭 핸들러 (경찰서인 경우 API 지연 호출)
  const handleMarkerClick = async (marker: MarkerData) => {
    // 🌟 핵심: 이미 데이터를 불러오는 중이라면 추가 클릭을 완벽히 무시합니다.
    if (fetchingMarkerId) return;

    if (marker.type === "police" && (!marker.items || marker.items.length === 0)) {
      try {
        setFetchingMarkerId(marker.id); // 🔒 로딩 락(Lock) 걸기

        const token = localStorage.getItem("token");
        const response = await fetch(`/api/markers/police/${marker.id}/items`, {
          headers: { Authorization: `Bearer ${token}` }
        });

        if (!response.ok) throw new Error("API 요청에 실패했습니다.");

        const data = await response.json();
        setSelectedMarker({ ...marker, items: data.items });

      } catch (error) {
        console.error("경찰서 분실물 목록을 불러오지 못했습니다.", error);
        alert("데이터를 불러오는데 실패했습니다. 잠시 후 다시 시도해주세요."); // 에러 UX 처리
      } finally {
        setFetchingMarkerId(null); // 🔓 로딩 완료 후 락(Lock) 풀기
      }
    } else {
      // 경찰서가 아니거나 이미 데이터가 있으면 바로 팝업 열기
      setSelectedMarker(marker);
    }
  };

  // 카테고리 필터 토글
  const toggleCategory = (category: string) => {
    setSelectedCategories((prev) =>
      prev.includes(category)
        ? prev.filter((c) => c !== category)
        : [...prev, category]
    );
  };

  // 필터링 로직
  const filteredMarkers = markers.filter((marker) => {
    if (marker.type === "police") return true; // 경찰서는 항상 표시
    return marker.category && selectedCategories.includes(marker.category);
  });

  if (error) {
    return (
      <div className="size-full flex items-center justify-center bg-gray-50">
        <p className="text-red-600">지도를 불러오는데 실패했습니다. API 키나 도메인 설정을 확인해주세요.</p>
      </div>
    );
  }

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
        {/* 카테고리 필터 UI */}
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

        {/* 카카오맵 렌더링 */}
        <Map
          center={mapCenter}
          style={{ width: "100%", height: "100%" }}
          level={5}
          onCreate={setMapInstance}
          onIdle={(map) => fetchMarkersInBounds(map)}
        >
          {/* 🌟 클러스터러 적용 부분 시작 🌟 */}
          <MarkerClusterer
            averageCenter={true} // 클러스터에 포함된 마커들의 평균 위치를 클러스터 마커 위치로 설정
            minLevel={8} // 클러스터링을 적용할 최소 지도 레벨 (이 레벨보다 확대되면 낱개로 보임)
            disableClickZoom={false} // 클러스터 마커를 클릭했을 때 지도가 확대되도록 설정
          >
            {/* 전체 markers 대신 카테고리가 적용된 filteredMarkers를 사용합니다 */}
            {filteredMarkers.map((marker) => (
              <MapMarker
                key={marker.id}
                position={marker.position} // MarkerData 인터페이스에 정의된 position 사용
                image={{
                  src: marker.type === 'police' ? '/images/police-star.png' : '/images/user-marker.png',
                  size: { width: 32, height: 32 },
                }}
                onClick={() => handleMarkerClick(marker)}
              />
            ))}
          </MarkerClusterer>
        </Map>
        {fetchingMarkerId && (
          <div className="absolute inset-0 z-20 flex items-center justify-center bg-white/30 backdrop-blur-sm transition-all duration-300">
            <div className="bg-white px-6 py-4 rounded-xl shadow-2xl flex items-center gap-4">
              <div className="animate-spin rounded-full h-6 w-6 border-b-2 border-blue-600"></div>
              <span className="text-gray-800 font-medium tracking-tight">
                경찰청 분실물 데이터를 불러오는 중입니다...
              </span>
            </div>
          </div>
        )}

        {/* 마커 클릭 시 나타나는 팝업 (이 부분이 잘려있었습니다!) */}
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