// 관리자 고객 관리 페이지 진입점
import CustomerList from "@/features/customers/CustomerList";

// 관리자 고객 목록 화면 렌더링
export default async function AdminCustomersPage({ searchParams }: {
  searchParams: Promise<{ status?: string | string[]; counselor?: string | string[] }>
}) {
  const params = await searchParams;
  const status = typeof params.status === "string" ? params.status : "";
  const counselor = params.counselor === "unassigned" ? "unassigned" : "";
  return <CustomerList key={`${status}:${counselor}`} admin initialStatus={status} initialCounselor={counselor} />;
}
