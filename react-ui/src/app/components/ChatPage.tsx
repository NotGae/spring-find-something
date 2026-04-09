import { useState, useEffect, useRef } from "react";
import { useParams, useNavigate } from "react-router-dom";
import { ArrowLeft, Send, Image as ImageIcon } from "lucide-react";
import api from "../utils/axiosInstance";
import axios from "axios";
import { Client } from "@stomp/stompjs"; // 🌟 STOMP 클라이언트 임포트

interface Message {
  id: string;
  senderId: number;
  senderName: string;
  content: string;
  imageUrl?: string;
  timestamp: string;
  isMe: boolean;
}

interface ChatInfo {
  markerName: string;
  markerImage: string;
  otherUserName: string;
}

export default function ChatPage() {
  const { chatId } = useParams();
  const navigate = useNavigate();
  const [messages, setMessages] = useState<Message[]>([]);
  const [newMessage, setNewMessage] = useState("");
  const [chatInfo, setChatInfo] = useState<ChatInfo | null>(null);
  const [isLoading, setIsLoading] = useState(true);

  const messagesEndRef = useRef<HTMLDivElement>(null);
  const stompClient = useRef<Client | null>(null); // 🌟 웹소켓 클라이언트 객체를 담을 Ref

  const userString = localStorage.getItem("user");
  const currentUser = userString ? JSON.parse(userString) : null;
  const currentUserId = currentUser?.id;
  const token = localStorage.getItem("token"); // 🌟 헤더에 실어보낼 토큰

  useEffect(() => {
    if (chatId && chatId !== "undefined") {
      loadChatData();
      connectWebSocket();
    }

    // 🌟 컴포넌트 언마운트(채팅방 나가기) 시 웹소켓 연결 해제
    return () => {
      if (stompClient.current) {
        stompClient.current.deactivate();
      }
    };
  }, [chatId]);

  useEffect(() => {
    scrollToBottom();
  }, [messages]);

  const scrollToBottom = () => {
    messagesEndRef.current?.scrollIntoView({ behavior: "smooth" });
  };

  const loadChatData = async () => {
    try {
      const response = await api.get(`/api/chats/${chatId}`);

      setChatInfo(response.data.chatInfo);
      const loadedMessages = response.data.messages.map((msg: any) => ({
        ...msg,
        isMe: String(msg.senderId) === String(currentUserId),
           timestamp: new Date(msg.timestamp).toLocaleString("ko-KR", {
           month: "short", day: "numeric", hour: "2-digit", minute: "2-digit"
        })
      }));
      setMessages(loadedMessages);
    } catch (error) {
      console.error("채팅 내역을 불러오지 못했습니다.", error);
    } finally {
      setIsLoading(false);
    }
  };

  // 🌟 웹소켓 연결 및 구독 로직
  const connectWebSocket = () => {
    // 주의: 백엔드 주소에 맞게 ws://localhost:8080 등으로 변경이 필요할 수 있습니다.
    // 만약 프록시나 환경변수를 사용한다면 그에 맞게 설정해주세요.
    const socketUrl = import.meta.env.VITE_API_BASE_URL
      ? import.meta.env.VITE_API_BASE_URL.replace("http", "ws") + "/ws-stomp"
      : "ws://localhost:8080/ws-stomp";

    const client = new Client({
      brokerURL: socketUrl,
      connectHeaders: {
        Authorization: `Bearer ${token}`, // 백엔드 StompHandler에서 검증할 토큰
      },
      debug: (str) => {
        console.log("STOMP Debug:", str);
      },
      reconnectDelay: 5000,
      onConnect: () => {
        console.log("웹소켓 연결 성공!");
        // 🌟 내 채팅방 구독
        client.subscribe(`/sub/chats/${chatId}`, (message) => {
          const receivedMsg = JSON.parse(message.body);

          // 새로 수신된 메시지를 UI 규격에 맞게 변환
          const newMsg: Message = {
            id: receivedMsg.id,
            senderId: receivedMsg.senderId,
            senderName: receivedMsg.senderName,
            content: receivedMsg.content,
            imageUrl: receivedMsg.imageUrl,
            timestamp: new Date(receivedMsg.timestamp).toLocaleString("ko-KR", {
              month: "short", day: "numeric", hour: "2-digit", minute: "2-digit"
            }),
            isMe: String(receivedMsg.senderId) === String(currentUserId),
          };

          // 기존 메시지 목록에 추가
          setMessages((prev) => [...prev, newMsg]);
        });
      },
      onStompError: (frame) => {
        console.error("STOMP 에러 발생:", frame.headers["message"]);
      },
    });

    client.activate();
    stompClient.current = client;
  };

  const handleSendMessage = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!newMessage.trim()) return;

    const messageText = newMessage;
    setNewMessage(""); // 입력창 즉시 초기화

    try {
      // API 호출만 하면 백엔드에서 DB 저장 후 WebSocket으로 뿌려줍니다.
      await api.post(`/api/chats/${chatId}/messages`, {
        content: messageText,
        imageUrl: null
      });
      // 🌟 웹소켓이 받아서 setMessages를 해주므로 여기서 수동 추가 로직은 삭제합니다!
    } catch (error) {
      console.error("메시지 전송 실패", error);
      alert("메시지를 전송하지 못했습니다.");
    }
  };

  const handleImageUpload = async (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    if (!file) return;

    try {
      const presignedResponse = await api.post('/api/presigned-url', {
        filename: file.name,
        imageType: "CHAT_IMAGE"
      });

      const presignedUrl = presignedResponse.data;

      await axios.put(presignedUrl, file, {
        headers: {
          "Content-Type": file.type,
        },
      });

      const finalImageUrl = presignedUrl.split("?")[0];

      // API 전송만 처리
      await api.post(`/api/chats/${chatId}/messages`, {
        content: "",
        imageUrl: finalImageUrl
      });
      // 🌟 역시 수동 추가 로직 삭제
    } catch (error) {
      console.error("이미지 업로드 실패:", error);
      alert("이미지 업로드에 실패했습니다.");
    }
  };

  if (isLoading) {
    return (
      <div className="size-full flex items-center justify-center">
        <div className="animate-spin rounded-full h-12 w-12 border-b-2 border-blue-600"></div>
      </div>
    );
  }

  // 렌더링 영역(UI) 코드는 기존과 완벽하게 동일합니다
  return (
    <div className="size-full flex flex-col bg-gray-50">
      <div className="bg-white border-b px-4 py-3 flex items-center gap-3 shrink-0">
        <button
          onClick={() => navigate("/chats")}
          className="p-1 hover:bg-gray-100 rounded-full transition-colors"
        >
          <ArrowLeft className="w-5 h-5" />
        </button>

        <img
          src={chatInfo?.markerImage || "https://via.placeholder.com/40"}
          alt={chatInfo?.markerName}
          className="w-10 h-10 rounded-lg object-cover"
        />

        <div className="flex-1">
          <div className="font-medium">{chatInfo?.markerName}</div>
          <div className="text-sm text-gray-600">{chatInfo?.otherUserName}</div>
        </div>
      </div>

      <div className="flex-1 overflow-y-auto p-4 space-y-4">
        {messages.map((message) => (
          <div
            key={message.id}
            className={`flex ${message.isMe ? "justify-end" : "justify-start"}`}
          >
            <div
              className={`max-w-[70%] ${
                message.isMe ? "items-end" : "items-start"
              } flex flex-col`}
            >
              {!message.isMe && (
                <div className="text-xs text-gray-600 mb-1 px-1">
                  {message.senderName}
                </div>
              )}

              <div
                className={`rounded-lg p-3 ${
                  message.isMe
                    ? "bg-blue-600 text-white"
                    : "bg-white border border-gray-200"
                }`}
              >
                {message.imageUrl ? (
                  <img
                    src={message.imageUrl}
                    alt="Uploaded"
                    className="rounded-lg max-w-full cursor-pointer"
                    onClick={() => window.open(message.imageUrl, '_blank')}
                  />
                ) : (
                  <p className="whitespace-pre-wrap break-words">
                    {message.content}
                  </p>
                )}
              </div>

              <div
                className={`text-xs text-gray-500 mt-1 px-1 ${
                  message.isMe ? "text-right" : "text-left"
                }`}
              >
                {message.timestamp}
              </div>
            </div>
          </div>
        ))}
        <div ref={messagesEndRef} />
      </div>

      <form
        onSubmit={handleSendMessage}
        className="bg-white border-t px-4 py-3 flex items-center gap-2 shrink-0"
      >
        <label className="cursor-pointer p-2 hover:bg-gray-100 rounded-full transition-colors">
          <ImageIcon className="w-5 h-5 text-gray-600" />
          <input
            type="file"
            accept="image/*"
            onChange={handleImageUpload}
            className="hidden"
          />
        </label>

        <input
          type="text"
          value={newMessage}
          onChange={(e) => setNewMessage(e.target.value)}
          placeholder="메시지를 입력하세요"
          className="flex-1 px-4 py-2 border rounded-full focus:outline-none focus:ring-2 focus:ring-blue-500"
        />

        <button
          type="submit"
          disabled={!newMessage.trim()}
          className="p-2 bg-blue-600 text-white rounded-full hover:bg-blue-700 transition-colors disabled:bg-gray-400 disabled:cursor-not-allowed"
        >
          <Send className="w-5 h-5" />
        </button>
      </form>
    </div>
  );
}