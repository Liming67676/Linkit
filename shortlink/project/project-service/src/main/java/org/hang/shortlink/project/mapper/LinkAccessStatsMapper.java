package org.hang.shortlink.project.mapper;

import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Insert;
import org.hang.shortlink.project.pojo.po.LinkAccessStats;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * <p>
 * 短链接访问基础属性表 Mapper 接口
 * </p>
 *
 * @author zhanghang1216
 * @since 2026-04-26
 */
public interface LinkAccessStatsMapper extends BaseMapper<LinkAccessStats> {

    /**
     * 原子累加当前小时的访问统计，避免“先查后插”并发撞唯一键。
     */
    @Insert("""
            INSERT INTO t_link_access_stats
                (id, full_short_url, `date`, `hour`, weekday, pv, uv, uip, create_time, update_time, del_flag)
            VALUES
                (#{id}, #{fullShortUrl}, #{date}, #{hour}, #{weekday}, #{pv}, #{uv}, #{uip}, NOW(), NOW(), 0)
            ON DUPLICATE KEY UPDATE
                pv = pv + #{pv},
                uv = uv + #{uv},
                uip = uip + #{uip},
                weekday = #{weekday},
                update_time = NOW()
            """)
    int upsertIncrement(@Param("id") Long id,
                        @Param("fullShortUrl") String fullShortUrl,
                        @Param("date") LocalDate date,
                        @Param("hour") Integer hour,
                        @Param("weekday") Integer weekday,
                        @Param("pv") Integer pv,
                        @Param("uv") Integer uv,
                        @Param("uip") Integer uip);

    // 1. 查询总PV/UV/UIP
    Map<String, Object> selectTotalPvUvUip(
            @Param("fullShortUrl") String fullShortUrl,
            @Param("start") LocalDateTime start,
            @Param("end") LocalDateTime end);

    // 2. 按日期分组统计（每日数据）
    List<Map<String, Object>> selectDailyStats(
            @Param("fullShortUrl") String fullShortUrl,
            @Param("start") LocalDateTime start,
            @Param("end") LocalDateTime end);

    // 3. 按小时分组统计（0-23）
    List<Map<String, Object>> selectHourStats(
            @Param("fullShortUrl") String fullShortUrl,
            @Param("start") LocalDateTime start,
            @Param("end") LocalDateTime end);

    // 4. 按星期分组统计（0-6）
    List<Map<String, Object>> selectWeekdayStats(
            @Param("fullShortUrl") String fullShortUrl,
            @Param("start") LocalDateTime start,
            @Param("end") LocalDateTime end);

    // ========== 批量短链接统计方法 ==========
    Map<String, Object> selectTotalPvUvUipBatch(
            @Param("fullShortUrls") List<String> fullShortUrls,
            @Param("start") LocalDateTime start,
            @Param("end") LocalDateTime end);

    List<Map<String, Object>> selectDailyStatsBatch(
            @Param("fullShortUrls") List<String> fullShortUrls,
            @Param("start") LocalDateTime start,
            @Param("end") LocalDateTime end);

    List<Map<String, Object>> selectHourStatsBatch(
            @Param("fullShortUrls") List<String> fullShortUrls,
            @Param("start") LocalDateTime start,
            @Param("end") LocalDateTime end);

    List<Map<String, Object>> selectWeekdayStatsBatch(
            @Param("fullShortUrls") List<String> fullShortUrls,
            @Param("start") LocalDateTime start,
            @Param("end") LocalDateTime end);

    /**
     * 批量查询每个短链接的总PV/UV/UIP + 今日PV/UV/UIP（分页使用）
     */
    List<Map<String, Object>> selectPagePvUvUipStats(
            @Param("fullShortUrls") List<String> fullShortUrls,
            @Param("gid") String gid);

}
