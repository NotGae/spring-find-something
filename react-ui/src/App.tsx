import { useState, useEffect } from 'react';
import reactLogo from './assets/react.svg';
import viteLogo from "./assets/vite.svg";
import './App.css';

function App() {
  const [count, setCount] = useState(0)
  const [serverTime, setServerTime] = useState('')

  useEffect(() => {
    const fetchTime = () => {
      fetch('/api/server/time')
        .then(response => response.text())
        .then(time => {
          setServerTime(time);
        });
    };

    fetchTime(); // 초기 실행
    const interval = setInterval(fetchTime, 1000); // 1초마다 실행

    return () => clearInterval(interval); // cleanup
  }, [])

  return (
    <>
      <div>
        <label>current server time - {serverTime}</label>
      </div>
      <div>
        <a href="https://vite.dev" target="_blank">
          <img src={viteLogo} className="logo" alt="Vite logo" />
        </a>
        <a href="https://react.dev" target="_blank">
          <img src={reactLogo} className="logo react" alt="React logo" />
        </a>
      </div>
      ...
    </>
  )
}

export default App