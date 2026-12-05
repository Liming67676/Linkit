package org.hang.shortlink.project.utils;

import org.hang.shortlink.common.exception.ServiceException;

import java.time.LocalDateTime;

/**
 * 短链接有效期规则。
 *
 * <p>永久链接使用固定的远期时间落库，兼容数据库 {@code valid_date NOT NULL} 约束；
 * 业务判断以 {@code valid_date_type} 为准，避免历史数据中永久链接被 30 天有效期误伤。</p>
 */
public final class LinkValidityUtils {

    public static final int PERMANENT = 0;

    public static final int CUSTOM = 1;

    public static final LocalDateTime PERMANENT_VALID_DATE = LocalDateTime.of(9999, 12, 31, 23, 59, 59);

    private LinkValidityUtils() {
    }

    public static int normalizeType(Integer validDateType) {
        return validDateType != null && validDateType == CUSTOM ? CUSTOM : PERMANENT;
    }

    public static LocalDateTime resolveValidDate(Integer validDateType, LocalDateTime requestedValidDate) {
        return resolveValidDate(validDateType, requestedValidDate, LocalDateTime.now());
    }

    public static LocalDateTime resolveValidDate(Integer validDateType,
                                                 LocalDateTime requestedValidDate,
                                                 LocalDateTime now) {
        if (normalizeType(validDateType) == PERMANENT) {
            return PERMANENT_VALID_DATE;
        }
        if (requestedValidDate == null) {
            throw new ServiceException("自定义有效期不能为空");
        }
        if (!requestedValidDate.isAfter(now)) {
            throw new ServiceException("有效期必须晚于当前时间");
        }
        return requestedValidDate;
    }

    public static boolean isEffective(Integer validDateType, LocalDateTime validDate, LocalDateTime now) {
        if (normalizeType(validDateType) == PERMANENT) {
            return true;
        }
        return validDate != null && !validDate.isBefore(now);
    }
}
