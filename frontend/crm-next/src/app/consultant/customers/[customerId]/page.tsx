// 상담사 담당 고객 상세 페이지 진입점
import CustomerDetail from "@/features/consultant/customers/CustomerDetail";

// 고객 ID 기준 상세 화면 렌더링
export default async function CustomerDetailPage({
  params,
}: {
  params: Promise<{ customerId: string }>;
}) {
  const { customerId } = await params;
  return <CustomerDetail key={customerId} customerId={customerId} />;
}
