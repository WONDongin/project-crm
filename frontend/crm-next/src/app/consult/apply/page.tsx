// 비회원 상담 신청 폼 페이지
"use client";

import Link from "next/link";
import CrmBrand from "@/components/common/CrmBrand";
import theme from "@/styles/CrmTheme.module.css";
import { useState } from "react";
import { useRouter } from "next/navigation";
import { applyConsult } from "@/lib/api/consult.api";
import { CommonCode } from "@/types/commonCode";
import useCodeStore from "@/stores/codeStore";

import styles from "./ConsultApplyPage.module.css";

const EMAIL_REGEX = /^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}$/;

const PHONE_REGEX = /^01([0|1|6|7|8|9])-?\d{3,4}-?\d{4}$/;

type IconName = "document" | "person" | "calendar" | "chat" | "arrow" | "home";

function Icon({ name }: { name: IconName }) {
  const paths: Record<IconName, React.ReactNode> = {
    document: <><path d="M7 3h7l5 5v13H5V3h2Z"/><path d="M14 3v5h5M8 12h8M8 16h6"/></>,
    person: <><circle cx="12" cy="7" r="4"/><path d="M4 21v-2a8 8 0 0 1 16 0v2"/></>,
    calendar: <><rect x="3" y="5" width="18" height="16" rx="2"/><path d="M16 3v4M8 3v4M3 10h18"/></>,
    chat: <><path d="M4 4h16a2 2 0 0 1 2 2v10a2 2 0 0 1-2 2h-8l-5 4v-4H4a2 2 0 0 1-2-2V6a2 2 0 0 1 2-2Z"/><path d="M7 9h10M7 13h7"/></>,
    arrow: <><path d="M5 12h14M13 6l6 6-6 6"/></>,
    home: <><path d="M19 12H5m6-6-6 6 6 6"/></>,
  };

  return (
    <svg aria-hidden="true" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.8" strokeLinecap="round" strokeLinejoin="round">
      {paths[name]}
    </svg>
  );
}

const consultationSteps: { icon: IconName; title: string; description: string }[] = [
  { icon: "document", title: "신청 접수", description: "상담 신청 내용을 접수합니다." },
  { icon: "person", title: "담당자 배정", description: "전문 상담사가 배정됩니다." },
  { icon: "calendar", title: "상담 진행", description: "희망하신 시간대에 상담을 진행합니다." },
];

