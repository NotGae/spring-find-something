import React from 'react'
import ReactDOM from 'react-dom/client'
// App.tsx 파일의 실제 위치에 맞게 경로를 수정해주세요.
import App from './app/App.tsx'
// 전역 스타일을 위한 CSS 파일 (없다면 이 줄은 생략 가능)
import './styles/index.css'

// index.html의 'root' div를 찾아서 React 앱을 렌더링합니다.
ReactDOM.createRoot(document.getElementById('root')!).render(
  <React.StrictMode>
    <App />
  </React.StrictMode>,
)