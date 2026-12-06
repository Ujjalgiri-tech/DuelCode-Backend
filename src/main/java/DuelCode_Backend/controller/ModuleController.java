package DuelCode_Backend.controller;

import DuelCode_Backend.common.ApiResponse;
import DuelCode_Backend.model.Module;
import DuelCode_Backend.service.ModuleService;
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
