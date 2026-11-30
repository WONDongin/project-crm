// 관리자 사용자 관리 페이지 진입점
import AdminUserList from "@/features/admin/users/AdminUserList";
import { getCurrentUser } from "@/lib/server/auth";

// 사용자 관리 화면 렌더링
export default async function AdminUsersPage() {
  const user = await getCurrentUser();
  return user ? <AdminUserList currentUserId={user.userId} /> : null;
}
