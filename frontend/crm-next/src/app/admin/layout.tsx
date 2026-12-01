// 관리자 전용 공통 레이아웃
import { redirect } from "next/navigation";

import LogoutButton from "@/components/auth/LogoutButton";
import NotificationMenu from "@/components/common/NotificationMenu";
import FeedbackProvider from "@/components/common/FeedbackProvider";
import { getCurrentUser } from "@/lib/server/auth";

import CodeInitializer from "@/components/common/CodeInitializer";
import styles from "./AdminLayout.module.css";
import CrmBrand from "@/components/common/CrmBrand";
import AdminNav from "@/components/admin/AdminNav";
import theme from "@/styles/CrmTheme.module.css";

// 관리자 접근 확인 및 공통 메뉴 렌더링
export default async function layout({
  children,
}: {
  children: React.ReactNode;
}) {
  const user = await getCurrentUser();

  if (!user || user.role !== "ROLE_ADMIN") {
    redirect("/login");
  }

  return (
    <div className={`${theme.theme} ${styles.layout}`}>
      <CodeInitializer />

      <a className={styles.skipLink} href="#main-content">본문으로 이동</a>
      <header className={styles.topbar}>
        <div className={styles.topbarInner}>
          <CrmBrand href="/admin/dashboard" label="DIHS CRM 관리자 메인" />
          <span className={styles.product}>관리자</span>
          <AdminNav />
          <div className={styles.account}>
            <span>{user.name} · 관리자</span>
            <LogoutButton />
            {/* 사용자별 공통 알림 메뉴 */}
            <NotificationMenu role="admin" />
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
