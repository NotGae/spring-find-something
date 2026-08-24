import { describe, test, expect, beforeAll, beforeEach, afterEach } from 'vitest';
import { render, screen, fireEvent, waitFor } from "@testing-library/react";
import { MemoryRouter, Route, Routes } from "react-router-dom";
import { vi } from "vitest";
import ChatPage from "./ChatPage";
import api from "../utils/axiosInstance";

// 🌟 1. 명시적 모킹: Vitest가 자동 모킹하다가 get, post를 누락하는 것을 방지합니다.
vi.mock("../utils/axiosInstance", () => {
  return {
    default: {
      get: vi.fn(),
      post: vi.fn(),
      put: vi.fn(),
      delete: vi.fn(),
    },
  };
});

const mockedApi = api as any;

describe("ChatPage 컴포넌트 테스트", () => {
  const mockChatId = "test-uuid-1234";
  const currentUserId = 1;

  beforeAll(() => {
    // 🌟 2. JSDOM 환경 에러 완벽 차단: HTMLElement와 Element 모두 모킹합니다.
    window.HTMLElement.prototype.scrollIntoView = vi.fn();
    window.Element.prototype.scrollIntoView = vi.fn();
  });

  beforeEach(() => {
    // LocalStorage 모킹
    Storage.prototype.getItem = vi.fn(() =>
      JSON.stringify({ id: currentUserId, name: "나(현재유저)" })
    );

    // GET 요청 (채팅 내역 불러오기) 모킹
    mockedApi.get.mockResolvedValue({
      data: {
        chatInfo: {
          markerName: "잃어버린 지갑",
          markerImage: "wallet.jpg",
          otherUserName: "김철수",
        },
        messages: [
          {
            id: "msg-1",
            senderId: 2, // 상대방
            senderName: "김철수",
            content: "안녕하세요, 지갑 보관중입니다.",
            timestamp: "2026-03-27T10:30:00Z",
          },
        ],
      },
    });

    // POST 요청 (메시지 전송) 모킹
    mockedApi.post.mockResolvedValue({
      data: {
        messageId: "msg-2",
        timestamp: "2026-03-27T10:35:00Z",
      },
    });
  });

  afterEach(() => {
    vi.clearAllMocks();
  });

  test("채팅방 입장 시 기본 정보와 기존 메시지를 렌더링한다", async () => {
    render(
      <MemoryRouter initialEntries={[`/chats/${mockChatId}`]}>
        <Routes>
          <Route path="/chats/:chatId" element={<ChatPage />} />
        </Routes>
      </MemoryRouter>
    );

    // API 호출 검증
    await waitFor(() => {
      expect(mockedApi.get).toHaveBeenCalledWith(
        `/api/chats/${mockChatId}`,
        expect.objectContaining({ signal: expect.any(AbortSignal) }),
      );
    });

    expect(await screen.findByText("잃어버린 지갑")).toBeInTheDocument();

    // 🌟 수정: "김철수"는 헤더와 메시지 목록 2곳에 등장하므로 getAllByText를 사용해 배열의 길이를 검증합니다.
    expect(screen.getAllByText("김철수")).toHaveLength(2);

    expect(screen.getByText("안녕하세요, 지갑 보관중입니다.")).toBeInTheDocument();
  });

  test("메시지를 전송하면 API가 호출되고 입력창이 초기화된다", async () => {
    render(
      <MemoryRouter initialEntries={[`/chats/${mockChatId}`]}>
        <Routes>
          <Route path="/chats/:chatId" element={<ChatPage />} />
        </Routes>
      </MemoryRouter>
    );

    // 🌟 수정: 중복되는 "김철수" 대신 화면에 단 하나만 존재하는 마커 이름으로 로딩을 대기합니다.
    await screen.findByText("잃어버린 지갑");

    // 1. 메시지 입력
    const input = screen.getByPlaceholderText("메시지를 입력하세요");
    fireEvent.change(input, { target: { value: "감사합니다! 지금 갈게요." } });

    // 2. 전송 버튼 클릭
    const submitButton = input.closest("form")?.querySelector("button[type='submit']");
    expect(submitButton).not.toBeDisabled();

    if (submitButton) {
      fireEvent.click(submitButton);
    }

    // 3. API POST 호출 검증
    await waitFor(() => {
      expect(mockedApi.post).toHaveBeenCalledWith(
        "/api/chats/chat/messages",
        {
          chatRoomId: mockChatId,
          content: "감사합니다! 지금 갈게요.",
          imageUrl: null,
        },
      );
    });

    // 메시지는 WebSocket 수신 시 목록에 추가되며, 전송 직후 입력창은 초기화됩니다.
    expect(input).toHaveValue("");
  });
});
