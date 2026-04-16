import React, { useState, useEffect } from "react";
import { Map, MapMarker, MarkerClusterer, useKakaoLoader, CustomOverlayMap } from "react-kakao-maps-sdk";
import { AnimatePresence } from "motion/react";
import MarkerPopup from "./MarkerPopup";
import api from "../utils/axiosInstance";

// ==========================================
// 1. 타입 정의
// ==========================================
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
  items?: LostItem[];     // 경찰서 마커 클릭 시 채워질 리스트
  itemInfo?: LostItem;    // 유저 마커의 단일 상세 정보
}

const CATEGORIES = ["지갑", "핸드폰", "가방", "귀중품", "기타"];

// ==========================================
// 2. 메인 컴포넌트
// ==========================================
export default function MapPage() {
  // 카카오맵 스크립트 로더
  const [loading, error] = useKakaoLoader({
    appkey: import.meta.env.VITE_KAKAO_DEFAULT_JS_KEY,
    libraries: ["clusterer", "services"],
  });

  // 상태 관리
  const [mapInstance, setMapInstance] = useState<kakao.maps.Map | null>(null);
  const [mapCenter, setMapCenter] = useState({ lat: 37.5665, lng: 126.978 }); // 기본값: 서울시청
  const [markers, setMarkers] = useState<MarkerData[]>([]);
  const [selectedMarker, setSelectedMarker] = useState<MarkerData | null>(null);
  const [selectedCategories, setSelectedCategories] = useState<string[]>(CATEGORIES);

  const [isLoadingLocation, setIsLoadingLocation] = useState(true);
  const [fetchingMarkerId, setFetchingMarkerId] = useState<string | null>(null);

  // 🌟 마우스 호버된 마커 ID를 저장하는 상태 추가
  const [hoveredMarkerId, setHoveredMarkerId] = useState<string | null>(null);

  // ------------------------------------------
  // 초기 사용자 위치 가져오기
  // ------------------------------------------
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

  // ------------------------------------------
  // 영역 내 마커 가져오기 (지도 이동 완료 시 호출)
  // ------------------------------------------
  const fetchMarkersInBounds = async (map: kakao.maps.Map) => {
    const bounds = map.getBounds();
    const sw = bounds.getSouthWest();
    const ne = bounds.getNorthEast();

    try {
      const response = await api.get(`/api/markers`, {
        params: {
          swLat: sw.getLat(),
          swLng: sw.getLng(),
          neLat: ne.getLat(),
          neLng: ne.getLng(),
        }
      });
      setMarkers(response.data.markers);
    } catch (error) {
      console.error("마커를 불러오는데 실패했습니다.", error);
    }
  };

  // ------------------------------------------
  // 마커 클릭 핸들러
  // ------------------------------------------
  const handleMarkerClick = async (marker: MarkerData) => {
    if (fetchingMarkerId) return; // 로딩 중 중복 클릭 방지

    if (marker.type === "police" && (!marker.items || marker.items.length === 0)) {
      try {
        setFetchingMarkerId(marker.id);
        // (참고: API 호출 로직이 MarkerPopup 내부로 이동했으므로 여기서는 팝업만 엽니다)
        setSelectedMarker(marker);
      } catch (error) {
        console.error("경찰서 분실물 목록을 불러오지 못했습니다.", error);
        alert("데이터를 불러오는데 실패했습니다. 잠시 후 다시 시도해주세요.");
      } finally {
        setFetchingMarkerId(null);
      }
    } else {
      setSelectedMarker(marker);
    }
  };

  // ------------------------------------------
  // 카테고리 필터링
  // ------------------------------------------
  const toggleCategory = (category: string) => {
    setSelectedCategories((prev) =>
      prev.includes(category)
        ? prev.filter((c) => c !== category)
        : [...prev, category]
    );
  };

  const filteredMarkers = markers.filter((marker) => {
    if (marker.type === "police") return true; // 경찰서 마커는 항상 표시
    return marker.category && selectedCategories.includes(marker.category);
  });

  // ==========================================
  // 3. 렌더링 영역
  // ==========================================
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
          {CATEGORIES.map((category) => (
            <label key={category} className="flex items-center gap-2 cursor-pointer">
              <input
                type="checkbox"
                checked={selectedCategories.includes(category)}
                onChange={() => toggleCategory(category)}
                className="w-4 h-4 text-blue-600"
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
        <MarkerClusterer averageCenter={true} minLevel={8} disableClickZoom={false}>
          {filteredMarkers.map((marker) => (
            <React.Fragment key={marker.id}>
              <MapMarker
                position={marker.position}
                image={{
                  // 🌟 수정: .png로 끝나는 실제 이미지 직접 링크(CDN)를 사용합니다.
                  // (아래 링크는 예시이며, 원하시는 Flaticon 이미지의 우클릭 -> '이미지 주소 복사' 한 링크를 넣으시면 됩니다)
                  src: marker.type === 'police'
                    ? 'https://cdn-icons-png.flaticon.com/128/1138/1138130.png'
                    : 'https://cdn-icons-png.flaticon.com/128/5773/5773021.png',
                  size: { width: 32, height: 32 },
                }}
                onClick={() => handleMarkerClick(marker)}
                onMouseOver={() => setHoveredMarkerId(marker.id)}
                onMouseOut={() => setHoveredMarkerId(null)}
              />

              {hoveredMarkerId === marker.id && (
                <CustomOverlayMap position={marker.position} yAnchor={2.2}>
                  <div className="relative bg-white px-3 py-1.5 rounded-lg shadow-md border border-gray-200 text-sm font-bold text-gray-800 whitespace-nowrap">
                    {marker.name}
                    <div className="absolute -bottom-1.5 left-1/2 -translate-x-1/2 w-3 h-3 bg-white border-b border-r border-gray-200 rotate-45"></div>
                  </div>
                </CustomOverlayMap>
              )}
            </React.Fragment>
          ))}
        </MarkerClusterer>
      </Map>
      {/* 🌟 추가: 두 개의 아이콘 저작권 정보 표시 (우측 하단) */}
      <div className="absolute bottom-2 right-2 z-10 bg-black/60 text-white/80 text-[10px] sm:text-xs px-3 py-2 rounded flex flex-col items-end gap-1">
        <a
          href="https://www.flaticon.com/free-icons/prison"
          title="prison icons"
          target="_blank"
          rel="noopener noreferrer"
          className="hover:text-white transition-colors"
        >
          Prison icons created by Smashicons - Flaticon
        </a>
        <a
          href="https://www.flaticon.com/free-icons/missing"
          title="missing icons"
          target="_blank"
          rel="noopener noreferrer"
          className="hover:text-white transition-colors"
        >
          Missing icons created by Freepik - Flaticon
        </a>
      </div>

      {/* 경찰청 데이터 로딩 오버레이 */}
      {fetchingMarkerId && (
        <div className="absolute inset-0 z-20 flex items-center justify-center bg-white/30 backdrop-blur-sm transition-all duration-300">
          <div className="bg-white px-6 py-4 rounded-xl shadow-2xl flex items-center gap-4">
            <div className="animate-spin rounded-full h-6 w-6 border-b-2 border-blue-600"></div>
            <span className="text-gray-800 font-medium tracking-tight">
              데이터를 불러오는 중입니다...
            </span>
          </div>
        </div>
      )}

      {/* 마커 클릭 시 나타나는 팝업 */}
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