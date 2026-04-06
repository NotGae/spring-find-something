import { useState, useEffect, useRef } from "react";
import { useParams, useNavigate } from "react-router-dom";
import { ArrowLeft, Send, Image as ImageIcon } from "lucide-react";
import api from "../utils/axiosInstance"; // 🌟 백엔드 API 요청용
import axios from "axios"; // 🌟 S3 직접 업로드용 (토큰 포함 방지)

interface Message {
  id: string;
  senderId: string;
  senderName: string;
  content: string;
  imageUrl?: string;
  timestamp: string;
  isMe: boolean;
}

interface ChatInfo {
  itemName: string;
  itemImage: string;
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
  const currentUserId = "current-user"; // Mock: 실제로는 인증된 사용자 ID

  useEffect(() => {
    loadChatData();
    // TODO: 실시간 채팅을 위한 WebSocket 연결
    // const ws = new WebSocket('wss://your-backend.com/chat/' + chatId);
    // ws.onmessage = (event) => {
    //   const message = JSON.parse(event.data);
    //   setMessages(prev => [...prev, message]);
    // };
    // return () => ws.close();
  }, [chatId]);

  useEffect(() => {
    scrollToBottom();
  }, [messages]);

  const scrollToBottom = () => {
    messagesEndRef.current?.scrollIntoView({ behavior: "smooth" });
  };

  const loadChatData = async () => {
    // TODO: 실제 백엔드 API 호출
    // try {
    //   const response = await api.get(`/api/chats/${chatId}`);
    //   setChatInfo(response.data.chatInfo);
    //   setMessages(response.data.messages);
    //   setIsLoading(false);
    // } catch (error) {
    //   console.error("채팅 내역을 불러오지 못했습니다.", error);
    // }

    // Mock 데이터
    setTimeout(() => {
      setChatInfo({
        itemName: "아이폰 15 Pro",
        itemImage: "https://picsum.photos/60/60?random=1",
        otherUserName: "김철수",
      });

      const mockMessages: Message[] = [
        {
          id: "msg-1",
          senderId: "other-user",
          senderName: "김철수",
          content: "안녕하세요! 분실물에 대해 문의드립니다.",
          timestamp: "2026-03-27 10:30",
          isMe: false,
        },
        {
          id: "msg-2",
          senderId: currentUserId,
          senderName: "나",
          content: "네, 무엇이 궁금하신가요?",
          timestamp: "2026-03-27 10:32",
          isMe: true,
        },
        {
          id: "msg-3",
          senderId: "other-user",
          senderName: "김철수",
          content: "혹시 케이스 색상이 어떻게 되나요?",
          timestamp: "2026-03-27 10:35",
          isMe: false,
        },
        {
          id: "msg-4",
          senderId: currentUserId,
          senderName: "나",
          content: "검은색 케이스입니다.",
          timestamp: "2026-03-27 10:36",
          isMe: true,
        },
        {
          id: "msg-5",
          senderId: currentUserId,
          senderName: "나",
          content: "사진 보내드릴게요.",
          timestamp: "2026-03-27 10:36",
          isMe: true,
        },
        {
          id: "msg-6",
          senderId: currentUserId,
          senderName: "나",
          content: "",
          imageUrl: "https://picsum.photos/300/200?random=10",
          timestamp: "2026-03-27 10:37",
          isMe: true,
        },
        {
          id: "msg-7",
          senderId: "other-user",
          senderName: "김철수",
          content: "확인했습니다. 감사합니다!",
          timestamp: "2026-03-27 10:40",
          isMe: false,
        },
      ];

      setMessages(mockMessages);
      setIsLoading(false);
    }, 500);
  };

  const handleSendMessage = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!newMessage.trim()) return;

    const message: Message = {
      id: `msg-${Date.now()}`,
      senderId: currentUserId,
      senderName: "나",
      content: newMessage,
      timestamp: new Date().toLocaleString("ko-KR"),
      isMe: true,
    };

    // TODO: 실제 백엔드 API 호출
    // try {
    //   await api.post(`/api/chats/${chatId}/messages`, { content: newMessage });
    // } catch (error) {
    //   console.error("메시지 전송 실패", error);
    //   alert("메시지를 전송하지 못했습니다.");
    //   return; // 실패 시 로컬 상태 업데이트 방지
    // }

    setMessages((prev) => [...prev, message]);
    setNewMessage("");
  };

  const handleImageUpload = async (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    if (!file) return;

    // TODO: 실제 이미지 업로드
    // 🌟 S3 연동 이미지 업로드 로직 (Axios + Presigned URL 방식)
    // try {
    //   // 1. S3 Presigned URL 요청 (단일 파일)
    //   // imageType은 백엔드의 S3 관련 Enum 설정에 맞게 변경하세요 (예: "CHAT_IMAGE")
    //   const presignedResponse = await api.post('/api/presigned-url', {
    //     filename: file.name,
    //     imageType: "CHAT_IMAGE"
    //   });
    //
    //   // S3Controller의 /api/presigned-url은 문자열(String)로 URL을 반환합니다.
    //   const presignedUrl = presignedResponse.data;
    //
    //   // 2. S3에 이미지 파일 직접 업로드 (기본 axios 사용)
    //   await axios.put(presignedUrl, file, {
    //     headers: {
    //       "Content-Type": file.type, // 파일의 실제 MIME 타입 지정
    //     },
    //   });
    //
    //   // 3. 업로드 완료된 S3 이미지의 순수 URL 추출 (? 이후의 서명 파라미터 제거)
    //   const finalImageUrl = presignedUrl.split("?")[0];
    //
    //   // 4. 메시지 전송 API 호출 (이미지 URL 포함)
    //   // await api.post(`/api/chats/${chatId}/messages`, {
    //   //   content: "",
    //   //   imageUrl: finalImageUrl
    //   // });
    //
    // } catch (error) {
    //   console.error("이미지 업로드 실패:", error);
    //   alert("이미지 업로드에 실패했습니다.");
    //   return; // 🌟 실패 시 아래 Mock 로직이 실행되지 않도록 방어
    // }

    // Mock: 미리보기 URL 생성
    const reader = new FileReader();
    reader.onloadend = () => {
      const imageMessage: Message = {
        id: `msg-${Date.now()}`,
        senderId: currentUserId,
        senderName: "나",
        content: "",
        imageUrl: reader.result as string,
        timestamp: new Date().toLocaleString("ko-KR"),
        isMe: true,
      };

      setMessages((prev) => [...prev, imageMessage]);
    };
    reader.readAsDataURL(file);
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
      {/* 헤더 */}
      <div className="bg-white border-b px-4 py-3 flex items-center gap-3">
        <button
          onClick={() => navigate("/chats")}
          className="p-1 hover:bg-gray-100 rounded-full transition-colors"
        >
          <ArrowLeft className="w-5 h-5" />
        </button>

        <img
          src={chatInfo?.itemImage}
          alt={chatInfo?.itemName}
          className="w-10 h-10 rounded-lg object-cover"
        />

        <div className="flex-1">
          <div className="font-medium">{chatInfo?.itemName}</div>
          <div className="text-sm text-gray-600">{chatInfo?.otherUserName}</div>
        </div>
      </div>

      {/* 메시지 목록 */}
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
                    className="rounded-lg max-w-full"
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

      {/* 메시지 입력 */}
      <form
        onSubmit={handleSendMessage}
        className="bg-white border-t px-4 py-3 flex items-center gap-2"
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
