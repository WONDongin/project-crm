// 공통 코드 초기화 컴포넌트
"use client";

import { useEffect } from "react";

import { getCommonCodes } from "@/lib/api/common.api";

import useCodeStore from "@/stores/codeStore";

// 공통 코드 상태 초기화 처리
export default function CodeInitializer() {
  const { setCodes, setHydrated } = useCodeStore();

  useEffect(() => {
    // 서버 공통 코드 조회 및 스토어 저장
    const init = async () => {
      try {
        // persist 복원
        await useCodeStore.persist.rehydrate();

        console.log("persist 복원 완료");

        const currentCodes = useCodeStore.getState().codes;

        // 이미 codes 있으면 API 안탐
        if (Object.keys(currentCodes).length > 0) {
          console.log("기존 공통코드 사용");

          setHydrated(true);

          return;
        }

        // 최초 1회만 API 호출
        const res = await getCommonCodes();

        console.log("공통코드 preload =", res);

        if (res.success) {
          setCodes(res.data);
        }

        setHydrated(true);
      } catch (error) {
        console.error("공통코드 preload 실패", error);
      }
    };

    init();
  }, []);

  return null;
}
