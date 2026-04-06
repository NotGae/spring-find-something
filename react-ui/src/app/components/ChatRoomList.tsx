import { useState, useEffect } from "react";
import { useNavigate } from "react-router-dom";
import { MessageSquare, Search } from "lucide-react";
import api from "../utils/axiosInstance"; // 🌟 백엔드 API 요청용

interface ChatRoom {
  id: string;
  itemName: string;
  itemImage: string;
  otherUserName: string;
  lastMessage: string;
  lastMessageTime: string;
  unreadCount: number;
}

export default function ChatRoomList() {
  const navigate = useNavigate();
  const [chatRooms, setChatRooms] = useState<ChatRoom[]>([]);
  const [searchQuery, setSearchQuery] = useState("");
  const [isLoading, setIsLoading] = useState(true);

  useEffect(() => {
    loadChatRooms();
  }, []);

  const loadChatRooms = async () => {
    // TODO: 실제 백엔드 API 호출
    // try {
    //   const response = await api.get('/api/chats');
    //   setChatRooms(response.data.chatRooms); // 백엔드 응답 형태에 맞게 수정 필요
    //   setIsLoading(false);
    // } catch (error) {
    //   console.error("채팅방 목록을 불러오지 못했습니다.", error);
    // }

    // Mock 데이터
    setTimeout(() => {
      const mockChatRooms: ChatRoom[] = [
        {
          id: "chat-1",
          itemName: "아이폰 15 Pro",
          itemImage: "https://picsum.photos/80/80?random=1",
          otherUserName: "김철수",
          lastMessage: "혹시 케이스 색상이 어떻게 되나요?",
          lastMessageTime: "2분 전",
          unreadCount: 2,
        },
        {
          id: "chat-2",
          itemName: "갈색 가죽 지갑",
          itemImage: "https://picsum.photos/80/80?random=2",
          otherUserName: "이영희",
          lastMessage: "감사합니다!",
          lastMessageTime: "30분 전",
          unreadCount: 0,
        },
        {
          id: "chat-3",
          itemName: "에어팟 프로",
          itemImage: "https://picsum.photos/80/80?random=3",
          otherUserName: "박민수",
          lastMessage: "내일 만나서 확인해도 될까요?",
          lastMessageTime: "1시간 전",
          unreadCount: 1,
        },
        {
          id: "chat-4",
          itemName: "검은색 백팩",
          itemImage: "https://picsum.photos/80/80?random=4",
          otherUserName: "정수진",
          lastMessage: "네, 알겠습니다.",
          lastMessageTime: "2시간 전",
          unreadCount: 0,
        },
        {
          id: "chat-5",
          itemName: "은색 노트북",
          itemImage: "https://picsum.photos/80/80?random=5",
          otherUserName: "최현우",
          lastMessage: "사진 좀 더 보내주실 수 있나요?",
          lastMessageTime: "어제",
          unreadCount: 0,
        },
      ];

      setChatRooms(mockChatRooms);
      setIsLoading(false);
    }, 500);
  };

  const filteredChatRooms = chatRooms.filter(
    (room) =>
      room.itemName.toLowerCase().includes(searchQuery.toLowerCase()) ||
      room.otherUserName.toLowerCase().includes(searchQuery.toLowerCase())
  );

  const handleChatClick = (chatId: string) => {
    navigate(`/chats/${chatId}`);
  };

  if (isLoading) {
    return (
      <div className="size-full flex items-center justify-center">
        <div className="animate-spin rounded-full h-12 w-12 border-b-2 border-blue-600"></div>
      </div>
    );
  }

  return (
    <div className="size-full flex flex-col bg-gray-50">
      <div className="bg-white border-b px-4 py-3">
        <h1 className="text-xl font-bold mb-3">채팅</h1>

        {/* 검색 */}
        <div className="relative">
          <Search className="absolute left-3 top-1/2 -translate-y-1/2 w-5 h-5 text-gray-400" />
          <input
            type="text"
            placeholder="채팅방 검색"
            value={searchQuery}
            onChange={(e) => setSearchQuery(e.target.value)}
            className="w-full pl-10 pr-4 py-2 border rounded-lg focus:outline-none focus:ring-2 focus:ring-blue-500"
          />
        </div>
      </div>

      {/* 채팅방 목록 */}
      <div className="flex-1 overflow-y-auto">
        {filteredChatRooms.length === 0 ? (
          <div className="flex flex-col items-center justify-center h-full text-gray-500">
            <MessageSquare className="w-16 h-16 mb-3 text-gray-300" />
            <p>채팅방이 없습니다</p>
          </div>
        ) : (
          <div className="divide-y">
            {filteredChatRooms.map((room) => (
              <div
                key={room.id}
                onClick={() => handleChatClick(room.id)}
                className="bg-white px-4 py-3 hover:bg-gray-50 cursor-pointer transition-colors flex gap-3"
              >
                {/* 물건 이미지 */}
                <div className="relative">
                  <img
                    src={room.itemImage}
                    alt={room.itemName}
                    className="w-14 h-14 rounded-lg object-cover"
                  />
                  {room.unreadCount > 0 && (
                    <div className="absolute -top-1 -right-1 bg-red-500 text-white text-xs w-5 h-5 rounded-full flex items-center justify-center">
                      {room.unreadCount}
                    </div>
                  )}
                </div>

                {/* 채팅 정보 */}
                <div className="flex-1 min-w-0">
                  <div className="flex items-center justify-between mb-1">
                    <div className="font-medium truncate">{room.itemName}</div>
                    <div className="text-xs text-gray-500 whitespace-nowrap ml-2">
                      {room.lastMessageTime}
                    </div>
                  </div>
                  <div className="text-sm text-gray-600 mb-1">
                    {room.otherUserName}
                  </div>
                  <div className="text-sm text-gray-500 truncate">
                    {room.lastMessage}
                  </div>
                </div>
              </div>
            ))}
          </div>
        )}
      </div>
    </div>
  );
}
