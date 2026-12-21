package com.staymate.service;

import com.staymate.util.Fields;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.*;
import java.time.temporal.ChronoUnit;

/** Inclusive local dates for DATE columns, half-open UTC bounds for event times. */
public record ReportPeriod(LocalDate start, LocalDate end) {
    public ReportPeriod {
        Fields.check(!end.isBefore(start), "Choose an end date on or after the start date.");
        Fields.check(ChronoUnit.MONTHS.between(YearMonth.from(start),YearMonth.from(end)) < 24,
                "Choose at most 24 calendar months per report.");
    }

    public static ReportPeriod read(Fields f) {
        LocalDate now=Fields.today();
        if(f.get("from").isBlank() && f.get("to").isBlank())return new ReportPeriod(now.withDayOfMonth(1),now);
        return new ReportPeriod(f.date("from"), f.date("to"));
    }

    public LocalDateTime utcStart(){ return utc(start); }
    public LocalDateTime utcLimit(){ return utc(end.plusDays(1)); }
    private static LocalDateTime utc(LocalDate date){
        return date.atStartOfDay(ZoneId.of("Asia/Kolkata")).withZoneSameInstant(ZoneOffset.UTC).toLocalDateTime();
    }
    public static BigDecimal percent(BigDecimal part,BigDecimal whole){
        return whole.signum()==0 ? BigDecimal.ZERO : part.movePointRight(2).divide(whole,1,RoundingMode.HALF_UP);
    }
}
