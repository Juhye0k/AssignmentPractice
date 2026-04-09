package me.juhye0k.tossassignmentpractice.settlement.entity;

public enum SettlementStatus {
    /** 정산 대기 (아직 처리되지 않음) */
    PENDING,
    /** 정산 완료 */
    COMPLETED,
    /** 정산 실패 (재처리 필요) */
    FAILED
}
