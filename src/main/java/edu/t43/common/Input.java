package edu.t43.common;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import edu.t43.exception.BusinessException;


public class Input {
    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("uuuu-MM-dd HH:mm:ss")
            .withResolverStyle(java.time.format.ResolverStyle.STRICT);

    public static String text(String value, String label, int min, int max) {
        String clean = value == null ? "" : value.trim();
        if (clean.length() < min || clean.length() > max) {
            throw new BusinessException(400, label + "长度应为 " + min + "～" + max + " 字符");
        }
        return clean.isEmpty() ? null : clean;
    }

    public static long id(Long id) {
        if (id == null || id < 1) throw new BusinessException(400, "编号必须为正整数");
        return id;
    }

    public static void range(Integer number, int min, int max, String label) {
        if (number != null && (number < min || number > max)) {
            throw new BusinessException(400, label + "超出范围");
        }
    }

    public static LocalDateTime dateTime(String raw) {
        try {
            LocalDateTime time = LocalDateTime.parse(raw == null ? "" : raw, DATE_TIME);
            if (time.isAfter(LocalDateTime.now())) throw new BusinessException(400, "拾获时间不能晚于当前时间");
            return time;
        } catch (DateTimeParseException e) {
            throw new BusinessException(400, "拾获时间格式为 yyyy-MM-dd HH:mm:ss");
        }
    }

    public static LocalDate date(String raw) {
        if (raw == null || raw.isBlank()) return null;
        try {
            LocalDate date = LocalDate.parse(raw);
            if (date.getYear() < 1000 || date.getYear() > 9998) {
                throw new BusinessException(400, "日期年份应为 1000～9998");
            }
            return date;
        } catch (DateTimeParseException e) {
            throw new BusinessException(400, "日期格式为 yyyy-MM-dd");
        }
    }

    public static <T> T exists(T row) {
        if (row == null) throw new BusinessException(404, "记录不存在或暂不可见");
        return row;
    }

    public static void changed(int rows) {
        if (rows != 1) throw new BusinessException(409, "状态或保管点已变化，请刷新后再试");
    }
}
