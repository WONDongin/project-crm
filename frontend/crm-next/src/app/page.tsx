// CRM 프로젝트 소개 및 서비스 체험 페이지
"use client";

import { useEffect, useRef, useState } from "react";
import { useRouter } from "next/navigation";
import CrmBrand from "@/components/common/CrmBrand";
import api from "@/lib/api/axios";
import useCodeStore from "@/stores/codeStore";
import theme from "@/styles/CrmTheme.module.css";
import styles from "./ExperiencePage.module.css";

const steps = [
  {
    title: "상담 신청",
    description: "상담 신청서 작성 · 신규 고객 등록",
    label: "상담 신청하기",
    href: "/consult/apply",
  },
  {
    title: "관리자 체험",
    description: "고객·사용자 관리 · 담당 상담사 배정 · 통계 확인",
    label: "관리자로 로그인",
    href: "/login",
    email: process.env.NEXT_PUBLIC_DEMO_ADMIN_EMAIL,
    password: process.env.NEXT_PUBLIC_DEMO_ADMIN_PASSWORD,
  },
  {
    title: "상담사 체험",
    description: "담당 고객 조회 · 상태 관리 · 상담 기록 관리",
    label: "상담사로 로그인",
    href: "/login",
    email: process.env.NEXT_PUBLIC_DEMO_CONSULTANT_EMAIL,
    password: process.env.NEXT_PUBLIC_DEMO_CONSULTANT_PASSWORD,
  },
];

const WAIT_LIMIT = 150_000;
const RETRY_INTERVAL = 2_000;

// 대시보드 미리보기 렌더링
function DashboardPreview() {
  return (
    <div className={styles.preview} aria-label="관리자 대시보드 예시">
      <div className={styles.windowBar}>
        <i />
        <i />
        <i />
      </div>
      <div className={styles.previewNav}>
        <strong>
          DIHS<span>CRM</span>
        </strong>
        <b>대시보드</b>
        <span>사용자 관리</span>
        <span>고객 관리</span>
      </div>
      <div className={styles.previewBody}>
        <h2>관리자 대시보드</h2>
        <div className={styles.metrics}>
          {[
            ["전체 고객", "70"],
            ["미배정 고객", "10"],
            ["활성 상담사", "6"],
            ["오늘 상담", "0"],
          ].map(([label, value]) => (
            <div key={label}>
              <span>{label}</span>
              <strong>{value}</strong>
            </div>
          ))}
        </div>
        <div className={styles.charts}>
          <div className={styles.chart}>
            <h3>고객 상태별 현황</h3>
            <p>
              신규 상담 신청 <span>10명</span>
            </p>
            <div className={styles.track}>
              <i style={{ width: "15%" }} />
            </div>
            <p>
              상담 진행 중 <span>60명</span>
            </p>
            <div className={styles.track}>
              <i style={{ width: "86%" }} />
            </div>
          </div>
          <div className={styles.chart}>
            <h3>최근 미배정 고객</h3>
            {[1, 2, 3].map((row) => (
              <div className={styles.previewRow} key={row}>
                <i />
                <i />
              </div>
            ))}
          </div>
        </div>
      </div>
    </div>
  );
}

