# 분실물 찾기 서비스 - 프론트엔드

카카오맵 기반의 분실물 찾기 웹 애플리케이션입니다.

## 주요 기능

### 1. 지도 기반 분실물 검색
- 카카오맵을 활용한 지도 인터페이스
- 경찰서/파출소 마커 (별 아이콘)
- 사용자 등록 분실물 마커 (빨간 마커)
- 카테고리별 필터링 (지갑, 핸드폰, 가방, 귀중품, 기타)

### 2. 마커 클릭 시 팝업
- **경찰서 마커**: 무한 스크롤로 분실물 목록 표시
- **사용자 마커**: 상세 정보 및 이미지 갤러리 (좌우 화살표로 이미지 전환)

### 3. 분실물 등록
- 물건 이름, 카테고리, 설명 입력
- 다중 이미지 업로드
- 지도 클릭으로 분실 위치 선택
- 분실 날짜 입력

### 4. 채팅 기능
- 채팅방 목록 페이지 (검색 기능 포함)
- 1:1 실시간 채팅
- 텍스트 및 이미지 메시지 전송

### 5. 사용자 인증 및 프로필
- 이메일/비밀번호 로그인
- OAuth2 지원 (Google, GitHub, Kakao)
- 회원가입
- 내 정보 수정, 나의 분실물 관리, 비밀번호 변경 및 회원 탈퇴

## 카카오맵 API 설정

