import { createBrowserRouter } from "react-router-dom";
import RootLayout from "./components/RootLayout";
import MapPage from "./components/MapPage";
import RegisterItemPage from "./components/RegisterItemPage";
import ChatRoomList from "./components/ChatRoomList";
import ChatPage from "./components/ChatPage";
import LoginPage from "./components/LoginPage";
import PublicRoute from "./PublicRoute";

export const router = createBrowserRouter([
  {
    path: "/",
    Component: RootLayout,
    children: [
      { index: true, Component: MapPage },
      { path: "register", Component: RegisterItemPage },
      { path: "chats", Component: ChatRoomList },
      { path: "chats/:chatId", Component: ChatPage },
    ],
  },
  {
    path: "/login",
    element: (
      <PublicRoute>
        <LoginPage />
      </PublicRoute>
    ),
  },
]);