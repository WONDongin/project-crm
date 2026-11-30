// 애플리케이션 공통 루트 레이아웃
// 전역 레이아웃 (global.css 적용)
import type { Metadata } from "next";
import { Geist, Geist_Mono } from "next/font/google";
import "@/styles/globals.css";

const geistSans = Geist({
  variable: "--font-geist-sans",
  subsets: ["latin"],
});

const geistMono = Geist_Mono({
  variable: "--font-geist-mono",
  subsets: ["latin"],
});

export const metadata: Metadata = {
  title: "DIHS CRM | 교육 상담 고객 관리 시스템",
  description: "상담 신청부터 고객 관리와 상담 기록까지, DIHS CRM 서비스를 체험해 보세요.",
};

// 공통 폰트 및 전역 화면 레이아웃 적용
export default function RootLayout({
  children,
}: Readonly<{
  children: React.ReactNode;
}>) {
  return (
    <html lang="ko">
      <body
        className={`${geistSans.variable} ${geistMono.variable} antialiased`}
      >
        {children}
      </body>
    </html>
  );
}
