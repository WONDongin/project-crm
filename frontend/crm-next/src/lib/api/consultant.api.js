// 상담사 고객 및 상담 기록 관리 API 연동
// 상담사 전용 API 호출모음 (getCustomerList(), getCustomerDetail(), createActivityLog())
import api from "./axios";

// 로그인한 상담사의 담당 고객 상세 조회
export const getConsCustomerDetail = async (customerId, signal) => {
  const response = await api.get(`/consultant/customers/${customerId}`, { signal });
  return response.data;
};

// 상담사 대시보드_고객 목록 조회
export const getConscustomers = async (params = {}, signal) => {
  const response = await api.get("/consultant/customers", { params, signal });
  return response.data;
};

// 상담사 담당 고객 상태 변경
export const updateConsCustomerStatus = async (customerId, status) => {
  try {
    const response = await api.patch(
      `/consultant/customers/${customerId}/status`,
      { status },
    );
    return response.data;
  } catch (error) {
    console.error("고객 상태 변경 에러:", error);
    throw error;
  }
};

// 상담사 담당 고객 태그 변경
export const updateConsCustomerTag = async (customerId, customerTag) => {
  try {
    const response = await api.patch(
      `/consultant/customers/${customerId}/tag`,
      { customerTag },
    );
    return response.data;
  } catch (error) {
    console.error("고객 태그 변경 에러:", error);
    throw error;
  }
};

// 상담사 담당 고객 상태 및 태그 변경
export const updateConsCustomer = async (customerId, updates) => {
  const response = await api.patch(`/consultant/customers/${customerId}`, updates);
  return response.data;
};

// 상담 신청 접수 및 상담 이력: 서버에서 5건씩 최신순 조회
export const getConsCustomerHistory = async (customerId, page = 0, signal) => {
  const response = await api.get(`/consultant/customers/${customerId}/activities`, {
    params: { page }, signal,
  });
  return response.data;
};

// 상담 기록 등록 요청
export const createConsCustomerActivity = async (customerId, record) => {
  const response = await api.post(`/consultant/customers/${customerId}/activities`, record);
  return response.data;
};

// 상담 기록 수정 요청
export const updateConsCustomerActivity = async (customerId, activityId, record) => {
  const response = await api.patch(`/consultant/customers/${customerId}/activities/${activityId}`, record);
  return response.data;
};

// 고객 기본 정보 수정 요청
export const updateConsCustomerProfile = async (customerId, profile) => {
  const response = await api.patch(`/consultant/customers/${customerId}/profile`, profile);
  return response.data;
};
// 상담 기록 첨부파일 API 경로 생성
const attachmentPath = (customerId, activityId) =>
  `/consultant/customers/${customerId}/activities/${activityId}/attachments`;
// 첨부파일 목록 조회 요청
export const getConsAttachments = async (customerId, activityId, signal) =>
  (await api.get(attachmentPath(customerId, activityId), { signal })).data;
// 첨부파일 업로드 요청
export const uploadConsAttachment = async (customerId, activityId, file) => {
  const data = new FormData(); data.append("file", file);
  return (await api.post(attachmentPath(customerId, activityId), data, { timeout: 60000 })).data;
};
// 첨부파일 다운로드 요청
export const downloadConsAttachment = async (customerId, activityId, fileId) =>
  (await api.get(`${attachmentPath(customerId, activityId)}/${fileId}`, { responseType: "blob", timeout: 60000 })).data;
// 첨부파일 삭제 요청
export const deleteConsAttachment = async (customerId, activityId, fileId) =>
  (await api.delete(`${attachmentPath(customerId, activityId)}/${fileId}`)).data;

// 상담사 대시보드 조회 요청
export const getConsDashboard = async (signal) => (await api.get("/consultant/dashboard", { signal })).data;
