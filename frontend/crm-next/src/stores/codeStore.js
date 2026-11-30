// Zustand 공통 코드 저장소
import { create } from "zustand";

import { persist } from "zustand/middleware";

const useCodeStore = create(
  persist(
    (set) => ({
      codes: {},

      hydrated: false,

      // 공통 코드 상태 갱신
      setCodes: (codes) =>
        set({
          codes,
        }),

      // 공통 코드 복원 상태 갱신
      setHydrated: (state) =>
        set({
          hydrated: state,
        }),
    }),
    {
      name: "common-code-storage",

      skipHydration: true,
    },
  ),
);

export default useCodeStore;
