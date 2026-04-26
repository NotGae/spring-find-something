import { useState, useEffect, useRef, useCallback } from "react";
import { useParams, useNavigate } from "react-router-dom";
import { ArrowLeft, Send, Image as ImageIcon } from "lucide-react";
import api from "../utils/axiosInstance";
import axios from "axios";
import { Client } from "@stomp/stompjs";

interface Message {
  id: string;
  senderId: number;
  senderName: string;
  content: string;
  imageUrl?: string;
  timestamp: string; // 화면 표시용 (예: 3월 27일 오후 3:00)
  rawTimestamp: string; // 🌟 API 커서 요청용 원본 시간 (ISO 형태)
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

  // 상태 관리
  const [isLoading, setIsLoading] = useState(true);
  const [isFetchingPast, setIsFetchingPast] = useState(false); // 과거 메시지 로딩 상태
  const [hasMore, setHasMore] = useState(true); // 더 불러올 메시지가 있는지 여부
  const [isInitialScrollDone, setIsInitialScrollDone] = useState(false);

  // DOM Refs
  const messagesEndRef = useRef<HTMLDivElement>(null); // 맨 아래
  const topObserverRef = useRef<HTMLDivElement>(null); // 맨 위 (무한 스크롤 감지용)
  const chatContainerRef = useRef<HTMLDivElement>(null); // 스크롤 컨테이너
  const stompClient = useRef<Client | null>(null);

  const userString = localStorage.getItem("user");
  const currentUser = userString ? JSON.parse(userString) : null;
  const currentUserId = currentUser?.id;
  const token = localStorage.getItem("token");

  useEffect(() => {
    const abortController = new AbortController();

    if (chatId && chatId !== "undefined") {
      loadChatData(abortController.signal);
      connectWebSocket();
    }

    return () => {
      abortController.abort();
      if (stompClient.current) {
        stompClient.current.deactivate();
      }
    };
  }, [chatId]);

  // 🌟 (기존 수정) 초기 로드 시 한 번만 맨 아래로 이동
  const scrollToBottom = () => {
      setTimeout(() => {
        messagesEndRef.current?.scrollIntoView({ behavior: "auto" });
        setTimeout(() => {
          setIsInitialScrollDone(true); // 스크롤이 다 내려간 뒤에야 무한 스크롤 활성화!
        }, 100);
      }, 100);
    };

  const loadChatData = async (signal?: AbortSignal) => {
    try {
      const response = await api.get(`/api/chats/${chatId}`, { signal });

      setChatInfo(response.data.chatInfo);

      const loadedMessages = response.data.messages.map((msg: any) => ({
        ...msg,
        isMe: String(msg.senderId) === String(currentUserId),
        timestamp: new Date(msg.timestamp).toLocaleString("ko-KR", {
          month: "short", day: "numeric", hour: "2-digit", minute: "2-digit"
        }),
        rawTimestamp: msg.timestamp
      }));

      setMessages(loadedMessages);

      setHasMore(response.data.hasNext);

      scrollToBottom(); // 초기 로드 후 맨 아래로 스크롤
    } catch (error: any) {
      if (axios.isCancel(error) || error.name === 'CanceledError' || error.message === 'canceled') return;
      console.error("채팅 내역을 불러오지 못했습니다.", error);
    } finally {
      setIsLoading(false);
    }
  };
  // 🌟 (신규) 과거 메시지 불러오기
  const loadPastMessages = useCallback(async () => {
    if (!hasMore || isFetchingPast || messages.length === 0) return;

    setIsFetchingPast(true);
    try {
      const cursor = messages[0].rawTimestamp;
      const response = await api.get(`/api/chats/${chatId}/messages?cursor=${cursor}`);

      // 🌟 1. 백엔드 응답에서 content와 hasNext를 직접 구조분해 할당!
      const { content, hasNext } = response.data;

      const pastMessages = content.map((msg: any) => ({
          id: msg.id,
          senderId: msg.senderId,
          senderName: msg.senderName,
          content: msg.content,
          imageUrl: msg.imageUrl,
          isMe: String(msg.senderId) === String(currentUserId),
          timestamp: new Date(msg.timestamp).toLocaleString("ko-KR", {
            month: "short", day: "numeric", hour: "2-digit", minute: "2-digit"
          }),
          rawTimestamp: msg.timestamp
        }));

      // 🌟 2. 추측 대신 백엔드가 알려준 hasNext 값을 그대로 사용!
      setHasMore(hasNext);

      // 3. 스크롤 위치 고정 (기존과 동일)
      const container = chatContainerRef.current;
      const previousScrollHeight = container ? container.scrollHeight : 0;

      setMessages((prev) => [...pastMessages, ...prev]);

      setTimeout(() => {
        if (container) {
          container.scrollTop = container.scrollHeight - previousScrollHeight;
        }
      }, 0);

    } catch (error) {
      console.error("과거 메시지를 불러오는데 실패했습니다.", error);
    } finally {
      setIsFetchingPast(false);
    }
  }, [chatId, hasMore, isFetchingPast, messages, currentUserId]);

  // 🌟 (수정) Intersection Observer 로직
  useEffect(() => {
    // 초기 스크롤이 끝나지 않았으면 작동 금지!
    if (!isInitialScrollDone || isLoading || !hasMore || messages.length === 0) return;

    const observer = new IntersectionObserver(
      (entries) => {
        if (entries[0].isIntersecting) {
          loadPastMessages();
        }
      },
      { threshold: 0.1 }
    );

    if (topObserverRef.current) {
      observer.observe(topObserverRef.current);
    }

    return () => observer.disconnect();
  }, [loadPastMessages, isInitialScrollDone, isLoading, hasMore, messages.length]);