1. [카카오 개발자센터](https://developers.kakao.com/)에서 앱 등록
2. JavaScript 키 발급
3. `src/app/utils/kakaoMapLoader.ts` 파일에서 API 키 설정:

\`\`\`typescript
const KAKAO_MAP_API_KEY = 'YOUR_KAKAO_MAP_API_KEY'; // 여기에 발급받은 키 입력
\`\`\`

## 백엔드 API 연동 가이드

모든 API 호출 부분은 `// TODO:` 주석으로 표시되어 있습니다.

### 인증 API

#### 로그인
\`\`\`http
POST /api/auth/login
Content-Type: application/json

{
"email": "user@example.com",
"password": "password123"
}

Response:
{
"token": "jwt_token",
"user": {
"id": "user_id",
"name": "사용자명",
"email": "user@example.com"
}
}
\`\`\`

#### 회원가입
\`\`\`http
POST /api/auth/register
Content-Type: application/json

{
"name": "홍길동",
"email": "user@example.com",
"password": "password123"
}

Response:
{
"token": "jwt_token",
"user": { ... }
}
\`\`\`

#### OAuth2 로그인
\`\`\`http
GET /api/auth/oauth/{provider}
provider: google | github | kakao

리다이렉트 후 콜백:
GET /api/auth/oauth/callback?code=...&state=...
\`\`\`

### 프로필 및 사용자 정보 API

#### 내 정보 조회
\`\`\`http
GET /api/users/me
Authorization: Bearer {token}

Response:
{
"id": "user_id",
"email": "user@example.com",
"name": "홍길동",
"profileImage": "https://cdn.example.com/profile.jpg",
"provider": "LOCAL" // LOCAL, KAKAO, GOOGLE 등
}
\`\`\`

#### 내 정보 수정 (닉네임, 프로필 사진)
*참고: 프로필 사진 변경 시 먼저 `POST /api/presigned-url` (imageType: "PROFILE_IMAGE")를 호출하여 S3에 이미지를 업로드한 후 반환된 URL을 전달합니다.*
\`\`\`http
PUT /api/users/me
Authorization: Bearer {token}
Content-Type: application/json

{
"name": "변경된 닉네임",
"profileImage": "https://cdn.example.com/new_profile.jpg"
}

Response:
{
"id": "user_id",
"name": "변경된 닉네임",
"profileImage": "https://cdn.example.com/new_profile.jpg"
}
\`\`\`

### 나의 활동 API

#### 내가 등록한 분실물 목록 조회
\`\`\`http
GET /api/markers/me
Authorization: Bearer {token}

Response:
{
"markers": [
{
"id": "marker_id",
"name": "아이폰 15 Pro",
"category": "핸드폰",
"lostDate": "2026-03-25",
"location": "서울 중구 명동",
"images": ["image_url_1"],
"status": "ACTIVE" // ACTIVE(진행중), RESOLVED(찾음) 등
}
]
}
\`\`\`

#### 내가 등록한 분실물 삭제
\`\`\`http
DELETE /api/markers/{markerId}
Authorization: Bearer {token}

Response:
HTTP Status 200 OK
\`\`\`

#### 분실물 상태 변경 (찾음 처리)
\`\`\`http
PATCH /api/markers/{markerId}/status
Authorization: Bearer {token}
Content-Type: application/json

{
"status": "RESOLVED"
}

Response:
HTTP Status 200 OK
\`\`\`

### 보안 및 계정 API

#### 비밀번호 변경 (일반 로그인 사용자용)
\`\`\`http
PUT /api/users/password
Authorization: Bearer {token}
Content-Type: application/json

{
"currentPassword": "oldPassword123",
"newPassword": "newPassword456"
}

Response:
HTTP Status 200 OK
\`\`\`

#### 회원 탈퇴
\`\`\`http
DELETE /api/users/me
Authorization: Bearer {token}

Response:
HTTP Status 200 OK
\`\`\`


### 지도/마커 API

#### 1. 영역 내 마커 목록 조회 (지도 이동 시 호출)
지도의 남서쪽(SW), 북동쪽(NE) 좌표를 전달하여 해당 영역 내의 모든 마커(유저 등록 분실물 + 경찰서)를 조회합니다.
* **유저 마커(`type: "user"`)**: `itemInfo`에 상세 정보를 포함하여 반환합니다.
* **경찰서 마커(`type: "police"`)**: 데이터 최적화를 위해 `items` 배열은 제외하고 마커 기본 정보만 반환합니다.

#### 마커 목록 조회
\`\`\`http
GET /api/markers
Authorization: Bearer {token}

Response:
{
"markers": [
{
"id": "marker_id",
"position": { "lat": 37.5665, "lng": 126.978 },
"name": "마커 이름",
"type": "police" | "user",
"category": "지갑" | "핸드폰" | "가방" | "귀중품" | "기타",
"items": [...], // type이 police인 경우
"itemInfo": {...} // type이 user인 경우
}
]
}
\`\`\`

#### 2. 경찰서 보관 분실물 목록 조회 (경찰서 마커 클릭 시 호출)
특정 경찰서에 보관 중인 분실물 목록을 조회합니다.

### 분실물 API

#### 분실물 등록
\`\`\`http
POST /api/lost-items
Authorization: Bearer {token}
Content-Type: application/json

{
"name": "아이폰 15 Pro",
"description": "검은색 케이스를 씌운 아이폰",
"category": "핸드폰",
"lostDate": "2026-03-25",
"location": "서울 중구 명동",
"latitude": 37.5665,
"longitude": 126.978,
"images": ["image_url_1", "image_url_2"]
}

Response:
{
"id": "item_id",
"userId": "user_id",
...
}
\`\`\`

### 이미지 업로드 API

#### 이미지 업로드
\`\`\`http
POST /api/upload/images
Authorization: Bearer {token}
Content-Type: multipart/form-data

images: [File, File, ...]

Response:
{
"imageUrls": [
"https://cdn.example.com/image1.jpg",
"https://cdn.example.com/image2.jpg"
]
}
\`\`\`

### 채팅 API

#### 채팅방 목록 조회
\`\`\`http
GET /api/chats
Authorization: Bearer {token}

Response:
{
"chatRooms": [
{
"id": "chat_id",
"itemName": "아이폰 15 Pro",
"itemImage": "image_url",
"otherUserName": "김철수",
"lastMessage": "메시지 내용",
"lastMessageTime": "2026-03-27T10:30:00Z",
"unreadCount": 2
}
]
}
\`\`\`

#### 채팅방 생성
\`\`\`http
POST /api/chats
Authorization: Bearer {token}
Content-Type: application/json

{
"itemId": "item_id",
"userId": "other_user_id"
}

Response:
{
"chatId": "chat_id"
}
\`\`\`

#### 채팅 메시지 조회
\`\`\`http
GET /api/chats/{chatId}
Authorization: Bearer {token}

Response:
{
"chatInfo": {
"itemName": "아이폰 15 Pro",
"itemImage": "image_url",
"otherUserName": "김철수"
},
"messages": [
{
"id": "msg_id",
"senderId": "user_id",
"senderName": "김철수",
"content": "메시지 내용",
"imageUrl": "image_url (옵션)",
"timestamp": "2026-03-27T10:30:00Z"
}
]
}
\`\`\`

#### 메시지 전송
\`\`\`http
POST /api/chats/{chatId}/messages
Authorization: Bearer {token}
Content-Type: application/json

{
"content": "메시지 내용",
"imageUrl": "image_url (옵션)"
}

Response:
{
"id": "msg_id",
"timestamp": "2026-03-27T10:30:00Z"
}
\`\`\`

### WebSocket (실시간 채팅)

\`\`\`
WebSocket URL: wss://your-backend.com/chat/{chatId}
Authorization: Bearer {token}

수신 메시지 형식:
{
"id": "msg_id",
"senderId": "user_id",
"senderName": "김철수",
"content": "메시지 내용",
"imageUrl": "image_url (옵션)",
"timestamp": "2026-03-27T10:30:00Z"
}
\`\`\`

## 경찰청 API 연동

경찰청 분실물 API 연동은 백엔드에서 처리해야 합니다:
- API 키를 백엔드 환경변수에 저장
- 주기적으로 분실물 데이터 동기화
- `/api/markers` 엔드포인트에서 경찰청 데이터와 사용자 데이터 통합하여 반환

## 프로젝트 구조

\`\`\`text
src/
├── app/
│   ├── components/
│   │   ├── MapPage.tsx           # 메인 지도 페이지
│   │   ├── MarkerPopup.tsx       # 마커 클릭 시 팝업
│   │   ├── RegisterItemPage.tsx  # 분실물 등록 페이지
│   │   ├── ChatRoomList.tsx      # 채팅방 목록
│   │   ├── ChatPage.tsx          # 채팅 페이지
│   │   ├── LoginPage.tsx         # 로그인/회원가입 페이지
│   │   ├── ProfilePage.tsx       # 프로필 및 마이페이지
│   │   └── RootLayout.tsx        # 레이아웃 (헤더, 네비게이션)
│   ├── utils/
│   │   └── kakaoMapLoader.ts     # 카카오맵 스크립트 로더
│   ├── routes.ts                 # 라우팅 설정
│   └── App.tsx                   # 앱 엔트리포인트
└── styles/
└── ...
\`\`\`

## 환경 설정

### 필수 패키지
- react-router: 페이지 라우팅
- react-kakao-maps-sdk: 카카오맵 연동
- motion: 애니메이션
- lucide-react: 아이콘

### 설치
\`\`\`bash
pnpm install
\`\`\`

## 개발 시 주의사항

1. **인증 토큰 관리**: 로그인 후 받은 JWT 토큰을 localStorage에 저장하고, API 요청 시 Authorization 헤더에 포함
2. **이미지 업로드**: 분실물 등록 시 먼저 이미지를 업로드한 후, 받은 URL을 분실물 등록 API에 포함
3. **WebSocket 연결**: 채팅 페이지 진입 시 WebSocket 연결, 페이지 이탈 시 연결 종료
4. **에러 처리**: 모든 API 호출에 try-catch 추가 및 사용자 친화적 에러 메시지 표시
5. **카카오맵 API 키**: 절대 클라이언트 코드에 하드코딩하지 말고, 환경변수 또는 설정 파일 사용 권장

## 라이선스

MIT