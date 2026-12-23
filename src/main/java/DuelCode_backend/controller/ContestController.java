package DuelCode_backend.controller;

import DuelCode_backend.common.ApiResponse;
import DuelCode_backend.dto.ContestDTO;
import DuelCode_backend.dto.ContestRequest;
import DuelCode_backend.dto.PageResponse;
import DuelCode_backend.Enum.ContestStatus;
import DuelCode_backend.service.ContestService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RequestMapping("/api/contests")
@RestController
@RequiredArgsConstructor
public class ContestController {

    private final ContestService contestService;

    @GetMapping
    public ApiResponse<PageResponse<ContestDTO>> list(@RequestParam(required = false) ContestStatus status, Pageable pageable) {
        return ApiResponse.success(PageResponse.from(status == null
            ? contestService.getContests(pageable)
            : contestService.getContestsByStatus(status, pageable)));
    }

    @GetMapping("/{id}")
    public ApiResponse<ContestDTO> getById(@PathVariable Long id) {
        return ApiResponse.success(contestService.getContest(id));
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<ContestDTO> create(@Valid @RequestBody ContestRequest request, Authentication authentication) {
        return ApiResponse.success(HttpStatus.CREATED.value(),
            contestService.createContest(request, authentication.getName()), "Contest created");
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<ContestDTO> update(@PathVariable Long id, @Valid @RequestBody ContestRequest request) {
        return ApiResponse.success(contestService.updateContest(id, request));
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<ContestDTO> updateStatus(@PathVariable Long id, @RequestParam ContestStatus status) {
        return ApiResponse.success(contestService.updateStatus(id, status));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        contestService.deleteContest(id);
    }

    /** Register current user for a contest. */
    @PostMapping("/{id}/register")
    public ApiResponse<ContestDTO> register(@PathVariable Long id, Authentication authentication) {
        return ApiResponse.success(contestService.register(id, authentication.getName()));
    }

    @PostMapping("/{id}/unregister")
    public ApiResponse<ContestDTO> unregister(@PathVariable Long id, Authentication authentication) {
        return ApiResponse.success(contestService.unregister(id, authentication.getName()));
    }
}