// 상담 신청 폼 렌더링
export default function ConsultApplyPage() {
  const { codes, hydrated } = useCodeStore();

  const [form, setForm] = useState({
    name: "",
    birthDate: "",
    phone: "",
    email: "",
    interestCourse: "",
    consultType: "",
    preferredTime: "",
    content: "",
    leadSource: "",
  });

  const router = useRouter();
  const [errorMessage, setErrorMessage] = useState("");

  // 상담 신청 입력값 갱신
  const handleChange = (
    e:
      | React.ChangeEvent<HTMLInputElement>
      | React.ChangeEvent<HTMLSelectElement>
      | React.ChangeEvent<HTMLTextAreaElement>,
  ) => {
    const { name, value } = e.target;

    setForm((prev) => ({
      ...prev,
      [name]: value,
    }));
  };

  // 상담 신청 입력값 검증
  const validate = () => {
    if (!form.name.trim()) {
      return "이름을 입력하세요.";
    }

    if (!form.birthDate) {
      return "생년월일을 입력하세요.";
    }

    if (!form.phone.trim()) {
      return "연락처를 입력하세요.";
    }

    if (!PHONE_REGEX.test(form.phone)) {
      return "연락처 형식이 올바르지 않습니다.";
    }

    if (form.email && !EMAIL_REGEX.test(form.email)) {
      return "이메일 형식이 올바르지 않습니다.";
    }

    if (!form.interestCourse) {
      return "관심 과정을 선택하세요.";
    }

    if (!form.consultType) {
      return "상담 유형을 선택하세요.";
    }

    if (!form.preferredTime) {
      return "상담 희망 시간대를 선택하세요.";
    }

    if (!form.content.trim()) {
      return "상담 희망 내용을 입력하세요.";
    }

    if (!form.leadSource) {
      return "유입 경로를 선택하세요.";
    }

    return null;
  };

  // 상담 신청 API 호출 및 결과 처리
  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();

    setErrorMessage("");

    const validationError = validate();

    if (validationError) {
      setErrorMessage(validationError);
      return;
    }

    try {
      await applyConsult(form);
      // 완료 페이지 이동
      router.push("/consult/complete");
    } catch (error) {
      console.error(error);

      setErrorMessage("상담 신청 중 오류가 발생했습니다.");
    }
  };

  return (
    <div className={styles.applyPage}>
      <header className={styles.header}>
        <CrmBrand href="/" />
        <Link href="/" className={styles.homeLink}>
          <Icon name="home" />
          <span className={theme.controlText}>홈으로</span>
        </Link>
      </header>

      <main className={styles.main}>
        <section className={styles.hero} aria-labelledby="apply-title">
          <div className={styles.pattern} aria-hidden="true" />
          <div className={styles.heroContent}>
            <h1 id="apply-title">상담 신청</h1>
            <div className={styles.accent} aria-hidden="true" />
            <p className={styles.description}>
              관심 과정과 상담 내용을 남겨주시면<br className={styles.desktopBreak} />
              담당 상담사가 연락드립니다.
            </p>

            <ol className={styles.steps}>
              {consultationSteps.map((step) => (
                <li className={styles.step} key={step.title}>
                  <div className={styles.stepIcon}><Icon name={step.icon} /></div>
                  <div className={styles.stepContent}>
                    <h2>{step.title}</h2>
                    <p>{step.description}</p>
                  </div>
                </li>
              ))}
            </ol>
          </div>
        </section>

        <div className={styles.formPanel}>
          {!hydrated ? (
            <p className={styles.loading} role="status">상담 신청 정보를 불러오는 중입니다.</p>
          ) : (
            <form onSubmit={handleSubmit} className={styles.form} aria-label="상담 신청 양식">
              <section className={styles.basicSection} aria-labelledby="basic-info">
                <h2 id="basic-info" className={styles.sectionTitle}><Icon name="person" /> <span className={theme.controlText}>기본 정보</span></h2>
                <div className={styles.inputGroup}>
                  <label htmlFor="name">이름 *</label>

                  <input
                    type="text"
                    id="name"
                    name="name"
                    value={form.name}
                    onChange={handleChange}
                    className={styles.input}
                    placeholder="이름을 입력하세요."
                  />
                </div>
                <div className={styles.inputGroup}>
                  <label htmlFor="birthDate">생년월일 *</label>

                  <input
                    type="date"
                    id="birthDate"
                    name="birthDate"
                    value={form.birthDate}
                    onChange={handleChange}
                    className={styles.input}
                  />
                </div>
                <div className={styles.inputGroup}>
                  <label htmlFor="phone">연락처 *</label>

                  <input
                    type="tel"
                    id="phone"
                    name="phone"
                    value={form.phone}
                    onChange={handleChange}
                    className={styles.input}
                    placeholder="010-0000-0000"
                  />
                </div>
                <div className={styles.inputGroup}>
                  <label htmlFor="email">이메일</label>

                  <input
                    type="email"
                    id="email"
                    name="email"
                    value={form.email}
                    onChange={handleChange}
                    className={styles.input}
                    placeholder="example@email.com"
                  />
                </div>
              </section>
              <section className={styles.sourceSection} aria-labelledby="lead-source">
                <h3 id="lead-source" className={styles.sourceTitle}>유입 경로 *</h3>
                <div className={styles.radioGroup} role="group" aria-label="유입 경로">
                  {codes.LEAD_SOURCE?.map((source: CommonCode) => (
                    <label key={source.code} className={styles.radioItem}>
                      <input
                        type="radio"
                        name="leadSource"
                        value={source.code}
                        checked={form.leadSource === source.code}
                        onChange={handleChange}
                      />

                      <span className={theme.controlText}>{source.name}</span>
                    </label>
                  ))}
                </div>
              </section>
              <section className={styles.consultSection} aria-labelledby="consult-info">
                <h2 id="consult-info" className={styles.sectionTitle}><Icon name="chat" /> <span className={theme.controlText}>상담 정보</span></h2>
                <div className={styles.inputGroup}>
                  <label htmlFor="interestCourse">관심 과정 *</label>

                  <select
                    id="interestCourse"
                    name="interestCourse"
                    value={form.interestCourse}
                    onChange={handleChange}
                    className={styles.select}
                  >
                    <option value="">과정을 선택하세요.</option>

                    {codes.INTEREST_COURSE?.map((course: CommonCode) => (
                      <option key={course.code} value={course.code}>
                        {course.name}
                      </option>
                    ))}
                  </select>
                </div>
                <div className={styles.inputGroup}>
                  <label htmlFor="consultType">상담 유형 *</label>

                  <select
                    id="consultType"
                    name="consultType"
                    value={form.consultType}
                    onChange={handleChange}
                    className={styles.select}
                    aria-required="true"
                  >
                    <option value="">상담 유형을 선택하세요.</option>

                    {codes.CONSULT_TYPE?.map((type: CommonCode) => (
                      <option key={type.code} value={type.code}>
                        {type.name}
                      </option>
                    ))}
                  </select>
                </div>
                <div className={`${styles.inputGroup} ${styles.full}`}>
                  <label htmlFor="content">상담 희망 내용 *</label>

                  <textarea
                    id="content"
                    name="content"
                    value={form.content}
                    onChange={handleChange}
                    rows={3}
                    className={styles.textarea}
                    placeholder="상담 내용을 입력하세요."
                  />
                </div>
                <div className={`${styles.inputGroup} ${styles.full}`}>
                  <label htmlFor="preferredTime">상담 희망 시간대 *</label>

                  <select
                    id="preferredTime"
                    name="preferredTime"
                    value={form.preferredTime}
                    onChange={handleChange}
                    className={styles.select}
                  >
                    <option value="">선택하세요.</option>

                    {codes.CONSULT_TIME?.map((time: CommonCode) => (
                      <option key={time.code} value={time.code}>
                        {time.name}
                      </option>
                    ))}
                  </select>
                </div>
              </section>
              {errorMessage && (
                <div className={styles.errorBox} role="alert">{errorMessage}</div>
              )}
              <div className={styles.formActions}>
                <button type="submit" className={styles.applyButton}>
                  <span className={theme.controlText}>상담 신청</span> <Icon name="arrow" />
                </button>
              </div>
            </form>
          )}
        </div>
      </main>
    </div>
  );
}
