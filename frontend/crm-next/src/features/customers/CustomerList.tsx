// 관리자 및 상담사 공통 고객 목록 화면
"use client";

import { useEffect, useRef, useState, type FormEvent } from "react";
import Link from "next/link";
import { isAxiosError, isCancel } from "axios";
import { getCustomers, getAssignableCounselors, assignCustomerCounselor, unassignCustomerCounselor, bulkAssignCustomerCounselor } from "@/lib/api/admin.api";
import { getConscustomers, updateConsCustomer } from "@/lib/api/consultant.api";
import useCodeStore from "@/stores/codeStore";
import { getCodeName } from "@/utils/codeUtil";
import type { CustomerEntry, CustomerPage, Query } from "./types";
import adminStyles from "./Customers.module.css";
import consultantStyles from "./ConsultantCustomers.module.css";
import theme from "@/styles/CrmTheme.module.css";
import Pagination from "@/components/common/Pagination";

type Counselor = { userId: number; name: string; email: string };
type Draft = { status?: string; customerTag?: string; counselorId?: string };
const empty: CustomerPage = { content: [], number: 0, size: 10, totalElements: 0, totalPages: 0 };
// API 오류 안내 메시지 추출
function errorMessage(cause: unknown) {
  if (isAxiosError<{ message?: string; detail?: string }>(cause)) return cause.response?.data?.message || cause.response?.data?.detail || "요청을 처리하지 못했습니다. 다시 시도해 주세요.";
  return "요청을 처리하지 못했습니다. 다시 시도해 주세요.";
}
// 역할별 고객 목록 렌더링
export default function CustomerList({ admin, initialStatus = "", initialCounselor = "" }: { admin: boolean; initialStatus?: string; initialCounselor?: string }) {
  const styles = admin ? adminStyles : consultantStyles;
  const initial: Query = { keyword: "", status: initialStatus, interestCourse: "", counselor: initialCounselor, page: 0 };
  const [query, setQuery] = useState(initial);
  const [filters, setFilters] = useState(initial);
  const [data, setData] = useState<CustomerPage>(empty);
  const [counselors, setCounselors] = useState<Counselor[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [reload, setReload] = useState(0);
  const [drafts, setDrafts] = useState<Record<number, Draft>>({});
  const [busy, setBusy] = useState<number | "bulk" | null>(null);
  const running = useRef(false);
  const [releaseId, setReleaseId] = useState<number | null>(null);
  const [notice, setNotice] = useState<{ error: boolean; text: string } | null>(null);
  const [selected, setSelected] = useState<number[]>([]);
  const [bulkCounselor, setBulkCounselor] = useState("");
  const eligibleIds = data.content.filter(row => row.counselorId === null).map(row => row.customerId);
  const allSelected = eligibleIds.length > 0 && eligibleIds.every(id => selected.includes(id));
  const { codes, hydrated } = useCodeStore();
  // 공통 코드 표시명 조회
  const name = (group: string, value: string | null) => value ? getCodeName(codes, group, value) || value : "-";
  // 공통 코드 선택 항목 조회
  const options = (group: string) => (codes[group] || []) as { code: string; name: string }[];

  useEffect(() => {
    const controller = new AbortController();
    const params = { keyword: query.keyword, status: query.status, interestCourse: query.interestCourse, page: query.page, size: 10,
      ...(admin && query.counselor ? query.counselor === "unassigned" ? { unassigned: true } : { counselorId: Number(query.counselor) } : {}) };
    Promise.all([
      admin ? getCustomers(params, controller.signal) : getConscustomers(params, controller.signal),
      admin ? getAssignableCounselors(controller.signal) : Promise.resolve({ success: true, data: [] }),
    ]).then(([response, staff]) => {
      if (controller.signal.aborted) return;
      if (!response.success || !staff.success) throw new Error("조회 실패");
      const page = response.data as CustomerPage;
      const last = Math.max(0, page.totalPages - 1);
      if (query.page > last) { setQuery(previous => ({ ...previous, page: last })); return; }
      setData(page); setCounselors(staff.data); setError(""); setLoading(false);
    }).catch(cause => {
      if (controller.signal.aborted || isCancel(cause)) return;
      setError("고객 목록을 불러오지 못했습니다. 검색 조건과 연결 상태를 확인한 후 다시 조회해 주세요."); setLoading(false);
    });
    return () => controller.abort();
  }, [admin, query, reload]);

  // 고객 검색 조건 변경
  function changeQuery(next: Query, resetFilters = false) {
    if (running.current) return;
    if (Object.keys(drafts).length && !window.confirm("저장하지 않은 변경사항이 사라집니다. 계속할까요?")) return;
    if (resetFilters) setFilters(next);
    setSelected([]); setBulkCounselor("");
    setDrafts({}); setReleaseId(null); setNotice(null); setError(""); setLoading(true); setQuery(next);
    // 같은 조건으로도 다시 검색할 수 있도록 갱신한다.
    setReload(value => value + 1);
  }
  // 고객 검색 실행
  function search(event: FormEvent<HTMLFormElement>) { event.preventDefault(); changeQuery({ ...filters, keyword: filters.keyword.trim(), page: 0 }); }
  // 고객별 수정값 변경
  function field(row: CustomerEntry, key: keyof Draft, value: string) {
    const original = key === "counselorId" ? String(row.counselorId ?? "") : key === "customerTag" ? row.customerTag || "" : row.status;
    setDrafts(previous => {
      const next = { ...previous }; const draft = { ...next[row.customerId] };
      if (value === original) delete draft[key]; else draft[key] = value;
      if (Object.keys(draft).length) next[row.customerId] = draft; else delete next[row.customerId];
      return next;
    });
  }
  // 고객 정보 및 배정 변경 저장
  async function save(row: CustomerEntry, release = false) {
    if (running.current || loading) return;
    const draft = drafts[row.customerId];
    if (!release && !draft) return;
    running.current = true; setBusy(row.customerId); setNotice(null);
    try {
      const response = admin ? release ? await unassignCustomerCounselor(row.customerId)
        : await assignCustomerCounselor(row.customerId, Number(draft!.counselorId))
        : await updateConsCustomer(row.customerId, draft!);
      if (!response.success) throw new Error("저장 실패");
      setDrafts(previous => { const next = { ...previous }; delete next[row.customerId]; return next; });
      setSelected([]); setBulkCounselor("");
      setReleaseId(null); setNotice({ error: false, text: release ? "담당자 배정을 해제했습니다. 고객 상태와 상담 기록은 유지합니다." : "변경사항이 저장되었습니다." });
      setLoading(true); setReload(value => value + 1);
    } catch (cause) {
      setNotice({ error: true, text: errorMessage(cause) });
      if (isAxiosError(cause) && [403, 404].includes(cause.response?.status || 0)) {
        setDrafts(previous => { const next = { ...previous }; delete next[row.customerId]; return next; });
        setReleaseId(null); setLoading(true); setReload(value => value + 1);
      }
    } finally { running.current = false; setBusy(null); }
  }
  // 현재 페이지의 미배정 고객만 선택 및 전체 선택
  function toggleCustomer(id: number) {
    setSelected(previous => previous.includes(id) ? previous.filter(value => value !== id) : [...previous, id]);
  }

  // 선택 고객 일괄 배정 및 충돌 시 최신 목록 재조회
  async function bulkAssign() {
    if (!admin || running.current || loading || !selected.length || !bulkCounselor) return;
    if (Object.keys(drafts).length) {
      setNotice({ error: true, text: "단건 변경사항을 저장하거나 초기화한 후 일괄 배정해 주세요." });
      return;
    }
    if (!window.confirm(`선택한 고객 ${selected.length}명을 일괄 배정할까요?`)) return;
    running.current = true;
    setBusy("bulk"); setNotice(null);
    try {
      const response = await bulkAssignCustomerCounselor(selected, Number(bulkCounselor));
      if (!response.success) throw new Error("일괄 배정 실패");
      setNotice({ error: false, text: `${response.data}명의 담당 상담사를 배정했습니다.` });
      setSelected([]); setBulkCounselor("");
      setLoading(true); setReload(value => value + 1);
    } catch (cause) {
      setNotice({ error: true, text: errorMessage(cause) });
      if (isAxiosError(cause) && [400, 403, 404, 409].includes(cause.response?.status || 0)) {
        setSelected([]); setBulkCounselor("");
        setLoading(true); setReload(value => value + 1);
      }
    } finally {
      running.current = false; setBusy(null);
    }
  }

  return <section className={styles.page} aria-busy={loading}>
    <header className={styles.header}><div><h1>고객 관리</h1><p>{admin ? "전체 고객을 조회하고 담당 상담사를 배정합니다." : "본인 담당 고객을 검색하고 상태와 상담 기록을 관리합니다."}</p></div>
    </header>
    <div className={styles.panel}><form className={styles.filters} aria-label="고객 검색 조건" onSubmit={search}>
      <fieldset disabled={busy !== null || loading}>
        <label className={styles.keyword}><span className={`${theme.filterTitle} ${theme.sectionIcon} ${theme.iconSearch}`}>이름·연락처</span><input aria-label="이름·연락처 검색" placeholder="고객명 또는 연락처" maxLength={100} value={filters.keyword} onChange={event => setFilters({ ...filters, keyword: event.target.value })} /></label>
        <label><span className={theme.filterTitle}>상태</span><select aria-label="상태 필터" value={filters.status} onChange={event => setFilters({ ...filters, status: event.target.value })}><option value="">전체 상태</option>
          {filters.status && !options("CUSTOMER_STATUS").some(code => code.code === filters.status) && <option value={filters.status}>{filters.status}</option>}
          {options("CUSTOMER_STATUS").map(code => <option key={code.code} value={code.code}>{code.name}</option>)}</select></label>
        <label><span className={theme.filterTitle}>관심 과정</span><select aria-label="관심 과정 필터" value={filters.interestCourse} onChange={event => setFilters({ ...filters, interestCourse: event.target.value })}><option value="">전체 과정</option>{options("INTEREST_COURSE").map(code => <option key={code.code} value={code.code}>{code.name}</option>)}</select></label>
        {admin ? <label><span className={theme.filterTitle}>담당자</span><select aria-label="담당자 필터" value={filters.counselor} onChange={event => setFilters({ ...filters, counselor: event.target.value })}><option value="">전체 담당자</option><option value="unassigned">미배정</option>{counselors.map(staff => <option key={staff.userId} value={staff.userId}>{staff.name} ({staff.email})</option>)}</select></label>
          : null}
        <div className={styles.actions}><button className={styles.primary} type="submit">검색</button><button type="button" onClick={() => changeQuery({ ...initial, status: "", counselor: "" }, true)}>초기화</button></div>
      </fieldset>
    </form>
    {notice && <p className={styles.notice} role={notice.error ? "alert" : "status"}>{notice.text}</p>}
    {Object.keys(drafts).length > 0 && <p className={styles.muted}>저장하지 않은 변경사항이 있습니다.</p>}
    {loading ? <p role="status">고객 목록을 불러오는 중입니다.</p> : error ? <div role="alert" className={styles.notice}><p>{error}</p><button type="button" onClick={() => { setError(""); setLoading(true); setReload(value => value + 1); }}>다시 조회</button></div>
      : <><p className={styles.summary}>전체 {data.totalElements}명{data.totalPages > 0 && ` · ${data.number + 1} / ${data.totalPages} 페이지`} · 페이지당 10명</p>
        {admin && <div className={adminStyles.bulkToolbar} role="group" aria-label="고객 일괄 배정">
          <span><strong>{selected.length}명</strong> 선택</span>
          <select aria-label="일괄 배정 상담사" value={bulkCounselor}
            disabled={busy !== null || !selected.length || !counselors.length}
            onChange={event => setBulkCounselor(event.target.value)}>
            <option value="">담당 상담사 선택</option>
            {counselors.map(staff => <option key={staff.userId} value={staff.userId}>{staff.name} ({staff.email})</option>)}
          </select>
          <button type="button" className={styles.primary}
            disabled={busy !== null || !selected.length || !bulkCounselor}
            onClick={() => void bulkAssign()}>{busy === "bulk" ? "배정 중…" : "일괄 배정"}</button>
        </div>}
        <div className={styles.scroll} role="region" aria-label="고객 목록 표" tabIndex={0}><table className={styles.table}><thead><tr>{admin && <th className={adminStyles.selectionCell}><input type="checkbox"
          aria-label="현재 페이지 미배정 고객 전체 선택" checked={allSelected}
          disabled={busy !== null || !eligibleIds.length}
          onChange={() => setSelected(allSelected ? [] : eligibleIds)} /></th>}<th>고객명</th><th>연락처</th><th>관심 과정</th><th>상태</th>{!admin && <th>태그</th>}<th>{admin ? "현재 담당자" : "최근 상담일"}</th>{admin && <th>담당자 선택</th>}<th>관리</th></tr></thead>
          <tbody>{data.content.length === 0 ? <tr><td colSpan={admin ? 8 : 7} className={styles.empty}>조건에 맞는 고객이 없습니다.</td></tr> : data.content.map(row => <tr key={row.customerId}>
            {admin && <td className={adminStyles.selectionCell}><input type="checkbox"
              aria-label={`${row.name} 일괄 배정 선택`} checked={selected.includes(row.customerId)}
              disabled={busy !== null || row.counselorId !== null}
              onChange={() => toggleCustomer(row.customerId)} /></td>}
            <td><strong>{row.name}</strong></td><td>{row.phone}</td><td>{name("INTEREST_COURSE", row.interestCourse)}</td>
            <td>{admin ? name("CUSTOMER_STATUS", row.status) : <select aria-label={`${row.name} 상태`} disabled={!hydrated || busy !== null} value={drafts[row.customerId]?.status ?? row.status} onChange={event => field(row,"status",event.target.value)}>
              {!options("CUSTOMER_STATUS").some(code => code.code === row.status) && <option disabled value={row.status}>{row.status}</option>}{options("CUSTOMER_STATUS").map(code => <option key={code.code} value={code.code}>{code.name}</option>)}</select>}</td>
            {!admin && <td><select aria-label={`${row.name} 태그`} disabled={!hydrated || busy !== null} value={drafts[row.customerId]?.customerTag ?? row.customerTag ?? ""} onChange={event => field(row,"customerTag",event.target.value)}><option value="">없음</option>
              {row.customerTag && !options("CUSTOMER_TAG").some(code => code.code === row.customerTag) && <option disabled value={row.customerTag}>{row.customerTag}</option>}{options("CUSTOMER_TAG").map(code => <option key={code.code} value={code.code}>{code.name}</option>)}</select></td>}
            <td>{admin ? row.counselorName || "미지정" : row.lastActivityAt?.slice(0,16).replace("T"," ") || "-"}</td>
            {admin && <td><select aria-label={`${row.name} 담당 상담사`} disabled={busy !== null || !counselors.length} value={drafts[row.customerId]?.counselorId ?? String(row.counselorId ?? "")} onChange={event => field(row,"counselorId",event.target.value)}><option value="" disabled>상담사 선택</option>
              {row.counselorId && !counselors.some(staff => staff.userId === row.counselorId) && <option disabled value={row.counselorId}>{row.counselorName} (현재 배정 불가)</option>}{counselors.map(staff => <option key={staff.userId} value={staff.userId}>{staff.name} ({staff.email})</option>)}</select></td>}
            <td><div className={styles.actions}><button type="button" disabled={!drafts[row.customerId] || busy !== null} aria-label={`${row.name} 저장`} onClick={() => void save(row)}>저장</button>
              {!admin && <Link className={theme.recordLink} href={`/consultant/customers/${row.customerId}`} aria-label={`${row.name} 상담 기록`}>상담 기록</Link>}
              {admin && row.counselorId !== null && (releaseId === row.customerId ? <div role="group" aria-label={`${row.name} 배정 해제 확인`}><p>고객 상태와 기록은 유지하고 배정을 해제할까요?</p><button type="button" disabled={busy !== null} onClick={() => void save(row,true)}>해제 확인</button><button type="button" disabled={busy !== null} onClick={() => setReleaseId(null)}>취소</button></div>
                : <button type="button" disabled={busy !== null} aria-label={`${row.name} 배정 해제`} onClick={() => setReleaseId(row.customerId)}>배정 해제</button>)}</div></td>
          </tr>)}</tbody></table></div>
        <Pagination page={data.number} totalPages={data.totalPages} label="고객 목록 페이지"
          disabled={busy !== null} onPageChange={(page) => changeQuery({ ...query, page })} />
      </>}
  </div></section>;
}
