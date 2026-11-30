// 고객 목록 데이터 타입 정의
export interface Customer {
  customerId: number;
  name: string;
  phone: string;
  interestCourse: string;
  status: string;
  counselorId: number | null;
  counselorName: string | null;
}
