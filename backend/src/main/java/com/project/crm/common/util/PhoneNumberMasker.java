// 전화번호 마스킹 유틸리티
package com.project.crm.common.util;

public final class PhoneNumberMasker {

    // 유틸리티 인스턴스 생성 제한
    private PhoneNumberMasker() {
    }

    // 전화번호 가운데 자리 마스킹
    public static String maskMiddle(String phoneNumber) {
        if (phoneNumber == null || phoneNumber.isBlank()) {
            return phoneNumber;
        }

        String digits = phoneNumber.replaceAll("\\D", "");
        if (digits.length() <= 7) {
            return "***";
        }

        int prefixLength = digits.startsWith("02") ? 2 : 3;
        String areaCode = digits.substring(0, Math.min(prefixLength, digits.length() - 4));
        String lastFourDigits = digits.substring(digits.length() - 4);

        return areaCode + "-***-" + lastFourDigits;
    }
}
