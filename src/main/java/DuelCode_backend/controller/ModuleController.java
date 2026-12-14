package DuelCode_backend.controller;

import DuelCode_backend.common.ApiResponse;
import DuelCode_backend.model.Module;
import DuelCode_backend.service.ModuleService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Module listing for the question library. Reads require authentication;
 * management is admin-only (see AdminController).
 */
@RequestMapping("/api/modules")
@RestController
@RequiredArgsConstructor
public class ModuleController {

    private final ModuleService moduleService;

    @GetMapping
    public ApiResponse<List<Module>> list() {
        return ApiResponse.success(moduleService.listAll());
    }

    @GetMapping("/{id}")
    public ApiResponse<Module> get(@PathVariable Long id) {
        return ApiResponse.success(moduleService.get(id));
    }
}
