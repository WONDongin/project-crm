// 상담사 메뉴 공통 컴포넌트
"use client";
import Link from "next/link";
import { usePathname } from "next/navigation";
import styles from "@/app/consultant/ConsultantLayout.module.css";
// 상담사 메뉴 및 현재 경로 표시
export default function ConsultantNav() {
  const pathname = usePathname();
  return <nav className={styles.nav} aria-label="상담사 메뉴">{[
    { href: "/consultant/dashboard", label: "메인" },
    { href: "/consultant/customers", label: "고객 관리" },
  ].map(item => <Link key={item.href} href={item.href} aria-current={pathname.startsWith(item.href) ? "page" : undefined}>{item.label}</Link>)}</nav>;
}
