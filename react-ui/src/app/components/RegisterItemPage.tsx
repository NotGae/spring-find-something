import { useState } from "react";
import { useNavigate } from "react-router-dom";
import { Upload, X, MapPin } from "lucide-react";
import { Map, MapMarker } from "react-kakao-maps-sdk";

export default function RegisterItemPage() {
  const navigate = useNavigate();
  const [formData, setFormData] = useState({
    name: "",
    description: "",
    category: "지갑",
    lostDate: "",
    location: "",
  });
  const [images, setImages] = useState<File[]>([]);
  const [imagePreviews, setImagePreviews] = useState<string[]>([]);
  const [markerPosition, setMarkerPosition] = useState({ lat: 37.5665, lng: 126.978 });
  const [isSubmitting, setIsSubmitting] = useState(false);

  const categories = ["지갑", "핸드폰", "가방", "귀중품", "기타"];

  // 사용자 현재 위치 가져오기
  useEffect(() => {
    if (navigator.geolocation) {
      navigator.geolocation.getCurrentPosition(
        (position) => {
          const userPosition = {
            lat: position.coords.latitude,
            lng: position.coords.longitude,
          };
          setMarkerPosition(userPosition);
        },
        (error) => {
          console.log("위치 정보를 가져올 수 없습니다:", error.message);
          // 위치 정보 실패 시 기본값(서울 시청) 사용
        },
        {
          enableHighAccuracy: true,
          timeout: 5000,
          maximumAge: 0,
        }
      );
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

    // 미리보기 생성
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
      // TODO: 실제 백엔드 API 호출
      // 1. 이미지 업로드
      // const formData = new FormData();
      // images.forEach(image => formData.append('images', image));
      // const uploadResponse = await fetch('/api/upload/images', {
      //   method: 'POST',
      //   headers: { 'Authorization': `Bearer ${token}` },
      //   body: formData
      // });
      // const { imageUrls } = await uploadResponse.json();

      // 2. 분실물 등록
      // const response = await fetch('/api/lost-items', {
      //   method: 'POST',
      //   headers: {
      //     'Content-Type': 'application/json',
      //     'Authorization': `Bearer ${token}`
      //   },
      //   body: JSON.stringify({
      //     ...formData,
      //     images: imageUrls,
      //     latitude: markerPosition.lat,
      //     longitude: markerPosition.lng
      //   })
      // });

      // Mock: 등록 완료 후 메인 페이지로 이동
      setTimeout(() => {
        alert("분실물이 등록되었습니다!");
        navigate("/");
      }, 1000);
    } catch (error) {
      console.error("등록 실패:", error);
      alert("등록에 실패했습니다. 다시 시도해주세요.");
    } finally {
      setIsSubmitting(false);
    }
  };

  return (
    <div className="size-full overflow-y-auto bg-gray-50">
      <div className="max-w-3xl mx-auto p-6">
        <h1 className="text-2xl font-bold mb-6">분실물 등록</h1>

        <form onSubmit={handleSubmit} className="space-y-6">
          {/* 물건 이름 */}
          <div className="bg-white p-4 rounded-lg shadow">
            <label className="block text-sm font-medium mb-2">
              물건 이름 <span className="text-red-500">*</span>
            </label>
            <input
              type="text"
              name="name"
              value={formData.name}
              onChange={handleInputChange}
              required
              placeholder="예: 아이폰 15 Pro"
              className="w-full px-3 py-2 border rounded-lg focus:outline-none focus:ring-2 focus:ring-blue-500"
            />
          </div>

          {/* 카테고리 */}
          <div className="bg-white p-4 rounded-lg shadow">
            <label className="block text-sm font-medium mb-2">
              카테고리 <span className="text-red-500">*</span>
            </label>
            <select
              name="category"
              value={formData.category}
              onChange={handleInputChange}
              required
              className="w-full px-3 py-2 border rounded-lg focus:outline-none focus:ring-2 focus:ring-blue-500"
            >
              {categories.map((cat) => (
                <option key={cat} value={cat}>
                  {cat}
                </option>
              ))}
            </select>
          </div>

          {/* 설명 */}
          <div className="bg-white p-4 rounded-lg shadow">
            <label className="block text-sm font-medium mb-2">
              설명 <span className="text-red-500">*</span>
            </label>
            <textarea
              name="description"
              value={formData.description}
              onChange={handleInputChange}
              required
              placeholder="분실물에 대한 자세한 설명을 입력해주세요"
              rows={4}
              className="w-full px-3 py-2 border rounded-lg focus:outline-none focus:ring-2 focus:ring-blue-500 resize-none"
            />
          </div>

          {/* 분실 날짜 */}
          <div className="bg-white p-4 rounded-lg shadow">
            <label className="block text-sm font-medium mb-2">
              분실 날짜 <span className="text-red-500">*</span>
            </label>
            <input
              type="date"
              name="lostDate"
              value={formData.lostDate}
              onChange={handleInputChange}
              required
              max={new Date().toISOString().split("T")[0]}
              className="w-full px-3 py-2 border rounded-lg focus:outline-none focus:ring-2 focus:ring-blue-500"
            />
          </div>

          {/* 분실 장소 */}
          <div className="bg-white p-4 rounded-lg shadow">
            <label className="block text-sm font-medium mb-2">
              분실 장소 <span className="text-red-500">*</span>
            </label>
            <input
              type="text"
              name="location"
              value={formData.location}
              onChange={handleInputChange}
              required
              placeholder="예: 서울 중구 명동"
              className="w-full px-3 py-2 border rounded-lg focus:outline-none focus:ring-2 focus:ring-blue-500 mb-3"
            />

            {/* 지도에서 위치 선택 */}
            <div className="text-sm text-gray-600 mb-2 flex items-center gap-1">
              <MapPin className="w-4 h-4" />
              지도에서 정확한 위치를 클릭하여 선택해주세요
            </div>
            <div className="h-64 rounded-lg overflow-hidden border">
              <Map
                center={markerPosition}
                style={{ width: "100%", height: "100%" }}
                level={3}
                onClick={(_, mouseEvent) => {
                  const latLng = mouseEvent.latLng;
                  setMarkerPosition({
                    lat: latLng.getLat(),
                    lng: latLng.getLng(),
                  });
                }}
              >
                <MapMarker position={markerPosition} />
              </Map>
            </div>
          </div>

          {/* 사진 업로드 */}
          <div className="bg-white p-4 rounded-lg shadow">
            <label className="block text-sm font-medium mb-2">
              사진 <span className="text-red-500">*</span>
            </label>
            <div className="space-y-3">
              {/* 업로드 버튼 */}
              <label className="flex flex-col items-center justify-center w-full h-32 border-2 border-dashed border-gray-300 rounded-lg cursor-pointer hover:bg-gray-50 transition-colors">
                <Upload className="w-8 h-8 text-gray-400 mb-2" />
                <span className="text-sm text-gray-600">클릭하여 사진 추가</span>
                <span className="text-xs text-gray-500 mt-1">
                  여러 장 업로드 가능
                </span>
                <input
                  type="file"
                  accept="image/*"
                  multiple
                  onChange={handleImageUpload}
                  className="hidden"
                />
              </label>

              {/* 업로드된 이미지 미리보기 */}
              {imagePreviews.length > 0 && (
                <div className="grid grid-cols-3 gap-3">
                  {imagePreviews.map((preview, index) => (
                    <div key={index} className="relative group">
                      <img
                        src={preview}
                        alt={`Preview ${index + 1}`}
                        className="w-full h-32 object-cover rounded-lg"
                      />
                      <button
                        type="button"
                        onClick={() => removeImage(index)}
                        className="absolute top-1 right-1 bg-red-500 text-white p-1 rounded-full opacity-0 group-hover:opacity-100 transition-opacity"
                      >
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
            <button
              type="button"
              onClick={() => navigate("/")}
              className="flex-1 px-6 py-3 border border-gray-300 rounded-lg hover:bg-gray-50 transition-colors"
            >
              취소
            </button>
            <button
              type="submit"
              disabled={isSubmitting || images.length === 0}
              className="flex-1 px-6 py-3 bg-blue-600 text-white rounded-lg hover:bg-blue-700 transition-colors disabled:bg-gray-400 disabled:cursor-not-allowed"
            >
              {isSubmitting ? "등록 중..." : "등록하기"}
            </button>
          </div>
        </form>
      </div>
    </div>
  );
}
