package com.desslms.controller;

import com.desslms.common.ApiResponse;
import com.desslms.common.PageResult;
import com.desslms.service.AssessmentService;
import com.desslms.vo.AssessmentReportVO;
import com.desslms.vo.AssessmentVO;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/assessments")
public class AssessmentController {

    private final AssessmentService assessmentService;

    public AssessmentController(AssessmentService assessmentService) {
        this.assessmentService = assessmentService;
    }

    @GetMapping
    public ApiResponse<PageResult<AssessmentVO>> page(@RequestParam(defaultValue = "1") long pageNum,
                                                      @RequestParam(defaultValue = "10") long pageSize,
                                                      @RequestParam(required = false) Long deviceId) {
        return ApiResponse.success(assessmentService.page(pageNum, pageSize, deviceId));
    }

    @PostMapping("/devices/{deviceId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'OPERATOR')")
    public ApiResponse<AssessmentReportVO> evaluate(@PathVariable Long deviceId) {
        return ApiResponse.success(assessmentService.evaluate(deviceId));
    }

    @GetMapping("/devices/{deviceId}/report")
    public ApiResponse<AssessmentReportVO> report(@PathVariable Long deviceId) {
        return ApiResponse.success(assessmentService.report(deviceId));
    }
}
