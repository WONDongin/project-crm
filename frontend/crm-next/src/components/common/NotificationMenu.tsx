// 관리자·상담사 공통 알림 아이콘 및 목록 팝오버
"use client";

import Link from "next/link";
import { useEffect, useId, useRef, useState } from "react";
import {
  deleteAllNotifications, deleteNotification, getNotifications,
  getUnreadNotification, readNotifications,
  type NotificationItem, type NotificationPage, type NotificationType,
} from "@/lib/api/notification.api";
import styles from "./NotificationMenu.module.css";

const labels: Record<NotificationType, string> = {
  NEW_CUSTOMER: "신규 상담 신청",
  UNASSIGNED_CUSTOMER: "미배정 고객",
  CUSTOMER_ASSIGNED: "담당 고객 배정",
  CONSULT_OVERDUE: "미상담 고객",
};

// 역할과 알림 유형에 맞는 기존 고객 관리 화면 연결
function customerHref(role: "admin" | "consultant", item: NotificationItem) {
  if (role === "consultant") return `/consultant/customers/${item.customerId}`;
  return item.notificationType === "UNASSIGNED_CUSTOMER"
    ? "/admin/customers?counselor=unassigned"
    : "/admin/customers";
}

export default function NotificationMenu({ role }: { role: "admin" | "consultant" }) {
  const [open, setOpen] = useState(false);
  const [unread, setUnread] = useState(false);
  const [data, setData] = useState<NotificationPage | null>(null);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState("");
  const menuRef = useRef<HTMLDivElement>(null);
  const triggerRef = useRef<HTMLButtonElement>(null);
  const running = useRef(false);
  const panelId = useId();

  // 헤더에서 30초 간격 및 창 포커스 복귀 시 미확인 알림 조회
  useEffect(() => {
    if (open) return;
    const controller = new AbortController();
    let checking = false;
    async function refreshUnread() {
      if (checking || document.visibilityState === "hidden") return;
      checking = true;
      try {
        const hasUnread = await getUnreadNotification(controller.signal);
        if (!controller.signal.aborted) setUnread(hasUnread);
      } catch {
        // 네트워크 오류 시 이전 알림 표시 유지
      } finally {
        checking = false;
      }
    }
    void refreshUnread();
    const timer = window.setInterval(refreshUnread, 30000);
    window.addEventListener("focus", refreshUnread);
    document.addEventListener("visibilitychange", refreshUnread);
    return () => {
      controller.abort();
      window.clearInterval(timer);
      window.removeEventListener("focus", refreshUnread);
      document.removeEventListener("visibilitychange", refreshUnread);
    };
  }, [open]);

  // 알림 영역 외부 클릭 및 Escape 입력 시 닫기
  useEffect(() => {
    if (!open) return;
    function onPointerDown(event: PointerEvent) {
      if (event.target instanceof Node && !menuRef.current?.contains(event.target)) {
        setOpen(false);
      }
    }
    function onKeyDown(event: KeyboardEvent) {
      if (event.key === "Escape") {
        setOpen(false);
        triggerRef.current?.focus();
      }
    }
    document.addEventListener("pointerdown", onPointerDown);
    document.addEventListener("keydown", onKeyDown);
    return () => {
      document.removeEventListener("pointerdown", onPointerDown);
      document.removeEventListener("keydown", onKeyDown);
    };
  }, [open]);

  // 삭제 및 페이지 이동 후 마지막 페이지가 비면 이전 페이지 재조회
  async function fetchPage(page: number) {
    let result = await getNotifications(page);
    if (!result.content.length && page > 0) {
      result = await getNotifications(Math.max(0, result.totalPages - 1));
    }
    setData(result);
  }

  // 요청 중복 방지 및 공통 오류 상태 처리
  async function run(action: () => Promise<void>) {
    if (running.current) return;
    running.current = true;
    setBusy(true);
    setError("");
    try {
      await action();
    } catch {
      setError("알림을 처리하지 못했습니다. 다시 시도해 주세요.");
    } finally {
      running.current = false;
      setBusy(false);
    }
  }

  // 목록 조회 성공 후 읽음 처리 및 파란 점 갱신
  function loadFirstPage() {
    return run(async () => {
      await fetchPage(0);
      await readNotifications();
      setUnread(await getUnreadNotification());
      setData(previous => previous && {
        ...previous,
        content: previous.content.map(item => ({ ...item, isRead: true })),
      });
    });
  }

  // 알림 아이콘 클릭 시 최신 알림 목록 로드
  function toggle() {
    if (open) {
      setOpen(false);
      return;
    }
    if (running.current) return;
    setData(null);
    setOpen(true);
    void loadFirstPage();
  }

  // 개별·전체 알림 삭제 요청 후 목록과 미확인 상태 재조회
  function remove(id?: number) {
    return run(async () => {
      if (id === undefined) {
        await deleteAllNotifications();
        setData({ content: [], number: 0, totalPages: 0, totalElements: 0 });
        await fetchPage(0);
      } else {
        await deleteNotification(id);
        setData(previous => previous && {
          ...previous,
          content: previous.content.filter(item => item.notificationId !== id),
          totalElements: Math.max(0, previous.totalElements - 1),
        });
        await fetchPage(data?.number ?? 0);
      }
      setUnread(await getUnreadNotification());
    });
  }

  return (
    <div className={styles.menu} ref={menuRef}>
      <button
        ref={triggerRef}
        type="button"
        className={styles.trigger}
        aria-label={unread ? "알림, 읽지 않은 알림 있음" : "알림"}
        aria-expanded={open}
        aria-controls={open ? panelId : undefined}
        disabled={!open && busy}
        onClick={toggle}
      >
        <svg width="23" height="23" viewBox="0 0 24 24" fill="none" stroke="currentColor"
          strokeWidth="1.7" strokeLinecap="round" strokeLinejoin="round" aria-hidden="true">
          <path d="M18 8a6 6 0 0 0-12 0c0 7-3 7-3 9h18c0-2-3-2-3-9" />
          <path d="M10 21h4" />
        </svg>
        {unread && <span className={styles.dot} aria-hidden="true" />}
      </button>

      {open && (
        <section id={panelId} aria-label="알림 목록" className={styles.panel} aria-busy={busy}>
          <div className={styles.heading}>
            <h2>알림</h2>
            {data && <span>전체 {data.totalElements}건</span>}
          </div>
          {error && (
            <div className={styles.error} role="alert">
              <p>{error}</p>
              <button type="button" disabled={busy} onClick={() => void loadFirstPage()}>다시 조회</button>
            </div>
          )}
          <div className={styles.list}>
            {!data && busy && <p className={styles.empty} role="status">알림을 불러오는 중입니다.</p>}
            {data && data.content.length === 0 && <p className={styles.empty}>새로운 알림이 없습니다.</p>}
            {data && data.content.length > 0 && (
              <ul>
                {data.content.map(item => (
                  <li key={item.notificationId} className={styles.item}>
                    <Link href={customerHref(role, item)} className={styles.itemLink} onClick={() => setOpen(false)}>
                      <span className={styles.type}>{labels[item.notificationType]}</span>
                      <span className={styles.message}>{item.message}</span>
                      <time dateTime={item.createdAt} className={styles.date}>
                        {item.createdAt.slice(0, 16).replace("T", " ")}
                      </time>
                    </Link>
                    <button type="button" className={styles.remove} aria-label={`${item.message} 알림 삭제`}
                      disabled={busy} onClick={() => void remove(item.notificationId)}>×</button>
                  </li>
                ))}
              </ul>
            )}
          </div>
          {data && data.totalPages > 1 && (
            <div className={styles.pagination} aria-label="알림 페이지 이동">
              <button type="button" disabled={busy || data.number === 0}
                onClick={() => void run(() => fetchPage(data.number - 1))}>이전</button>
              <span>{data.number + 1} / {data.totalPages}</span>
              <button type="button" disabled={busy || data.number + 1 >= data.totalPages}
                onClick={() => void run(() => fetchPage(data.number + 1))}>다음</button>
            </div>
          )}
          <div className={styles.footer}>
            <button type="button" disabled={busy || !data?.totalElements}
              onClick={() => void remove()}>알림 전체 삭제</button>
          </div>
        </section>
      )}
    </div>
  );
}
