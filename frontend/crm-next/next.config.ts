// Next.js 애플리케이션 설정
import type { NextConfig } from "next";

const backendUrl =
  process.env.BACKEND_API_URL || "http://localhost:8080";

const nextConfig: NextConfig = {
  // 백엔드 API 요청 경로 연결
  async rewrites() {
    return [
      {
        source: "/backend-api/:path*",
        destination: `${backendUrl}/:path*`,
      },
    ];
  },
};

export default nextConfig;