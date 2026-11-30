// 로그아웃 버튼 컴포넌트
"use client";

import { logout } from "@/lib/api/auth.api";

// 로그아웃 버튼 렌더링
export default function LogoutButton() {

  // 로그아웃 요청 및 로그인 화면 이동
  const handleLogout = async () => {
    await logout();
  };

  return (
    <button onClick={handleLogout}>
      로그아웃
    </button>
  );
}