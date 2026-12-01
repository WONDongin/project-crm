// 상담사 전용 공통 레이아웃
// 상담사 화면 공통 레이아웃
import { redirect } from "next/navigation";
import LogoutButton from "@/components/auth/LogoutButton";
import NotificationMenu from "@/components/common/NotificationMenu";
import FeedbackProvider from "@/components/common/FeedbackProvider";
import { getCurrentUser } from "@/lib/server/auth";
import CodeInitializer from "@/components/common/CodeInitializer";
import CrmBrand from "@/components/common/CrmBrand";
import ConsultantNav from "@/components/consultant/ConsultantNav";
import theme from "@/styles/CrmTheme.module.css";
import styles from "./ConsultantLayout.module.css";
// 상담사 접근 확인 및 공통 메뉴 렌더링
export default async function layout({
  children,
}: {
  children: React.ReactNode;
}) {
  const user = await getCurrentUser();

  // 서버에서 인증 검사
  if (!user) {
    redirect("/login");
  }

  if (user.role !== "ROLE_CONSULTANT") {
    redirect("/forbidden");
  }

  return (
    <div className={`${theme.theme} ${styles.layout}`}>
      <CodeInitializer />

      <a className={styles.skipLink} href="#main-content">본문으로 이동</a>
      <header className={styles.topbar}>
        <div className={styles.topbarInner}>
          <CrmBrand href="/consultant/dashboard" label="DIHS CRM 상담사 메인" />
          <span className={styles.product}>교육 상담 관리</span>
          <ConsultantNav />
          <div className={styles.account}>
            <span>{user.name} · 상담사</span>
            <LogoutButton />
            {/* 사용자별 공통 알림 메뉴 */}
            <NotificationMenu role="consultant" />
          </div>
        </div>
      </header>

      {/* 고객 및 계정 작업 결과 공통 팝업 */}
      <FeedbackProvider>
        <main id="main-content" className={`${styles.main} ${theme.workspace}`}>{children}</main>
      </FeedbackProvider>
    </div>
  );
}

