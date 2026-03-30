// 카카오맵 API 키 설정 방법
// 1. 카카오 개발자센터(https://developers.kakao.com/)에서 앱 등록
// 2. JavaScript 키 발급
// 3. 아래 함수를 호출하여 카카오맵 SDK 로드

export const loadKakaoMapScript = () => {
  return new Promise<void>((resolve, reject) => {
    // 이미 로드되어 있는지 확인
    if (window.kakao && window.kakao.maps) {
      resolve();
      return;
    }

    // 스크립트 태그 생성
    const script = document.createElement('script');

    // TODO: 여기에 실제 카카오맵 JavaScript 키를 입력하세요
    const KAKAO_MAP_API_KEY = 'YOUR_KAKAO_MAP_API_KEY';

    script.src = `//dapi.kakao.com/v2/maps/sdk.js?appkey=${KAKAO_MAP_API_KEY}&autoload=false`;
    script.async = true;

    script.onload = () => {
      if (window.kakao && window.kakao.maps) {
        window.kakao.maps.load(() => {
          resolve();
        });
      }
    };

    script.onerror = () => {
      reject(new Error('카카오맵 스크립트 로드 실패'));
    };

    document.head.appendChild(script);
  });
};

// TypeScript를 위한 Window 인터페이스 확장
declare global {
  interface Window {
    kakao: any;
  }
}

export {};
