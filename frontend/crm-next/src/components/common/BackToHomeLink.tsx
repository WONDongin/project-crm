import Link from "next/link";
import styles from "./BackToHomeLink.module.css";

export default function BackToHomeLink() {
  return (
    <Link href="/" className={styles.link}>
      <span aria-hidden="true">←</span>
      뒤로가기
    </Link>
  );
}
