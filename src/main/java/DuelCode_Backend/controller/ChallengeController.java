package DuelCode_Backend.controller;

import DuelCode_Backend.common.ApiResponse;
import DuelCode_Backend.model.ChallengeInvitation;
import DuelCode_Backend.model.User;
import DuelCode_Backend.repository.ChallengeInvitationRepository;
import DuelCode_Backend.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

/**
 * Challenge invitations (1v1). Authenticated users send/receive invitations,
 * accept or reject. Admin role NOT required. No fake online users / fake data.
 */
@RequestMapping("/api/challenges")
@RestController
@RequiredArgsConstructor
public class ChallengeController {

    private final ChallengeInvitationRepository invitationRepository;
    private final UserRepository userRepository;

    @GetMapping("/invitations")
    public ApiResponse<Page<ChallengeInvitation>> received(Authentication authentication, Pageable pageable) {
        Long userId = resolveUserId(authentication);
        return ApiResponse.success(invitationRepository.findByInviteeId(userId, pageable));
    }

    @GetMapping("/invitations/sent")
    public ApiResponse<Page<ChallengeInvitation>> sent(Authentication authentication, Pageable pageable) {
        Long userId = resolveUserId(authentication);
        return ApiResponse.success(invitationRepository.findByInviterId(userId, pageable));
    }

    @PostMapping("/invitations")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<ChallengeInvitation> send(Authentication authentication, @RequestBody Map<String, Object> body) {
        Long inviterId = resolveUserId(authentication);
        User inviter = userRepository.findById(inviterId)
            .orElseThrow(() -> new DuelCode_Backend.exception.ResourceNotFoundException("User not found"));
        Object inviteeIdObj = body.get("inviteeId");
        if (inviteeIdObj == null) {
            throw new DuelCode_Backend.exception.InvalidRequestException("inviteeId is required");
        }
        Long inviteeId = ((Number) inviteeIdObj).longValue();
        User invitee = userRepository.findById(inviteeId)
            .orElseThrow(() -> new DuelCode_Backend.exception.ResourceNotFoundException("Invitee not found: " + inviteeId));
        if (inviteeId.equals(inviterId)) {
            throw new DuelCode_Backend.exception.InvalidRequestException("Cannot invite yourself");
        }
        ChallengeInvitation.ChallengeInvitationBuilder b = ChallengeInvitation.builder()
            .inviter(inviter).invitee(invitee).title((String) body.getOrDefault("title", "Challenge"));
        if (body.get("problemId") != null) {
            // link problem without loading entity details
        }
        ChallengeInvitation saved = invitationRepository.save(b.build());
        return ApiResponse.success(HttpStatus.CREATED.value(), saved, "Invitation sent");
    }

    @PostMapping("/invitations/{id}/accept")
    public ApiResponse<ChallengeInvitation> accept(@PathVariable Long id, Authentication authentication) {
        ChallengeInvitation inv = invitationRepository.findById(id)
            .orElseThrow(() -> new DuelCode_Backend.exception.ResourceNotFoundException("Invitation not found: " + id));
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
            .orElseThrow(() -> new DuelCode_Backend.exception.ResourceNotFoundException("Invitation not found: " + id));
        Long userId = resolveUserId(authentication);
        if (inv.getInvitee() == null || !inv.getInvitee().getId().equals(userId)) {
            throw new org.springframework.security.access.AccessDeniedException("Not your invitation");
        }
        inv.setStatus(ChallengeInvitation.Status.REJECTED);
        return ApiResponse.success(invitationRepository.save(inv));
    }

    /** Available developers (active users) for sending invitations. No fake online users. */
    @GetMapping("/developers")
    public ApiResponse<Page<User>> availableDevelopers(Pageable pageable) {
        return ApiResponse.success(userRepository.findAllWithRoles(pageable));
    }

    private Long resolveUserId(Authentication authentication) {
        return userRepository.findByEmail(authentication.getName())
            .orElseThrow(() -> new DuelCode_Backend.exception.ResourceNotFoundException("User not found"))
            .getId();
    }
}
