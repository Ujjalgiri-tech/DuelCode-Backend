package DuelCode_Backend.controller;

import DuelCode_Backend.common.ApiResponse;
import DuelCode_Backend.dto.LeaderboardEntry;
import DuelCode_Backend.service.LeaderboardService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RequestMapping("/api/leaderboard")
@RestController
@RequiredArgsConstructor
public class LeaderboardController {

    private final LeaderboardService leaderboardService;

    @GetMapping
    public ApiResponse<List<LeaderboardEntry>> overall() {
        return ApiResponse.success(leaderboardService.overallLeaderboard());
    }

    @GetMapping("/contest/{contestId}")
    public ApiResponse<List<LeaderboardEntry>> contest(@PathVariable Long contestId) {
        return ApiResponse.success(leaderboardService.contestLeaderboard(contestId));
    }
}
