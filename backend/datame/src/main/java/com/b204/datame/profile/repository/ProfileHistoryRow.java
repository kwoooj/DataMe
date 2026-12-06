package com.b204.datame.profile.repository;

import java.time.LocalDateTime;

/**
 * 프로필 이력 목록 한 줄에 필요한 다섯 필드만 담는 조회 전용 값이다.
 * ProfileEntity를 만들지 않으므로 역방향 일대일(애착 점수, 말습관)의 추가 SELECT가 실행되지 않는다.
 */
public record ProfileHistoryRow(
        Long profileId,
        LocalDateTime createdAt,
        Long relationId,
        String relationType,
        String conversationType
) {
}
