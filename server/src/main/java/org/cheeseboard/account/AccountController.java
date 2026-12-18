package org.cheeseboard.account;

import java.security.Principal;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import org.cheeseboard.campaign.Campaign;
import org.cheeseboard.campaign.CampaignRepository;
import org.cheeseboard.campaign.Membership;
import org.cheeseboard.campaign.MembershipRepository;
import org.cheeseboard.campaign.Role;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
public class AccountController {

    public record Register(
            @NotBlank @Size(min = 2, max = 32) @Pattern(regexp = "[a-zA-Z0-9_.-]+") String username,
            @NotBlank @Size(min = 10, max = 200) String password,
            @NotBlank @Size(max = 32) String displayName,
            String inviteCode) {}

    public record Me(Long id, String username, String displayName) {}

    private final UserRepository users;
    private final CampaignRepository campaigns;
    private final MembershipRepository memberships;
    private final PasswordEncoder passwordEncoder;
    private final CurrentUser currentUser;

    public AccountController(UserRepository users, CampaignRepository campaigns,
            MembershipRepository memberships, PasswordEncoder passwordEncoder, CurrentUser currentUser) {
        this.users = users;
        this.campaigns = campaigns;
        this.memberships = memberships;
        this.passwordEncoder = passwordEncoder;
        this.currentUser = currentUser;
    }

    /**
     * Make an account. The very first account needs nothing (that's you, setting up).
     * After that you need an invite code, so strangers can't sign up.
     */
    @PostMapping("/api/auth/register")
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public Me register(@Valid @RequestBody Register body) {
        Campaign invitedTo = null;
        if (users.count() > 0) {
            String code = body.inviteCode() == null ? "" : body.inviteCode();
            invitedTo = campaigns.findByInviteCode(code)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN, "you need a valid invite link"));
        }

        String username = body.username().toLowerCase();
        if (users.existsByUsername(username)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "that username is taken");
        }
        User user = users.save(new User(username, passwordEncoder.encode(body.password()), body.displayName().strip()));

        if (invitedTo != null) {
            memberships.save(new Membership(invitedTo.getId(), user.getId(), Role.PLAYER));
        }
        return new Me(user.getId(), user.getUsername(), user.getDisplayName());
    }

    /** Who am I? The page asks this when it starts. Not logged in = "204 No Content". */
    @GetMapping("/api/me")
    public ResponseEntity<Me> me(Principal principal) {
        if (principal == null) {
            return ResponseEntity.noContent().build();
        }
        User user = currentUser.of(principal);
        return ResponseEntity.ok(new Me(user.getId(), user.getUsername(), user.getDisplayName()));
    }
}
