package com.travel.guide.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.travel.guide.common.Result;
import com.travel.guide.dto.UserTravelNoteCreateRequest;
import com.travel.guide.dto.UserTravelNoteRejectRequest;
import com.travel.guide.dto.UserTravelNoteUpdateRequest;
import com.travel.guide.entity.City;
import com.travel.guide.entity.User;
import com.travel.guide.entity.UserTravelNote;
import com.travel.guide.service.CityService;
import com.travel.guide.service.UserService;
import com.travel.guide.service.UserTravelNoteService;
import com.travel.guide.utils.AdminAuthUtils;
import com.travel.guide.vo.UserTravelNoteVO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Objects;

@RestController
@RequestMapping("/api/user-notes")
public class UserTravelNoteController {

    private static final Logger log = LoggerFactory.getLogger(UserTravelNoteController.class);

    private final UserTravelNoteService userTravelNoteService;

    private final UserService userService;

    private final CityService cityService;

    private final AdminAuthUtils adminAuthUtils;

    public UserTravelNoteController(UserTravelNoteService userTravelNoteService,
                                    UserService userService,
                                    CityService cityService,
                                    AdminAuthUtils adminAuthUtils) {
        this.userTravelNoteService = userTravelNoteService;
        this.userService = userService;
        this.cityService = cityService;
        this.adminAuthUtils = adminAuthUtils;
    }

    @GetMapping
    public Result<Page<UserTravelNoteVO>> pagePublicNotes(
            @RequestParam(defaultValue = "1") Long page,
            @RequestParam(defaultValue = "10") Long size,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Long cityId) {

        LambdaQueryWrapper<UserTravelNote> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper
                .eq(UserTravelNote::getStatus, 1)
                .eq(cityId != null, UserTravelNote::getCityId, cityId)
                .and(StringUtils.hasText(keyword), wrapper -> wrapper
                        .like(UserTravelNote::getTitle, keyword)
                        .or()
                        .like(UserTravelNote::getSummary, keyword))
                .orderByAsc(UserTravelNote::getSort)
                .orderByDesc(UserTravelNote::getCreatedTime);

        return Result.success(toVOPage(userTravelNoteService.page(new Page<>(page, size), queryWrapper)));
    }

    @GetMapping("/{id}")
    public Result<UserTravelNoteVO> getPublicNote(@PathVariable Long id) {
        UserTravelNote note = userTravelNoteService.getById(id);
        if (note == null) {
            return Result.fail("游记不存在");
        }
        if (!Objects.equals(note.getStatus(), 1)) {
            return Result.fail(400, "游记暂未发布");
        }

        try {
            note.setViewCount((note.getViewCount() == null ? 0 : note.getViewCount()) + 1);
            userTravelNoteService.updateById(note);
        } catch (Exception ignored) {
            // Viewing the note should still succeed even if the counter update fails.
        }

        return Result.success(toVO(userTravelNoteService.getById(id)));
    }

    @GetMapping("/my")
    public Result<Page<UserTravelNoteVO>> pageMyNotes(
            @RequestParam(required = false) Long userId,
            @RequestParam(defaultValue = "1") Long page,
            @RequestParam(defaultValue = "10") Long size,
            @RequestParam(required = false) Integer status) {

        if (userId == null) {
            return Result.fail("用户ID不能为空");
        }

        LambdaQueryWrapper<UserTravelNote> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper
                .eq(UserTravelNote::getUserId, userId)
                .eq(status != null, UserTravelNote::getStatus, status)
                .orderByDesc(UserTravelNote::getCreatedTime);
        return Result.success(toVOPage(userTravelNoteService.page(new Page<>(page, size), queryWrapper)));
    }

    @PostMapping
    public Result<UserTravelNoteVO> createNote(@RequestBody UserTravelNoteCreateRequest request) {
        Result<Void> validation = validateCreateOrUpdate(request == null ? null : request.getUserId(),
                request == null ? null : request.getCityId(),
                request == null ? null : request.getTitle(),
                request == null ? null : request.getContent());
        if (validation != null) {
            return Result.fail(validation.getCode(), validation.getMessage());
        }

        UserTravelNote note = new UserTravelNote();
        note.setUserId(request.getUserId());
        note.setCityId(request.getCityId());
        note.setTitle(request.getTitle().trim());
        note.setCoverImage(request.getCoverImage());
        note.setSummary(request.getSummary());
        note.setContent(request.getContent());
        note.setTags(request.getTags());
        note.setStatus(0);
        note.setRejectReason(null);
        note.setViewCount(0);
        note.setSort(0);
        userTravelNoteService.save(note);
        log.info("用户发布游记成功：userId={}, noteId={}", note.getUserId(), note.getId());
        return Result.success(toVO(note));
    }

