import { useState, useEffect } from "react";
import { useNavigate } from "react-router-dom";
import { MessageSquare, Search } from "lucide-react";
import api from "../utils/axiosInstance";

interface ChatRoom {
  id: string;
  markerName: string;
  markerImage: string;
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
    const abortController = new AbortController();

    const loadChatRooms = async () => {
      try {
        const response = await api.get('/api/chats', {
          signal: abortController.signal
        });

        const roomsData = response.data?.chatRooms || response.data;
        setChatRooms(Array.isArray(roomsData) ? roomsData : []);
      } catch (error: any) {
        if (error.name === 'CanceledError' || error.message === 'canceled') {
          return;
        }
        console.error("채팅방 목록을 불러오지 못했습니다.", error);
      } finally {
        setIsLoading(false);
      }
    };

    loadChatRooms();

    return () => {
      abortController.abort();
    };
  }, []);

  const filteredChatRooms = (Array.isArray(chatRooms) ? chatRooms : []).filter(
    (room) =>
      room.markerName?.toLowerCase().includes(searchQuery.toLowerCase()) ||
      room.otherUserName?.toLowerCase().includes(searchQuery.toLowerCase())
  );

  const handleChatClick = (chatId: string) => {
    navigate(`/chats/${chatId}`);
  };

  const formatTime = (timeString: string) => {
    if (!timeString) return "";
    const date = new Date(timeString);
    return date.toLocaleTimeString("ko-KR", { hour: "2-digit", minute: "2-digit" });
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
                <div className="relative">
                  <img
                    src={room.markerImage || "https://via.placeholder.com/80"}
                    alt={room.markerName}
                    className="w-14 h-14 rounded-lg object-cover"
                  />
                  {room.unreadCount > 0 && (
                    <div className="absolute -top-1 -right-1 bg-red-500 text-white text-xs w-5 h-5 rounded-full flex items-center justify-center">
                      {room.unreadCount}
                    </div>
                  )}
                </div>

                <div className="flex-1 min-w-0">
                  <div className="flex items-center justify-between mb-1">
                    <div className="font-medium truncate">{room.markerName}</div>
                    <div className="text-xs text-gray-500 whitespace-nowrap ml-2">
                      {formatTime(room.lastMessageTime)}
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