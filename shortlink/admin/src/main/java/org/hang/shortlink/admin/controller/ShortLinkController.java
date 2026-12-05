package org.hang.shortlink.admin.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.SneakyThrows;
import org.hang.shortlink.admin.service.GroupService;
import org.hang.shortlink.admin.service.ShortLinkActualRemoteService;
import org.hang.shortlink.common.exception.ServiceException;
import org.hang.shortlink.common.pojo.PageResult;
import org.hang.shortlink.common.pojo.Result;
import org.hang.shortlink.project.dto.link.request.LinkCreateRequestDto;
import org.hang.shortlink.project.dto.link.request.LinkPageQueryDto;
import org.hang.shortlink.project.dto.link.request.LinkUpdateRequestDto;
import org.hang.shortlink.project.dto.link.request.ShortLinkBatchCreateRequestDto;
import org.hang.shortlink.project.dto.link.reseponse.LikCreateResponseDto;
import org.hang.shortlink.project.dto.link.reseponse.LinkBatchCreateResponseDto;
import org.hang.shortlink.project.dto.link.reseponse.LinkGroupCountResponseDto;
import org.hang.shortlink.project.dto.link.reseponse.LinkPageResponseDto;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.HashSet;
import java.util.Set;

/**
 * 短链接后管控制层
 */
@RestController(value = "shortLinkControllerByAdmin")
@RequiredArgsConstructor
@Validated
@Tag(name = "短链接管理(后台)", description = "短链接增删改查相关操作接口")
public class ShortLinkController {

    private final ShortLinkActualRemoteService shortLinkActualRemoteService;

    private final GroupService groupService;

    /**
     * 创建短链接
     */
    @PostMapping("/api/short-link/admin/v1/create")
    @Operation(summary = "创建短链接", description = "创建一个新的短链接")
    public Result<LikCreateResponseDto> createShortLink(@Validated @RequestBody LinkCreateRequestDto createRequest) {
        groupService.checkGroupBelongsToCurrentUser(createRequest.getGid());
        return shortLinkActualRemoteService.createShortLink(createRequest);
    }

    /**
     * 批量创建短链接
     */
    @SneakyThrows
    @PostMapping("/api/short-link/admin/v1/create/batch")
    @Operation(summary = "批量创建短链接", description = "批量创建多个短链接")
    public Result<Void> batchCreateShortLink(@Validated @RequestBody ShortLinkBatchCreateRequestDto batchCreateRequest, HttpServletResponse response) {
        groupService.checkGroupBelongsToCurrentUser(batchCreateRequest.getGid());
        Result<LinkBatchCreateResponseDto> linkList = shortLinkActualRemoteService.batchCreateShortLink(batchCreateRequest);
        if (linkList == null) {
            return Result.failure("短链接服务暂时不可用，请稍后重试");
        }
        if (!linkList.isSuccess()) {
            return Result.failure(linkList.getCode(), linkList.getMessage());
        }
        return Result.success();
    }

    /**
     * 修改短链接
     */
    @PostMapping("/api/short-link/admin/v1/update")
    @Operation(summary = "修改短链接", description = "更新指定短链接的信息")
    public Result<Void> updateShortLink(@Validated @RequestBody LinkUpdateRequestDto updateRequest) {
        groupService.checkGroupBelongsToCurrentUser(updateRequest.getOriginGid());
        if (updateRequest.getGid() != null && !updateRequest.getGid().equals(updateRequest.getOriginGid())) {
            groupService.checkGroupBelongsToCurrentUser(updateRequest.getGid());
        }
        return shortLinkActualRemoteService.updateShortLink(updateRequest);
    }

    /**
     * 分页查询短链接
     */
    @GetMapping("/api/short-link/admin/v1/page")
    @Operation(summary = "分页查询短链接", description = "分页获取短链接列表")
    public Result<PageResult<LinkPageResponseDto>> pageShortLink(@Validated LinkPageQueryDto pageQuery) {
        groupService.checkGroupBelongsToCurrentUser(pageQuery.getGid());
        return shortLinkActualRemoteService.pageShortLink(pageQuery);
    }


    /**
     * 查询短链接分组内数量
     */
    @GetMapping("/api/short-link/admin/v1/count")
    @Operation(summary = "查询短链接分组内数量", description = "查询短链接分组内数量")
    public Result<List<LinkGroupCountResponseDto>> listGroupShortLinkCount(@RequestParam("requestParam") List<String> requestParam){
        if (requestParam != null && !requestParam.isEmpty()) {
            Set<String> ownedGids = new HashSet<>(groupService.queryCurrentUserGroupGids());
            for (String gid : requestParam) {
                if (!ownedGids.contains(gid)) {
                    throw new ServiceException("分组不存在或无权访问");
                }
            }
        }
        return shortLinkActualRemoteService.listGroupShortLinkCount(requestParam);
    }

}
