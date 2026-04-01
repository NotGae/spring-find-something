import { RouterProvider } from "react-router-dom";
import { router } from "./routes";

export default function App() {
  return (
    <div className="size-full flex items-center justify-center">
      {/* 라우터를 제공하여 URL에 맞는 화면을 렌더링하도록 합니다. */}
      <RouterProvider router={router} />
    </div>
  );
}