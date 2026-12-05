package org.hang.shortlink.project.dto.link.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * @author zhaohang1216
 * @createTime 2026--04
 * @description 一句话描述作用
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(name = "短链接更新请求参数", description = "更新短链接的请求参数")
public class LinkUpdateRequestDto implements Serializable {
    private static final long serialVersionUID = 1L;


    /**
     * 创建类型 0：接口 1：控制台
     */
    @Schema(description = "创建类型，0：接口 1：控制台")
    @Min(value = 0, message = "创建类型不合法")
    @Max(value = 1, message = "创建类型不合法")
    private Integer createdType;

    /**
     * 有效期类型 0：永久有效 1：用户自定义
     */
    @Schema(description = "有效期类型，0：永久有效 1：用户自定义")
    @Min(value = 0, message = "有效期类型不合法")
    @Max(value = 1, message = "有效期类型不合法")
    private Integer validDateType;

    /**
     * 有效期
     */
    @Schema(description = "有效期")
    private LocalDateTime validDate;

    /**
     * 描述
     */
    @Schema(description = "描述")
    @Size(max = 1024, message = "描述长度不能超过1024位")
    private String describe;

    /**
     * 原始链接
     */
    @Schema(description = "原始链接")
    @NotBlank(message = "原始链接不能为空")
    @Pattern(regexp = "^https?://.+", message = "请输入 http:// 或 https:// 开头的链接")
    @Size(max = 1024, message = "原始链接长度不能超过1024位")
    private String originUrl;

    /**
     * 新分组标识
     */
    @Schema(description = "新分组标识")
    @NotBlank(message = "新分组标识不能为空")
    @Size(max = 32, message = "新分组标识长度不能超过32位")
    private String gid;
    // 下面是查询条件字段

    /**
     * 短链接全称
     */
    @Schema(description = "短链接全称")
    @NotBlank(message = "短链接不能为空")
    @Size(max = 128, message = "短链接长度不能超过128位")
    private String fullShortUrl;

    /**
     * 原始分组标识
     */
    @Schema(description = "原始分组标识")
    @NotBlank(message = "原始分组标识不能为空")
    @Size(max = 32, message = "原始分组标识长度不能超过32位")
    private String originGid;
}
