// 프로젝트 소개 페이지로 돌아가는 링크
import Link from "next/link";
import styles from "./BackToHomeLink.module.css";

// 홈 이동 링크 렌더링
export default function BackToHomeLink() {
  return (
    <Link href="/" className={styles.link}>
      <span aria-hidden="true">←</span>
      뒤로가기
    </Link>
  );
}
