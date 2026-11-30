// 비회원 상담 페이지 공통 레이아웃
import theme from "@/styles/CrmTheme.module.css";
import styles from "./ConsultPage.module.css";
import CodeInitializer from "@/components/common/CodeInitializer";

// 상담 페이지 공통 영역 렌더링
export default function ConsultLayout({
  children,
}: {
  children: React.ReactNode;
}) {
  return (
    <div className={`${theme.theme} ${styles.publicRoot}`}>
      <CodeInitializer />
      {children}
    </div>
  );
}
