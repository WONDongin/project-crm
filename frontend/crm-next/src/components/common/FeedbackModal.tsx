// 사용자 안내 및 확인 팝업 컴포넌트
"use client";

import { useEffect, useId, useRef } from "react";

import styles from "./FeedbackModal.module.css";

type FeedbackModalProps = {
  type: "success" | "error";
  title: string;
  message: string;
  confirmLabel?: string;
  onClose: () => void;
};

// 안내 팝업 렌더링
export default function FeedbackModal({
  type,
  title,
  message,
  confirmLabel = "확인",
  onClose,
}: FeedbackModalProps) {
  const dialogRef = useRef<HTMLDialogElement>(null);
  const titleId = useId();
  const messageId = useId();

  // 브라우저 기본 모달로 배경 조작 및 포커스 이탈 차단
  useEffect(() => {
    const dialog = dialogRef.current;
    if (!dialog) return;
    dialog.showModal();
    dialog.querySelector<HTMLButtonElement>(`.${styles.confirmButton}`)?.focus();
    return () => dialog.close();
  }, []);

  return (
    <dialog
      ref={dialogRef}
      className={styles.dialog}
      aria-modal="true"
      aria-labelledby={titleId}
      aria-describedby={messageId}
      role="alertdialog"
      onCancel={(event) => {
        event.preventDefault();
        onClose();
      }}
    >
      <button
        type="button"
        className={styles.closeButton}
        aria-label="팝업 닫기"
        onClick={onClose}
      >
        <svg viewBox="0 0 24 24" aria-hidden="true">
          <path d="m6 6 12 12M18 6 6 18" />
        </svg>
      </button>

      <div
        className={`${styles.iconWrap} ${
          type === "success" ? styles.successIcon : styles.errorIcon
        }`}
        aria-hidden="true"
      >
        {type === "success" ? (
          <svg viewBox="0 0 48 48">
            <path d="m12 24 8 8 17-18" />
          </svg>
        ) : (
          <svg viewBox="0 0 48 48">
            <path d="M24 13v15M24 35h.02" />
          </svg>
        )}
      </div>

      <h2 id={titleId} className={styles.title}>
        {title}
      </h2>
      <p id={messageId} className={styles.message}>
        {message}
      </p>

      <button
        type="button"
        className={styles.confirmButton}
        onClick={onClose}
      >
        {confirmLabel}
      </button>
    </dialog>
  );
}
