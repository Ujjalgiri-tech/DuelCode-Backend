package DuelCode_backend.controller;

import DuelCode_backend.common.ApiResponse;
import DuelCode_backend.dto.PageResponse;
import DuelCode_backend.dto.UserDTO;
import DuelCode_backend.model.ChallengeInvitation;
import DuelCode_backend.model.User;
import DuelCode_backend.repository.ChallengeInvitationRepository;
import DuelCode_backend.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * Challenge invitations (1v1). Authenticated users send/receive invitations,
 * accept or reject. All results use stable pagination DTOs / user DTOs.
 */
@RequestMapping("/api/challenges")
@RestController
@RequiredArgsConstructor
public class ChallengeController {

    private final ChallengeInvitationRepository invitationRepository;
    private final UserRepository userRepository;

    @GetMapping("/invitations")
    public ApiResponse<PageResponse<ChallengeInvitation>> received(Authentication authentication, Pageable pageable) {
        Long userId = resolveUserId(authentication);
        return ApiResponse.success(PageResponse.from(invitationRepository.findByInviteeId(userId, pageable)));
    }

    @GetMapping("/invitations/sent")
    public ApiResponse<PageResponse<ChallengeInvitation>> sent(Authentication authentication, Pageable pageable) {
        Long userId = resolveUserId(authentication);
        return ApiResponse.success(PageResponse.from(invitationRepository.findByInviterId(userId, pageable)));
    }

    @PostMapping("/invitations")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<ChallengeInvitation> send(Authentication authentication, @RequestBody Map<String, Object> body) {
        Long inviterId = resolveUserId(authentication);
        User inviter = userRepository.findById(inviterId)
            .orElseThrow(() -> new DuelCode_backend.exception.ResourceNotFoundException("User not found"));
        Object inviteeIdObj = body.get("inviteeId");
        if (inviteeIdObj == null) {
            throw new DuelCode_backend.exception.InvalidRequestException("inviteeId is required");
        }
        Long inviteeId = ((Number) inviteeIdObj).longValue();
        User invitee = userRepository.findById(inviteeId)
            .orElseThrow(() -> new DuelCode_backend.exception.ResourceNotFoundException("Invitee not found: " + inviteeId));
        if (inviteeId.equals(inviterId)) {
            throw new DuelCode_backend.exception.InvalidRequestException("Cannot invite yourself");
        }
        ChallengeInvitation.ChallengeInvitationBuilder b = ChallengeInvitation.builder()
            .inviter(inviter).invitee(invitee).title((String) body.getOrDefault("title", "Challenge"));
        ChallengeInvitation saved = invitationRepository.save(b.build());
        return ApiResponse.success(HttpStatus.CREATED.value(), saved, "Invitation sent");
    }

    @PostMapping("/invitations/{id}/accept")
    public ApiResponse<ChallengeInvitation> accept(@PathVariable Long id, Authentication authentication) {
        ChallengeInvitation inv = invitationRepository.findById(id)
            .orElseThrow(() -> new DuelCode_backend.exception.ResourceNotFoundException("Invitation not found: " + id));
        Long userId = resolveUserId(authentication);
        if (inv.getInvitee() == null || !inv.getInvitee().getId().equals(userId)) {
            throw new org.springframework.security.access.AccessDeniedException("Not your invitation");
        }
        inv.setStatus(ChallengeInvitation.Status.ACCEPTED);
        return ApiResponse.success(invitationRepository.save(inv));
    }

    @PostMapping("/invitations/{id}/reject")
    public ApiResponse<ChallengeInvitation> reject(@PathVariable Long id, Authentication authentication) {
        ChallengeInvitation inv = invitationRepository.findById(id)
            .orElseThrow(() -> new DuelCode_backend.exception.ResourceNotFoundException("Invitation not found: " + id));
        Long userId = resolveUserId(authentication);
        if (inv.getInvitee() == null || !inv.getInvitee().getId().equals(userId)) {
            throw new org.springframework.security.access.AccessDeniedException("Not your invitation");
        }
        inv.setStatus(ChallengeInvitation.Status.REJECTED);
        return ApiResponse.success(invitationRepository.save(inv));
    }

    /** Active users for invitations (safe UserDTO, never entities/passwords). */
    @GetMapping("/developers")
    public ApiResponse<PageResponse<UserDTO>> availableDevelopers(Pageable pageable) {
        return ApiResponse.success(PageResponse.from(
            userRepository.findAllWithRoles(pageable).map(UserDTO::from)));
    }

    private Long resolveUserId(Authentication authentication) {
        return userRepository.findByEmail(authentication.getName())
            .orElseThrow(() -> new DuelCode_backend.exception.ResourceNotFoundException("User not found"))
            .getId();
    }
}
