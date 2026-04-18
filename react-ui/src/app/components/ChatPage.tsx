import { useState, useEffect, useRef } from "react";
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
  const stompClient = useRef<Client | null>(null);

  const userString = localStorage.getItem("user");
  const currentUser = userString ? JSON.parse(userString) : null;
  const currentUserId = currentUser?.id;
  const token = localStorage.getItem("token");

  const markAsRead = async (signal?: AbortSignal) => {
    try {
      // axios.patch는 두 번째 인자가 data, 세 번째 인자가 config입니다.
      await api.patch(`/api/chats/${chatId}/read`, {}, { signal });
    } catch (error: any) {
      // 취소된 요청은 에러 무시
      if (axios.isCancel(error) || error.name === 'CanceledError' || error.message === 'canceled') {
        return;
      }
      console.error("메시지 읽음 처리 실패", error);
    }
  };


  useEffect(() => {
    // 🌟 중복 요청 취소를 위한 AbortController 생성
    const abortController = new AbortController();
    let isMarked = false;

    if (chatId && chatId !== "undefined") {
      loadChatData(abortController.signal);
      connectWebSocket();

      if (!isMarked) {
        markAsRead(abortController.signal);
        isMarked = true;
      }
    }

    return () => {
      // 🌟 컴포넌트 언마운트 시 API 중복 요청 취소
      abortController.abort();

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

  // 🌟 signal 파라미터 추가
  const loadChatData = async (signal?: AbortSignal) => {
    try {
      // 🌟 axios 요청에 signal 전달
      const response = await api.get(`/api/chats/${chatId}`, { signal });

      setChatInfo(response.data.chatInfo);
      const loadedMessages = response.data.messages.map((msg: any) => ({
        ...msg,
        isMe: String(msg.senderId) === String(currentUserId),
        timestamp: new Date(msg.timestamp).toLocaleString("ko-KR", {
          month: "short", day: "numeric", hour: "2-digit", minute: "2-digit"
        })
      }));
      setMessages(loadedMessages);
    } catch (error: any) {
      // 🌟 취소된 요청인 경우 에러 처리 생략
      if (axios.isCancel(error) || error.name === 'CanceledError' || error.message === 'canceled') {
        console.log('중복된 채팅 상세 조회 API 요청이 취소되었습니다.');
        return;
      }
      console.error("채팅 내역을 불러오지 못했습니다.", error);
    } finally {
      setIsLoading(false);
    }
  };

  const connectWebSocket = () => {
    const socketUrl = import.meta.env.VITE_API_BASE_URL
      ? import.meta.env.VITE_API_BASE_URL.replace("http", "ws") + "/ws-stomp"
      : "ws://localhost:8080/ws-stomp";

    const client = new Client({
      brokerURL: socketUrl,
      connectHeaders: {
        Authorization: `Bearer ${token}`,
      },
      debug: (str) => {
        console.log("STOMP Debug:", str);
      },
      reconnectDelay: 5000,
      onConnect: () => {
        console.log("웹소켓 연결 성공!");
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
            isMe: String(receivedMsg.senderId) === String(currentUserId),
          };

          setMessages((prev) => [...prev, newMsg]);

          if (String(receivedMsg.senderId) !== String(currentUserId)) {
            markAsRead();
          }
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
    setNewMessage("");

    try {
      await api.post(`/api/chats/${chatId}/messages`, {
        content: messageText,
        imageUrl: null
      });
    } catch (error) {
      console.error("메시 전송 실패", error);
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

      await api.post(`/api/chats/${chatId}/messages`, {
        content: "",
        imageUrl: finalImageUrl
      });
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