    @PutMapping("/{id}")
    public Result<UserTravelNoteVO> updateNote(@PathVariable Long id,
                                               @RequestBody UserTravelNoteUpdateRequest request) {
        UserTravelNote existingNote = userTravelNoteService.getById(id);
        if (existingNote == null) {
            return Result.fail("游记不存在");
        }
        if (request == null || request.getUserId() == null) {
            return Result.fail("用户ID不能为空");
        }
        if (!Objects.equals(existingNote.getUserId(), request.getUserId())) {
            return Result.fail("无权编辑该游记");
        }

        Result<Void> validation = validateCreateOrUpdate(request.getUserId(), request.getCityId(),
                request.getTitle(), request.getContent());
        if (validation != null) {
            return Result.fail(validation.getCode(), validation.getMessage());
        }

        existingNote.setCityId(request.getCityId());
        existingNote.setTitle(request.getTitle().trim());
        existingNote.setCoverImage(request.getCoverImage());
        existingNote.setSummary(request.getSummary());
        existingNote.setContent(request.getContent());
        existingNote.setTags(request.getTags());
        existingNote.setStatus(0);
        existingNote.setRejectReason(null);
        userTravelNoteService.updateById(existingNote);
        log.info("用户编辑游记成功：userId={}, noteId={}", request.getUserId(), id);
        return Result.success(toVO(userTravelNoteService.getById(id)));
    }

    @DeleteMapping("/{id}")
    public Result<Void> deleteNote(@PathVariable Long id, @RequestParam(required = false) Long userId) {
        if (userId == null) {
            return Result.fail("用户ID不能为空");
        }

        UserTravelNote note = userTravelNoteService.getById(id);
        if (note == null) {
            return Result.fail("游记不存在");
        }
        if (!Objects.equals(note.getUserId(), userId)) {
            return Result.fail("无权删除该游记");
        }

        userTravelNoteService.removeById(id);
        log.info("用户删除游记成功：userId={}, noteId={}", userId, id);
        return Result.success();
    }

    @GetMapping("/admin")
    public Result<Page<UserTravelNoteVO>> pageAdminNotes(
            @RequestParam(required = false) Long adminUserId,
            @RequestParam(defaultValue = "1") Long page,
            @RequestParam(defaultValue = "10") Long size,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Long cityId,
            @RequestParam(required = false) Long userId,
            @RequestParam(required = false) Integer status) {

        if (!adminAuthUtils.isAdmin(adminUserId)) {
            log.warn("普通用户访问管理员接口被拒绝：userId={}", adminUserId);
            return Result.fail(403, "无管理员权限");
        }

        LambdaQueryWrapper<UserTravelNote> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper
                .eq(cityId != null, UserTravelNote::getCityId, cityId)
                .eq(userId != null, UserTravelNote::getUserId, userId)
                .eq(status != null, UserTravelNote::getStatus, status)
                .and(StringUtils.hasText(keyword), wrapper -> wrapper
                        .like(UserTravelNote::getTitle, keyword)
                        .or()
                        .like(UserTravelNote::getSummary, keyword))
                .orderByDesc(UserTravelNote::getCreatedTime);

        return Result.success(toVOPage(userTravelNoteService.page(new Page<>(page, size), queryWrapper)));
    }

    @PutMapping("/admin/{id}/approve")
    public Result<UserTravelNoteVO> approveNote(@PathVariable Long id,
                                                @RequestParam(required = false) Long adminUserId) {
        if (!adminAuthUtils.isAdmin(adminUserId)) {
            log.warn("普通用户访问管理员接口被拒绝：userId={}", adminUserId);
            return Result.fail(403, "无管理员权限");
        }

        UserTravelNote note = userTravelNoteService.getById(id);
        if (note == null) {
            return Result.fail("游记不存在");
        }

        note.setStatus(1);
        note.setRejectReason(null);
        userTravelNoteService.updateById(note);
        log.info("管理员审核通过游记：adminUserId={}, noteId={}", adminUserId, id);
        return Result.success(toVO(userTravelNoteService.getById(id)));
    }

