package com.example.shipment_tracker.exception;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class BusinessExceptionTest {

    @Test
    void usesDefaultMessageWhenNoArgs() {
        BusinessException ex = new BusinessException(ErrorCode.INTERNAL_EXCEPTION);

        assertThat(ex.getMessage()).isEqualTo(ErrorCode.INTERNAL_EXCEPTION.getDefaultMessage());
        assertThat(ex.getErrorCode()).isEqualTo(ErrorCode.INTERNAL_EXCEPTION);
    }

    @Test
    void keepsErrorCodeAndArguments() {
        BusinessException ex = new BusinessException(ErrorCode.TRACKING_NUMBER_ALREADY_EXISTS, "TRK-1");

        assertThat(ex.getErrorCode()).isEqualTo(ErrorCode.TRACKING_NUMBER_ALREADY_EXISTS);
        assertThat(ex.getArgs()).containsExactly("TRK-1");
    }

    @Test
    void treatsNullArgsLikeNoArgs() {
        BusinessException ex = new BusinessException(ErrorCode.INTERNAL_EXCEPTION, (Object[]) null);

        assertThat(ex.getMessage()).isEqualTo(ErrorCode.INTERNAL_EXCEPTION.getDefaultMessage());
    }
}