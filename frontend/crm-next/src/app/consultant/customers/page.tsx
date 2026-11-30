// 상담사 담당 고객 목록 페이지 진입점
import CustomerList from "@/features/customers/CustomerList";
// 담당 고객 목록 화면 렌더링
export default async function ConsultantCustomersPage({ searchParams }: { searchParams: Promise<{ status?: string | string[] }> }) {
  const params = await searchParams;
  const status = typeof params.status === "string" ? params.status : "";
  return <CustomerList key={status} admin={false} initialStatus={status} />;
}
