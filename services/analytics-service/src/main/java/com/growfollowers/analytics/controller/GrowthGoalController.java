
package com.growfollowers.analytics.controller;

import com.growfollowers.analytics.dto.GrowthGoalRequest;
import com.growfollowers.analytics.dto.GrowthGoalResponse;
import com.growfollowers.analytics.service.GrowthGoalService;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;

import org.springframework.data.domain.Sort;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/goals")
public class GrowthGoalController {

    private final GrowthGoalService growthGoalService;

    public GrowthGoalController(GrowthGoalService growthGoalService) {
        this.growthGoalService = growthGoalService;
    }

    @PostMapping
    public ResponseEntity<GrowthGoalResponse> createGoal(
            @AuthenticationPrincipal Long userId,
            HttpServletRequest httpRequest,
            @Valid @RequestBody GrowthGoalRequest request
    ) {
        GrowthGoalResponse response = growthGoalService.createGoal(
                userId,
                httpRequest.getHeader(HttpHeaders.AUTHORIZATION),
                request
        );

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping
    public ResponseEntity<List<GrowthGoalResponse>> getUserGoals(
            @AuthenticationPrincipal Long userId
    ) {
        return ResponseEntity.ok(
                growthGoalService.getUserGoals(userId)
        );
    }

    @GetMapping("/{goalId}")
    public ResponseEntity<GrowthGoalResponse> getGoal(
            @AuthenticationPrincipal Long userId,
            @PathVariable Long goalId
    ) {
        return ResponseEntity.ok(
                growthGoalService.getGoal(userId, goalId)
        );
    }

    @PutMapping("/{goalId}")
    public ResponseEntity<GrowthGoalResponse> updateGoal(
            @AuthenticationPrincipal Long userId,
            @PathVariable Long goalId,
            HttpServletRequest httpRequest,
            @Valid @RequestBody GrowthGoalRequest request
    ) {
        GrowthGoalResponse response = growthGoalService.updateGoal(
                userId,
                goalId,
                httpRequest.getHeader(HttpHeaders.AUTHORIZATION),
                request
        );

        return ResponseEntity.ok(response);
    }

    @DeleteMapping("/{goalId}")
    public ResponseEntity<Void> deleteGoal(
            @AuthenticationPrincipal Long userId,
            @PathVariable Long goalId
    ) {
        growthGoalService.deleteGoal(userId, goalId);

        return ResponseEntity.noContent().build();
    }
}
