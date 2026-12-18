package org.cheeseboard.campaign;

import java.security.Principal;
import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import org.cheeseboard.account.CurrentUser;
import org.cheeseboard.account.User;
import org.cheeseboard.account.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

/** The web API for campaigns. Each method answers one URL. */
@RestController
@RequestMapping("/api")
public class CampaignController {

    // Shapes of the JSON going in and out
    public record NewCampaign(@NotBlank @Size(max = 80) String name) {}
    public record CampaignSummary(Long id, String name, Role role) {}
    public record Member(Long userId, String displayName, Role role) {}
    public record CampaignDetail(Long id, String name, Role role, String inviteCode, List<Member> members) {}
    public record InvitePreview(String campaignName) {}

    private final CampaignRepository campaigns;
    private final MembershipRepository memberships;
    private final UserRepository users;
    private final CampaignAccess access;
    private final CurrentUser currentUser;

    public CampaignController(CampaignRepository campaigns, MembershipRepository memberships,
            UserRepository users, CampaignAccess access, CurrentUser currentUser) {
        this.campaigns = campaigns;
        this.memberships = memberships;
        this.users = users;
        this.access = access;
        this.currentUser = currentUser;
    }

    /** My campaigns. */
    @GetMapping("/campaigns")
    public List<CampaignSummary> mine(Principal principal) {
        User me = currentUser.of(principal);
        return memberships.findByUserId(me.getId()).stream()
                .map(m -> {
                    Campaign c = campaigns.findById(m.getCampaignId()).orElseThrow();
                    return new CampaignSummary(c.getId(), c.getName(), m.getRole());
                })
                .toList();
    }

    /** Start a new campaign; whoever creates it is the GM. */
    @PostMapping("/campaigns")
    @Transactional
    public CampaignSummary create(@Valid @RequestBody NewCampaign body, Principal principal) {
        User me = currentUser.of(principal);
        Campaign campaign = campaigns.save(new Campaign(body.name().strip()));
        memberships.save(new Membership(campaign.getId(), me.getId(), Role.GM));
        return new CampaignSummary(campaign.getId(), campaign.getName(), Role.GM);
    }

    /** One campaign. Only the GM gets to see the invite code. */
    @GetMapping("/campaigns/{id}")
    public CampaignDetail detail(@PathVariable Long id, Principal principal) {
        User me = currentUser.of(principal);
        Role role = access.roleIn(id, me);
        Campaign campaign = campaigns.findById(id).orElseThrow();
        List<Member> members = memberships.findByCampaignId(id).stream()
                .map(m -> new Member(m.getUserId(), users.findById(m.getUserId()).orElseThrow().getDisplayName(), m.getRole()))
                .toList();
        String invite = role == Role.GM ? campaign.getInviteCode() : null;
        return new CampaignDetail(campaign.getId(), campaign.getName(), role, invite, members);
    }

    /** GM only: make a new invite code (the old link stops working). */
    @PostMapping("/campaigns/{id}/invite")
    @Transactional
    public CampaignDetail resetInvite(@PathVariable Long id, Principal principal) {
        access.requireGm(id, currentUser.of(principal));
        campaigns.findById(id).orElseThrow().resetInviteCode();
        return detail(id, principal);
    }

    /** Anyone with the link may see which campaign it is for. */
    @GetMapping("/invites/{code}")
    public InvitePreview preview(@PathVariable String code) {
        Campaign campaign = campaigns.findByInviteCode(code)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        return new InvitePreview(campaign.getName());
    }

    /** A logged-in user follows an invite link: they become a player. */
    @PostMapping("/invites/{code}/join")
    @Transactional
    public CampaignSummary join(@PathVariable String code, Principal principal) {
        User me = currentUser.of(principal);
        Campaign campaign = campaigns.findByInviteCode(code)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        Membership membership = memberships.findByCampaignIdAndUserId(campaign.getId(), me.getId())
                .orElseGet(() -> memberships.save(new Membership(campaign.getId(), me.getId(), Role.PLAYER)));
        return new CampaignSummary(campaign.getId(), campaign.getName(), membership.getRole());
    }
}