    @PutMapping("/admin/{id}/reject")
    public Result<UserTravelNoteVO> rejectNote(@PathVariable Long id,
                                               @RequestParam(required = false) Long adminUserId,
                                               @RequestBody(required = false) UserTravelNoteRejectRequest request) {
        if (!adminAuthUtils.isAdmin(adminUserId)) {
            log.warn("普通用户访问管理员接口被拒绝：userId={}", adminUserId);
            return Result.fail(403, "无管理员权限");
        }

        UserTravelNote note = userTravelNoteService.getById(id);
        if (note == null) {
            return Result.fail("游记不存在");
        }

        String rejectReason = request == null ? null : request.getRejectReason();
        note.setStatus(2);
        note.setRejectReason(StringUtils.hasText(rejectReason) ? rejectReason : "内容不符合发布要求");
        userTravelNoteService.updateById(note);
        log.info("管理员驳回游记：adminUserId={}, noteId={}", adminUserId, id);
        return Result.success(toVO(userTravelNoteService.getById(id)));
    }

    @DeleteMapping("/admin/{id}")
    public Result<Void> adminDeleteNote(@PathVariable Long id,
                                        @RequestParam(required = false) Long adminUserId) {
        if (!adminAuthUtils.isAdmin(adminUserId)) {
            log.warn("普通用户访问管理员接口被拒绝：userId={}", adminUserId);
            return Result.fail(403, "无管理员权限");
        }

        UserTravelNote note = userTravelNoteService.getById(id);
        if (note == null) {
            return Result.fail("游记不存在");
        }

        userTravelNoteService.removeById(id);
        log.info("管理员删除游记：adminUserId={}, noteId={}", adminUserId, id);
        return Result.success();
    }

    private Result<Void> validateCreateOrUpdate(Long userId, Long cityId, String title, String content) {
        if (userId == null) {
            return Result.fail(400, "用户ID不能为空");
        }
        if (!StringUtils.hasText(title)) {
            return Result.fail(400, "标题不能为空");
        }
        if (!StringUtils.hasText(content)) {
            return Result.fail(400, "正文内容不能为空");
        }
        if (userService.getById(userId) == null) {
            return Result.fail(400, "用户不存在");
        }
        if (cityId != null && cityService.getById(cityId) == null) {
            return Result.fail(400, "城市不存在");
        }
        return null;
    }

    private Page<UserTravelNoteVO> toVOPage(Page<UserTravelNote> page) {
        Page<UserTravelNoteVO> voPage = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
        voPage.setPages(page.getPages());
        voPage.setRecords(page.getRecords().stream().map(this::toVO).toList());
        return voPage;
    }

    private UserTravelNoteVO toVO(UserTravelNote note) {
        if (note == null) {
            return null;
        }

        UserTravelNoteVO vo = new UserTravelNoteVO();
        vo.setId(note.getId());
        vo.setUserId(note.getUserId());
        vo.setCityId(note.getCityId());
        vo.setTitle(note.getTitle());
        vo.setCoverImage(note.getCoverImage());
        vo.setSummary(note.getSummary());
        vo.setContent(note.getContent());
        vo.setTags(note.getTags());
        vo.setStatus(note.getStatus());
        vo.setStatusText(statusText(note.getStatus()));
        vo.setRejectReason(note.getRejectReason());
        vo.setViewCount(note.getViewCount());
        vo.setSort(note.getSort());
        vo.setCreatedTime(note.getCreatedTime());
        vo.setUpdatedTime(note.getUpdatedTime());

        User user = userService.getById(note.getUserId());
        if (user != null) {
            vo.setUsername(user.getUsername());
            vo.setNickname(user.getNickname());
            vo.setAvatar(user.getAvatar());
        }

        City city = note.getCityId() == null ? null : cityService.getById(note.getCityId());
        vo.setCityName(city == null ? "" : city.getName());
        return vo;
    }

    private String statusText(Integer status) {
        if (Objects.equals(status, 1)) {
            return "已发布";
        }
        if (Objects.equals(status, 2)) {
            return "已驳回";
        }
        return "待审核";
    }
}
