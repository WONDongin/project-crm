// 공통 인증 클라이언트를 활용한 사용자 알림 API 연동
import api from "./axios";

export type NotificationType =
  | "NEW_CUSTOMER"
  | "UNASSIGNED_CUSTOMER"
  | "CUSTOMER_ASSIGNED"
  | "CONSULT_OVERDUE";

export type NotificationItem = {
  notificationId: number;
  customerId: number;
  notificationType: NotificationType;
  message: string;
  isRead: boolean;
  createdAt: string;
};

export type NotificationPage = {
  content: NotificationItem[];
  number: number;
  totalPages: number;
  totalElements: number;
};

type ApiResponse<T> = { success: boolean; data: T; message?: string };

// 공통 응답 형식 검증 및 실제 응답 데이터 반환
function unwrap<T>(response: ApiResponse<T>): T {
  if (!response.success) {
    throw new Error(response.message || "알림 요청에 실패했습니다.");
  }
  return response.data;
}

// 알림 목록 최신순 서버 페이징 조회
export async function getNotifications(page = 0) {
  const response = await api.get<ApiResponse<NotificationPage>>("/api/notifications", {
    params: { page, size: 20 },
  });
  return unwrap(response.data);
}

// 읽지 않은 알림 존재 여부 조회
export async function getUnreadNotification(signal?: AbortSignal) {
  const response = await api.get<ApiResponse<boolean>>("/api/notifications/unread", { signal });
  return unwrap(response.data);
}

// 알림 목록 열람 시 전체 읽음 처리
export async function readNotifications() {
  const response = await api.patch<ApiResponse<null>>("/api/notifications/read");
  unwrap(response.data);
}

// 알림 한 건 삭제
export async function deleteNotification(id: number) {
  const response = await api.delete<ApiResponse<null>>(`/api/notifications/${id}`);
  unwrap(response.data);
}

// 로그인 사용자의 알림 전체 삭제
export async function deleteAllNotifications() {
  const response = await api.delete<ApiResponse<null>>("/api/notifications");
  unwrap(response.data);
}
