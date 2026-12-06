package DuelCode_Backend.controller;

import DuelCode_Backend.common.ApiResponse;
import DuelCode_Backend.dto.SupportedLanguageDTO;
import DuelCode_Backend.service.LanguageService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Language listing. Judge0 language metadata is fetched from the configured
 * Judge0 instance and cached; IDs are never hardcoded. No Judge0 credentials
 * are exposed.
 */
@RestController
@RequestMapping("/api/languages")
public class LanguageController {

    private final LanguageService languageService;

    public LanguageController(LanguageService languageService) {
        this.languageService = languageService;
    }

    /** Supported DuelCode languages available on this Judge0 instance. */
    @GetMapping
    public ApiResponse<List<SupportedLanguageDTO>> list(@RequestParam(defaultValue = "false") boolean all) {
        return ApiResponse.success(all ? languageService.getAllJudge0Languages() : languageService.getSupportedLanguages());
    }
}