// 프로젝트 소개 및 체험 화면 렌더링
export default function Home() {
  const router = useRouter();
  const dialog = useRef<HTMLDialogElement>(null);
  const request = useRef<AbortController | null>(null);
  const [destination, setDestination] = useState("");
  const [failed, setFailed] = useState(false);

  useEffect(() => () => request.current?.abort(), []);

  // 서버 연결 대기 취소
  function cancel() {
    request.current?.abort();
    request.current = null;
    dialog.current?.close();
  }

  // 서버 연결 확인 및 체험 페이지 이동
  async function connect(href: string) {
    if (request.current) return;
    const controller = new AbortController();
    request.current = controller;
    setDestination(href);
    setFailed(false);
    if (!dialog.current?.open) dialog.current?.showModal();
    const started = Date.now();

    try {
      while (!controller.signal.aborted && Date.now() - started < WAIT_LIMIT) {
        try {
          const response = await api.get("/common-codes", {
            signal: controller.signal,
            timeout: Math.max(
              1,
              Math.min(10_000, WAIT_LIMIT - (Date.now() - started)),
            ),
          });
          if (controller.signal.aborted) return;
          if (
            response.data?.success === true &&
            response.data.data &&
            typeof response.data.data === "object"
          ) {
            useCodeStore.getState().setCodes(response.data.data);
            dialog.current?.close();
            router.push(href);
            return;
          }
        } catch {
          if (controller.signal.aborted) return;
        }
        await new Promise((resolve) => setTimeout(resolve, RETRY_INTERVAL));
      }
      if (!controller.signal.aborted) setFailed(true);
    } finally {
      if (request.current === controller) request.current = null;
    }
  }

  return (
    <div className={`${theme.theme} ${styles.page}`}>
      <header className={styles.header}>
        <CrmBrand />
        <a
          href="https://github.com/WONDongin/project-crm"
          target="_blank"
          rel="noreferrer"
        >
          <span className={theme.controlText}>GitHub</span> <svg aria-hidden="true" viewBox="0 0 24 24" width="16" height="16" fill="none" stroke="currentColor" strokeWidth="1.8" strokeLinecap="round" strokeLinejoin="round"><path d="M7 17 17 7M8 7h9v9" /></svg>
        </a>
      </header>
      <main className={styles.main}>
        <section className={styles.hero} aria-labelledby="intro-title">
          <div className={styles.heroContent}>
            <span className={styles.eyebrow}>교육 상담 전문 CRM</span>
            <h1 id="intro-title">
              상담의 시작부터,
              <br />
              다음 단계까지.
            </h1>
            <p>
              교육 상담에 최적화된 DIHS CRM으로 상담 신청부터
              <br className={styles.desktopBreak} /> 고객 관리, 상담 이력, 후속
              관리까지 효율적으로 운영하세요.
            </p>
            <DashboardPreview />
          </div>
        </section>
        <section className={styles.guide} aria-labelledby="guide-title">
          <div className={styles.guideContent}>
            <h2 id="guide-title">서비스 체험 가이드</h2>
            <p className={styles.subtitle}>
              상담 신청부터 상담 기록까지 직접 체험해 보세요.
            </p>
            <ol className={styles.steps}>
              {steps.map((step, index) => (
                <li key={step.title} className={styles.step}>
                  <span aria-hidden="true" className={styles.number}>
                    0{index + 1}
                  </span>
                  <div className={styles.stepContent}>
                    <h3>{step.title}</h3>
                    <p>{step.description}</p>
                    <div className={styles.actions}>
                      {index > 0 && (
                        <dl className={styles.account}>
                          <div className={styles.accountRow}>
                            <dt>
                              <svg aria-hidden="true" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.7">
                                <circle cx="12" cy="8" r="3.5" />
                                <path d="M5 20v-2a7 7 0 0 1 14 0v2Z" />
                              </svg>
                              <span className={theme.controlText}>ID</span>
                            </dt>
                            <dd>{step.email || "체험 계정 설정 필요"}</dd>
                          </div>
                          <div className={styles.accountRow}>
                            <dt>
                              <svg aria-hidden="true" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.7">
                                <rect x="5" y="10" width="14" height="11" rx="2" />
                                <path d="M8 10V7a4 4 0 0 1 8 0v3m-4 4v3" />
                              </svg>
                              <span className={theme.controlText}>PW</span>
                            </dt>
                            <dd>{step.password || "비밀번호 설정 필요"}</dd>
                          </div>
                        </dl>
                      )}
                      <button
                        type="button"
                        onClick={() => void connect(step.href)}
                        className={styles.action}
                      >
                        <span className={theme.controlText}>{step.label}</span>
                        <svg aria-hidden="true" viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" strokeWidth="1.8" strokeLinecap="round" strokeLinejoin="round"><path d="M4 12h15m-6-6 6 6-6 6" /></svg>
                      </button>
                    </div>
                  </div>
                </li>
              ))}
            </ol>
            <p className={styles.note}>
              <span aria-hidden="true">ⓘ</span> 체험 화면에서는 가상 데이터를
              사용해 주세요.
            </p>
          </div>
        </section>
      </main>
      <dialog
        ref={dialog}
        className={styles.dialog}
        aria-labelledby="connection-title"
        onCancel={(event) => {
          event.preventDefault();
          cancel();
        }}
      >
        <div className={styles.dialogContent}>
          <div
            className={failed ? styles.warning : styles.spinner}
            aria-hidden="true"
          >
            {failed ? "!" : ""}
          </div>
          <h2 id="connection-title">
            {failed
              ? "서버 연결이 지연되고 있습니다"
              : "서버에 연결하고 있습니다"}
          </h2>
          <div role="status" aria-live="polite">
            <p>
              {failed
                ? "잠시 후 다시 연결해 주세요."
                : "무료 배포 서버는 일정 시간 사용하지 않으면 절전 모드로 전환됩니다."}
            </p>
            {!failed && (
              <p>
                최초 연결에 약 <strong>1~2분</strong>이 소요될 수 있습니다.
                <br />
                서버 연결이 완료되면 자동으로 이동합니다.
              </p>
            )}
          </div>
          <div className={styles.dialogActions}>
            <button type="button" onClick={cancel} className={styles.cancel}>
              {failed ? "닫기" : "취소"}
            </button>
            {failed && (
              <button
                type="button"
                onClick={() => void connect(destination)}
                className={styles.action}
              >
                다시 연결
              </button>
            )}
          </div>
        </div>
      </dialog>
    </div>
  );
}
