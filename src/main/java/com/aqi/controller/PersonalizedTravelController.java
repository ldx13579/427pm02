package com.aqi.controller;

import com.aqi.dto.ApiResponse;
import com.aqi.dto.PageResult;
import com.aqi.model.PersonalizedTravelAdvice;
import com.aqi.model.UserHealthProfile;
import com.aqi.service.PersonalizedTravelService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;
import java.time.LocalDate;
import java.util.Optional;

@Tag(name = "个性化出行", description = "用户健康档案管理、个性化出行建议生成")
@RestController
@RequestMapping("/api/personalized-travel")
public class PersonalizedTravelController {

    @Autowired
    private PersonalizedTravelService travelService;

    @Operation(summary = "创建或更新用户健康档案", description = "创建新的用户健康档案或更新已有档案")
    @PostMapping("/profile")
    public ApiResponse<UserHealthProfile> createOrUpdateProfile(
            @Parameter(description = "用户健康档案") @RequestBody UserHealthProfile profile
    ) {
        if (profile.getUserId() == null || profile.getUserId().isEmpty()) {
            return ApiResponse.error("用户ID不能为空");
        }
        UserHealthProfile saved = travelService.createOrUpdateUserProfile(profile);
        return ApiResponse.success(saved, "健康档案保存成功");
    }

    @Operation(summary = "获取用户健康档案", description = "根据用户ID获取健康档案信息")
    @GetMapping("/profile/{userId}")
    public ApiResponse<UserHealthProfile> getProfile(
            @Parameter(description = "用户ID") @PathVariable String userId
    ) {
        Optional<UserHealthProfile> profile = travelService.getUserProfile(userId);
        return profile
            .map(ApiResponse::success)
            .orElseGet(() -> ApiResponse.error("用户健康档案不存在"));
    }

    @Operation(summary = "删除用户健康档案", description = "根据用户ID删除健康档案")
    @DeleteMapping("/profile/{userId}")
    public ApiResponse<Void> deleteProfile(
            @Parameter(description = "用户ID") @PathVariable String userId
    ) {
        Optional<UserHealthProfile> profile = travelService.getUserProfile(userId);
        if (profile.isEmpty()) {
            return ApiResponse.error("用户健康档案不存在");
        }
        travelService.deleteUserProfile(userId);
        return ApiResponse.success(null, "健康档案已删除");
    }

    @Operation(summary = "生成个性化出行建议", description = "基于用户健康档案和实时AQI生成出行建议")
    @PostMapping("/generate-advice")
    public ApiResponse<PersonalizedTravelAdvice> generateAdvice(
            @Parameter(description = "用户ID") @RequestParam String userId
    ) {
        try {
            PersonalizedTravelAdvice advice = travelService.generateTravelAdvice(userId);
            return ApiResponse.success(advice, "个性化出行建议已生成");
        } catch (IllegalArgumentException e) {
            return ApiResponse.error(e.getMessage());
        }
    }

    @Operation(summary = "获取最新出行建议", description = "获取用户最新的个性化出行建议")
    @GetMapping("/advice/latest")
    public ApiResponse<PersonalizedTravelAdvice> getLatestAdvice(
            @Parameter(description = "用户ID") @RequestParam String userId
    ) {
        Optional<PersonalizedTravelAdvice> advice = travelService.getLatestTravelAdvice(userId);
        return advice
            .map(ApiResponse::success)
            .orElseGet(() -> ApiResponse.error("暂无出行建议记录"));
    }

    @Operation(summary = "获取历史出行建议", description = "分页查询用户的历史出行建议")
    @GetMapping("/advice/history")
    public ApiResponse<PageResult<PersonalizedTravelAdvice>> getAdviceHistory(
            @Parameter(description = "用户ID") @RequestParam String userId,
            @Parameter(description = "开始日期")
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @Parameter(description = "结束日期")
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @Parameter(description = "页码，从1开始") @RequestParam(defaultValue = "1") int page,
            @Parameter(description = "每页条数") @RequestParam(defaultValue = "20") int size
    ) {
        Page<PersonalizedTravelAdvice> pageData = travelService.getTravelAdviceHistory(
            userId, startDate, endDate, page, size
        );
        
        PageResult<PersonalizedTravelAdvice> result = new PageResult<>();
        result.setContent(pageData.getContent());
        result.setTotalElements(pageData.getTotalElements());
        result.setTotalPages(pageData.getTotalPages());
        result.setCurrentPage(page);
        result.setSize(size);
        
        return ApiResponse.success(result);
    }

    @Operation(summary = "快速获取当日出行建议", description = "快速接口：结合健康档案和实时AQI生成建议")
    @GetMapping("/quick-advice")
    public ApiResponse<PersonalizedTravelAdvice> getQuickAdvice(
            @Parameter(description = "用户ID") @RequestParam String userId
    ) {
        try {
            PersonalizedTravelAdvice advice = travelService.generateTravelAdvice(userId);
            return ApiResponse.success(advice);
        } catch (IllegalArgumentException e) {
            return ApiResponse.error(e.getMessage());
        }
    }
}
