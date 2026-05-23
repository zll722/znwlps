package com.logistics.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.logistics.common.Result;
import com.logistics.entity.Announcement;
import com.logistics.mapper.AnnouncementMapper;
import com.logistics.security.LoginUser;
import com.logistics.service.NotificationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@Tag(name = "系统公告接口")
@RestController
@RequestMapping("/api/admin/announcements")
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
public class AnnouncementController {

    private final AnnouncementMapper announcementMapper;
    private final NotificationService notificationService;

    @Operation(summary = "获取公告列表")
    @GetMapping
    public Result<List<Announcement>> list() {
        List<Announcement> list = announcementMapper.selectList(
                new LambdaQueryWrapper<Announcement>()
                        .orderByDesc(Announcement::getCreateTime));
        return Result.ok(list);
    }

    @Operation(summary = "发布公告")
    @PostMapping
    public Result<Void> create(@RequestBody Map<String, String> body,
                                @AuthenticationPrincipal LoginUser loginUser) {
        String title = body.get("title");
        String content = body.get("content");
        if (title == null || title.isBlank() || content == null || content.isBlank()) {
            return Result.fail("公告标题和内容不能为空");
        }
        Announcement announcement = new Announcement();
        announcement.setTitle(title);
        announcement.setContent(content);
        announcement.setCreatorId(loginUser.getUserId());
        announcementMapper.insert(announcement);
        notificationService.sendSystemAnnouncement(title, content);
        return Result.ok();
    }

    @Operation(summary = "编辑公告")
    @PutMapping("/{id}")
    public Result<Void> update(@PathVariable Long id,
                                @RequestBody Map<String, String> body) {
        Announcement announcement = announcementMapper.selectById(id);
        if (announcement == null) {
            return Result.fail("公告不存在");
        }
        String title = body.get("title");
        String content = body.get("content");
        if (title != null && !title.isBlank()) {
            announcement.setTitle(title);
        }
        if (content != null && !content.isBlank()) {
            announcement.setContent(content);
        }
        announcementMapper.updateById(announcement);
        return Result.ok();
    }

    @Operation(summary = "删除公告")
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        announcementMapper.deleteById(id);
        return Result.ok();
    }
}
