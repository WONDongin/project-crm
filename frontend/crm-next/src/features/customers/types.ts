// 공통 고객 목록 데이터 타입 정의
export type CustomerEntry = {
  customerId: number; name: string; phone: string; status: string; interestCourse: string;
  customerTag: string | null; counselorId: number | null; counselorName: string | null;
  lastActivityAt: string | null; leadSource: string; createdAt: string | null;
};
export type CustomerPage = { content: CustomerEntry[]; number: number; size: number; totalElements: number; totalPages: number };
export type Query = { keyword: string; status: string; interestCourse: string; counselor: string; page: number };
