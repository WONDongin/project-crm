// 공통 페이지네이션 (서버 페이지 번호는 0부터 시작한다.)
"use client";

import theme from "@/styles/CrmTheme.module.css";

/**
 * @param {number} page
 * @param {number} totalPages
 * @returns {(number | "start-gap" | "end-gap")[]}
 */
function visiblePages(page, totalPages) {
  if (totalPages <= 7) {
    return Array.from({ length: totalPages }, (_, index) => index);
  }

  const last = totalPages - 1;
  if (page <= 3) {
    return [0, 1, 2, 3, "end-gap", last];
  }
  if (page >= last - 3) {
    return [0, "start-gap", last - 3, last - 2, last - 1, last];
  }
  return [0, "start-gap", page - 1, page, page + 1, "end-gap", last];
}

/**
 * @param {{ page: number, totalPages: number, onPageChange: (page: number) => void, label: string, disabled?: boolean }} props
 */
export default function Pagination({ page, totalPages, onPageChange, label, disabled = false }) {
  if (totalPages <= 0) return null;

  const last = totalPages - 1;
  const current = Math.min(Math.max(page, 0), last);
  const atFirst = current === 0;
  const atLast = current === last;
  const move = (target) => {
    if (!disabled && target !== page) onPageChange(target);
  };

  return (
    <nav className={theme.pagination} aria-label={label}>
      <button type="button" aria-label="첫 페이지" disabled={disabled || atFirst} onClick={() => move(0)}>
        {"<<"}
      </button>
      <button type="button" aria-label="이전 페이지" disabled={disabled || atFirst} onClick={() => move(current - 1)}>
        {"<"}
      </button>

      {visiblePages(current, totalPages).map((item) => {
        if (typeof item === "string") {
          return <span key={item} className={theme.pageGap} aria-hidden="true">…</span>;
        }

        return (
          <button
            key={item}
            type="button"
            aria-label={`${item + 1} 페이지`}
            aria-current={item === current ? "page" : undefined}
            disabled={disabled}
            onClick={() => move(item)}
          >
            {item + 1}
          </button>
        );
      })}

      <button type="button" aria-label="다음 페이지" disabled={disabled || atLast} onClick={() => move(current + 1)}>
        {">"}
      </button>
      <button type="button" aria-label="마지막 페이지" disabled={disabled || atLast} onClick={() => move(last)}>
        {">>"}
      </button>
      <span className={theme.srOnly} aria-live="polite">
        {current + 1} / {totalPages} 페이지
      </span>
    </nav>
  );
}
