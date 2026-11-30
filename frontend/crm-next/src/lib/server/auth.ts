// 서버 측 로그인 사용자 조회
import { cookies } from "next/headers";

// 인증 쿠키 기반 현재 사용자 조회
export async function getCurrentUser() {
  const cookieStore = await cookies();
  const token = cookieStore.get("accessToken");

  if (!token) return null;

  const backendUrl =
    process.env.BACKEND_API_URL || "http://localhost:8080";

  const res = await fetch(`${backendUrl}/auth/me`, {
    headers: {
      Cookie: `accessToken=${token.value}`,
    },
    cache: "no-store",
  });

  if (!res.ok) return null;

  return res.json();
}