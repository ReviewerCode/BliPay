package com.qlipay.exception;


import lombok.AccessLevel;
import lombok.NoArgsConstructor;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public class QliPayErrCode {
    @NoArgsConstructor(access = AccessLevel.PRIVATE)
    public static class BK {
        // Exception Type
        public static final String EXISTING_ERROR = "QP-CONFIG-2027ET0001";
        public static final String DEFAULT_EXCEPTION_CHECK_ERROR = "QP-CONFIG-2027ET0002";
        public static final String CREATE_NULL_CHECK_ERROR = "QP-CONFIG-2027ET0003";
    }
}
