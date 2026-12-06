package DuelCode_Backend.controller;

import DuelCode_Backend.common.ApiResponse;
import DuelCode_Backend.dto.TestCaseDTO;
import DuelCode_Backend.dto.TestCaseRequest;
import DuelCode_Backend.service.TestCaseService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Test case management. Public endpoints expose ONLY sample test cases; hidden
 * test cases are never returned. Management requires admin.
 */
@RequestMapping("/api/testcases")
@RestController
@RequiredArgsConstructor
public class TestCaseController {

    private final TestCaseService testCaseService;

    /** Public: only sample test cases for a problem. */
    @GetMapping("/problem/{problemId}")
    public ApiResponse<List<TestCaseDTO>> getSampleTestCases(@PathVariable Long problemId) {
        return ApiResponse.success(testCaseService.getSampleTestCases(problemId));
    }

    /** Admin: all test cases (sample + hidden) for a problem. */
    @GetMapping("/problem/{problemId}/all")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<List<TestCaseDTO>> getAllTestCases(@PathVariable Long problemId) {
        return ApiResponse.success(testCaseService.getAllTestCases(problemId));
    }

    /** Public sample test case by id (hidden returns 404). */
    @GetMapping("/{id}")
    public ApiResponse<TestCaseDTO> getById(@PathVariable Long id, Authentication authentication) {
        boolean isAdmin = authentication != null && authentication.getAuthorities().stream()
            .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        return ApiResponse.success(testCaseService.getTestCase(id, isAdmin));
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<TestCaseDTO> create(@Valid @RequestBody TestCaseRequest request) {
        return ApiResponse.success(testCaseService.createTestCase(request));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<TestCaseDTO> update(@PathVariable Long id, @Valid @RequestBody TestCaseRequest request) {
        return ApiResponse.success(testCaseService.updateTestCase(id, request));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        testCaseService.deleteTestCase(id);
    }
}
