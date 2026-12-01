// 관리자·상담사 공통 작업 결과 팝업 상태 관리
"use client";

import { createContext, useCallback, useContext, useState, type ReactNode } from "react";
import FeedbackModal from "./FeedbackModal";

type Feedback = { type: "success" | "error"; message: string };
type ShowFeedback = (type: Feedback["type"], message: string) => void;

const FeedbackContext = createContext<ShowFeedback | null>(null);

// 목록 재조회나 하위 폼 해제 후에도 결과 팝업 유지
export default function FeedbackProvider({ children }: { children: ReactNode }) {
  const [queue, setQueue] = useState<Feedback[]>([]);

  // 동시에 완료된 작업 결과도 차례대로 표시
  const showFeedback = useCallback<ShowFeedback>((type, message) => {
    setQueue(previous => [...previous, { type, message }]);
  }, []);

  const close = useCallback(() => {
    setQueue(previous => previous.slice(1));
  }, []);

  const current = queue[0];

  return (
    <FeedbackContext.Provider value={showFeedback}>
      {children}
      {current && (
        <FeedbackModal
          type={current.type}
          title={current.type === "success" ? "처리 완료" : "처리 실패"}
          message={current.message}
          confirmLabel="닫기"
          onClose={close}
        />
      )}
    </FeedbackContext.Provider>
  );
}

// 페이지별 저장·수정·삭제 성공 메시지 호출
export function useFeedback(): ShowFeedback {
  const showFeedback = useContext(FeedbackContext);
  if (!showFeedback) throw new Error("FeedbackProvider가 필요합니다.");
  return showFeedback;
}
