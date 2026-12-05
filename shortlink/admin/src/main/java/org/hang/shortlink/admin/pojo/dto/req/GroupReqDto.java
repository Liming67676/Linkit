package org.hang.shortlink.admin.pojo.dto.req;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * @author zhaohang1216
 * @createTime 2026--04
 * @description 一句话描述作用
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(name = "分组请求参数", description = "短链接分组请求参数")
public class GroupReqDto {


    @Schema(description = "分组标识")
    @Size(max = 32, message = "分组标识长度不能超过32位")
    private String gid; // 分组标识
    
    @Schema(description = "分组名称")
    @Size(max = 64, message = "分组名称长度不能超过64位")
    private String name;

    @Schema(description = "分组排序")
    @Min(value = 0, message = "分组排序不能小于0")
    private Integer sortOrder; // 分组排序
}
