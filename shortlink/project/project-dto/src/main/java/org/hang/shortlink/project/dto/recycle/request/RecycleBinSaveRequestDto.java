package org.hang.shortlink.project.dto.recycle.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * @author zhaohang1216
 * @createTime 2026--04
 * @description 一句话描述作用
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(name = "回收站保存请求参数", description = "将短链接保存到回收站的请求参数")
public class RecycleBinSaveRequestDto implements Serializable {
    private static final long serialVersionUID = 1L;
    /**
     * 分组标识
     */
    @Schema(description = "分组标识")
    @NotBlank(message = "分组标识不能为空")
    private String gid;

    /**
     * 完整短链接
     */
    @Schema(description = "完整短链接")
    @NotBlank(message = "短链接不能为空")
    private String fullShortUrl;
}
