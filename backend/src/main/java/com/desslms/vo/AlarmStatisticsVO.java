package com.desslms.vo;

public record AlarmStatisticsVO(
        long total,
        long pending,
        long processing,
        long resolved,
        long ignored,
        long critical,
        long warning,
        long info
) {
}
