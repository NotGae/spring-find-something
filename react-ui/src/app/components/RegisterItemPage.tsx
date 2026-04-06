import { useState, useEffect } from "react";
import { useNavigate } from "react-router-dom";
import { Upload, X, MapPin } from "lucide-react";
import { Map, MapMarker, useKakaoLoader } from "react-kakao-maps-sdk";

export default function RegisterItemPage() {

  useKakaoLoader({
    appkey: import.meta.env.VITE_KAKAO_DEFAULT_JS_KEY,
    libraries: ["clusterer", "services"],
  });
  const navigate = useNavigate();
  const [formData, setFormData] = useState({
    name: "",
    description: "",
    category: "지갑",
    lostDate: "",
    location: "", // 이제 자동 입력됩니다
    locationDetail: "",
  });
  const [images, setImages] = useState<File[]>([]);
  const [imagePreviews, setImagePreviews] = useState<string[]>([]);
  const [markerPosition, setMarkerPosition] = useState({ lat: 37.5665, lng: 126.978 });
  const [isSubmitting, setIsSubmitting] = useState(false);

  const categories = ["지갑", "핸드폰", "가방", "귀중품", "기타"];

  // 🌟 [추가됨] 좌표를 한글 주소로 변환해주는 함수
  const getAddressFromCoords = (lat: number, lng: number) => {
    // 카카오맵 서비스 객체가 로드되었는지 확인
    if (!window.kakao || !window.kakao.maps || !window.kakao.maps.services) {
      console.warn("Kakao Map Services API가 로드되지 않았습니다. (스크립트에 &libraries=services 추가 필요)");
      return;
    }

    const geocoder = new kakao.maps.services.Geocoder();
    geocoder.coord2Address(lng, lat, (result: any, status: any) => {
      if (status === kakao.maps.services.Status.OK) {
        // 도로명 주소가 있으면 도로명, 없으면 지번 주소 사용
        const address = result[0].road_address
          ? result[0].road_address.address_name
          : result[0].address.address_name;

        setFormData((prev) => ({
          ...prev,
          location: address,
        }));
      }
    });
  };

  // 사용자 현재 위치 가져오기
  useEffect(() => {
    if (navigator.geolocation) {
      navigator.geolocation.getCurrentPosition(
        (position) => {
          const lat = position.coords.latitude;
          const lng = position.coords.longitude;
          setMarkerPosition({ lat, lng });
          getAddressFromCoords(lat, lng); // 초기 위치의 주소도 변환해서 넣어줌
        },
        (error) => {
          console.log("위치 정보를 가져올 수 없습니다:", error.message);
          // 기본값(서울 시청)의 주소 가져오기
          getAddressFromCoords(37.5665, 126.978);
        },
        {
          enableHighAccuracy: true,
          timeout: 5000,
          maximumAge: 0,
        }
      );
    } else {
      getAddressFromCoords(37.5665, 126.978);
    }
  }, []);

  const handleInputChange = (
    e: React.ChangeEvent<HTMLInputElement | HTMLTextAreaElement | HTMLSelectElement>
  ) => {
    setFormData((prev) => ({
      ...prev,
      [e.target.name]: e.target.value,
    }));
  };

  const handleImageUpload = (e: React.ChangeEvent<HTMLInputElement>) => {
    const files = Array.from(e.target.files || []);
    setImages((prev) => [...prev, ...files]);

    files.forEach((file) => {
      const reader = new FileReader();
      reader.onloadend = () => {
        setImagePreviews((prev) => [...prev, reader.result as string]);
      };
      reader.readAsDataURL(file);
    });
  };

  const removeImage = (index: number) => {
    setImages((prev) => prev.filter((_, i) => i !== index));
    setImagePreviews((prev) => prev.filter((_, i) => i !== index));
  };

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setIsSubmitting(true);

    try {
      const token = localStorage.getItem("token");
      if (!token) throw new Error("로그인이 필요합니다."); // 토큰 널체크 방어 로직 추가

      const filesPayload = images.map((image) => ({
        filename: image.name,
        imageType: "REGISTER_IMAGE",
      }));

      // 1. S3 Presigned URL 요청
      const presignedResponse = await fetch("/api/presigned-url/multiple", {
          method: 'POST',
          headers: {
              'Content-Type': 'application/json',
              'Authorization': `Bearer ${token}`
          },
          body: JSON.stringify({ files: filesPayload }),
      });
      if (!presignedResponse.ok) {
        throw new Error("업로드 URL 발급에 실패했습니다.");
      }
      const presignedData: { filename: string; url: string }[] = await presignedResponse.json();
      const uploadedImageUrls: string[] = [];

      // 2. S3 이미지 업로드
      const uploadPromises = images.map(async (file) => {
        const presignedItem = presignedData.find((item) => item.filename === file.name);
        if (!presignedItem) throw new Error(`Pre-signed URL을 찾을 수 없습니다: ${file.name}`);

        const s3Response = await fetch(presignedItem.url, {
          method: "PUT",
          body: file,
        });

        if (!s3Response.ok) throw new Error(`S3 업로드 실패: ${file.name}`);
        return presignedItem.url.split("?")[0];
      });

      const finalImageUrls = await Promise.all(uploadPromises);
      uploadedImageUrls.push(...finalImageUrls);

      // 3. 분실물 등록
      const response = await fetch('/api/markers/register', { // (혹은 아까 협의한 /api/lost-items)
        method: 'POST',
        headers: {
          'Content-Type': 'application/json',
          'Authorization': `Bearer ${token}`
        },
        body: JSON.stringify({
          ...formData,
          images: uploadedImageUrls,
          latitude: markerPosition.lat,
          longitude: markerPosition.lng
        })
      });

      if (!response.ok) throw new Error("등록 API 호출 실패");

      alert("분실물이 등록되었습니다!");
      navigate("/");
    } catch (error: any) {
      console.error("등록 실패:", error);
      alert(error.message || "등록에 실패했습니다. 다시 시도해주세요.");
    } finally {
      setIsSubmitting(false);
    }
  };

  return (
    <div className="size-full overflow-y-auto bg-gray-50">
      <div className="max-w-3xl mx-auto p-6">
        <h1 className="text-2xl font-bold mb-6">분실물 등록</h1>

        <form onSubmit={handleSubmit} className="space-y-6">
          {/* 물건 이름, 카테고리, 설명, 분실 날짜 영역은 기존과 동일하므로 생략 */}
          <div className="bg-white p-4 rounded-lg shadow">
            <label className="block text-sm font-medium mb-2">물건 이름 <span className="text-red-500">*</span></label>
            <input type="text" name="name" value={formData.name} onChange={handleInputChange} required placeholder="예: 아이폰 15 Pro" className="w-full px-3 py-2 border rounded-lg focus:outline-none focus:ring-2 focus:ring-blue-500" />
          </div>

          <div className="bg-white p-4 rounded-lg shadow">
            <label className="block text-sm font-medium mb-2">카테고리 <span className="text-red-500">*</span></label>
            <select name="category" value={formData.category} onChange={handleInputChange} required className="w-full px-3 py-2 border rounded-lg focus:outline-none focus:ring-2 focus:ring-blue-500">
              {categories.map((cat) => (<option key={cat} value={cat}>{cat}</option>))}
            </select>
          </div>

          <div className="bg-white p-4 rounded-lg shadow">
            <label className="block text-sm font-medium mb-2">설명 <span className="text-red-500">*</span></label>
            <textarea name="description" value={formData.description} onChange={handleInputChange} required placeholder="분실물에 대한 자세한 설명을 입력해주세요" rows={4} className="w-full px-3 py-2 border rounded-lg focus:outline-none focus:ring-2 focus:ring-blue-500 resize-none" />
          </div>

          <div className="bg-white p-4 rounded-lg shadow">
            <label className="block text-sm font-medium mb-2">분실 날짜 <span className="text-red-500">*</span></label>
            <input type="date" name="lostDate" value={formData.lostDate} onChange={handleInputChange} required max={new Date().toISOString().split("T")[0]} className="w-full px-3 py-2 border rounded-lg focus:outline-none focus:ring-2 focus:ring-blue-500" />
          </div>

          {/* 🌟 수정된 분실 장소 영역 */}
          <div className="bg-white p-4 rounded-lg shadow">
            <label className="block text-sm font-medium mb-2">
              분실 장소 <span className="text-red-500">*</span>
            </label>

            {/* 🌟 입력창을 readOnly로 변경하고 배경색을 주어 막혀있음을 시각적으로 표현 */}
            <input
              type="text"
              name="location"
              value={formData.location}
              readOnly
              placeholder="아래 지도에서 위치를 클릭하면 주소가 자동 입력됩니다."
              className="w-full px-3 py-2 border rounded-lg focus:outline-none bg-gray-100 text-gray-700 cursor-not-allowed mb-3"
            />

            <div className="text-sm text-gray-600 mb-2 flex items-center gap-1">
              <MapPin className="w-4 h-4" />
              지도에서 핀을 옮길 위치를 클릭해주세요
            </div>

            <div className="h-64 rounded-lg overflow-hidden border">
              <Map
                center={markerPosition}
                style={{ width: "100%", height: "100%" }}
                level={3}
                onClick={(_, mouseEvent) => {
                  const latLng = mouseEvent.latLng;
                  const lat = latLng.getLat();
                  const lng = latLng.getLng();

                  setMarkerPosition({ lat, lng });
                  // 🌟 지도 클릭 시 바로 좌표로 주소를 알아오는 함수 호출
                  getAddressFromCoords(lat, lng);
                }}
              >
                <MapMarker position={markerPosition} />
              </Map>
            </div>
          </div>
          {/* 🌟 새로 추가할 상세 위치 입력 영역 */}
          <div className="bg-white p-4 rounded-lg shadow">
            <label className="block text-sm font-medium mb-2">
              상세 위치 <span className="text-red-500">*</span>
            </label>
            <input
              type="text"
              name="locationDetail"
              value={formData.locationDetail}
              onChange={handleInputChange}
              required
              placeholder="예: 스타벅스 2층 창가자리, 강남역 11번 출구 앞 벤치"
              className="w-full px-3 py-2 border rounded-lg focus:outline-none focus:ring-2 focus:ring-blue-500"
            />
          </div>
          {/* 사진 업로드 영역 기존과 동일... */}
          <div className="bg-white p-4 rounded-lg shadow">
            <label className="block text-sm font-medium mb-2">사진 <span className="text-red-500">*</span></label>
            <div className="space-y-3">
              <label className="flex flex-col items-center justify-center w-full h-32 border-2 border-dashed border-gray-300 rounded-lg cursor-pointer hover:bg-gray-50 transition-colors">
                <Upload className="w-8 h-8 text-gray-400 mb-2" />
                <span className="text-sm text-gray-600">클릭하여 사진 추가</span>
                <span className="text-xs text-gray-500 mt-1">여러 장 업로드 가능</span>
                <input type="file" accept="image/*" multiple onChange={handleImageUpload} className="hidden" />
              </label>

              {imagePreviews.length > 0 && (
                <div className="grid grid-cols-3 gap-3">
                  {imagePreviews.map((preview, index) => (
                    <div key={index} className="relative group">
                      <img src={preview} alt={`Preview ${index + 1}`} className="w-full h-32 object-cover rounded-lg" />
                      <button type="button" onClick={() => removeImage(index)} className="absolute top-1 right-1 bg-red-500 text-white p-1 rounded-full opacity-0 group-hover:opacity-100 transition-opacity">
                        <X className="w-4 h-4" />
                      </button>
                    </div>
                  ))}
                </div>
              )}
            </div>
          </div>

          {/* 제출 버튼 */}
          <div className="flex gap-3">
            <button type="button" onClick={() => navigate("/")} className="flex-1 px-6 py-3 border border-gray-300 rounded-lg hover:bg-gray-50 transition-colors">
              취소
            </button>
            <button type="submit" disabled={isSubmitting || images.length === 0} className="flex-1 px-6 py-3 bg-blue-600 text-white rounded-lg hover:bg-blue-700 transition-colors disabled:bg-gray-400 disabled:cursor-not-allowed">
              {isSubmitting ? "등록 중..." : "등록하기"}
            </button>
          </div>
        </form>
      </div>
    </div>
  );
}