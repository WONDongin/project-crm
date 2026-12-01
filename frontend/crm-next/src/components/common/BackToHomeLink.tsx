// 프로젝트 소개 페이지로 돌아가는 링크
import Link from "next/link";
import styles from "./BackToHomeLink.module.css";
import theme from "@/styles/CrmTheme.module.css";

// 홈 이동 링크 렌더링
export default function BackToHomeLink() {
  return (
    <Link href="/" className={styles.link}>
      <svg aria-hidden="true" viewBox="0 0 24 24" width="16" height="16" fill="none" stroke="currentColor" strokeWidth="1.8" strokeLinecap="round" strokeLinejoin="round"><path d="M20 12H5m6-6-6 6 6 6" /></svg>
      <span className={theme.controlText}>뒤로가기</span>
    </Link>
  );
}