  const connectWebSocket = () => {
    const socketUrl = import.meta.env.VITE_API_BASE_URL
      ? import.meta.env.VITE_API_BASE_URL.replace("http", "ws") + "/ws-stomp"
      : "ws://localhost:8080/ws-stomp";

    const client = new Client({
      brokerURL: socketUrl,
      connectHeaders: { Authorization: `Bearer ${token}` },
      reconnectDelay: 5000,
      onConnect: () => {
        client.subscribe(`/sub/chats/${chatId}`, (message) => {
          const receivedMsg = JSON.parse(message.body);

          const newMsg: Message = {
            id: receivedMsg.id,
            senderId: receivedMsg.senderId,
            senderName: receivedMsg.senderName,
            content: receivedMsg.content,
            imageUrl: receivedMsg.imageUrl,
            timestamp: new Date(receivedMsg.timestamp).toLocaleString("ko-KR", {
              month: "short", day: "numeric", hour: "2-digit", minute: "2-digit"
            }),
            rawTimestamp: receivedMsg.timestamp, // 🌟 원본 시간 추가
            isMe: String(receivedMsg.senderId) === String(currentUserId),
          };

          setMessages((prev) => [...prev, newMsg]);
          scrollToBottom(); // 🌟 새 메시지가 올 때는 무조건 아래로 스크롤
        });
      },
    });

    client.activate();
    stompClient.current = client;
  };

  const handleSendMessage = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!newMessage.trim()) return;

    const messageText = newMessage;
    setNewMessage("");

    try {
      await api.post(`/api/chats/chat/messages`, {
        chatRoomId: chatId,
        content: messageText,
        imageUrl: null
      });
    } catch (error: any) {
      const errorMessage = error.response?.data?.message || "메시지를 전송하지 못했습니다.";
      alert(`${errorMessage}`);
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
        headers: { "Content-Type": file.type },
      });

      const finalImageUrl = presignedUrl.split("?")[0];

      await api.post(`/api/chats/chat/messages`, {
        chatRoomId: chatId,
        content: "",
        imageUrl: finalImageUrl
      });
    } catch (error: any) {
      const errorMessage = error.response?.data?.message || "이미지 업로드에 실패했습니다.";
      alert(`${errorMessage}`);
    }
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
      <div className="bg-white border-b px-4 py-3 flex items-center gap-3 shrink-0">
        <button onClick={() => navigate("/chats")} className="p-1 hover:bg-gray-100 rounded-full transition-colors">
          <ArrowLeft className="w-5 h-5" />
        </button>

        <img src={chatInfo?.markerImage || "https://via.placeholder.com/40"} alt={chatInfo?.markerName} className="w-10 h-10 rounded-lg object-cover" />

        <div className="flex-1">
          <div className="font-medium">{chatInfo?.markerName}</div>
          <div className="text-sm text-gray-600">{chatInfo?.otherUserName}</div>
        </div>
      </div>

      {/* 🌟 ref={chatContainerRef} 추가 */}
      <div ref={chatContainerRef} className="flex-1 overflow-y-auto p-4 space-y-4">

        {/* 🌟 무한 스크롤 옵저버 타겟 */}
        <div ref={topObserverRef} className="h-1" />

        {/* 과거 데이터 로딩 스피너 */}
        {isFetchingPast && (
          <div className="flex justify-center py-2">
            <div className="animate-spin rounded-full h-6 w-6 border-b-2 border-blue-600"></div>
          </div>
        )}

        {messages.map((message) => (
          <div key={message.id} className={`flex ${message.isMe ? "justify-end" : "justify-start"}`}>
            <div className={`max-w-[70%] ${message.isMe ? "items-end" : "items-start"} flex flex-col`}>
              {!message.isMe && <div className="text-xs text-gray-600 mb-1 px-1">{message.senderName}</div>}

              <div className={`rounded-lg p-3 ${message.isMe ? "bg-blue-600 text-white" : "bg-white border border-gray-200"}`}>
                {message.imageUrl ? (
                  <img src={message.imageUrl} alt="Uploaded" className="rounded-lg max-w-full cursor-pointer" onClick={() => window.open(message.imageUrl, '_blank')} />
                ) : (
                  <p className="whitespace-pre-wrap break-words">{message.content}</p>
                )}
              </div>

              <div className={`text-xs text-gray-500 mt-1 px-1 ${message.isMe ? "text-right" : "text-left"}`}>
                {message.timestamp}
              </div>
            </div>
          </div>
        ))}
        <div ref={messagesEndRef} />
      </div>

      <form onSubmit={handleSendMessage} className="bg-white border-t px-4 py-3 flex items-center gap-2 shrink-0">
        <label className="cursor-pointer p-2 hover:bg-gray-100 rounded-full transition-colors">
          <ImageIcon className="w-5 h-5 text-gray-600" />
          <input type="file" accept="image/*" onChange={handleImageUpload} className="hidden" />
        </label>

        <input type="text" value={newMessage} onChange={(e) => setNewMessage(e.target.value)} placeholder="메시지를 입력하세요" className="flex-1 px-4 py-2 border rounded-full focus:outline-none focus:ring-2 focus:ring-blue-500" />

        <button type="submit" disabled={!newMessage.trim()} className="p-2 bg-blue-600 text-white rounded-full hover:bg-blue-700 transition-colors disabled:bg-gray-400 disabled:cursor-not-allowed">
          <Send className="w-5 h-5" />
        </button>
      </form>
    </div>
  );
}